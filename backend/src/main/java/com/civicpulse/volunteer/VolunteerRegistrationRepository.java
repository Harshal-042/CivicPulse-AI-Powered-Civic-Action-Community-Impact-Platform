package com.civicpulse.volunteer;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VolunteerRegistrationRepository extends JpaRepository<VolunteerRegistration, Long> {
    long countByCampaignIdAndStatusIn(Long campaignId, List<RegistrationStatus> statuses);
    Optional<VolunteerRegistration> findByCampaignIdAndVolunteerId(Long campaignId, Long volunteerId);
    List<VolunteerRegistration> findByVolunteerId(Long volunteerId);
    List<VolunteerRegistration> findByCampaignIdOrderByRegisteredAtDesc(Long campaignId);
    long countByStatusIn(List<RegistrationStatus> statuses);
}
