package com.civicpulse.routing;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoutingRuleRepository extends JpaRepository<RoutingRule, Long> {
    List<RoutingRule> findByCategoryIdAndJurisdictionIdAndActiveTrueOrderByPriorityOrderAsc(Long categoryId, Long jurisdictionId);
    List<RoutingRule> findByCategoryIdAndJurisdictionIdIsNullAndActiveTrueOrderByPriorityOrderAsc(Long categoryId);
    List<RoutingRule> findAllByOrderByPriorityOrderAscIdAsc();
}
