package com.civicpulse.organization;

import com.civicpulse.audit.AuditService;
import com.civicpulse.common.ApiException;
import com.civicpulse.notification.NotificationService;
import com.civicpulse.security.CivicUserPrincipal;
import com.civicpulse.security.UserRole;
import com.civicpulse.user.User;
import com.civicpulse.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final OrganizationDocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public OrganizationService(
            OrganizationRepository organizationRepository,
            OrganizationDocumentRepository documentRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            AuditService auditService
    ) {
        this.organizationRepository = organizationRepository;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    public List<Organization> listAll() {
        return organizationRepository.findAllByOrderByCreatedAtDesc();
    }

    public Map<String, Object> getMine(CivicUserPrincipal user) {
        if (user.getOrganizationId() == null) {
            return Map.of("organization", Map.of(), "documents", List.of(), "members", List.of());
        }
        Organization org = organizationRepository.findById(user.getOrganizationId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organization not found."));
        List<OrganizationDocument> docs = documentRepository.findByOrganizationIdOrderByCreatedAtDesc(org.getId());
        List<Map<String, Object>> members = mapMembers(org.getId());
        return Map.of("organization", org, "documents", docs, "members", members);
    }

    public List<Map<String, Object>> listMembers(Long orgId, CivicUserPrincipal user) {
        if (user.getRole() == UserRole.ORGANIZATION_MEMBER && !Objects.equals(orgId, user.getOrganizationId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only view members of your own organization.");
        }
        return mapMembers(orgId);
    }

    public List<OrganizationDocument> listDocuments(Long orgId, CivicUserPrincipal user) {
        if (user.getRole() == UserRole.ORGANIZATION_MEMBER && !Objects.equals(orgId, user.getOrganizationId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only view documents of your own organization.");
        }
        return documentRepository.findByOrganizationIdOrderByCreatedAtDesc(orgId);
    }

    private List<Map<String, Object>> mapMembers(Long orgId) {
        return userRepository.findByOrganizationId(orgId).stream().map(u -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", u.getId());
            m.put("fullName", u.getFullName());
            m.put("email", u.getEmail());
            m.put("phone", u.getPhone());
            m.put("wardCode", u.getWardCode());
            m.put("role", u.getRole().name());
            m.put("isActive", u.isActive());
            return m;
        }).toList();
    }

    @Transactional
    public Organization updateProfile(Long orgId, CivicUserPrincipal user, Map<String, Object> body) {
        if (user.getRole() == UserRole.ORGANIZATION_MEMBER && !orgId.equals(user.getOrganizationId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only edit your own organization profile.");
        }
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organization not found."));

        if (body.get("name") instanceof String s && !s.isBlank()) org.setName(s.trim());
        if (body.get("description") instanceof String s && !s.isBlank()) org.setDescription(s.trim());
        if (body.get("contactEmail") instanceof String s && !s.isBlank()) org.setContactEmail(s.trim());
        if (body.get("contactPhone") instanceof String s) org.setContactPhone(s.trim());
        if (body.get("operatingHours") instanceof String s && !s.isBlank()) org.setOperatingHours(s.trim());
        if (body.get("supportedServices") instanceof String s) org.setSupportedServices(s.trim());
        if (body.get("supportedAnimalCases") instanceof String s) org.setSupportedAnimalCases(s.trim());
        if (body.get("serviceZones") instanceof String s) org.setServiceZones(s.trim());
        if (body.get("isAcceptingCases") instanceof Boolean b) org.setAcceptingCases(b);

        return organizationRepository.save(org);
    }

    @Transactional
    public void attachDocument(Long orgId, CivicUserPrincipal user, String documentTitle, String fileName, String originalName) {
        if (user.getRole() == UserRole.ORGANIZATION_MEMBER && !orgId.equals(user.getOrganizationId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied.");
        }
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organization not found."));

        OrganizationDocument doc = new OrganizationDocument();
        doc.setOrganizationId(orgId);
        doc.setDocumentTitle(documentTitle.trim());
        doc.setFileName(fileName.trim());
        doc.setOriginalName(originalName != null && !originalName.isBlank() ? originalName.trim() : fileName.trim());
        doc.setUploadedBy(user.getId());
        documentRepository.save(doc);

        if (org.getVerificationStatus() == VerificationStatus.PENDING) {
            org.setVerificationStatus(VerificationStatus.UNDER_REVIEW);
            organizationRepository.save(org);
        }
        auditService.record(user, "ORG_DOCUMENT_UPLOADED", "organization", orgId, documentTitle);
    }

    @Transactional
    public void verifyOrganization(Long orgId, CivicUserPrincipal admin, VerificationStatus status, String notes) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organization not found."));

        org.setVerificationStatus(status);
        if (notes != null && !notes.isBlank()) {
            org.setVerificationNotes(notes.trim());
        }
        organizationRepository.save(org);

        List<User> members = userRepository.findByOrganizationId(orgId);
        for (User member : members) {
            notificationService.notify(
                    member.getId(),
                    "Organization Status: " + status.name(),
                    notes != null && !notes.isBlank() ? notes : "Your organization verification status is now " + status.name() + ".",
                    "ORGANIZATION",
                    "organization",
                    orgId
            );
        }

        auditService.record(admin, "ORG_VERIFICATION_" + status.name(), "organization", orgId, notes);
    }
}
