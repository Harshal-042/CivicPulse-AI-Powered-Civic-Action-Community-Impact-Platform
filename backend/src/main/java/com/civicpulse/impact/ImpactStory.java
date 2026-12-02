package com.civicpulse.impact;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "impact_stories")
public class ImpactStory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 100)
    private String category;

    @Column(nullable = false, length = 500)
    private String summary;

    @Column(name = "full_narrative", nullable = false, length = 3000)
    private String fullNarrative;

    @Column(name = "location_label", nullable = false, length = 140)
    private String locationLabel;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Column(name = "timeline_label", nullable = false, length = 100)
    private String timelineLabel;

    @Column(name = "volunteers_count", nullable = false)
    private int volunteersCount;

    @Column(name = "waste_collected_kg", nullable = false)
    private double wasteCollectedKg;

    @Column(name = "trees_planted", nullable = false)
    private int treesPlanted;

    @Column(name = "tree_survival_pct")
    private Double treeSurvivalPct;

    @Column(name = "data_classification", nullable = false, length = 32)
    private String dataClassification = "SELF_REPORTED";

    @Column(name = "moderation_status", nullable = false, length = 24)
    private String moderationStatus = "PUBLISHED";

    @Column(name = "before_image", length = 260)
    private String beforeImage;

    @Column(name = "after_image", length = 260)
    private String afterImage;

    @Column(name = "campaign_id")
    private Long campaignId;

    @Column(name = "submitted_by")
    private Long submittedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getFullNarrative() { return fullNarrative; }
    public void setFullNarrative(String fullNarrative) { this.fullNarrative = fullNarrative; }
    public String getLocationLabel() { return locationLabel; }
    public void setLocationLabel(String locationLabel) { this.locationLabel = locationLabel; }
    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
    public String getTimelineLabel() { return timelineLabel; }
    public void setTimelineLabel(String timelineLabel) { this.timelineLabel = timelineLabel; }
    public int getVolunteersCount() { return volunteersCount; }
    public void setVolunteersCount(int volunteersCount) { this.volunteersCount = volunteersCount; }
    public double getWasteCollectedKg() { return wasteCollectedKg; }
    public void setWasteCollectedKg(double wasteCollectedKg) { this.wasteCollectedKg = wasteCollectedKg; }
    public int getTreesPlanted() { return treesPlanted; }
    public void setTreesPlanted(int treesPlanted) { this.treesPlanted = treesPlanted; }
    public Double getTreeSurvivalPct() { return treeSurvivalPct; }
    public void setTreeSurvivalPct(Double treeSurvivalPct) { this.treeSurvivalPct = treeSurvivalPct; }
    public String getDataClassification() { return dataClassification; }
    public void setDataClassification(String dataClassification) { this.dataClassification = dataClassification; }
    public String getModerationStatus() { return moderationStatus; }
    public void setModerationStatus(String moderationStatus) { this.moderationStatus = moderationStatus; }
    public String getBeforeImage() { return beforeImage; }
    public void setBeforeImage(String beforeImage) { this.beforeImage = beforeImage; }
    public String getAfterImage() { return afterImage; }
    public void setAfterImage(String afterImage) { this.afterImage = afterImage; }
    public Long getCampaignId() { return campaignId; }
    public void setCampaignId(Long campaignId) { this.campaignId = campaignId; }
    public Long getSubmittedBy() { return submittedBy; }
    public void setSubmittedBy(Long submittedBy) { this.submittedBy = submittedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
