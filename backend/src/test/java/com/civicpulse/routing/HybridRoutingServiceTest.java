package com.civicpulse.routing;

import com.civicpulse.audit.AuditService;
import com.civicpulse.complaint.Complaint;
import com.civicpulse.complaint.ComplaintStatus;
import com.civicpulse.complaint.PriorityLevel;
import com.civicpulse.department.Department;
import com.civicpulse.department.DepartmentRepository;
import com.civicpulse.department.Jurisdiction;
import com.civicpulse.department.JurisdictionRepository;
import com.civicpulse.notification.NotificationService;
import com.civicpulse.security.CivicUserPrincipal;
import com.civicpulse.security.UserRole;
import com.civicpulse.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class HybridRoutingServiceTest {

    private JurisdictionRepository jurisdictionRepository;
    private RoutingRuleRepository routingRuleRepository;
    private RoutingHistoryRepository routingHistoryRepository;
    private DepartmentRepository departmentRepository;
    private SlaPolicyRepository slaPolicyRepository;
    private UserRepository userRepository;
    private NotificationService notificationService;
    private AuditService auditService;
    private HybridRoutingService routingService;

    private Jurisdiction ward1;
    private Department roadsDept;
    private CivicUserPrincipal actor;

    @BeforeEach
    void setUp() {
        jurisdictionRepository = mock(JurisdictionRepository.class);
        routingRuleRepository = mock(RoutingRuleRepository.class);
        routingHistoryRepository = mock(RoutingHistoryRepository.class);
        departmentRepository = mock(DepartmentRepository.class);
        slaPolicyRepository = mock(SlaPolicyRepository.class);
        userRepository = mock(UserRepository.class);
        notificationService = mock(NotificationService.class);
        auditService = mock(AuditService.class);

        routingService = new HybridRoutingService(
                jurisdictionRepository, routingRuleRepository, routingHistoryRepository,
                departmentRepository, slaPolicyRepository, userRepository,
                notificationService, auditService
        );

        ward1 = new Jurisdiction();
        ReflectionTestUtils.setField(ward1, "id", 1L);
        ward1.setCode("WARD-1");
        ward1.setName("Pune · Shivajinagar & Deccan (PMC)");
        ReflectionTestUtils.setField(ward1, "centerLat", 18.5204);
        ReflectionTestUtils.setField(ward1, "centerLng", 73.8567);
        ReflectionTestUtils.setField(ward1, "radiusKm", 6.0);
        ReflectionTestUtils.setField(ward1, "minLat", 18.4700);
        ReflectionTestUtils.setField(ward1, "maxLat", 18.5700);
        ReflectionTestUtils.setField(ward1, "minLng", 73.8000);
        ReflectionTestUtils.setField(ward1, "maxLng", 73.9100);

        roadsDept = new Department();
        ReflectionTestUtils.setField(roadsDept, "id", 1L);
        roadsDept.setCode("ROADS");
        roadsDept.setName("Road Maintenance Department (Demo)");
        roadsDept.setActive(true);

        actor = new CivicUserPrincipal(10L, "citizen@civicpulse.demo", "Aarav Deshmukh", "hash", UserRole.CITIZEN, null, null, true);

        when(jurisdictionRepository.findAllByOrderByCodeAsc()).thenReturn(List.of(ward1));
        when(slaPolicyRepository.findByCategoryIdAndPriority(any(), any())).thenReturn(Optional.empty());
        when(userRepository.findByDepartmentIdAndRoleInAndActiveTrue(any(), any())).thenReturn(List.of());
        when(userRepository.findByRoleInAndActiveTrue(any())).thenReturn(List.of());
    }

    @Test
    void routesMatchingWardAndCategoryRuleDeterministically() {
        RoutingRule rule = new RoutingRule();
        ReflectionTestUtils.setField(rule, "id", 101L);
        rule.setCategoryId(1L);
        rule.setJurisdictionId(1L);
        rule.setDepartmentId(1L);

        when(routingRuleRepository.findByCategoryIdAndJurisdictionIdAndActiveTrueOrderByPriorityOrderAsc(1L, 1L))
                .thenReturn(List.of(rule));
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(roadsDept));

        Complaint c = baseComplaint(1L, 18.5229, 73.8414, PriorityLevel.HIGH);
        HybridRoutingService.RoutingOutcome outcome = routingService.routeComplaint(c, "POTHOLES", actor);

        assertThat(outcome.decisionType()).isEqualTo("RULE_MATCH");
        assertThat(outcome.needsTriage()).isFalse();
        assertThat(outcome.departmentId()).isEqualTo(1L);
        assertThat(outcome.jurisdictionId()).isEqualTo(1L);
        assertThat(c.getStatus()).isEqualTo(ComplaintStatus.SUBMITTED);
        verify(routingHistoryRepository).save(any(RoutingHistory.class));
    }

    @Test
    void routesUnmappedCategoryInsideWardToManualTriage() {
        when(routingRuleRepository.findByCategoryIdAndJurisdictionIdAndActiveTrueOrderByPriorityOrderAsc(9L, 1L))
                .thenReturn(List.of());
        when(routingRuleRepository.findByCategoryIdAndJurisdictionIdIsNullAndActiveTrueOrderByPriorityOrderAsc(9L))
                .thenReturn(List.of());

        Complaint c = baseComplaint(9L, 18.5229, 73.8414, PriorityLevel.MEDIUM);
        HybridRoutingService.RoutingOutcome outcome = routingService.routeComplaint(c, "OTHER_INFRA", actor);

        assertThat(outcome.decisionType()).isEqualTo("MANUAL_TRIAGE");
        assertThat(outcome.needsTriage()).isTrue();
        assertThat(outcome.departmentId()).isNull();
        assertThat(c.getStatus()).isEqualTo(ComplaintStatus.UNDER_REVIEW);
    }

    @Test
    void routesOutOfBoundsCoordinatesToManualTriage() {
        Complaint c = baseComplaint(1L, 28.6139, 77.2090, PriorityLevel.CRITICAL);
        HybridRoutingService.RoutingOutcome outcome = routingService.routeComplaint(c, "POTHOLES", actor);

        assertThat(outcome.decisionType()).isEqualTo("MANUAL_TRIAGE");
        assertThat(outcome.needsTriage()).isTrue();
        assertThat(outcome.jurisdictionId()).isNull();
        assertThat(c.getStatus()).isEqualTo(ComplaintStatus.UNDER_REVIEW);
    }

    @Test
    void prefersPostgisSpatialContainmentMatchWhenAvailable() {
        when(jurisdictionRepository.findContainingPoint(18.5229, 73.8414)).thenReturn(Optional.of(ward1));

        Optional<Jurisdiction> resolved = routingService.resolveJurisdiction(18.5229, 73.8414);
        assertThat(resolved).contains(ward1);
        verify(jurisdictionRepository).findContainingPoint(18.5229, 73.8414);
        verify(jurisdictionRepository, never()).findAllByOrderByCodeAsc();
    }

    private Complaint baseComplaint(Long categoryId, double lat, double lng, PriorityLevel priority) {
        Complaint c = new Complaint();
        ReflectionTestUtils.setField(c, "id", 55L);
        c.setTrackingId("CP-2026-00201");
        c.setCitizenId(10L);
        c.setCategoryId(categoryId);
        c.setTitle("Test Civic Issue");
        c.setDescription("Detailed field report.");
        c.setAddressText("FC Road, Shivajinagar, Pune");
        c.setLatitude(lat);
        c.setLongitude(lng);
        c.setPriority(priority);
        return c;
    }
}
