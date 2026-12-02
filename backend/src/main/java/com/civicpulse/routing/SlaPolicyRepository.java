package com.civicpulse.routing;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SlaPolicyRepository extends JpaRepository<SlaPolicy, Long> {
    Optional<SlaPolicy> findByCategoryIdAndPriority(Long categoryId, String priority);
    List<SlaPolicy> findAllByOrderByCategoryIdAscResolveHoursAsc();
}
