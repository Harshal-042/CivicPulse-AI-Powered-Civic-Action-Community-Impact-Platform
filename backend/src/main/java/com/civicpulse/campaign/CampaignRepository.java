package com.civicpulse.campaign;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CampaignRepository extends JpaRepository<Campaign, Long> {
    List<Campaign> findAllByOrderByEventDateDesc();
    long countByStatusIn(List<CampaignStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Campaign c WHERE c.id = :id")
    Optional<Campaign> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT COALESCE(SUM(c.wasteCollectedKg), 0) FROM Campaign c")
    double sumWasteCollectedKg();

    @Query("SELECT COALESCE(SUM(c.treesPlanted), 0) FROM Campaign c")
    long sumTreesPlanted();
}
