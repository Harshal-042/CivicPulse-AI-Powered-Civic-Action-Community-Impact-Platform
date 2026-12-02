package com.civicpulse.complaint;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "complaints")
public class Complaint {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tracking_id", nullable = false, unique = true, length = 32)
    private String trackingId;

    @Column(name = "citizen_id", nullable = false)
    private Long citizenId;

    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    @Column(name = "department_id")
    private Long departmentId;

    @Column(name = "jurisdiction_id")
    private Long jurisdictionId;

    @Column(name = "assigned_officer_id")
    private Long assignedOfficerId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 2500)
    private String description;

    @Column(name = "address_text", nullable = false, length = 260)
    private String addressText;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ComplaintStatus status = ComplaintStatus.SUBMITTED;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PriorityLevel priority = PriorityLevel.MEDIUM;

    @Column(name = "needs_triage", nullable = false)
    private boolean needsTriage = false;

    @Column(name = "routing_issue_flagged", nullable = false)
    private boolean routingIssueFlagged = false;

    @Column(name = "routing_issue_note", length = 500)
    private String routingIssueNote;

    @Column(name = "ai_suggested_category", length = 40)
    private String aiSuggestedCategory;

    @Column(name = "ai_suggested_priority", length = 20)
    private String aiSuggestedPriority;

    @Column(name = "ai_summary", length = 400)
    private String aiSummary;

    @Column(name = "ai_confidence")
    private Double aiConfidence;

    @Column(name = "ai_reasoning", length = 500)
    private String aiReasoning;

    @Column(name = "sla_deadline")
    private Instant slaDeadline;

    @Column(name = "is_overdue", nullable = false)
    private boolean overdue = false;

    @Column(name = "resolution_notes", length = 1600)
    private String resolutionNotes;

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
    public String getTrackingId() { return trackingId; }
    public void setTrackingId(String trackingId) { this.trackingId = trackingId; }
    public Long getCitizenId() { return citizenId; }
    public void setCitizenId(Long citizenId) { this.citizenId = citizenId; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
    public Long getJurisdictionId() { return jurisdictionId; }
    public void setJurisdictionId(Long jurisdictionId) { this.jurisdictionId = jurisdictionId; }
    public Long getAssignedOfficerId() { return assignedOfficerId; }
    public void setAssignedOfficerId(Long assignedOfficerId) { this.assignedOfficerId = assignedOfficerId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getAddressText() { return addressText; }
    public void setAddressText(String addressText) { this.addressText = addressText; }
    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
    public ComplaintStatus getStatus() { return status; }
    public void setStatus(ComplaintStatus status) { this.status = status; }
    public PriorityLevel getPriority() { return priority; }
    public void setPriority(PriorityLevel priority) { this.priority = priority; }
    public boolean isNeedsTriage() { return needsTriage; }
    public void setNeedsTriage(boolean needsTriage) { this.needsTriage = needsTriage; }
    public boolean isRoutingIssueFlagged() { return routingIssueFlagged; }
    public void setRoutingIssueFlagged(boolean routingIssueFlagged) { this.routingIssueFlagged = routingIssueFlagged; }
    public String getRoutingIssueNote() { return routingIssueNote; }
    public void setRoutingIssueNote(String routingIssueNote) { this.routingIssueNote = routingIssueNote; }
    public String getAiSuggestedCategory() { return aiSuggestedCategory; }
    public void setAiSuggestedCategory(String aiSuggestedCategory) { this.aiSuggestedCategory = aiSuggestedCategory; }
    public String getAiSuggestedPriority() { return aiSuggestedPriority; }
    public void setAiSuggestedPriority(String aiSuggestedPriority) { this.aiSuggestedPriority = aiSuggestedPriority; }
    public String getAiSummary() { return aiSummary; }
    public void setAiSummary(String aiSummary) { this.aiSummary = aiSummary; }
    public Double getAiConfidence() { return aiConfidence; }
    public void setAiConfidence(Double aiConfidence) { this.aiConfidence = aiConfidence; }
    public String getAiReasoning() { return aiReasoning; }
    public void setAiReasoning(String aiReasoning) { this.aiReasoning = aiReasoning; }
    public Instant getSlaDeadline() { return slaDeadline; }
    public void setSlaDeadline(Instant slaDeadline) { this.slaDeadline = slaDeadline; }
    public boolean isOverdue() { return overdue; }
    public void setOverdue(boolean overdue) { this.overdue = overdue; }
    public String getResolutionNotes() { return resolutionNotes; }
    public void setResolutionNotes(String resolutionNotes) { this.resolutionNotes = resolutionNotes; }
    public boolean isDemo() { return demo; }
    public void setDemo(boolean demo) { this.demo = demo; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
