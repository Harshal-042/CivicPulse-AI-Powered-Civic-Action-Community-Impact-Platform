package com.civicpulse.communityaid;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ResourceFulfillmentRepository extends JpaRepository<ResourceFulfillment, Long> {
    List<ResourceFulfillment> findAllByOrderByCreatedAtDesc();
    long countByRequestIdAndHandoverStatusNot(Long requestId, String excludedStatus);
}
