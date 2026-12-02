package com.civicpulse.complaint;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AssignmentHistoryRepository extends JpaRepository<AssignmentHistory, Long> {
    List<AssignmentHistory> findByComplaintIdOrderByCreatedAtDesc(Long complaintId);
}
