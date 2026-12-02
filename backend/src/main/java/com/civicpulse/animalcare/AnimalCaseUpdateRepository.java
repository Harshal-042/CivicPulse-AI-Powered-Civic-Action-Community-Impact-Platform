package com.civicpulse.animalcare;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnimalCaseUpdateRepository extends JpaRepository<AnimalCaseUpdate, Long> {
    List<AnimalCaseUpdate> findByAnimalCaseIdOrderByCreatedAtAsc(Long animalCaseId);
}
