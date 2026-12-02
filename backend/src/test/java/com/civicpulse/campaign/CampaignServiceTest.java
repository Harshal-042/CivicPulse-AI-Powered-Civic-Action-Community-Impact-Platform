package com.civicpulse.campaign;

import com.civicpulse.audit.AuditService;
import com.civicpulse.common.ApiException;
import com.civicpulse.department.JurisdictionRepository;
import com.civicpulse.notification.NotificationService;
import com.civicpulse.organization.OrganizationRepository;
import com.civicpulse.routing.HybridRoutingService;
import com.civicpulse.security.CivicUserPrincipal;
import com.civicpulse.security.UserRole;
import com.civicpulse.user.UserRepository;
import com.civicpulse.volunteer.RegistrationStatus;
import com.civicpulse.volunteer.VolunteerRegistration;
import com.civicpulse.volunteer.VolunteerRegistrationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class CampaignServiceTest {

    private CampaignRepository campaignRepository;
    private VolunteerRegistrationRepository registrationRepository;
    private CampaignFollowupRepository followupRepository;
    private CampaignService campaignService;
    private CivicUserPrincipal volunteer;

    @BeforeEach
    void setUp() {
        campaignRepository = mock(CampaignRepository.class);
        registrationRepository = mock(VolunteerRegistrationRepository.class);
        followupRepository = mock(CampaignFollowupRepository.class);

        campaignService = new CampaignService(
                campaignRepository,
                registrationRepository,
                followupRepository,
                mock(OrganizationRepository.class),
                mock(JurisdictionRepository.class),
                mock(UserRepository.class),
                mock(HybridRoutingService.class),
                mock(NotificationService.class),
                mock(AuditService.class)
        );
        volunteer = new CivicUserPrincipal(11L, "vol@civicpulse.local", "Alex Volunteer", "h", UserRole.VOLUNTEER, null, null, true);
    }

    @Test
    void fullCampaignRejectsNewVolunteerRegistrationWithConflict() {
        Campaign c = new Campaign();
        ReflectionTestUtils.setField(c, "id", 1L);
        c.setTitle("River Cleanup");
        c.setStatus(CampaignStatus.UPCOMING);
        c.setVolunteerLimit(20);

        when(campaignRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(c));
        when(registrationRepository.countByCampaignIdAndStatusIn(eq(1L), any())).thenReturn(20L);

        assertThatThrownBy(() -> campaignService.registerVolunteer(1L, volunteer))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void cannotCancelAttendedRegistrationAndFollowupValidatesMilestones() {
        VolunteerRegistration attended = new VolunteerRegistration();
        attended.setCampaignId(1L);
        attended.setVolunteerId(11L);
        attended.setStatus(RegistrationStatus.ATTENDED);

        when(registrationRepository.findByCampaignIdAndVolunteerId(1L, 11L)).thenReturn(Optional.of(attended));

        assertThatThrownBy(() -> campaignService.cancelRegistration(1L, volunteer))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> campaignService.recordFollowup(1L, volunteer, Map.of(
                "milestoneDays", 45, "wasteStatusNote", "Invalid milestone"
        )))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void otherOrganizationCannotTamperWithCampaignMetrics() {
        Campaign c = new Campaign();
        ReflectionTestUtils.setField(c, "id", 5L);
        c.setOrganizationId(1L);
        when(campaignRepository.findById(5L)).thenReturn(Optional.of(c));

        CivicUserPrincipal otherOrgUser = new CivicUserPrincipal(
                99L, "other@org.demo", "Other Org", "h", UserRole.ORGANIZATION_MEMBER, null, 2L, true
        );
        assertThatThrownBy(() -> campaignService.updateMetrics(5L, otherOrgUser, Map.of("wasteCollectedKg", 500)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }
}
