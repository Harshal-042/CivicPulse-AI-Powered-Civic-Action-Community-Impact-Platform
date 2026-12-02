package com.civicpulse.communityaid;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "resource_fulfillments")
public class ResourceFulfillment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_id", nullable = false)
    private Long requestId;

    @Column(name = "offer_id")
    private Long offerId;

    @Column(name = "provider_id", nullable = false)
    private Long providerId;

    @Column(name = "commitment_note", nullable = false, length = 500)
    private String commitmentNote;

    @Column(name = "handover_status", nullable = false, length = 32)
    private String handoverStatus = "COMMITTED";

    @Column(name = "handover_note", length = 500)
    private String handoverNote;

    @Column(name = "confirmed_by")
    private Long confirmedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getRequestId() { return requestId; }
    public void setRequestId(Long requestId) { this.requestId = requestId; }
    public Long getOfferId() { return offerId; }
    public void setOfferId(Long offerId) { this.offerId = offerId; }
    public Long getProviderId() { return providerId; }
    public void setProviderId(Long providerId) { this.providerId = providerId; }
    public String getCommitmentNote() { return commitmentNote; }
    public void setCommitmentNote(String commitmentNote) { this.commitmentNote = commitmentNote; }
    public String getHandoverStatus() { return handoverStatus; }
    public void setHandoverStatus(String handoverStatus) { this.handoverStatus = handoverStatus; }
    public String getHandoverNote() { return handoverNote; }
    public void setHandoverNote(String handoverNote) { this.handoverNote = handoverNote; }
    public Long getConfirmedBy() { return confirmedBy; }
    public void setConfirmedBy(Long confirmedBy) { this.confirmedBy = confirmedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
