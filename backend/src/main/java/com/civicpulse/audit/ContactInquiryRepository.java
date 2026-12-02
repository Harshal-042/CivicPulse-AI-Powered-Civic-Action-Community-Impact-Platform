package com.civicpulse.audit;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContactInquiryRepository extends JpaRepository<ContactInquiry, Long> {
    List<ContactInquiry> findTop100ByOrderByCreatedAtDesc();
}
