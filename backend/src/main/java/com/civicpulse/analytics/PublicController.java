package com.civicpulse.analytics;

import com.civicpulse.animalcare.AnimalCareService;
import com.civicpulse.audit.ContactInquiry;
import com.civicpulse.audit.ContactInquiryRepository;
import com.civicpulse.campaign.CampaignService;
import com.civicpulse.common.ApiException;
import com.civicpulse.complaint.*;
import com.civicpulse.department.*;
import com.civicpulse.impact.ImpactStoryRepository;
import com.civicpulse.organization.OrganizationRepository;
import com.civicpulse.organization.VerificationStatus;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class PublicController {

    private final AnalyticsService analyticsService;
    private final ComplaintCategoryRepository categoryRepository;
    private final JurisdictionRepository jurisdictionRepository;
    private final DepartmentRepository departmentRepository;
    private final ComplaintRepository complaintRepository;
    private final StatusHistoryRepository statusHistoryRepository;
    private final CampaignService campaignService;
    private final OrganizationRepository organizationRepository;
    private final AnimalCareService animalCareService;
    private final ImpactStoryRepository impactStoryRepository;
    private final ContactInquiryRepository contactInquiryRepository;

    public PublicController(
            AnalyticsService analyticsService,
            ComplaintCategoryRepository categoryRepository,
            JurisdictionRepository jurisdictionRepository,
            DepartmentRepository departmentRepository,
            ComplaintRepository complaintRepository,
            StatusHistoryRepository statusHistoryRepository,
            CampaignService campaignService,
            OrganizationRepository organizationRepository,
            AnimalCareService animalCareService,
            ImpactStoryRepository impactStoryRepository,
            ContactInquiryRepository contactInquiryRepository
    ) {
        this.analyticsService = analyticsService;
        this.categoryRepository = categoryRepository;
        this.jurisdictionRepository = jurisdictionRepository;
        this.departmentRepository = departmentRepository;
        this.complaintRepository = complaintRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.campaignService = campaignService;
        this.organizationRepository = organizationRepository;
        this.animalCareService = animalCareService;
        this.impactStoryRepository = impactStoryRepository;
        this.contactInquiryRepository = contactInquiryRepository;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "service", "civicpulse-backend"));
    }

    @GetMapping("/public/overview")
    public ResponseEntity<Map<String, Object>> overview() {
        return ResponseEntity.ok(analyticsService.publicOverview());
    }

    @GetMapping("/public/categories")
    public ResponseEntity<Map<String, Object>> categories() {
        return ResponseEntity.ok(Map.of("categories", categoryRepository.findByActiveTrueOrderByIdAsc()));
    }

    @GetMapping("/public/jurisdictions")
    public ResponseEntity<Map<String, Object>> jurisdictions() {
        return ResponseEntity.ok(Map.of("jurisdictions", jurisdictionRepository.findAllByOrderByCodeAsc()));
    }

    @GetMapping("/public/departments")
    public ResponseEntity<Map<String, Object>> departments() {
        return ResponseEntity.ok(Map.of("departments", departmentRepository.findByActiveTrueOrderByIdAsc()));
    }

    @GetMapping("/public/issues")
    public ResponseEntity<Map<String, Object>> publicIssues(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String ward,
            @RequestParam(required = false) String search
    ) {
        Map<Long, ComplaintCategory> cats = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(ComplaintCategory::getId, c -> c));
        Map<Long, Department> depts = departmentRepository.findAll().stream()
                .collect(Collectors.toMap(Department::getId, d -> d));
        Map<Long, Jurisdiction> jurs = jurisdictionRepository.findAll().stream()
                .collect(Collectors.toMap(Jurisdiction::getId, j -> j));

        String q = search != null ? search.trim().toLowerCase() : "";

        List<Map<String, Object>> issues = complaintRepository.findAllByOrderByOverdueDescCreatedAtDesc().stream()
                .filter(c -> {
                    if (category == null || "ALL".equalsIgnoreCase(category)) return true;
                    ComplaintCategory cat = cats.get(c.getCategoryId());
                    return cat != null && cat.getCode().equalsIgnoreCase(category);
                })
                .filter(c -> status == null || "ALL".equalsIgnoreCase(status) || c.getStatus().name().equalsIgnoreCase(status))
                .filter(c -> {
                    if (ward == null || "ALL".equalsIgnoreCase(ward)) return true;
                    Jurisdiction j = c.getJurisdictionId() != null ? jurs.get(c.getJurisdictionId()) : null;
                    return j != null && j.getCode().equalsIgnoreCase(ward);
                })
                .filter(c -> q.isEmpty()
                        || c.getTrackingId().toLowerCase().contains(q)
                        || c.getTitle().toLowerCase().contains(q)
                        || c.getAddressText().toLowerCase().contains(q))
                .limit(60)
                .map(c -> {
                    ComplaintCategory cat = cats.get(c.getCategoryId());
                    Department d = c.getDepartmentId() != null ? depts.get(c.getDepartmentId()) : null;
                    Jurisdiction j = c.getJurisdictionId() != null ? jurs.get(c.getJurisdictionId()) : null;
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", c.getId());
                    m.put("trackingId", c.getTrackingId());
                    m.put("title", c.getTitle());
                    m.put("description", c.getDescription());
                    m.put("addressText", c.getAddressText());
                    m.put("latitude", c.getLatitude());
                    m.put("longitude", c.getLongitude());
                    m.put("status", c.getStatus().name());
                    m.put("priority", c.getPriority().name());
                    m.put("isOverdue", c.isOverdue());
                    m.put("isDemo", c.isDemo());
                    m.put("createdAt", c.getCreatedAt());
                    m.put("updatedAt", c.getUpdatedAt());
                    m.put("categoryCode", cat != null ? cat.getCode() : null);
                    m.put("categoryName", cat != null ? cat.getName() : null);
                    m.put("departmentName", d != null ? d.getName() : null);
                    m.put("wardCode", j != null ? j.getCode() : null);
                    m.put("wardName", j != null ? j.getName() : null);
                    return m;
                }).toList();

        return ResponseEntity.ok(Map.of("issues", issues));
    }

    @GetMapping("/public/issues/track/{trackingId}")
    public ResponseEntity<Map<String, Object>> trackIssue(@PathVariable String trackingId) {
        String code = trackingId.trim().toUpperCase();
        Complaint c = complaintRepository.findByTrackingIdIgnoreCase(code)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "No civic issue found with tracking ID " + code + "."));

        String categoryName = categoryRepository.findById(c.getCategoryId()).map(ComplaintCategory::getName).orElse(null);
        String deptName = c.getDepartmentId() != null
                ? departmentRepository.findById(c.getDepartmentId()).map(Department::getName).orElse(null) : null;
        String wardName = c.getJurisdictionId() != null
                ? jurisdictionRepository.findById(c.getJurisdictionId()).map(Jurisdiction::getName).orElse(null) : null;

        Map<String, Object> issue = new LinkedHashMap<>();
        issue.put("id", c.getId());
        issue.put("trackingId", c.getTrackingId());
        issue.put("title", c.getTitle());
        issue.put("description", c.getDescription());
        issue.put("addressText", c.getAddressText());
        issue.put("latitude", c.getLatitude());
        issue.put("longitude", c.getLongitude());
        issue.put("status", c.getStatus().name());
        issue.put("priority", c.getPriority().name());
        issue.put("slaDeadline", c.getSlaDeadline());
        issue.put("isOverdue", c.isOverdue());
        issue.put("resolutionNotes", c.getResolutionNotes());
        issue.put("isDemo", c.isDemo());
        issue.put("createdAt", c.getCreatedAt());
        issue.put("updatedAt", c.getUpdatedAt());
        issue.put("categoryName", categoryName);
        issue.put("departmentName", deptName);
        issue.put("wardName", wardName);

        List<StatusHistory> timeline = statusHistoryRepository.findByComplaintIdOrderByCreatedAtAsc(c.getId());
        return ResponseEntity.ok(Map.of("issue", issue, "timeline", timeline));
    }

    @GetMapping("/public/campaigns")
    public ResponseEntity<Map<String, Object>> publicCampaigns(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status
    ) {
        List<Map<String, Object>> list = campaignService.listCampaigns(null).stream()
                .filter(c -> type == null || "ALL".equalsIgnoreCase(type) || type.equalsIgnoreCase(String.valueOf(c.get("campaignType"))))
                .filter(c -> status == null || "ALL".equalsIgnoreCase(status) || status.equalsIgnoreCase(String.valueOf(c.get("status"))))
                .toList();
        return ResponseEntity.ok(Map.of("campaigns", list));
    }

    @GetMapping("/public/organizations")
    public ResponseEntity<Map<String, Object>> publicOrganizations() {
        return ResponseEntity.ok(Map.of(
                "organizations",
                organizationRepository.findByVerificationStatusInOrderByNameAsc(List.of(
                        VerificationStatus.VERIFIED, VerificationStatus.UNDER_REVIEW, VerificationStatus.PENDING
                ))
        ));
    }

    @GetMapping("/public/animalcare-zones")
    public ResponseEntity<Map<String, Object>> publicAnimalZones() {
        return ResponseEntity.ok(Map.of("cases", animalCareService.listPublicZones()));
    }

    @GetMapping("/public/impact-stories")
    public ResponseEntity<Map<String, Object>> publicStories() {
        return ResponseEntity.ok(Map.of(
                "stories", impactStoryRepository.findByModerationStatusOrderByCreatedAtDesc("PUBLISHED")
        ));
    }

    @PostMapping("/public/contact")
    public ResponseEntity<Map<String, String>> submitContact(@RequestBody Map<String, String> body) {
        String name = body.getOrDefault("name", "").trim();
        String email = body.getOrDefault("email", "").trim();
        String topic = body.getOrDefault("topic", "General Inquiry").trim();
        String message = body.getOrDefault("message", "").trim();
        if (name.isEmpty() || name.length() > 140
                || email.isEmpty() || email.length() > 180 || !email.contains("@")
                || topic.length() > 100
                || message.length() < 10 || message.length() > 2500) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Valid name, email, topic, and message (10-2500 chars) are required.");
        }
        ContactInquiry ci = new ContactInquiry();
        ci.setName(name);
        ci.setEmail(email);
        ci.setTopic(topic.isEmpty() ? "General Inquiry" : topic);
        ci.setMessage(message);
        contactInquiryRepository.save(ci);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "message", "Your inquiry has been logged in the CivicPulse PostgreSQL database."
        ));
    }
}
