package com.civicpulse.campaign;

import com.civicpulse.audit.AuditService;
import com.civicpulse.common.ApiException;
import com.civicpulse.department.Jurisdiction;
import com.civicpulse.department.JurisdictionRepository;
import com.civicpulse.notification.NotificationService;
import com.civicpulse.organization.Organization;
import com.civicpulse.organization.OrganizationRepository;
import com.civicpulse.organization.VerificationStatus;
import com.civicpulse.routing.HybridRoutingService;
import com.civicpulse.security.CivicUserPrincipal;
import com.civicpulse.security.UserRole;
import com.civicpulse.user.User;
import com.civicpulse.user.UserRepository;
import com.civicpulse.volunteer.RegistrationStatus;
import com.civicpulse.volunteer.VolunteerRegistration;
import com.civicpulse.volunteer.VolunteerRegistrationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CampaignService {

    private static final List<RegistrationStatus> ACTIVE_REG = List.of(
            RegistrationStatus.REGISTERED, RegistrationStatus.ATTENDED
    );

    private final CampaignRepository campaignRepository;
    private final VolunteerRegistrationRepository registrationRepository;
    private final CampaignFollowupRepository followupRepository;
    private final OrganizationRepository organizationRepository;
    private final JurisdictionRepository jurisdictionRepository;
    private final UserRepository userRepository;
    private final HybridRoutingService routingService;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public CampaignService(
            CampaignRepository campaignRepository,
            VolunteerRegistrationRepository registrationRepository,
            CampaignFollowupRepository followupRepository,
            OrganizationRepository organizationRepository,
            JurisdictionRepository jurisdictionRepository,
            UserRepository userRepository,
            HybridRoutingService routingService,
            NotificationService notificationService,
            AuditService auditService
    ) {
        this.campaignRepository = campaignRepository;
        this.registrationRepository = registrationRepository;
        this.followupRepository = followupRepository;
        this.organizationRepository = organizationRepository;
        this.jurisdictionRepository = jurisdictionRepository;
        this.userRepository = userRepository;
        this.routingService = routingService;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    public List<Map<String, Object>> listCampaigns(CivicUserPrincipal user) {
        List<Campaign> all = campaignRepository.findAllByOrderByEventDateDesc();
        Map<Long, Organization> orgs = organizationRepository.findAll().stream()
                .collect(Collectors.toMap(Organization::getId, o -> o));
        Map<Long, String> wards = jurisdictionRepository.findAll().stream()
                .collect(Collectors.toMap(Jurisdiction::getId, Jurisdiction::getName));
        Map<Long, VolunteerRegistration> myRegs = user == null ? Map.of()
                : registrationRepository.findByVolunteerId(user.getId()).stream()
                        .collect(Collectors.toMap(VolunteerRegistration::getCampaignId, r -> r, (a, b) -> a));

        return all.stream().map(c -> {
            Map<String, Object> m = toMap(c, orgs, wards);
            m.put("registeredCount", registrationRepository.countByCampaignIdAndStatusIn(c.getId(), ACTIVE_REG));
            VolunteerRegistration mine = myRegs.get(c.getId());
            m.put("myRegistrationStatus", mine != null ? mine.getStatus().name() : null);
            m.put("myAssignedTask", mine != null ? mine.getAssignedTask() : null);
            return m;
        }).toList();
    }

    public List<Map<String, Object>> myRegistrations(CivicUserPrincipal user) {
        List<VolunteerRegistration> regs = registrationRepository.findByVolunteerId(user.getId());
        Map<Long, Campaign> campaigns = campaignRepository.findAll().stream()
                .collect(Collectors.toMap(Campaign::getId, c -> c));
        Map<Long, String> orgNames = organizationRepository.findAll().stream()
                .collect(Collectors.toMap(Organization::getId, Organization::getName));

        return regs.stream()
                .filter(r -> campaigns.containsKey(r.getCampaignId()))
                .map(r -> {
                    Campaign c = campaigns.get(r.getCampaignId());
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", r.getId());
                    m.put("campaignId", c.getId());
                    m.put("title", c.getTitle());
                    m.put("campaignType", c.getCampaignType().name());
                    m.put("locationName", c.getLocationName());
                    m.put("eventDate", c.getEventDate().toString());
                    m.put("scheduleText", c.getScheduleText());
                    m.put("campaignStatus", c.getStatus().name());
                    m.put("organizationName", c.getOrganizationId() != null ? orgNames.get(c.getOrganizationId()) : null);
                    m.put("status", r.getStatus().name());
                    m.put("assignedTask", r.getAssignedTask());
                    m.put("hoursLogged", r.getHoursLogged());
                    m.put("evidenceNote", r.getEvidenceNote());
                    m.put("registeredAt", r.getRegisteredAt());
                    return m;
                }).toList();
    }

    public Map<String, Object> getDetail(Long id, CivicUserPrincipal viewer) {
        Campaign c = campaignRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Campaign not found."));
        Map<Long, Organization> orgs = organizationRepository.findAll().stream()
                .collect(Collectors.toMap(Organization::getId, o -> o));
        Map<Long, String> wards = jurisdictionRepository.findAll().stream()
                .collect(Collectors.toMap(Jurisdiction::getId, Jurisdiction::getName));
        Map<Long, User> users = userRepository.findAll().stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        boolean canViewVolunteerEmails = viewer != null && (
                viewer.getRole() == UserRole.ADMIN
                        || (viewer.getRole() == UserRole.ORGANIZATION_MEMBER
                        && viewer.getOrganizationId() != null
                        && Objects.equals(viewer.getOrganizationId(), c.getOrganizationId()))
        );

        List<Map<String, Object>> volunteers = registrationRepository.findByCampaignIdOrderByRegisteredAtDesc(id)
                .stream().map(r -> {
                    User u = users.get(r.getVolunteerId());
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", r.getId());
                    m.put("volunteerId", r.getVolunteerId());
                    m.put("volunteerName", u != null ? u.getFullName() : "Volunteer");
                    if (canViewVolunteerEmails) {
                        m.put("volunteerEmail", u != null ? u.getEmail() : "");
                    }
                    m.put("status", r.getStatus().name());
                    m.put("assignedTask", r.getAssignedTask());
                    m.put("hoursLogged", r.getHoursLogged());
                    m.put("evidenceNote", r.getEvidenceNote());
                    m.put("registeredAt", r.getRegisteredAt());
                    return m;
                }).toList();

        List<Map<String, Object>> followups = followupRepository.findByCampaignIdOrderByMilestoneDaysAsc(id)
                .stream().map(f -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", f.getId());
                    m.put("milestoneDays", f.getMilestoneDays());
                    m.put("survivalRatePct", f.getSurvivalRatePct());
                    m.put("wasteStatusNote", f.getWasteStatusNote());
                    m.put("verificationType", f.getVerificationType());
                    m.put("recordedByName", users.containsKey(f.getRecordedBy()) ? users.get(f.getRecordedBy()).getFullName() : "Coordinator");
                    m.put("createdAt", f.getCreatedAt());
                    return m;
                }).toList();

        return Map.of(
                "campaign", toMap(c, orgs, wards),
                "volunteers", volunteers,
                "followups", followups
        );
    }

    @Transactional
    public Campaign createCampaign(CivicUserPrincipal user, Map<String, Object> body) {
        if (user.getRole() == UserRole.ORGANIZATION_MEMBER) {
            if (user.getOrganizationId() == null) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Organization membership is required to launch campaigns.");
            }
            Organization org = organizationRepository.findById(user.getOrganizationId())
                    .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Organization not found."));
            if (org.getVerificationStatus() != VerificationStatus.VERIFIED) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Only verified organizations can publish environmental campaigns.");
            }
        }

        String title = String.valueOf(body.getOrDefault("title", "")).trim();
        String description = String.valueOf(body.getOrDefault("description", "")).trim();
        String locationName = String.valueOf(body.getOrDefault("locationName", "")).trim();
        String eventDateStr = String.valueOf(body.getOrDefault("eventDate", "")).trim();

        if (title.isEmpty() || description.isEmpty() || locationName.isEmpty() || eventDateStr.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Title, description, location, and event date are required.");
        }
        if (title.length() > 180 || description.length() > 2500 || locationName.length() > 180) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Campaign fields exceed maximum allowed lengths.");
        }

        double lat = body.get("latitude") instanceof Number n ? n.doubleValue() : 18.5204;
        double lng = body.get("longitude") instanceof Number n ? n.doubleValue() : 73.8567;
        Long jurId = routingService.resolveJurisdiction(lat, lng).map(Jurisdiction::getId).orElse(null);

        Campaign c = new Campaign();
        String slugBase = title.toLowerCase().replaceAll("[^a-z0-9]+", "-");
        if (slugBase.length() > 40) slugBase = slugBase.substring(0, 40);
        c.setSlug(slugBase + "-" + (System.currentTimeMillis() % 10000));
        c.setOrganizationId(user.getOrganizationId());
        c.setCreatedBy(user.getId());
        c.setTitle(title);
        try {
            c.setCampaignType(CampaignType.valueOf(String.valueOf(body.getOrDefault("campaignType", "RIVER_CLEANUP"))));
        } catch (IllegalArgumentException ex) {
            c.setCampaignType(CampaignType.RIVER_CLEANUP);
        }
        c.setDescription(description);
        c.setLocationName(locationName);
        c.setJurisdictionId(jurId);
        c.setLatitude(lat);
        c.setLongitude(lng);
        c.setEventDate(LocalDate.parse(eventDateStr));
        c.setScheduleText(String.valueOf(body.getOrDefault("scheduleText", "07:30 – 11:30 IST")));
        int limit = body.get("volunteerLimit") instanceof Number n ? n.intValue() : 30;
        c.setVolunteerLimit(Math.max(5, Math.min(500, limit)));
        if (body.get("equipmentRequirements") instanceof String eq && !eq.isBlank()) {
            c.setEquipmentRequirements(eq.trim());
        }
        c.setCoverImage(body.get("coverImage") instanceof String img && !img.isBlank()
                ? img.trim() : "/assets/images/india_river_cleanup_drive.jpg");
        c.setStatus(CampaignStatus.UPCOMING);
        Campaign saved = campaignRepository.save(c);
        auditService.record(user, "CAMPAIGN_CREATED", "campaign", saved.getId(), title);
        return saved;
    }

    @Transactional
    public void registerVolunteer(Long campaignId, CivicUserPrincipal user) {
        Campaign c = campaignRepository.findByIdForUpdate(campaignId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Campaign not found."));

        if (c.getStatus() != CampaignStatus.UPCOMING && c.getStatus() != CampaignStatus.ACTIVE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Registration is closed for this campaign.");
        }

        long activeCount = registrationRepository.countByCampaignIdAndStatusIn(campaignId, ACTIVE_REG);
        if (activeCount >= c.getVolunteerLimit()) {
            throw new ApiException(HttpStatus.CONFLICT, "This campaign has reached its volunteer capacity.");
        }

        Optional<VolunteerRegistration> existing = registrationRepository.findByCampaignIdAndVolunteerId(campaignId, user.getId());
        if (existing.isPresent() && existing.get().getStatus() != RegistrationStatus.CANCELLED) {
            throw new ApiException(HttpStatus.CONFLICT, "You are already registered for this campaign.");
        }

        VolunteerRegistration reg = existing.orElseGet(VolunteerRegistration::new);
        reg.setCampaignId(campaignId);
        reg.setVolunteerId(user.getId());
        reg.setStatus(RegistrationStatus.REGISTERED);
        if (reg.getAssignedTask() == null) {
            reg.setAssignedTask("General Field Crew");
        }
        reg.setRegisteredAt(Instant.now());
        registrationRepository.save(reg);

        notificationService.notify(
                user.getId(),
                "Registration Confirmed: " + c.getTitle(),
                "Your volunteer slot is confirmed. Check campaign schedule and required equipment.",
                "CAMPAIGN",
                "campaign",
                campaignId
        );
    }

    @Transactional
    public void cancelRegistration(Long campaignId, CivicUserPrincipal user) {
        VolunteerRegistration reg = registrationRepository.findByCampaignIdAndVolunteerId(campaignId, user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Registration not found."));
        if (reg.getStatus() == RegistrationStatus.ATTENDED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot cancel a registration that is already marked attended.");
        }
        reg.setStatus(RegistrationStatus.CANCELLED);
        registrationRepository.save(reg);
    }

    @Transactional
    public void recordAttendance(Long campaignId, CivicUserPrincipal user, Map<String, Object> body) {
        Campaign campaign = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Campaign not found."));

        boolean isOrgManager = user.getRole() == UserRole.ADMIN
                || (user.getRole() == UserRole.ORGANIZATION_MEMBER
                && user.getOrganizationId() != null
                && Objects.equals(user.getOrganizationId(), campaign.getOrganizationId()));

        Long targetVolunteerId = isOrgManager && body.get("volunteerId") instanceof Number n
                ? n.longValue()
                : user.getId();

        VolunteerRegistration reg = registrationRepository.findByCampaignIdAndVolunteerId(campaignId, targetVolunteerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Volunteer registration not found."));

        RegistrationStatus status = RegistrationStatus.ATTENDED;
        if (body.get("status") instanceof String s) {
            try {
                RegistrationStatus parsed = RegistrationStatus.valueOf(s);
                if (parsed == RegistrationStatus.ATTENDED || (isOrgManager && parsed == RegistrationStatus.NO_SHOW)) {
                    status = parsed;
                }
            } catch (IllegalArgumentException ignored) {}
        }
        double hours = body.get("hoursLogged") instanceof Number n ? n.doubleValue() : 2.0;
        reg.setStatus(status);
        reg.setHoursLogged(Math.max(0.0, Math.min(24.0, hours)));
        if (isOrgManager && body.get("assignedTask") instanceof String task && !task.isBlank()) {
            reg.setAssignedTask(task.trim().length() > 160 ? task.trim().substring(0, 160) : task.trim());
        }
        if (body.get("evidenceNote") instanceof String en && !en.isBlank()) {
            reg.setEvidenceNote(en.trim());
        }
        if (body.get("evidenceFile") instanceof String ef && !ef.isBlank()) {
            reg.setEvidenceFile(ef.trim());
        }
        registrationRepository.save(reg);
    }

    @Transactional
    public void updateMetrics(Long campaignId, CivicUserPrincipal user, Map<String, Object> body) {
        Campaign c = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Campaign not found."));
        if (user.getRole() == UserRole.ORGANIZATION_MEMBER
                && (user.getOrganizationId() == null || !Objects.equals(c.getOrganizationId(), user.getOrganizationId()))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only update metrics for your own organization's campaigns.");
        }
        if (body.get("status") instanceof String s && !s.isBlank()) {
            try {
                c.setStatus(CampaignStatus.valueOf(s));
            } catch (IllegalArgumentException ex) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid campaign status.");
            }
        }
        if (body.get("wasteCollectedKg") instanceof Number n) {
            c.setWasteCollectedKg(Math.max(0.0, n.doubleValue()));
        }
        if (body.get("treesPlanted") instanceof Number n) {
            c.setTreesPlanted(Math.max(0, n.intValue()));
        }
        campaignRepository.save(c);
        auditService.record(user, "CAMPAIGN_METRICS_UPDATED", "campaign", campaignId,
                "Status=" + c.getStatus().name() + ", WasteKg=" + c.getWasteCollectedKg() + ", Trees=" + c.getTreesPlanted());
    }

    @Transactional
    public void recordFollowup(Long campaignId, CivicUserPrincipal user, Map<String, Object> body) {
        int milestone = body.get("milestoneDays") instanceof Number n ? n.intValue() : 0;
        if (!Set.of(30, 90, 180).contains(milestone)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Follow-up milestone must be 30, 90, or 180 days.");
        }
        String note = String.valueOf(body.getOrDefault("wasteStatusNote", "")).trim();
        if (note.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Monitoring status note is required.");
        }
        if (!campaignRepository.existsById(campaignId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Campaign not found.");
        }

        CampaignFollowup f = new CampaignFollowup();
        f.setCampaignId(campaignId);
        f.setMilestoneDays(milestone);
        f.setRecordedBy(user.getId());
        if (body.get("survivalRatePct") instanceof Number n) {
            f.setSurvivalRatePct(n.doubleValue());
        }
        f.setWasteStatusNote(note);
        String ver = String.valueOf(body.getOrDefault("verificationType", "SELF_REPORTED"));
        f.setVerificationType("VERIFIED".equals(ver) && user.getRole() == UserRole.ADMIN ? "VERIFIED" : "SELF_REPORTED");
        if (body.get("photoFile") instanceof String pf && !pf.isBlank()) {
            f.setPhotoFile(pf.trim());
        }
        followupRepository.save(f);
    }

    private Map<String, Object> toMap(Campaign c, Map<Long, Organization> orgs, Map<Long, String> wards) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("slug", c.getSlug());
        m.put("organizationId", c.getOrganizationId());
        Organization org = c.getOrganizationId() != null ? orgs.get(c.getOrganizationId()) : null;
        m.put("organizationName", org != null ? org.getName() : null);
        m.put("orgVerificationStatus", org != null ? org.getVerificationStatus().name() : null);
        m.put("title", c.getTitle());
        m.put("campaignType", c.getCampaignType().name());
        m.put("description", c.getDescription());
        m.put("locationName", c.getLocationName());
        m.put("jurisdictionId", c.getJurisdictionId());
        m.put("wardName", c.getJurisdictionId() != null ? wards.get(c.getJurisdictionId()) : null);
        m.put("latitude", c.getLatitude());
        m.put("longitude", c.getLongitude());
        m.put("eventDate", c.getEventDate().toString());
        m.put("scheduleText", c.getScheduleText());
        m.put("volunteerLimit", c.getVolunteerLimit());
        m.put("equipmentRequirements", c.getEquipmentRequirements());
        m.put("coverImage", c.getCoverImage());
        m.put("status", c.getStatus().name());
        m.put("wasteCollectedKg", c.getWasteCollectedKg());
        m.put("treesPlanted", c.getTreesPlanted());
        m.put("isDemo", c.isDemo());
        m.put("createdAt", c.getCreatedAt());
        return m;
    }
}
