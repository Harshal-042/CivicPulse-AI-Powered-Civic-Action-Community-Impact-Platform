package com.civicpulse.volunteer;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "volunteer_registrations", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"campaign_id", "volunteer_id"})
})
public class VolunteerRegistration {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "campaign_id", nullable = false)
    private Long campaignId;

    @Column(name = "volunteer_id", nullable = false)
    private Long volunteerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private RegistrationStatus status = RegistrationStatus.REGISTERED;

    @Column(name = "assigned_task", length = 160)
    private String assignedTask;

    @Column(name = "hours_logged", nullable = false)
    private double hoursLogged = 0;

    @Column(name = "evidence_note", length = 500)
    private String evidenceNote;

    @Column(name = "evidence_file", length = 200)
    private String evidenceFile;

    @Column(name = "registered_at", nullable = false)
    private Instant registeredAt = Instant.now();

    public Long getId() { return id; }
    public Long getCampaignId() { return campaignId; }
    public void setCampaignId(Long campaignId) { this.campaignId = campaignId; }
    public Long getVolunteerId() { return volunteerId; }
    public void setVolunteerId(Long volunteerId) { this.volunteerId = volunteerId; }
    public RegistrationStatus getStatus() { return status; }
    public void setStatus(RegistrationStatus status) { this.status = status; }
    public String getAssignedTask() { return assignedTask; }
    public void setAssignedTask(String assignedTask) { this.assignedTask = assignedTask; }
    public double getHoursLogged() { return hoursLogged; }
    public void setHoursLogged(double hoursLogged) { this.hoursLogged = hoursLogged; }
    public String getEvidenceNote() { return evidenceNote; }
    public void setEvidenceNote(String evidenceNote) { this.evidenceNote = evidenceNote; }
    public String getEvidenceFile() { return evidenceFile; }
    public void setEvidenceFile(String evidenceFile) { this.evidenceFile = evidenceFile; }
    public Instant getRegisteredAt() { return registeredAt; }
    public void setRegisteredAt(Instant registeredAt) { this.registeredAt = registeredAt; }
}
