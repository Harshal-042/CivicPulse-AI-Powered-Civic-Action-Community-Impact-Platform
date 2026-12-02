package com.civicpulse.organization;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrganizationDocumentRepository extends JpaRepository<OrganizationDocument, Long> {
    List<OrganizationDocument> findByOrganizationIdOrderByCreatedAtDesc(Long organizationId);
}
