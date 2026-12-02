package com.civicpulse.animalcare;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AnimalCaseRepository extends JpaRepository<AnimalCase, Long> {
    boolean existsByCaseCode(String caseCode);
    List<AnimalCase> findByReporterIdOrderByCreatedAtDesc(Long reporterId);
    List<AnimalCase> findAllByOrderByCreatedAtDesc();

    @Query("SELECT a FROM AnimalCase a WHERE a.organizationId = :orgId " +
           "OR a.status IN ('REPORTED', 'ORG_NOTIFIED', 'DECLINED') ORDER BY a.createdAt DESC")
    List<AnimalCase> findForOrganization(@Param("orgId") Long orgId);

    long countByStatusIn(List<AnimalCaseStatus> statuses);
}
