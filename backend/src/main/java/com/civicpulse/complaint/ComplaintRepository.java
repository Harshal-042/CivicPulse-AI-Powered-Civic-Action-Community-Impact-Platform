package com.civicpulse.complaint;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    Optional<Complaint> findByTrackingIdIgnoreCase(String trackingId);
    boolean existsByTrackingId(String trackingId);
    List<Complaint> findByCitizenIdOrderByOverdueDescCreatedAtDesc(Long citizenId);
    List<Complaint> findByDepartmentIdOrderByOverdueDescCreatedAtDesc(Long departmentId);
    List<Complaint> findByAssignedOfficerIdOrderByOverdueDescCreatedAtDesc(Long officerId);
    List<Complaint> findAllByOrderByOverdueDescCreatedAtDesc();

    @Query("SELECT c FROM Complaint c WHERE c.categoryId = :catId AND c.status NOT IN ('CLOSED', 'REJECTED') " +
           "AND ABS(c.latitude - :lat) < 0.012 AND ABS(c.longitude - :lng) < 0.012 ORDER BY c.createdAt DESC")
    List<Complaint> findNearbyOpenCandidates(@Param("catId") Long categoryId,
                                             @Param("lat") double lat,
                                             @Param("lng") double lng);

    @Query("SELECT c FROM Complaint c WHERE c.categoryId = :catId AND c.id <> :excludeId " +
           "AND c.status IN ('RESOLVED', 'CLOSED') AND c.resolutionNotes IS NOT NULL ORDER BY c.updatedAt DESC")
    List<Complaint> findResolvedPrecedents(@Param("catId") Long categoryId, @Param("excludeId") Long excludeId);

    List<Complaint> findByOverdueFalseAndSlaDeadlineBeforeAndStatusNotIn(
            Instant now, List<ComplaintStatus> terminalStatuses
    );

    long countByStatusIn(List<ComplaintStatus> statuses);
    long countByOverdueTrue();
    long countByNeedsTriageTrue();
    long countByDepartmentId(Long departmentId);
    long countByDepartmentIdAndStatusIn(Long departmentId, List<ComplaintStatus> statuses);
    long countByDepartmentIdAndOverdueTrue(Long departmentId);
    long countByAssignedOfficerIdAndStatusNotIn(Long officerId, List<ComplaintStatus> terminalStatuses);
}
