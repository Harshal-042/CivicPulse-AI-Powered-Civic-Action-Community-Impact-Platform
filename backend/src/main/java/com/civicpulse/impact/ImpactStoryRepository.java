package com.civicpulse.impact;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ImpactStoryRepository extends JpaRepository<ImpactStory, Long> {
    List<ImpactStory> findAllByOrderByCreatedAtDesc();
    List<ImpactStory> findByModerationStatusOrderByCreatedAtDesc(String moderationStatus);
}
