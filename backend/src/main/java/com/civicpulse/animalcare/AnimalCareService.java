package com.civicpulse.animalcare;

import com.civicpulse.ai.GeminiAiService;
import com.civicpulse.audit.AuditService;
import com.civicpulse.common.ApiException;
import com.civicpulse.department.Jurisdiction;
import com.civicpulse.notification.NotificationService;
import com.civicpulse.organization.OrgType;
import com.civicpulse.organization.Organization;
import com.civicpulse.organization.OrganizationRepository;
import com.civicpulse.organization.VerificationStatus;
import com.civicpulse.routing.HybridRoutingService;
import com.civicpulse.security.CivicUserPrincipal;
import com.civicpulse.security.UserRole;
import com.civicpulse.user.User;
import com.civicpulse.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class AnimalCareService {

    private static final EnumSet<AnimalCaseStatus> ACTIVE_RESCUE_STATES = EnumSet.of(
            AnimalCaseStatus.ACCEPTED,
            AnimalCaseStatus.RESPONDER_DISPATCHED,
            AnimalCaseStatus.RESCUED,
            AnimalCaseStatus.TRANSFERRED_TO_CLINIC
    );

    private final AnimalCaseRepository animalCaseRepository;
    private final AnimalCaseUpdateRepository updateRepository;
    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final GeminiAiService aiService;
    private final HybridRoutingService routingService;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public AnimalCareService(
            AnimalCaseRepository animalCaseRepository,
            AnimalCaseUpdateRepository updateRepository,
            OrganizationRepository organizationRepository,
            UserRepository userRepository,
            GeminiAiService aiService,
            HybridRoutingService routingService,
            NotificationService notificationService,
            AuditService auditService
    ) {
        this.animalCaseRepository = animalCaseRepository;
        this.updateRepository = updateRepository;
        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.aiService = aiService;
        this.routingService = routingService;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    public List<Map<String, Object>> listForUser(CivicUserPrincipal user) {
        List<AnimalCase> list;
        if (user.getRole() == UserRole.CITIZEN || user.getRole() == UserRole.VOLUNTEER) {
            list = animalCaseRepository.findByReporterIdOrderByCreatedAtDesc(user.getId());
        } else if (user.getRole() == UserRole.ORGANIZATION_MEMBER) {
            list = isVerifiedRescueOrg(user)
                    ? animalCaseRepository.findForOrganization(user.getOrganizationId())
                    : animalCaseRepository.findByReporterIdOrderByCreatedAtDesc(user.getId());
        } else if (user.getRole() == UserRole.ADMIN) {
            list = animalCaseRepository.findAllByOrderByCreatedAtDesc();
        } else {
            throw new ApiException(HttpStatus.FORBIDDEN, "Your role does not have AnimalCare dispatch access.");
        }
        return enrichList(list, user);
    }

    /**
     * Public privacy-safe zone summary: NEVER returns exactAddress, latitude, longitude, or reporterId.
     */
    public List<Map<String, Object>> listPublicZones() {
        Map<Long, String> orgNames = organizationRepository.findAll().stream()
                .collect(Collectors.toMap(Organization::getId, Organization::getName));
        return animalCaseRepository.findAllByOrderByCreatedAtDesc().stream().limit(20).map(ac -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", ac.getId());
            m.put("caseCode", ac.getCaseCode());
            m.put("caseType", ac.getCaseType().name());
            m.put("species", ac.getSpecies());
            m.put("publicZoneLabel", ac.getPublicZoneLabel());
            m.put("urgency", ac.getUrgency());
            m.put("status", ac.getStatus().name());
            m.put("outcomeSummary", ac.getOutcomeSummary());
            m.put("organizationName", ac.getOrganizationId() != null ? orgNames.get(ac.getOrganizationId()) : null);
            m.put("isDemo", ac.isDemo());
            m.put("createdAt", ac.getCreatedAt());
            return m;
        }).toList();
    }

    @Transactional
    public Map<String, Object> submitReport(CivicUserPrincipal user, Map<String, Object> body) {
        String species = trimToMax(body.get("species"), 100);
        String title = trimToMax(body.get("title"), 180);
        String description = trimToMax(body.get("description"), 1600);
        String exactAddress = trimToMax(body.get("exactAddress"), 260);

        if (species.isEmpty() || title.isEmpty() || description.isEmpty() || exactAddress.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Species, title, description, and exact rescue location are required.");
        }
        if (!(body.get("latitude") instanceof Number latN) || !(body.get("longitude") instanceof Number lngN)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Valid coordinates are required for rescue coordination.");
        }
        double lat = latN.doubleValue();
        double lng = lngN.doubleValue();
        if (lat < -90.0 || lat > 90.0 || lng < -180.0 || lng > 180.0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Coordinates must be within valid latitude/longitude bounds.");
        }

        GeminiAiService.AnimalClassification ai = aiService.classifyAnimalCase(species, description);
        AnimalCaseType finalType = parseCaseType(String.valueOf(body.getOrDefault("caseType", "")), ai.suggestedCaseType());
        String urgencyReq = String.valueOf(body.getOrDefault("urgency", "")).toUpperCase();
        String finalUrgency = Set.of("LOW", "MEDIUM", "HIGH", "CRITICAL").contains(urgencyReq)
                ? urgencyReq : ai.suggestedUrgency();

        String zoneLabel = routingService.resolveJurisdiction(lat, lng)
                .map(Jurisdiction::getName)
                .map(n -> n + " (Approximate Zone)")
                .orElse("Maharashtra Service Region (Approximate Zone)");

        long seq = animalCaseRepository.count() + 101;
        String caseCode = String.format("AC-2026-%04d", seq);
        while (animalCaseRepository.existsByCaseCode(caseCode)) {
            seq++;
            caseCode = String.format("AC-2026-%04d", seq);
        }

        AnimalCase ac = new AnimalCase();
        ac.setCaseCode(caseCode);
        ac.setReporterId(user.getId());
        ac.setCaseType(finalType);
        ac.setSpecies(species);
        ac.setTitle(title);
        ac.setDescription(description);
        ac.setPublicZoneLabel(zoneLabel);
        ac.setExactAddress(exactAddress);
        ac.setLatitude(lat);
        ac.setLongitude(lng);
        ac.setUrgency(finalUrgency);
        ac.setStatus(AnimalCaseStatus.ORG_NOTIFIED);
        ac.setAiSuggestedCaseType(ai.suggestedCaseType());
        ac.setAiSuggestedUrgency(ai.suggestedUrgency());
        ac.setAiGuidanceNote(ai.guidanceNote());
        if (body.get("photoFile") instanceof String pf && !pf.isBlank()) {
            ac.setPhotoFile(trimToMax(pf, 200));
        }
        AnimalCase saved = animalCaseRepository.save(ac);

        AnimalCaseUpdate u = new AnimalCaseUpdate();
        u.setAnimalCaseId(saved.getId());
        u.setUpdatedBy(user.getId());
        u.setStatus(AnimalCaseStatus.ORG_NOTIFIED.name());
        u.setNote("Case submitted; verified animal rescue organizations notified for explicit acceptance.");
        updateRepository.save(u);

        List<Organization> verifiedRescueOrgs = organizationRepository.findAll().stream()
                .filter(o -> o.getVerificationStatus() == VerificationStatus.VERIFIED
                        && o.isAcceptingCases()
                        && (o.getOrgType() == OrgType.ANIMAL_RESCUE || o.getOrgType() == OrgType.MULTI_PURPOSE))
                .toList();

        for (Organization org : verifiedRescueOrgs) {
            for (User member : userRepository.findByOrganizationId(org.getId())) {
                notificationService.notify(
                        member.getId(),
                        "AnimalCare Request " + caseCode + " (" + finalUrgency + ")",
                        species + " reported in " + zoneLabel + ". Open AnimalCare queue to accept or decline.",
                        "ANIMALCARE",
                        "animal_case",
                        saved.getId()
                );
            }
        }

        auditService.record(user, "ANIMAL_CASE_SUBMITTED", "animal_case", saved.getId(), caseCode + " (" + finalType.name() + ")");
        return Map.of("animalCase", enrichList(List.of(saved), user).get(0), "aiSuggestion", ai);
    }

    public Map<String, Object> getDetail(Long id, CivicUserPrincipal user) {
        AnimalCase ac = animalCaseRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Animal case not found."));

        boolean isReporter = Objects.equals(ac.getReporterId(), user.getId());
        boolean isAdmin = user.getRole() == UserRole.ADMIN;
        boolean isVerifiedRescue = user.getRole() == UserRole.ORGANIZATION_MEMBER && isVerifiedRescueOrg(user);
        boolean isAvailableToOrg = isVerifiedRescue && (
                Objects.equals(ac.getOrganizationId(), user.getOrganizationId())
                        || ac.getStatus() == AnimalCaseStatus.REPORTED
                        || ac.getStatus() == AnimalCaseStatus.ORG_NOTIFIED
                        || ac.getStatus() == AnimalCaseStatus.DECLINED
        );

        if (!isAdmin && !isReporter && !isAvailableToOrg) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied to this AnimalCare rescue case.");
        }

        Map<Long, String> userNames = userRepository.findAll().stream()
                .collect(Collectors.toMap(User::getId, User::getFullName));
        List<Map<String, Object>> updates = updateRepository.findByAnimalCaseIdOrderByCreatedAtAsc(id).stream().map(up -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", up.getId());
            m.put("status", up.getStatus());
            m.put("note", up.getNote());
            m.put("updatedByName", userNames.getOrDefault(up.getUpdatedBy(), "Responder"));
            m.put("createdAt", up.getCreatedAt());
            return m;
        }).toList();

        return Map.of("animalCase", enrichList(List.of(ac), user).get(0), "updates", updates);
    }

    @Transactional
    public void acceptCase(Long id, CivicUserPrincipal user, String responderName) {
        Organization org = requireVerifiedRescueOrgOrAdmin(user);

        AnimalCase ac = animalCaseRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Animal case not found."));
        if (ac.getOrganizationId() != null && (ac.getStatus() == AnimalCaseStatus.ACCEPTED || ACTIVE_RESCUE_STATES.contains(ac.getStatus()))) {
            throw new ApiException(HttpStatus.CONFLICT, "Another verified organization has already accepted this rescue case.");
        }

        Long orgId = org != null ? org.getId() : ac.getOrganizationId();
        ac.setOrganizationId(orgId);
        ac.setAssignedResponder(responderName != null && !responderName.isBlank() ? trimToMax(responderName, 140) : user.getFullName());
        ac.setStatus(AnimalCaseStatus.ACCEPTED);
        ac.setDeclineReason(null);
        animalCaseRepository.save(ac);

        AnimalCaseUpdate u = new AnimalCaseUpdate();
        u.setAnimalCaseId(id);
        u.setUpdatedBy(user.getId());
        u.setStatus(AnimalCaseStatus.ACCEPTED.name());
        u.setNote("Explicitly accepted by " + (org != null ? org.getName() : "Verified Rescue Team") + ".");
        updateRepository.save(u);

        notificationService.notify(
                ac.getReporterId(),
                "Animal Rescue Accepted: " + ac.getCaseCode(),
                (org != null ? org.getName() : "A verified rescue organization")
                        + " has accepted your AnimalCare report and assigned a responder.",
                "ANIMALCARE",
                "animal_case",
                id
        );

        auditService.record(user, "ANIMAL_CASE_ACCEPTED", "animal_case", id, ac.getCaseCode() + " accepted by org #" + orgId);
    }

    @Transactional
    public void declineCase(Long id, CivicUserPrincipal user, String reason) {
        if (reason == null || reason.trim().length() < 5) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please provide a brief reason when declining a rescue request.");
        }
        Organization org = requireVerifiedRescueOrgOrAdmin(user);

        AnimalCase ac = animalCaseRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Animal case not found."));

        if (ac.getStatus() == AnimalCaseStatus.CLOSED || ac.getStatus() == AnimalCaseStatus.RESCUED
                || ac.getStatus() == AnimalCaseStatus.TRANSFERRED_TO_CLINIC) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Completed rescue cases cannot be declined.");
        }
        if (user.getRole() != UserRole.ADMIN
                && ac.getOrganizationId() != null
                && !Objects.equals(ac.getOrganizationId(), org != null ? org.getId() : null)) {
            throw new ApiException(HttpStatus.CONFLICT, "This rescue case is already assigned to another organization.");
        }

        ac.setStatus(AnimalCaseStatus.DECLINED);
        ac.setDeclineReason(trimToMax(reason, 400));
        ac.setOrganizationId(null);
        ac.setAssignedResponder(null);
        animalCaseRepository.save(ac);

        AnimalCaseUpdate u = new AnimalCaseUpdate();
        u.setAnimalCaseId(id);
        u.setUpdatedBy(user.getId());
        u.setStatus(AnimalCaseStatus.DECLINED.name());
        u.setNote("Declined: " + trimToMax(reason, 400));
        updateRepository.save(u);

        auditService.record(user, "ANIMAL_CASE_DECLINED", "animal_case", id, ac.getCaseCode() + " declined");
    }

    @Transactional
    public void updateProgress(Long id, CivicUserPrincipal user, Map<String, String> body) {
        AnimalCaseStatus target;
        try {
            target = AnimalCaseStatus.valueOf(String.valueOf(body.get("status")));
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid AnimalCare progress status.");
        }
        if (!EnumSet.of(
                AnimalCaseStatus.RESPONDER_DISPATCHED,
                AnimalCaseStatus.RESCUED,
                AnimalCaseStatus.TRANSFERRED_TO_CLINIC,
                AnimalCaseStatus.CLOSED
        ).contains(target)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid AnimalCare progress status.");
        }

        Organization org = requireVerifiedRescueOrgOrAdmin(user);

        AnimalCase ac = animalCaseRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Animal case not found."));

        if (user.getRole() == UserRole.ORGANIZATION_MEMBER
                && !Objects.equals(ac.getOrganizationId(), org != null ? org.getId() : null)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You must accept the case before updating rescue progress.");
        }
        if (ac.getStatus() == AnimalCaseStatus.CLOSED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Closed AnimalCare cases cannot be modified.");
        }
        if (!ACTIVE_RESCUE_STATES.contains(ac.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A verified organization must accept the case before updating rescue progress.");
        }

        ac.setStatus(target);
        if (body.get("responderName") != null && !body.get("responderName").isBlank()) {
            ac.setAssignedResponder(trimToMax(body.get("responderName"), 140));
        }
        if (body.get("clinicName") != null && !body.get("clinicName").isBlank()) {
            ac.setClinicName(trimToMax(body.get("clinicName"), 180));
        }
        if (body.get("outcomeSummary") != null && !body.get("outcomeSummary").isBlank()) {
            ac.setOutcomeSummary(trimToMax(body.get("outcomeSummary"), 600));
        }
        animalCaseRepository.save(ac);

        String note = body.get("note") != null && !body.get("note").isBlank()
                ? trimToMax(body.get("note"), 500) : "Status updated to " + target.name() + ".";
        AnimalCaseUpdate u = new AnimalCaseUpdate();
        u.setAnimalCaseId(id);
        u.setUpdatedBy(user.getId());
        u.setStatus(target.name());
        u.setNote(note);
        updateRepository.save(u);

        notificationService.notify(
                ac.getReporterId(),
                "AnimalCare Update: " + ac.getCaseCode(),
                body.get("outcomeSummary") != null && !body.get("outcomeSummary").isBlank() ? body.get("outcomeSummary") : note,
                "ANIMALCARE",
                "animal_case",
                id
        );
    }

    private Organization requireVerifiedRescueOrgOrAdmin(CivicUserPrincipal user) {
        if (user.getRole() == UserRole.ADMIN) {
            return user.getOrganizationId() != null
                    ? organizationRepository.findById(user.getOrganizationId()).orElse(null)
                    : null;
        }
        if (user.getOrganizationId() == null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You must belong to an organization to manage rescue cases.");
        }
        Organization org = organizationRepository.findById(user.getOrganizationId())
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Organization not found."));
        if (org.getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only verified organizations can accept or manage AnimalCare rescue dispatches.");
        }
        if (org.getOrgType() != OrgType.ANIMAL_RESCUE && org.getOrgType() != OrgType.MULTI_PURPOSE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only verified Animal Rescue or Multi-Purpose organizations can handle AnimalCare dispatches.");
        }
        return org;
    }

    private boolean isVerifiedRescueOrg(CivicUserPrincipal user) {
        if (user.getOrganizationId() == null) return false;
        return organizationRepository.findById(user.getOrganizationId())
                .map(o -> o.getVerificationStatus() == VerificationStatus.VERIFIED
                        && (o.getOrgType() == OrgType.ANIMAL_RESCUE || o.getOrgType() == OrgType.MULTI_PURPOSE))
                .orElse(false);
    }

    private AnimalCaseType parseCaseType(String raw, String fallback) {
        try {
            return AnimalCaseType.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException ex) {
            return AnimalCaseType.valueOf(fallback);
        }
    }

    private List<Map<String, Object>> enrichList(List<AnimalCase> list, CivicUserPrincipal viewer) {
        Map<Long, String> orgNames = organizationRepository.findAll().stream()
                .collect(Collectors.toMap(Organization::getId, Organization::getName));
        Map<Long, String> userNames = userRepository.findAll().stream()
                .collect(Collectors.toMap(User::getId, User::getFullName));

        return list.stream().map(ac -> {
            boolean canSeeExactLocation = viewer != null && (
                    viewer.getRole() == UserRole.ADMIN
                            || Objects.equals(ac.getReporterId(), viewer.getId())
                            || (viewer.getRole() == UserRole.ORGANIZATION_MEMBER
                            && viewer.getOrganizationId() != null
                            && Objects.equals(ac.getOrganizationId(), viewer.getOrganizationId()))
            );

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", ac.getId());
            m.put("caseCode", ac.getCaseCode());
            m.put("reporterId", canSeeExactLocation ? ac.getReporterId() : null);
            m.put("reporterName", canSeeExactLocation ? userNames.getOrDefault(ac.getReporterId(), "Resident") : "Protected Reporter");
            m.put("organizationId", ac.getOrganizationId());
            m.put("organizationName", ac.getOrganizationId() != null ? orgNames.get(ac.getOrganizationId()) : null);
            m.put("assignedResponder", ac.getAssignedResponder());
            m.put("caseType", ac.getCaseType().name());
            m.put("species", ac.getSpecies());
            m.put("title", ac.getTitle());
            m.put("description", ac.getDescription());
            m.put("publicZoneLabel", ac.getPublicZoneLabel());
            m.put("exactAddress", canSeeExactLocation ? ac.getExactAddress() : null);
            m.put("latitude", canSeeExactLocation ? ac.getLatitude() : null);
            m.put("longitude", canSeeExactLocation ? ac.getLongitude() : null);
            m.put("locationMasked", !canSeeExactLocation);
            m.put("urgency", ac.getUrgency());
            m.put("status", ac.getStatus().name());
            m.put("declineReason", ac.getDeclineReason());
            m.put("aiSuggestedCaseType", ac.getAiSuggestedCaseType());
            m.put("aiSuggestedUrgency", ac.getAiSuggestedUrgency());
            m.put("aiGuidanceNote", ac.getAiGuidanceNote());
            m.put("photoFile", ac.getPhotoFile());
            m.put("clinicName", ac.getClinicName());
            m.put("outcomeSummary", ac.getOutcomeSummary());
            m.put("isDemo", ac.isDemo());
            m.put("createdAt", ac.getCreatedAt());
            m.put("updatedAt", ac.getUpdatedAt());
            return m;
        }).toList();
    }

    private String trimToMax(Object value, int maxLen) {
        if (value == null) return "";
        String s = String.valueOf(value).trim();
        return s.length() > maxLen ? s.substring(0, maxLen) : s;
    }
}
