package com.civicpulse.communityaid;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ResourceOfferRepository extends JpaRepository<ResourceOffer, Long> {
    List<ResourceOffer> findAllByOrderByCreatedAtDesc();
}
