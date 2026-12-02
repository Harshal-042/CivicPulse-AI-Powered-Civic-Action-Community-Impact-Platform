package com.civicpulse.animalcare;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "animal_cases")
public class AnimalCase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "case_code", nullable = false, unique = true, length = 32)
    private String caseCode;

    @Column(name = "reporter_id", nullable = false)
    private Long reporterId;

    @Column(name = "organization_id")
    private Long organizationId;

    @Column(name = "assigned_responder", length = 140)
    private String assignedResponder;

    @Enumerated(EnumType.STRING)
    @Column(name = "case_type", nullable = false, length = 32)
    private AnimalCaseType caseType;

    @Column(nullable = false, length = 100)
    private String species;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, length = 1600)
    private String description;

    @Column(name = "public_zone_label", nullable = false, length = 160)
    private String publicZoneLabel;

    @Column(name = "exact_address", nullable = false, length = 260)
    private String exactAddress;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Column(nullable = false, length = 20)
    private String urgency = "MEDIUM";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private AnimalCaseStatus status = AnimalCaseStatus.ORG_NOTIFIED;

    @Column(name = "decline_reason", length = 400)
    private String declineReason;

    @Column(name = "ai_suggested_case_type", length = 32)
    private String aiSuggestedCaseType;

    @Column(name = "ai_suggested_urgency", length = 20)
    private String aiSuggestedUrgency;

    @Column(name = "ai_guidance_note", length = 400)
    private String aiGuidanceNote;

    @Column(name = "photo_file", length = 200)
    private String photoFile;

    @Column(name = "clinic_name", length = 180)
    private String clinicName;

    @Column(name = "outcome_summary", length = 600)
    private String outcomeSummary;

    @Column(name = "is_demo", nullable = false)
    private boolean demo = false;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getCaseCode() { return caseCode; }
    public void setCaseCode(String caseCode) { this.caseCode = caseCode; }
    public Long getReporterId() { return reporterId; }
    public void setReporterId(Long reporterId) { this.reporterId = reporterId; }
    public Long getOrganizationId() { return organizationId; }
    public void setOrganizationId(Long organizationId) { this.organizationId = organizationId; }
    public String getAssignedResponder() { return assignedResponder; }
    public void setAssignedResponder(String assignedResponder) { this.assignedResponder = assignedResponder; }
    public AnimalCaseType getCaseType() { return caseType; }
    public void setCaseType(AnimalCaseType caseType) { this.caseType = caseType; }
    public String getSpecies() { return species; }
    public void setSpecies(String species) { this.species = species; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getPublicZoneLabel() { return publicZoneLabel; }
    public void setPublicZoneLabel(String publicZoneLabel) { this.publicZoneLabel = publicZoneLabel; }
    public String getExactAddress() { return exactAddress; }
    public void setExactAddress(String exactAddress) { this.exactAddress = exactAddress; }
    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
    public String getUrgency() { return urgency; }
    public void setUrgency(String urgency) { this.urgency = urgency; }
    public AnimalCaseStatus getStatus() { return status; }
    public void setStatus(AnimalCaseStatus status) { this.status = status; }
    public String getDeclineReason() { return declineReason; }
    public void setDeclineReason(String declineReason) { this.declineReason = declineReason; }
    public String getAiSuggestedCaseType() { return aiSuggestedCaseType; }
    public void setAiSuggestedCaseType(String aiSuggestedCaseType) { this.aiSuggestedCaseType = aiSuggestedCaseType; }
    public String getAiSuggestedUrgency() { return aiSuggestedUrgency; }
    public void setAiSuggestedUrgency(String aiSuggestedUrgency) { this.aiSuggestedUrgency = aiSuggestedUrgency; }
    public String getAiGuidanceNote() { return aiGuidanceNote; }
    public void setAiGuidanceNote(String aiGuidanceNote) { this.aiGuidanceNote = aiGuidanceNote; }
    public String getPhotoFile() { return photoFile; }
    public void setPhotoFile(String photoFile) { this.photoFile = photoFile; }
    public String getClinicName() { return clinicName; }
    public void setClinicName(String clinicName) { this.clinicName = clinicName; }
    public String getOutcomeSummary() { return outcomeSummary; }
    public void setOutcomeSummary(String outcomeSummary) { this.outcomeSummary = outcomeSummary; }
    public boolean isDemo() { return demo; }
    public void setDemo(boolean demo) { this.demo = demo; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
