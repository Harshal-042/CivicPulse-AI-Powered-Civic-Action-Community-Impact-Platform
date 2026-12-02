package com.civicpulse.campaign;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "campaign_followups")
public class CampaignFollowup {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "campaign_id", nullable = false)
    private Long campaignId;

    @Column(name = "milestone_days", nullable = false)
    private int milestoneDays;

    @Column(name = "recorded_by", nullable = false)
    private Long recordedBy;

    @Column(name = "survival_rate_pct")
    private Double survivalRatePct;

    @Column(name = "waste_status_note", nullable = false, length = 700)
    private String wasteStatusNote;

    @Column(name = "verification_type", nullable = false, length = 32)
    private String verificationType = "SELF_REPORTED";

    @Column(name = "photo_file", length = 200)
    private String photoFile;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public Long getCampaignId() { return campaignId; }
    public void setCampaignId(Long campaignId) { this.campaignId = campaignId; }
    public int getMilestoneDays() { return milestoneDays; }
    public void setMilestoneDays(int milestoneDays) { this.milestoneDays = milestoneDays; }
    public Long getRecordedBy() { return recordedBy; }
    public void setRecordedBy(Long recordedBy) { this.recordedBy = recordedBy; }
    public Double getSurvivalRatePct() { return survivalRatePct; }
    public void setSurvivalRatePct(Double survivalRatePct) { this.survivalRatePct = survivalRatePct; }
    public String getWasteStatusNote() { return wasteStatusNote; }
    public void setWasteStatusNote(String wasteStatusNote) { this.wasteStatusNote = wasteStatusNote; }
    public String getVerificationType() { return verificationType; }
    public void setVerificationType(String verificationType) { this.verificationType = verificationType; }
    public String getPhotoFile() { return photoFile; }
    public void setPhotoFile(String photoFile) { this.photoFile = photoFile; }
    public Instant getCreatedAt() { return createdAt; }
}
