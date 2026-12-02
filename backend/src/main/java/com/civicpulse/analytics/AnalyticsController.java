package com.civicpulse.analytics;

import com.civicpulse.ai.GeminiAiService;
import com.civicpulse.audit.AuditLogRepository;
import com.civicpulse.audit.AuditService;
import com.civicpulse.audit.ContactInquiryRepository;
import com.civicpulse.common.ApiException;
import com.civicpulse.common.AppSetting;
import com.civicpulse.common.AppSettingRepository;
import com.civicpulse.department.*;
import com.civicpulse.organization.Organization;
import com.civicpulse.organization.OrganizationRepository;
import com.civicpulse.routing.*;
import com.civicpulse.security.CivicUserPrincipal;
import com.civicpulse.security.UserRole;
import com.civicpulse.user.User;
import com.civicpulse.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final OrganizationRepository organizationRepository;
    private final ComplaintCategoryRepository categoryRepository;
    private final JurisdictionRepository jurisdictionRepository;
    private final RoutingRuleRepository routingRuleRepository;
    private final SlaPolicyRepository slaPolicyRepository;
    private final SlaMonitorService slaMonitorService;
    private final AuditLogRepository auditLogRepository;
    private final AuditService auditService;
    private final ContactInquiryRepository contactInquiryRepository;
    private final AppSettingRepository settingRepository;
    private final GeminiAiService aiService;

    public AnalyticsController(
            AnalyticsService analyticsService,
            UserRepository userRepository,
            DepartmentRepository departmentRepository,
            OrganizationRepository organizationRepository,
            ComplaintCategoryRepository categoryRepository,
            JurisdictionRepository jurisdictionRepository,
            RoutingRuleRepository routingRuleRepository,
            SlaPolicyRepository slaPolicyRepository,
            SlaMonitorService slaMonitorService,
            AuditLogRepository auditLogRepository,
            AuditService auditService,
            ContactInquiryRepository contactInquiryRepository,
            AppSettingRepository settingRepository,
            GeminiAiService aiService
    ) {
        this.analyticsService = analyticsService;
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.organizationRepository = organizationRepository;
        this.categoryRepository = categoryRepository;
        this.jurisdictionRepository = jurisdictionRepository;
        this.routingRuleRepository = routingRuleRepository;
        this.slaPolicyRepository = slaPolicyRepository;
        this.slaMonitorService = slaMonitorService;
        this.auditLogRepository = auditLogRepository;
        this.auditService = auditService;
        this.contactInquiryRepository = contactInquiryRepository;
        this.settingRepository = settingRepository;
        this.aiService = aiService;
    }

    @GetMapping("/officers")
    @PreAuthorize("hasAnyRole('DEPARTMENT_OFFICER', 'SUPERVISOR', 'ADMIN')")
    public ResponseEntity<Map<String, Object>> officers(
            @AuthenticationPrincipal CivicUserPrincipal user,
            @RequestParam(required = false) Long departmentId
    ) {
        return ResponseEntity.ok(Map.of("officers", analyticsService.listOfficers(user, departmentId)));
    }

    @GetMapping("/analytics")
    @PreAuthorize("hasAnyRole('DEPARTMENT_OFFICER', 'SUPERVISOR', 'ADMIN')")
    public ResponseEntity<Map<String, Object>> analytics(@AuthenticationPrincipal CivicUserPrincipal user) {
        return ResponseEntity.ok(analyticsService.adminAnalytics(user));
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> listUsers() {
        Map<Long, String> depts = departmentRepository.findAll().stream()
                .collect(Collectors.toMap(Department::getId, Department::getName));
        Map<Long, String> orgs = organizationRepository.findAll().stream()
                .collect(Collectors.toMap(Organization::getId, Organization::getName));

        List<Map<String, Object>> users = userRepository.findAll().stream()
                .sorted((a, b) -> Long.compare(a.getId(), b.getId()))
                .map(u -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", u.getId());
                    m.put("fullName", u.getFullName());
                    m.put("email", u.getEmail());
                    m.put("role", u.getRole().name());
                    m.put("departmentId", u.getDepartmentId());
                    m.put("departmentName", u.getDepartmentId() != null ? depts.get(u.getDepartmentId()) : null);
                    m.put("organizationId", u.getOrganizationId());
                    m.put("organizationName", u.getOrganizationId() != null ? orgs.get(u.getOrganizationId()) : null);
                    m.put("wardCode", u.getWardCode());
                    m.put("isActive", u.isActive());
                    m.put("isDemo", u.isDemo());
                    m.put("createdAt", u.getCreatedAt());
                    return m;
                }).toList();
        return ResponseEntity.ok(Map.of("users", users));
    }

    @PatchMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> updateUser(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal admin,
            @RequestBody Map<String, Object> body
    ) {
        User u = userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));

        if (body.get("role") instanceof String r && !r.isBlank()) {
            try {
                u.setRole(UserRole.valueOf(r));
            } catch (IllegalArgumentException ex) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid role specified.");
            }
        }
        if (body.containsKey("departmentId")) {
            Object dept = body.get("departmentId");
            u.setDepartmentId(dept instanceof Number n ? n.longValue() : null);
        }
        if (body.containsKey("organizationId")) {
            Object org = body.get("organizationId");
            u.setOrganizationId(org instanceof Number n ? n.longValue() : null);
        }
        if (body.get("isActive") instanceof Boolean active) {
            u.setActive(active);
        }
        userRepository.save(u);

        auditService.record(admin, "USER_UPDATED_BY_ADMIN", "user", id,
                "Role=" + u.getRole().name() + ", Dept=" + u.getDepartmentId() + ", Active=" + u.isActive());
        return ResponseEntity.ok(Map.of("message", "User account updated."));
    }

    @GetMapping("/routing-rules")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> listRoutingRules() {
        Map<Long, String> cats = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(ComplaintCategory::getId, ComplaintCategory::getName));
        Map<Long, String> jurs = jurisdictionRepository.findAll().stream()
                .collect(Collectors.toMap(Jurisdiction::getId, Jurisdiction::getName));
        Map<Long, String> depts = departmentRepository.findAll().stream()
                .collect(Collectors.toMap(Department::getId, Department::getName));

        List<Map<String, Object>> rules = routingRuleRepository.findAllByOrderByPriorityOrderAscIdAsc().stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("categoryId", r.getCategoryId());
            m.put("categoryName", cats.getOrDefault(r.getCategoryId(), ""));
            m.put("jurisdictionId", r.getJurisdictionId());
            m.put("jurisdictionName", r.getJurisdictionId() != null ? jurs.get(r.getJurisdictionId()) : null);
            m.put("departmentId", r.getDepartmentId());
            m.put("departmentName", depts.getOrDefault(r.getDepartmentId(), ""));
            m.put("priorityOrder", r.getPriorityOrder());
            m.put("isActive", r.isActive());
            m.put("notes", r.getNotes());
            return m;
        }).toList();
        return ResponseEntity.ok(Map.of("rules", rules));
    }

    @PostMapping("/routing-rules")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> createRoutingRule(
            @AuthenticationPrincipal CivicUserPrincipal admin,
            @RequestBody Map<String, Object> body
    ) {
        if (!(body.get("categoryId") instanceof Number catN) || !(body.get("departmentId") instanceof Number deptN)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Category and Department are required.");
        }
        RoutingRule rule = new RoutingRule();
        rule.setCategoryId(catN.longValue());
        rule.setDepartmentId(deptN.longValue());
        if (body.get("jurisdictionId") instanceof Number jurN) {
            rule.setJurisdictionId(jurN.longValue());
        }
        rule.setPriorityOrder(body.get("priorityOrder") instanceof Number p ? p.intValue() : 10);
        if (body.get("notes") instanceof String n) rule.setNotes(n.trim());
        RoutingRule saved = routingRuleRepository.save(rule);

        auditService.record(admin, "ROUTING_RULE_CREATED", "routing_rule", saved.getId(),
                "Cat=" + rule.getCategoryId() + " Jur=" + rule.getJurisdictionId() + " -> Dept=" + rule.getDepartmentId());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", saved.getId()));
    }

    @DeleteMapping("/routing-rules/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> deleteRoutingRule(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal admin
    ) {
        routingRuleRepository.deleteById(id);
        auditService.record(admin, "ROUTING_RULE_DELETED", "routing_rule", id, null);
        return ResponseEntity.ok(Map.of("message", "Routing rule deleted."));
    }

    @GetMapping("/sla-policies")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> listSlaPolicies() {
        Map<Long, String> cats = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(ComplaintCategory::getId, ComplaintCategory::getName));
        List<Map<String, Object>> policies = slaPolicyRepository.findAllByOrderByCategoryIdAscResolveHoursAsc()
                .stream().map(sp -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", sp.getId());
                    m.put("categoryId", sp.getCategoryId());
                    m.put("categoryName", cats.getOrDefault(sp.getCategoryId(), ""));
                    m.put("priority", sp.getPriority());
                    m.put("acknowledgeHours", sp.getAcknowledgeHours());
                    m.put("resolveHours", sp.getResolveHours());
                    return m;
                }).toList();
        return ResponseEntity.ok(Map.of("policies", policies));
    }

    @PatchMapping("/sla-policies/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> updateSlaPolicy(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal admin,
            @RequestBody Map<String, Integer> body
    ) {
        SlaPolicy sp = slaPolicyRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SLA policy not found."));
        sp.setAcknowledgeHours(Math.max(1, body.getOrDefault("acknowledgeHours", 12)));
        sp.setResolveHours(Math.max(2, body.getOrDefault("resolveHours", 72)));
        slaPolicyRepository.save(sp);
        auditService.record(admin, "SLA_POLICY_UPDATED", "sla_policy", id,
                "Ack=" + sp.getAcknowledgeHours() + "h Resolve=" + sp.getResolveHours() + "h");
        return ResponseEntity.ok(Map.of("message", "SLA policy updated."));
    }

    @PostMapping("/sla-check")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> triggerSlaCheck(@AuthenticationPrincipal CivicUserPrincipal admin) {
        int flagged = slaMonitorService.checkAndMarkOverdueComplaints();
        auditService.record(admin, "MANUAL_SLA_SWEEP", "system", null, "Flagged " + flagged + " overdue complaints.");
        return ResponseEntity.ok(Map.of("flaggedCount", flagged));
    }

    @PostMapping("/departments")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> createDepartment(@RequestBody Map<String, String> body) {
        String code = body.getOrDefault("code", "").trim().toUpperCase();
        String name = body.getOrDefault("name", "").trim();
        if (code.isEmpty() || name.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Code and name are required.");
        }
        Department d = new Department();
        d.setCode(code);
        d.setName(name);
        d.setDescription(body.getOrDefault("description", "").trim());
        d.setContactEmail(body.getOrDefault("contactEmail", "dept@civicpulse.local").trim());
        d.setDemoEntity(true);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", departmentRepository.save(d).getId()));
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> auditLogs() {
        return ResponseEntity.ok(Map.of("logs", auditLogRepository.findTop120ByOrderByIdDesc()));
    }

    @GetMapping("/inquiries")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> inquiries() {
        return ResponseEntity.ok(Map.of("inquiries", contactInquiryRepository.findTop100ByOrderByCreatedAtDesc()));
    }

    @PatchMapping("/settings/ai")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> toggleAi(
            @AuthenticationPrincipal CivicUserPrincipal admin,
            @RequestBody Map<String, Boolean> body
    ) {
        boolean enabled = Boolean.TRUE.equals(body.get("enabled"));
        String val = enabled ? "true" : "false";
        AppSetting setting = settingRepository.findById("ai_enabled").orElse(new AppSetting("ai_enabled", val));
        setting.setSettingValue(val);
        settingRepository.save(setting);
        auditService.record(admin, "AI_SETTING_TOGGLED", "app_settings", "ai_enabled", "AI enabled set to " + val);
        return ResponseEntity.ok(Map.of("aiStatus", aiService.getStatus()));
    }
}
