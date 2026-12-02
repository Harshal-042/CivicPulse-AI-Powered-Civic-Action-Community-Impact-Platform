package com.civicpulse.campaign;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "campaigns")
public class Campaign {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String slug;

    @Column(name = "organization_id")
    private Long organizationId;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(nullable = false, length = 180)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "campaign_type", nullable = false, length = 40)
    private CampaignType campaignType = CampaignType.RIVER_CLEANUP;

    @Column(nullable = false, length = 2500)
    private String description;

    @Column(name = "location_name", nullable = false, length = 180)
    private String locationName;

    @Column(name = "jurisdiction_id")
    private Long jurisdictionId;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Column(name = "event_date", nullable = false)
    private LocalDate eventDate;

    @Column(name = "schedule_text", nullable = false, length = 100)
    private String scheduleText;

    @Column(name = "volunteer_limit", nullable = false)
    private int volunteerLimit = 30;

    @Column(name = "equipment_requirements", length = 400)
    private String equipmentRequirements;

    @Column(name = "cover_image", length = 260)
    private String coverImage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private CampaignStatus status = CampaignStatus.UPCOMING;

    @Column(name = "waste_collected_kg", nullable = false)
    private double wasteCollectedKg = 0;

    @Column(name = "trees_planted", nullable = false)
    private int treesPlanted = 0;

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
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public Long getOrganizationId() { return organizationId; }
    public void setOrganizationId(Long organizationId) { this.organizationId = organizationId; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public CampaignType getCampaignType() { return campaignType; }
    public void setCampaignType(CampaignType campaignType) { this.campaignType = campaignType; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getLocationName() { return locationName; }
    public void setLocationName(String locationName) { this.locationName = locationName; }
    public Long getJurisdictionId() { return jurisdictionId; }
    public void setJurisdictionId(Long jurisdictionId) { this.jurisdictionId = jurisdictionId; }
    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
    public LocalDate getEventDate() { return eventDate; }
    public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }
    public String getScheduleText() { return scheduleText; }
    public void setScheduleText(String scheduleText) { this.scheduleText = scheduleText; }
    public int getVolunteerLimit() { return volunteerLimit; }
    public void setVolunteerLimit(int volunteerLimit) { this.volunteerLimit = volunteerLimit; }
    public String getEquipmentRequirements() { return equipmentRequirements; }
    public void setEquipmentRequirements(String equipmentRequirements) { this.equipmentRequirements = equipmentRequirements; }
    public String getCoverImage() { return coverImage; }
    public void setCoverImage(String coverImage) { this.coverImage = coverImage; }
    public CampaignStatus getStatus() { return status; }
    public void setStatus(CampaignStatus status) { this.status = status; }
    public double getWasteCollectedKg() { return wasteCollectedKg; }
    public void setWasteCollectedKg(double wasteCollectedKg) { this.wasteCollectedKg = wasteCollectedKg; }
    public int getTreesPlanted() { return treesPlanted; }
    public void setTreesPlanted(int treesPlanted) { this.treesPlanted = treesPlanted; }
    public boolean isDemo() { return demo; }
    public void setDemo(boolean demo) { this.demo = demo; }
    public Instant getCreatedAt() { return createdAt; }
}
