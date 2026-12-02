package com.civicpulse.campaign;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CampaignFollowupRepository extends JpaRepository<CampaignFollowup, Long> {
    List<CampaignFollowup> findByCampaignIdOrderByMilestoneDaysAsc(Long campaignId);
}
