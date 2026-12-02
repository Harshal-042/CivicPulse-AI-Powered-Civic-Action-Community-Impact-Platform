package com.civicpulse.organization;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {
    List<Organization> findAllByOrderByCreatedAtDesc();
    List<Organization> findByVerificationStatusInOrderByNameAsc(List<VerificationStatus> statuses);
    long countByVerificationStatus(VerificationStatus status);
    long countByVerificationStatusIn(List<VerificationStatus> statuses);
}
