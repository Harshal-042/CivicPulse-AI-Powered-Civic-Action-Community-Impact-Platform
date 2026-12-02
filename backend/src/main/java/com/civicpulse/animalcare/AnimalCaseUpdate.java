package com.civicpulse.animalcare;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "animal_case_updates")
public class AnimalCaseUpdate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "animal_case_id", nullable = false)
    private Long animalCaseId;

    @Column(name = "updated_by", nullable = false)
    private Long updatedBy;

    @Column(nullable = false, length = 32)
    private String status;

    @Column(nullable = false, length = 500)
    private String note;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public Long getAnimalCaseId() { return animalCaseId; }
    public void setAnimalCaseId(Long animalCaseId) { this.animalCaseId = animalCaseId; }
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public Instant getCreatedAt() { return createdAt; }
}
