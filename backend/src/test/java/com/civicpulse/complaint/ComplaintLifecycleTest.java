package com.civicpulse.complaint;

import com.civicpulse.ai.GeminiAiService;
import com.civicpulse.audit.AuditService;
import com.civicpulse.common.ApiException;
import com.civicpulse.complaint.ComplaintDtos.FeedbackRequest;
import com.civicpulse.complaint.ComplaintDtos.UpdateStatusRequest;
import com.civicpulse.department.ComplaintCategoryRepository;
import com.civicpulse.department.DepartmentRepository;
import com.civicpulse.department.JurisdictionRepository;
import com.civicpulse.notification.NotificationService;
import com.civicpulse.routing.HybridRoutingService;
import com.civicpulse.routing.RoutingHistoryRepository;
import com.civicpulse.security.CivicUserPrincipal;
import com.civicpulse.security.UserRole;
import com.civicpulse.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ComplaintLifecycleTest {

    private ComplaintRepository complaintRepository;
    private StatusHistoryRepository statusHistoryRepository;
    private FeedbackRepository feedbackRepository;
    private NotificationService notificationService;
    private AuditService auditService;
    private ComplaintService complaintService;

    private CivicUserPrincipal officer;
    private CivicUserPrincipal supervisor;
    private CivicUserPrincipal citizen;
    private CivicUserPrincipal otherCitizen;

    @BeforeEach
    void setUp() {
        complaintRepository = mock(ComplaintRepository.class);
        statusHistoryRepository = mock(StatusHistoryRepository.class);
        feedbackRepository = mock(FeedbackRepository.class);
        notificationService = mock(NotificationService.class);
        auditService = mock(AuditService.class);

        complaintService = new ComplaintService(
                complaintRepository,
                mock(ComplaintCategoryRepository.class),
                mock(DepartmentRepository.class),
                mock(JurisdictionRepository.class),
                mock(UserRepository.class),
                mock(ComplaintAttachmentRepository.class),
                statusHistoryRepository,
                mock(AssignmentHistoryRepository.class),
                mock(RoutingHistoryRepository.class),
                feedbackRepository,
                mock(GeminiAiService.class),
                mock(HybridRoutingService.class),
                notificationService,
                auditService
        );

        officer = new CivicUserPrincipal(20L, "officer@civicpulse.local", "Officer", "h", UserRole.DEPARTMENT_OFFICER, 1L, null, true);
        supervisor = new CivicUserPrincipal(30L, "sup@civicpulse.local", "Supervisor", "h", UserRole.SUPERVISOR, 1L, null, true);
        citizen = new CivicUserPrincipal(40L, "citizen@civicpulse.local", "Citizen", "h", UserRole.CITIZEN, null, null, true);
        otherCitizen = new CivicUserPrincipal(41L, "other@civicpulse.local", "Other", "h", UserRole.CITIZEN, null, null, true);
    }

    @Test
    void statusStateMachineAllowsValidTransitionsAndBlocksInvalidOnes() {
        assertThat(ComplaintStatus.SUBMITTED.canTransitionTo(ComplaintStatus.ASSIGNED)).isTrue();
        assertThat(ComplaintStatus.ASSIGNED.canTransitionTo(ComplaintStatus.IN_PROGRESS)).isTrue();
        assertThat(ComplaintStatus.RESOLVED.canTransitionTo(ComplaintStatus.CLOSED)).isTrue();
        assertThat(ComplaintStatus.RESOLVED.canTransitionTo(ComplaintStatus.REOPENED)).isTrue();

        assertThat(ComplaintStatus.SUBMITTED.canTransitionTo(ComplaintStatus.CLOSED)).isFalse();
        assertThat(ComplaintStatus.CLOSED.canTransitionTo(ComplaintStatus.IN_PROGRESS)).isFalse();
    }

    @Test
    void officerCannotCloseComplaintOnlySupervisorOrAdminCan() {
        Complaint resolved = complaintWithStatus(100L, 40L, 1L, ComplaintStatus.RESOLVED);
        when(complaintRepository.findById(100L)).thenReturn(Optional.of(resolved));

        UpdateStatusRequest closeReq = new UpdateStatusRequest(ComplaintStatus.CLOSED, "Closing", null, null);

        assertThatThrownBy(() -> complaintService.updateStatus(100L, officer, closeReq))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));

        complaintService.updateStatus(100L, supervisor, closeReq);
        assertThat(resolved.getStatus()).isEqualTo(ComplaintStatus.CLOSED);
    }

    @Test
    void citizenCannotReadAnotherCitizensComplaintDetail() {
        Complaint privateReport = complaintWithStatus(101L, 40L, 1L, ComplaintStatus.SUBMITTED);
        when(complaintRepository.findById(101L)).thenReturn(Optional.of(privateReport));

        assertThatThrownBy(() -> complaintService.getComplaintDetail(101L, otherCitizen))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void officerCannotReadComplaintOutsideOwnDepartment() {
        Complaint otherDeptReport = complaintWithStatus(103L, 40L, 2L, ComplaintStatus.SUBMITTED);
        when(complaintRepository.findById(103L)).thenReturn(Optional.of(otherDeptReport));

        assertThatThrownBy(() -> complaintService.getComplaintDetail(103L, officer))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void feedbackRejectedBeforeResolutionAndAllowedOnceResolved() {
        Complaint active = complaintWithStatus(102L, 40L, 1L, ComplaintStatus.IN_PROGRESS);
        when(complaintRepository.findById(102L)).thenReturn(Optional.of(active));

        assertThatThrownBy(() -> complaintService.submitFeedback(102L, citizen, new FeedbackRequest(5, "Great")))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));

        active.setStatus(ComplaintStatus.RESOLVED);
        when(feedbackRepository.findByComplaintId(102L)).thenReturn(Optional.empty());
        complaintService.submitFeedback(102L, citizen, new FeedbackRequest(5, "Fixed cleanly"));
        verify(feedbackRepository).save(any(Feedback.class));
    }

    private Complaint complaintWithStatus(Long id, Long citizenId, Long deptId, ComplaintStatus status) {
        Complaint c = new Complaint();
        ReflectionTestUtils.setField(c, "id", id);
        c.setTrackingId("CP-2026-00" + id);
        c.setCitizenId(citizenId);
        c.setDepartmentId(deptId);
        c.setCategoryId(1L);
        c.setStatus(status);
        return c;
    }
}
