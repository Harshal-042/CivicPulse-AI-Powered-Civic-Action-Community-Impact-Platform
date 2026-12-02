package com.civicpulse.routing;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoutingHistoryRepository extends JpaRepository<RoutingHistory, Long> {
    List<RoutingHistory> findByComplaintIdOrderByCreatedAtDesc(Long complaintId);
}
