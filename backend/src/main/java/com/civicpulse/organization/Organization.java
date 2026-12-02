package com.civicpulse.organization;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "organizations")
public class Organization {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "org_type", nullable = false, length = 40)
    private OrgType orgType = OrgType.MULTI_PURPOSE;

    @Column(name = "registration_number", nullable = false, unique = true, length = 80)
    private String registrationNumber;

    @Column(nullable = false, length = 1500)
    private String description;

    @Column(name = "contact_email", nullable = false, length = 160)
    private String contactEmail;

    @Column(name = "contact_phone", length = 40)
    private String contactPhone;

    @Column(name = "operating_hours", nullable = false, length = 140)
    private String operatingHours = "09:00 - 18:00";

    @Column(name = "supported_services", nullable = false, length = 400)
    private String supportedServices = "";

    @Column(name = "supported_animal_cases", nullable = false, length = 300)
    private String supportedAnimalCases = "";

    @Column(name = "service_zones", nullable = false, length = 240)
    private String serviceZones = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 32)
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;

    @Column(name = "verification_notes", length = 500)
    private String verificationNotes;

    @Column(name = "is_accepting_cases", nullable = false)
    private boolean acceptingCases = true;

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
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public OrgType getOrgType() { return orgType; }
    public void setOrgType(OrgType orgType) { this.orgType = orgType; }
    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }
    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }
    public String getOperatingHours() { return operatingHours; }
    public void setOperatingHours(String operatingHours) { this.operatingHours = operatingHours; }
    public String getSupportedServices() { return supportedServices; }
    public void setSupportedServices(String supportedServices) { this.supportedServices = supportedServices; }
    public String getSupportedAnimalCases() { return supportedAnimalCases; }
    public void setSupportedAnimalCases(String supportedAnimalCases) { this.supportedAnimalCases = supportedAnimalCases; }
    public String getServiceZones() { return serviceZones; }
    public void setServiceZones(String serviceZones) { this.serviceZones = serviceZones; }
    public VerificationStatus getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(VerificationStatus verificationStatus) { this.verificationStatus = verificationStatus; }
    public String getVerificationNotes() { return verificationNotes; }
    public void setVerificationNotes(String verificationNotes) { this.verificationNotes = verificationNotes; }
    public boolean isAcceptingCases() { return acceptingCases; }
    public void setAcceptingCases(boolean acceptingCases) { this.acceptingCases = acceptingCases; }
    public boolean isDemo() { return demo; }
    public void setDemo(boolean demo) { this.demo = demo; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
