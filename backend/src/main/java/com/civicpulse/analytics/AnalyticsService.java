package com.civicpulse.analytics;

import com.civicpulse.ai.GeminiAiService;
import com.civicpulse.animalcare.AnimalCaseRepository;
import com.civicpulse.animalcare.AnimalCaseStatus;
import com.civicpulse.campaign.CampaignRepository;
import com.civicpulse.campaign.CampaignStatus;
import com.civicpulse.complaint.Complaint;
import com.civicpulse.complaint.ComplaintRepository;
import com.civicpulse.complaint.ComplaintStatus;
import com.civicpulse.department.*;
import com.civicpulse.organization.OrganizationRepository;
import com.civicpulse.organization.VerificationStatus;
import com.civicpulse.security.CivicUserPrincipal;
import com.civicpulse.security.UserRole;
import com.civicpulse.user.User;
import com.civicpulse.user.UserRepository;
import com.civicpulse.volunteer.RegistrationStatus;
import com.civicpulse.volunteer.VolunteerRegistrationRepository;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {

    private final ComplaintRepository complaintRepository;
    private final ComplaintCategoryRepository categoryRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final AnimalCaseRepository animalCaseRepository;
    private final CampaignRepository campaignRepository;
    private final VolunteerRegistrationRepository registrationRepository;
    private final GeminiAiService aiService;

    public AnalyticsService(
            ComplaintRepository complaintRepository,
            ComplaintCategoryRepository categoryRepository,
            DepartmentRepository departmentRepository,
            UserRepository userRepository,
            OrganizationRepository organizationRepository,
            AnimalCaseRepository animalCaseRepository,
            CampaignRepository campaignRepository,
            VolunteerRegistrationRepository registrationRepository,
            GeminiAiService aiService
    ) {
        this.complaintRepository = complaintRepository;
        this.categoryRepository = categoryRepository;
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.organizationRepository = organizationRepository;
        this.animalCaseRepository = animalCaseRepository;
        this.campaignRepository = campaignRepository;
        this.registrationRepository = registrationRepository;
        this.aiService = aiService;
    }

    public Map<String, Object> publicOverview() {
        long totalComplaints = complaintRepository.count();
        long resolvedComplaints = complaintRepository.countByStatusIn(List.of(ComplaintStatus.RESOLVED, ComplaintStatus.CLOSED));
        long activeCampaigns = campaignRepository.countByStatusIn(List.of(CampaignStatus.UPCOMING, CampaignStatus.ACTIVE));
        long totalVolunteers = registrationRepository.countByStatusIn(List.of(RegistrationStatus.REGISTERED, RegistrationStatus.ATTENDED));
        long verifiedOrgs = organizationRepository.countByVerificationStatus(VerificationStatus.VERIFIED);
        long rescuesCompleted = animalCaseRepository.countByStatusIn(List.of(
                AnimalCaseStatus.RESCUED, AnimalCaseStatus.TRANSFERRED_TO_CLINIC, AnimalCaseStatus.CLOSED));
        double wasteKg = Math.round(campaignRepository.sumWasteCollectedKg() * 10.0) / 10.0;
        long treesPlanted = campaignRepository.sumTreesPlanted();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalComplaints", totalComplaints);
        stats.put("resolvedComplaints", resolvedComplaints);
        stats.put("activeCampaigns", activeCampaigns);
        stats.put("totalVolunteers", totalVolunteers);
        stats.put("verifiedOrgs", verifiedOrgs);
        stats.put("rescuesCompleted", rescuesCompleted);
        stats.put("wasteKg", wasteKg);
        stats.put("treesPlanted", treesPlanted);
        stats.put("dataLabel", "Live Database Metrics (Includes Labeled Demonstration Data)");

        return Map.of("stats", stats, "aiStatus", aiService.getStatus());
    }

    public Map<String, Object> adminAnalytics(CivicUserPrincipal user) {
        Long deptScope = (user.getRole() != UserRole.ADMIN && user.getDepartmentId() != null)
                ? user.getDepartmentId() : null;

        List<Complaint> scopedComplaints = deptScope != null
                ? complaintRepository.findByDepartmentIdOrderByOverdueDescCreatedAtDesc(deptScope)
                : complaintRepository.findAll();

        Map<String, Long> statusCounts = scopedComplaints.stream()
                .collect(Collectors.groupingBy(c -> c.getStatus().name(), Collectors.counting()));
        List<Map<String, Object>> byStatus = statusCounts.entrySet().stream()
                .map(e -> Map.<String, Object>of("status", e.getKey(), "count", e.getValue()))
                .toList();

        Map<Long, String> catNames = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(ComplaintCategory::getId, ComplaintCategory::getName));
        Map<String, Long> catCounts = scopedComplaints.stream()
                .collect(Collectors.groupingBy(c -> catNames.getOrDefault(c.getCategoryId(), "Other"), Collectors.counting()));
        List<Map<String, Object>> byCategory = catCounts.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .map(e -> Map.<String, Object>of("name", e.getKey(), "count", e.getValue()))
                .toList();

        List<Map<String, Object>> byDepartment = departmentRepository.findAll().stream()
                .filter(d -> deptScope == null || Objects.equals(d.getId(), deptScope))
                .map(d -> {
            long total = complaintRepository.countByDepartmentId(d.getId());
            long resolved = complaintRepository.countByDepartmentIdAndStatusIn(
                    d.getId(), List.of(ComplaintStatus.RESOLVED, ComplaintStatus.CLOSED));
            long overdue = complaintRepository.countByDepartmentIdAndOverdueTrue(d.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("name", d.getName());
            m.put("total", total);
            m.put("resolved", resolved);
            m.put("overdue", overdue);
            return m;
        }).sorted((a, b) -> Long.compare((Long) b.get("total"), (Long) a.get("total"))).toList();

        Map<String, Object> totals = new LinkedHashMap<>();
        totals.put("complaints", (long) scopedComplaints.size());
        totals.put("overdue", scopedComplaints.stream().filter(Complaint::isOverdue).count());
        if (deptScope == null) {
            totals.put("users", userRepository.count());
            totals.put("triageQueue", complaintRepository.countByNeedsTriageTrue());
            totals.put("organizations", organizationRepository.count());
            totals.put("pendingOrgs", organizationRepository.countByVerificationStatusIn(
                    List.of(VerificationStatus.PENDING, VerificationStatus.UNDER_REVIEW)));
            totals.put("animalCases", animalCaseRepository.count());
            totals.put("campaigns", campaignRepository.count());
            totals.put("volunteerRegistrations", registrationRepository.count());
        } else {
            totals.put("triageQueue", scopedComplaints.stream().filter(Complaint::isNeedsTriage).count());
            totals.put("resolved", scopedComplaints.stream()
                    .filter(c -> c.getStatus() == ComplaintStatus.RESOLVED || c.getStatus() == ComplaintStatus.CLOSED)
                    .count());
        }

        return Map.of(
                "totals", totals,
                "byStatus", byStatus,
                "byCategory", byCategory,
                "byDepartment", byDepartment,
                "aiStatus", aiService.getStatus()
        );
    }

    public List<Map<String, Object>> listOfficers(CivicUserPrincipal user, Long departmentId) {
        Long deptFilter = departmentId != null ? departmentId : user.getDepartmentId();
        Map<Long, String> deptNames = departmentRepository.findAll().stream()
                .collect(Collectors.toMap(Department::getId, Department::getName));
        List<ComplaintStatus> terminal = List.of(ComplaintStatus.CLOSED, ComplaintStatus.REJECTED);

        return userRepository.findByRoleInAndActiveTrue(List.of(UserRole.DEPARTMENT_OFFICER, UserRole.SUPERVISOR))
                .stream()
                .filter(u -> user.getRole() == UserRole.ADMIN || deptFilter == null || Objects.equals(u.getDepartmentId(), deptFilter))
                .map(u -> {
                    long activeCases = complaintRepository.countByAssignedOfficerIdAndStatusNotIn(u.getId(), terminal);
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", u.getId());
                    m.put("fullName", u.getFullName());
                    m.put("email", u.getEmail());
                    m.put("role", u.getRole().name());
                    m.put("departmentId", u.getDepartmentId());
                    m.put("departmentName", u.getDepartmentId() != null ? deptNames.get(u.getDepartmentId()) : null);
                    m.put("activeCases", activeCases);
                    return m;
                })
                .sorted(Comparator.comparingLong((Map<String, Object> m) -> (Long) m.get("activeCases"))
                        .thenComparing(m -> (String) m.get("fullName")))
                .toList();
    }
}
