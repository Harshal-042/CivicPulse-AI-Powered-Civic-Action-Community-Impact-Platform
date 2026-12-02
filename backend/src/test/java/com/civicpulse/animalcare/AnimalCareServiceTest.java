package com.civicpulse.animalcare;

import com.civicpulse.ai.GeminiAiService;
import com.civicpulse.audit.AuditService;
import com.civicpulse.common.ApiException;
import com.civicpulse.notification.NotificationService;
import com.civicpulse.organization.OrgType;
import com.civicpulse.organization.Organization;
import com.civicpulse.organization.OrganizationRepository;
import com.civicpulse.organization.VerificationStatus;
import com.civicpulse.routing.HybridRoutingService;
import com.civicpulse.security.CivicUserPrincipal;
import com.civicpulse.security.UserRole;
import com.civicpulse.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class AnimalCareServiceTest {

    private AnimalCaseRepository animalCaseRepository;
    private AnimalCaseUpdateRepository updateRepository;
    private OrganizationRepository organizationRepository;
    private AnimalCareService animalCareService;

    @BeforeEach
    void setUp() {
        animalCaseRepository = mock(AnimalCaseRepository.class);
        updateRepository = mock(AnimalCaseUpdateRepository.class);
        organizationRepository = mock(OrganizationRepository.class);

        animalCareService = new AnimalCareService(
                animalCaseRepository,
                updateRepository,
                organizationRepository,
                mock(UserRepository.class),
                mock(GeminiAiService.class),
                mock(HybridRoutingService.class),
                mock(NotificationService.class),
                mock(AuditService.class)
        );
    }

    @Test
    void publicZoneListingNeverExposesExactAddressCoordinatesOrReporterId() {
        AnimalCase ac = new AnimalCase();
        ReflectionTestUtils.setField(ac, "id", 1L);
        ac.setCaseCode("AC-2026-0101");
        ac.setReporterId(99L);
        ac.setCaseType(AnimalCaseType.INJURED);
        ac.setSpecies("Indian Pariah Dog");
        ac.setPublicZoneLabel("Pune · Shivajinagar & Deccan (Approximate Zone)");
        ac.setExactAddress("Lane Behind Deccan Tea Stall, Pune");
        ac.setLatitude(18.5189);
        ac.setLongitude(73.8445);
        ac.setUrgency("HIGH");
        ac.setStatus(AnimalCaseStatus.ACCEPTED);

        when(animalCaseRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(ac));
        when(organizationRepository.findAll()).thenReturn(List.of());

        List<Map<String, Object>> zones = animalCareService.listPublicZones();
        assertThat(zones).hasSize(1);
        Map<String, Object> item = zones.get(0);
        assertThat(item.get("publicZoneLabel")).isEqualTo("Pune · Shivajinagar & Deccan (Approximate Zone)");
        assertThat(item).doesNotContainKeys("exactAddress", "latitude", "longitude", "reporterId");
    }

    @Test
    void unverifiedOrgCannotAcceptCaseAndSecondOrgGetsConflict() {
        Organization unverified = new Organization();
        ReflectionTestUtils.setField(unverified, "id", 3L);
        unverified.setName("Pending Shelter");
        unverified.setOrgType(OrgType.ANIMAL_RESCUE);
        unverified.setVerificationStatus(VerificationStatus.UNDER_REVIEW);

        CivicUserPrincipal unverifiedMember = new CivicUserPrincipal(
                50L, "pending@org.local", "Org User", "h", UserRole.ORGANIZATION_MEMBER, null, 3L, true
        );
        when(organizationRepository.findById(3L)).thenReturn(Optional.of(unverified));

        assertThatThrownBy(() -> animalCareService.acceptCase(1L, unverifiedMember, "Volunteer"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));

        Organization verified = new Organization();
        ReflectionTestUtils.setField(verified, "id", 1L);
        verified.setName("Sahyadri Pashu Seva Trust (Demo)");
        verified.setOrgType(OrgType.ANIMAL_RESCUE);
        verified.setVerificationStatus(VerificationStatus.VERIFIED);

        AnimalCase alreadyAccepted = new AnimalCase();
        ReflectionTestUtils.setField(alreadyAccepted, "id", 2L);
        alreadyAccepted.setOrganizationId(99L);
        alreadyAccepted.setStatus(AnimalCaseStatus.ACCEPTED);

        CivicUserPrincipal verifiedMember = new CivicUserPrincipal(
                51L, "org@civicpulse.demo", "Dr. Sneha Joshi", "h", UserRole.ORGANIZATION_MEMBER, null, 1L, true
        );
        when(organizationRepository.findById(1L)).thenReturn(Optional.of(verified));
        when(animalCaseRepository.findById(2L)).thenReturn(Optional.of(alreadyAccepted));

        assertThatThrownBy(() -> animalCareService.acceptCase(2L, verifiedMember, "Dr. Sneha Joshi"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void masksExactCoordinatesUntilVerifiedOrganizationAcceptsCase() {
        Organization verified = new Organization();
        ReflectionTestUtils.setField(verified, "id", 1L);
        verified.setName("Sahyadri Pashu Seva Trust (Demo)");
        verified.setOrgType(OrgType.ANIMAL_RESCUE);
        verified.setVerificationStatus(VerificationStatus.VERIFIED);
        when(organizationRepository.findById(1L)).thenReturn(Optional.of(verified));
        when(organizationRepository.findAll()).thenReturn(List.of(verified));

        AnimalCase pendingCase = new AnimalCase();
        ReflectionTestUtils.setField(pendingCase, "id", 10L);
        pendingCase.setCaseCode("AC-2026-0099");
        pendingCase.setReporterId(77L);
        pendingCase.setCaseType(AnimalCaseType.TRAPPED);
        pendingCase.setSpecies("Kitten");
        pendingCase.setPublicZoneLabel("Yeola (Approximate Zone)");
        pendingCase.setExactAddress("Secret Street Address 123");
        pendingCase.setLatitude(20.0422);
        pendingCase.setLongitude(74.4894);
        pendingCase.setStatus(AnimalCaseStatus.ORG_NOTIFIED);

        CivicUserPrincipal verifiedMember = new CivicUserPrincipal(
                51L, "org@civicpulse.demo", "Dr. Sneha Joshi", "h", UserRole.ORGANIZATION_MEMBER, null, 1L, true
        );
        when(animalCaseRepository.findForOrganization(1L)).thenReturn(List.of(pendingCase));

        List<Map<String, Object>> result = animalCareService.listForUser(verifiedMember);
        assertThat(result).hasSize(1);
        assertThat(result.get(0).get("exactAddress")).isNull();
        assertThat(result.get(0).get("latitude")).isNull();
        assertThat(result.get(0).get("longitude")).isNull();
        assertThat(result.get(0).get("reporterId")).isNull();
        assertThat(result.get(0).get("locationMasked")).isEqualTo(true);
    }
}
