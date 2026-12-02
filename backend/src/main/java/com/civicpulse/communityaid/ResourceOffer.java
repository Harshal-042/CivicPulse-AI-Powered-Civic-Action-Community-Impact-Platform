package com.civicpulse.communityaid;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "resource_offers")
public class ResourceOffer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "donor_id", nullable = false)
    private Long donorId;

    @Column(nullable = false, length = 160)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "resource_type", nullable = false, length = 32)
    private ResourceType resourceType;

    @Column(name = "quantity_available", nullable = false, length = 100)
    private String quantityAvailable;

    @Column(name = "ward_label", nullable = false, length = 100)
    private String wardLabel;

    @Column(nullable = false, length = 1000)
    private String description;

    @Column(nullable = false, length = 24)
    private String status = "AVAILABLE";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public Long getDonorId() { return donorId; }
    public void setDonorId(Long donorId) { this.donorId = donorId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public ResourceType getResourceType() { return resourceType; }
    public void setResourceType(ResourceType resourceType) { this.resourceType = resourceType; }
    public String getQuantityAvailable() { return quantityAvailable; }
    public void setQuantityAvailable(String quantityAvailable) { this.quantityAvailable = quantityAvailable; }
    public String getWardLabel() { return wardLabel; }
    public void setWardLabel(String wardLabel) { this.wardLabel = wardLabel; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
}
