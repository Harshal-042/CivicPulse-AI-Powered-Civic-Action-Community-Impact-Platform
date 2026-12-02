package com.civicpulse.complaint;

import com.civicpulse.ai.GeminiAiService;
import com.civicpulse.audit.AuditService;
import com.civicpulse.common.ApiException;
import com.civicpulse.complaint.ComplaintDtos.*;
import com.civicpulse.department.*;
import com.civicpulse.notification.NotificationService;
import com.civicpulse.routing.HybridRoutingService;
import com.civicpulse.routing.RoutingHistory;
import com.civicpulse.routing.RoutingHistoryRepository;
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
public class ComplaintService {

    private final ComplaintRepository complaintRepository;
    private final ComplaintCategoryRepository categoryRepository;
    private final DepartmentRepository departmentRepository;
    private final JurisdictionRepository jurisdictionRepository;
    private final UserRepository userRepository;
    private final ComplaintAttachmentRepository attachmentRepository;
    private final StatusHistoryRepository statusHistoryRepository;
    private final AssignmentHistoryRepository assignmentHistoryRepository;
    private final RoutingHistoryRepository routingHistoryRepository;
    private final FeedbackRepository feedbackRepository;
    private final GeminiAiService aiService;
    private final HybridRoutingService routingService;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public ComplaintService(
            ComplaintRepository complaintRepository,
            ComplaintCategoryRepository categoryRepository,
            DepartmentRepository departmentRepository,
            JurisdictionRepository jurisdictionRepository,
            UserRepository userRepository,
            ComplaintAttachmentRepository attachmentRepository,
            StatusHistoryRepository statusHistoryRepository,
            AssignmentHistoryRepository assignmentHistoryRepository,
            RoutingHistoryRepository routingHistoryRepository,
            FeedbackRepository feedbackRepository,
            GeminiAiService aiService,
            HybridRoutingService routingService,
            NotificationService notificationService,
            AuditService auditService
    ) {
        this.complaintRepository = complaintRepository;
        this.categoryRepository = categoryRepository;
        this.departmentRepository = departmentRepository;
        this.jurisdictionRepository = jurisdictionRepository;
        this.userRepository = userRepository;
        this.attachmentRepository = attachmentRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.assignmentHistoryRepository = assignmentHistoryRepository;
        this.routingHistoryRepository = routingHistoryRepository;
        this.feedbackRepository = feedbackRepository;
        this.aiService = aiService;
        this.routingService = routingService;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    public List<Map<String, Object>> listComplaints(
            CivicUserPrincipal user,
            String status,
            String ward,
            String priority,
            String search,
            Boolean overdue,
            Boolean triageOnly
    ) {
        List<Complaint> base;
        if (user.getRole() == UserRole.CITIZEN || user.getRole() == UserRole.VOLUNTEER || user.getRole() == UserRole.ORGANIZATION_MEMBER) {
            base = complaintRepository.findByCitizenIdOrderByOverdueDescCreatedAtDesc(user.getId());
        } else if (user.getRole() == UserRole.DEPARTMENT_OFFICER) {
            base = user.getDepartmentId() != null
                    ? complaintRepository.findByDepartmentIdOrderByOverdueDescCreatedAtDesc(user.getDepartmentId())
                    : complaintRepository.findByAssignedOfficerIdOrderByOverdueDescCreatedAtDesc(user.getId());
        } else if (user.getRole() == UserRole.SUPERVISOR && user.getDepartmentId() != null) {
            base = complaintRepository.findAllByOrderByOverdueDescCreatedAtDesc().stream()
                    .filter(c -> Objects.equals(c.getDepartmentId(), user.getDepartmentId()) || c.isNeedsTriage())
                    .toList();
        } else {
            base = complaintRepository.findAllByOrderByOverdueDescCreatedAtDesc();
        }

        Map<Long, ComplaintCategory> cats = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(ComplaintCategory::getId, c -> c));
        Map<Long, Department> depts = departmentRepository.findAll().stream()
                .collect(Collectors.toMap(Department::getId, d -> d));
        Map<Long, Jurisdiction> jurs = jurisdictionRepository.findAll().stream()
                .collect(Collectors.toMap(Jurisdiction::getId, j -> j));
        Map<Long, String> userNames = userRepository.findAll().stream()
                .collect(Collectors.toMap(User::getId, User::getFullName));

        String q = search != null ? search.trim().toLowerCase() : "";

        return base.stream()
                .filter(c -> status == null || "ALL".equalsIgnoreCase(status) || c.getStatus().name().equalsIgnoreCase(status))
                .filter(c -> priority == null || "ALL".equalsIgnoreCase(priority) || c.getPriority().name().equalsIgnoreCase(priority))
                .filter(c -> {
                    if (ward == null || "ALL".equalsIgnoreCase(ward)) return true;
                    Jurisdiction j = c.getJurisdictionId() != null ? jurs.get(c.getJurisdictionId()) : null;
                    return j != null && j.getCode().equalsIgnoreCase(ward);
                })
                .filter(c -> overdue == null || !overdue || c.isOverdue())
                .filter(c -> triageOnly == null || !triageOnly || c.isNeedsTriage())
                .filter(c -> q.isEmpty()
                        || c.getTrackingId().toLowerCase().contains(q)
                        || c.getTitle().toLowerCase().contains(q)
                        || c.getAddressText().toLowerCase().contains(q))
                .limit(100)
                .map(c -> enrichComplaint(c, cats, depts, jurs, userNames))
                .toList();
    }

    @Transactional
    public Map<String, Object> createComplaint(CivicUserPrincipal user, CreateComplaintRequest req) {
        ComplaintCategory cat = categoryRepository.findById(req.categoryId())
                .filter(ComplaintCategory::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid complaint category selected."));

        GeminiAiService.ComplaintClassification aiSuggestion = aiService.classifyComplaint(req.title(), req.description());

        PriorityLevel priority = req.priority() != null
                ? req.priority()
                : PriorityLevel.valueOf(aiSuggestion.suggestedPriority());

        String trackingId = generateUniqueTrackingId();

        Complaint c = new Complaint();
        c.setTrackingId(trackingId);
        c.setCitizenId(user.getId());
        c.setCategoryId(cat.getId());
        c.setTitle(req.title().trim());
        c.setDescription(req.description().trim());
        c.setAddressText(req.addressText().trim());
        c.setLatitude(req.latitude());
        c.setLongitude(req.longitude());
        c.setPriority(priority);
        c.setAiSuggestedCategory(aiSuggestion.suggestedCategoryCode());
        c.setAiSuggestedPriority(aiSuggestion.suggestedPriority());
        c.setAiSummary(aiSuggestion.summary());
        c.setAiConfidence(aiSuggestion.confidence());
        c.setAiReasoning(aiSuggestion.reasoning());
        c.setDemo(false);

        Complaint saved = complaintRepository.save(c);

        StatusHistory sh = new StatusHistory();
        sh.setComplaintId(saved.getId());
        sh.setFromStatus(null);
        sh.setToStatus(ComplaintStatus.SUBMITTED.name());
        sh.setChangedBy(user.getId());
        sh.setNote("Complaint submitted by citizen.");
        statusHistoryRepository.save(sh);

        if (req.attachmentFiles() != null) {
            req.attachmentFiles().stream().limit(4).forEach(att -> {
                ComplaintAttachment ca = new ComplaintAttachment();
                ca.setComplaintId(saved.getId());
                ca.setUploadedBy(user.getId());
                ca.setFileName(att.fileName());
                ca.setOriginalName(att.originalName() != null ? att.originalName() : att.fileName());
                ca.setMimeType(att.mimeType() != null ? att.mimeType() : "image/jpeg");
                ca.setSizeBytes(att.sizeBytes() != null ? att.sizeBytes() : 0L);
                ca.setAttachmentType("INITIAL_REPORT");
                attachmentRepository.save(ca);
            });
        }

        HybridRoutingService.RoutingOutcome routingOutcome = routingService.routeComplaint(
                saved, aiSuggestion.suggestedCategoryCode(), user
        );
        complaintRepository.save(saved);

        notificationService.notify(
                user.getId(),
                "Complaint Submitted: " + trackingId,
                routingOutcome.needsTriage()
                        ? "Your report was received and queued for supervisor manual triage."
                        : "Your report was automatically routed to the responsible department queue.",
                "COMPLAINT",
                "complaint",
                saved.getId()
        );

        return Map.of(
                "complaint", enrichSingle(saved),
                "routing", routingOutcome,
                "aiSuggestion", aiSuggestion
        );
    }

    public Map<String, Object> getComplaintDetail(Long id, CivicUserPrincipal user) {
        Complaint c = complaintRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Complaint not found."));

        if ((user.getRole() == UserRole.CITIZEN || user.getRole() == UserRole.VOLUNTEER || user.getRole() == UserRole.ORGANIZATION_MEMBER)
                && !Objects.equals(c.getCitizenId(), user.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied to another user's private complaint details.");
        }
        if (user.getRole() == UserRole.DEPARTMENT_OFFICER && !canOfficerAccessComplaint(user, c)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied to complaints outside your department.");
        }
        if (user.getRole() == UserRole.SUPERVISOR && user.getDepartmentId() != null
                && !Objects.equals(c.getDepartmentId(), user.getDepartmentId()) && !c.isNeedsTriage()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied to complaints outside your department scope.");
        }

        Map<Long, String> userNames = userRepository.findAll().stream()
                .collect(Collectors.toMap(User::getId, User::getFullName));
        Map<Long, String> userRoles = userRepository.findAll().stream()
                .collect(Collectors.toMap(User::getId, u -> u.getRole().name()));
        Map<Long, Department> depts = departmentRepository.findAll().stream()
                .collect(Collectors.toMap(Department::getId, d -> d));
        Map<Long, Jurisdiction> jurs = jurisdictionRepository.findAll().stream()
                .collect(Collectors.toMap(Jurisdiction::getId, j -> j));

        List<Map<String, Object>> statusHistory = statusHistoryRepository.findByComplaintIdOrderByCreatedAtAsc(id).stream()
                .map(sh -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", sh.getId());
                    m.put("fromStatus", sh.getFromStatus());
                    m.put("toStatus", sh.getToStatus());
                    m.put("note", sh.getNote());
                    m.put("createdAt", sh.getCreatedAt());
                    m.put("changedByName", sh.getChangedBy() != null ? userNames.getOrDefault(sh.getChangedBy(), "System") : "System");
                    m.put("changedByRole", sh.getChangedBy() != null ? userRoles.getOrDefault(sh.getChangedBy(), "SYSTEM") : "SYSTEM");
                    return m;
                }).toList();

        List<Map<String, Object>> assignmentHistory = assignmentHistoryRepository.findByComplaintIdOrderByCreatedAtDesc(id).stream()
                .map(ah -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", ah.getId());
                    m.put("officerName", userNames.getOrDefault(ah.getOfficerId(), "Officer"));
                    m.put("assignedByName", userNames.getOrDefault(ah.getAssignedBy(), "Supervisor"));
                    m.put("note", ah.getNote());
                    m.put("createdAt", ah.getCreatedAt());
                    return m;
                }).toList();

        List<Map<String, Object>> routingHistory = routingHistoryRepository.findByComplaintIdOrderByCreatedAtDesc(id).stream()
                .map(rh -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", rh.getId());
                    m.put("decisionType", rh.getDecisionType());
                    m.put("rationale", rh.getRationale());
                    m.put("departmentName", rh.getDepartmentId() != null && depts.containsKey(rh.getDepartmentId())
                            ? depts.get(rh.getDepartmentId()).getName() : null);
                    m.put("wardName", rh.getJurisdictionId() != null && jurs.containsKey(rh.getJurisdictionId())
                            ? jurs.get(rh.getJurisdictionId()).getName() : null);
                    m.put("createdAt", rh.getCreatedAt());
                    return m;
                }).toList();

        List<ComplaintAttachment> attachments = attachmentRepository.findByComplaintIdOrderByCreatedAtDesc(id);
        Feedback feedback = feedbackRepository.findByComplaintId(id).orElse(null);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("complaint", enrichSingle(c));
        result.put("statusHistory", statusHistory);
        result.put("assignmentHistory", assignmentHistory);
        result.put("routingHistory", routingHistory);
        result.put("attachments", attachments);
        result.put("feedback", feedback);
        return result;
    }

    @Transactional
    public Map<String, Object> updateStatus(Long id, CivicUserPrincipal user, UpdateStatusRequest req) {
        Complaint c = complaintRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Complaint not found."));

        if (user.getRole() == UserRole.DEPARTMENT_OFFICER && !canOfficerAccessComplaint(user, c)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only update complaints assigned to your department.");
        }
        if (user.getRole() == UserRole.SUPERVISOR && user.getDepartmentId() != null
                && !Objects.equals(c.getDepartmentId(), user.getDepartmentId()) && !c.isNeedsTriage()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only update complaints within your department or triage queue.");
        }

        if (req.status() == ComplaintStatus.CLOSED && user.getRole() == UserRole.DEPARTMENT_OFFICER) {
            throw new ApiException(HttpStatus.FORBIDDEN,
                    "Only a Supervisor or Administrator can verify completion evidence and close a complaint.");
        }

        if (!c.getStatus().canTransitionTo(req.status())) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Invalid state transition from " + c.getStatus().name() + " to " + req.status().name() + ".");
        }

        ComplaintStatus previous = c.getStatus();
        c.setStatus(req.status());
        if (req.resolutionNotes() != null && !req.resolutionNotes().isBlank()) {
            c.setResolutionNotes(req.resolutionNotes().trim());
        }
        if (req.status() == ComplaintStatus.RESOLVED || req.status() == ComplaintStatus.CLOSED || req.status() == ComplaintStatus.REJECTED) {
            c.setOverdue(false);
        }
        complaintRepository.save(c);

        StatusHistory sh = new StatusHistory();
        sh.setComplaintId(id);
        sh.setFromStatus(previous.name());
        sh.setToStatus(req.status().name());
        sh.setChangedBy(user.getId());
        sh.setNote(req.note() != null && !req.note().isBlank() ? req.note().trim() : "Updated to " + req.status().name() + ".");
        statusHistoryRepository.save(sh);

        if (req.evidenceFile() != null && req.evidenceFile().fileName() != null) {
            ComplaintAttachment att = new ComplaintAttachment();
            att.setComplaintId(id);
            att.setUploadedBy(user.getId());
            att.setFileName(req.evidenceFile().fileName());
            att.setOriginalName(req.evidenceFile().originalName() != null ? req.evidenceFile().originalName() : req.evidenceFile().fileName());
            att.setMimeType(req.evidenceFile().mimeType() != null ? req.evidenceFile().mimeType() : "image/jpeg");
            att.setSizeBytes(req.evidenceFile().sizeBytes() != null ? req.evidenceFile().sizeBytes() : 0L);
            att.setAttachmentType("COMPLETION_EVIDENCE");
            attachmentRepository.save(att);
        }

        notificationService.notify(
                c.getCitizenId(),
                "Update on " + c.getTrackingId() + ": " + req.status().name(),
                req.note() != null && !req.note().isBlank() ? req.note() : "Your complaint status changed to " + req.status().name() + ".",
                "COMPLAINT",
                "complaint",
                id
        );

        auditService.record(user, "COMPLAINT_STATUS_" + req.status().name(), "complaint", id,
                c.getTrackingId() + ": " + previous.name() + " -> " + req.status().name());

        return Map.of("complaint", enrichSingle(c));
    }

    @Transactional
    public void assignOfficer(Long id, CivicUserPrincipal user, AssignOfficerRequest req) {
        Complaint c = complaintRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Complaint not found."));

        if (user.getRole() == UserRole.SUPERVISOR && user.getDepartmentId() != null
                && !Objects.equals(c.getDepartmentId(), user.getDepartmentId()) && !c.isNeedsTriage()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Supervisors can only assign complaints in their own department or triage queue.");
        }

        User officer = userRepository.findById(req.officerId())
                .filter(u -> u.isActive() && (u.getRole() == UserRole.DEPARTMENT_OFFICER || u.getRole() == UserRole.SUPERVISOR))
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Selected officer is invalid or inactive."));

        if (user.getRole() == UserRole.SUPERVISOR && user.getDepartmentId() != null
                && !Objects.equals(officer.getDepartmentId(), user.getDepartmentId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Supervisors can only assign officers belonging to their department.");
        }

        ComplaintStatus previous = c.getStatus();
        ComplaintStatus nextStatus = (previous == ComplaintStatus.SUBMITTED || previous == ComplaintStatus.UNDER_REVIEW
                || previous == ComplaintStatus.ACKNOWLEDGED || previous == ComplaintStatus.REOPENED)
                ? ComplaintStatus.ASSIGNED
                : previous;

        c.setAssignedOfficerId(officer.getId());
        if (c.getDepartmentId() == null) {
            c.setDepartmentId(officer.getDepartmentId());
        }
        c.setNeedsTriage(false);
        c.setStatus(nextStatus);
        complaintRepository.save(c);

        AssignmentHistory ah = new AssignmentHistory();
        ah.setComplaintId(id);
        ah.setOfficerId(officer.getId());
        ah.setAssignedBy(user.getId());
        ah.setNote(req.note() != null && !req.note().isBlank() ? req.note().trim() : "Assigned to " + officer.getFullName() + ".");
        assignmentHistoryRepository.save(ah);

        if (nextStatus != previous) {
            StatusHistory sh = new StatusHistory();
            sh.setComplaintId(id);
            sh.setFromStatus(previous.name());
            sh.setToStatus(nextStatus.name());
            sh.setChangedBy(user.getId());
            sh.setNote("Assigned to officer " + officer.getFullName() + ".");
            statusHistoryRepository.save(sh);
        }

        notificationService.notify(
                officer.getId(),
                "Assigned: " + c.getTrackingId(),
                "Supervisor " + user.getFullName() + " assigned complaint " + c.getTrackingId() + " to you.",
                "ASSIGNMENT",
                "complaint",
                id
        );

        auditService.record(user, "COMPLAINT_ASSIGNED", "complaint", id,
                "Assigned " + c.getTrackingId() + " to officer #" + officer.getId() + " (" + officer.getFullName() + ")");
    }

    @Transactional
    public String reassignDepartment(Long id, CivicUserPrincipal user, ReassignDepartmentRequest req) {
        Complaint c = complaintRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Complaint not found."));
        if (user.getRole() == UserRole.SUPERVISOR && user.getDepartmentId() != null
                && !Objects.equals(c.getDepartmentId(), user.getDepartmentId()) && !c.isNeedsTriage()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Supervisors can only reassign complaints from their own department or triage queue.");
        }
        Department dept = departmentRepository.findById(req.departmentId())
                .filter(Department::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Valid target department is required."));

        c.setDepartmentId(dept.getId());
        c.setAssignedOfficerId(null);
        c.setNeedsTriage(false);
        c.setRoutingIssueFlagged(false);
        if (c.getStatus() == ComplaintStatus.UNDER_REVIEW) {
            c.setStatus(ComplaintStatus.ACKNOWLEDGED);
        }
        complaintRepository.save(c);

        RoutingHistory rh = new RoutingHistory();
        rh.setComplaintId(id);
        rh.setDepartmentId(dept.getId());
        rh.setDecisionType("MANUAL_REASSIGNMENT");
        rh.setRationale(req.reason() != null && !req.reason().isBlank()
                ? req.reason().trim() : "Manually reassigned to " + dept.getName() + ".");
        rh.setDecidedBy(user.getId());
        routingHistoryRepository.save(rh);

        auditService.record(user, "COMPLAINT_REASSIGNED_DEPARTMENT", "complaint", id, "Reassigned to " + dept.getName());
        return dept.getName();
    }

    @Transactional
    public void flagRouting(Long id, CivicUserPrincipal user, String note) {
        Complaint c = complaintRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Complaint not found."));
        if (user.getRole() == UserRole.DEPARTMENT_OFFICER && !canOfficerAccessComplaint(user, c)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only flag routing issues for complaints in your department.");
        }
        if (user.getRole() == UserRole.SUPERVISOR && user.getDepartmentId() != null
                && !Objects.equals(c.getDepartmentId(), user.getDepartmentId()) && !c.isNeedsTriage()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only flag routing issues within your department.");
        }
        c.setRoutingIssueFlagged(true);
        c.setRoutingIssueNote(note != null && !note.isBlank() ? note.trim() : "Reported incorrect department routing by officer.");
        c.setNeedsTriage(true);
        complaintRepository.save(c);
        auditService.record(user, "ROUTING_ISSUE_FLAGGED", "complaint", id, c.getRoutingIssueNote());
    }

    private boolean canOfficerAccessComplaint(CivicUserPrincipal user, Complaint c) {
        if (user.getDepartmentId() != null) {
            return Objects.equals(c.getDepartmentId(), user.getDepartmentId());
        }
        return Objects.equals(c.getAssignedOfficerId(), user.getId());
    }

    @Transactional
    public void reopenComplaint(Long id, CivicUserPrincipal user, String reason) {
        Complaint c = complaintRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Complaint not found."));
        if (!Objects.equals(c.getCitizenId(), user.getId()) && user.getRole() != UserRole.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the reporting citizen or an admin can reopen this complaint.");
        }
        if (!c.getStatus().canTransitionTo(ComplaintStatus.REOPENED)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Complaints in status " + c.getStatus().name() + " cannot be reopened.");
        }

        ComplaintStatus prev = c.getStatus();
        c.setStatus(ComplaintStatus.REOPENED);
        complaintRepository.save(c);

        StatusHistory sh = new StatusHistory();
        sh.setComplaintId(id);
        sh.setFromStatus(prev.name());
        sh.setToStatus(ComplaintStatus.REOPENED.name());
        sh.setChangedBy(user.getId());
        sh.setNote(reason != null && !reason.isBlank() ? reason.trim() : "Citizen reported issue remains unresolved.");
        statusHistoryRepository.save(sh);

        auditService.record(user, "COMPLAINT_REOPENED", "complaint", id, c.getTrackingId() + " reopened by citizen.");
    }

    @Transactional
    public void submitFeedback(Long id, CivicUserPrincipal user, FeedbackRequest req) {
        Complaint c = complaintRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Complaint not found."));
        if (!Objects.equals(c.getCitizenId(), user.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the reporting citizen can submit feedback.");
        }
        if (c.getStatus() != ComplaintStatus.RESOLVED && c.getStatus() != ComplaintStatus.CLOSED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Feedback can be submitted once a complaint is resolved or closed.");
        }

        Feedback fb = feedbackRepository.findByComplaintId(id).orElseGet(Feedback::new);
        fb.setComplaintId(id);
        fb.setCitizenId(user.getId());
        fb.setRating(req.rating());
        fb.setComment(req.comment() != null ? req.comment().trim() : null);
        feedbackRepository.save(fb);
    }

    private String generateUniqueTrackingId() {
        long seq = complaintRepository.count() + 201;
        String candidate = String.format("CP-2026-%05d", seq);
        while (complaintRepository.existsByTrackingId(candidate)) {
            seq++;
            candidate = String.format("CP-2026-%05d", seq);
        }
        return candidate;
    }

    public Map<String, Object> enrichSingle(Complaint c) {
        Map<Long, ComplaintCategory> cats = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(ComplaintCategory::getId, x -> x));
        Map<Long, Department> depts = departmentRepository.findAll().stream()
                .collect(Collectors.toMap(Department::getId, x -> x));
        Map<Long, Jurisdiction> jurs = jurisdictionRepository.findAll().stream()
                .collect(Collectors.toMap(Jurisdiction::getId, x -> x));
        Map<Long, String> users = userRepository.findAll().stream()
                .collect(Collectors.toMap(User::getId, User::getFullName));
        return enrichComplaint(c, cats, depts, jurs, users);
    }

    private Map<String, Object> enrichComplaint(
            Complaint c,
            Map<Long, ComplaintCategory> cats,
            Map<Long, Department> depts,
            Map<Long, Jurisdiction> jurs,
            Map<Long, String> users
    ) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("trackingId", c.getTrackingId());
        m.put("citizenId", c.getCitizenId());
        m.put("citizenName", users.getOrDefault(c.getCitizenId(), "Resident"));
        m.put("categoryId", c.getCategoryId());
        ComplaintCategory cat = cats.get(c.getCategoryId());
        m.put("categoryCode", cat != null ? cat.getCode() : null);
        m.put("categoryName", cat != null ? cat.getName() : null);
        m.put("departmentId", c.getDepartmentId());
        m.put("departmentName", c.getDepartmentId() != null && depts.containsKey(c.getDepartmentId())
                ? depts.get(c.getDepartmentId()).getName() : null);
        m.put("jurisdictionId", c.getJurisdictionId());
        Jurisdiction j = c.getJurisdictionId() != null ? jurs.get(c.getJurisdictionId()) : null;
        m.put("wardCode", j != null ? j.getCode() : null);
        m.put("wardName", j != null ? j.getName() : null);
        m.put("assignedOfficerId", c.getAssignedOfficerId());
        m.put("officerName", c.getAssignedOfficerId() != null ? users.get(c.getAssignedOfficerId()) : null);
        m.put("title", c.getTitle());
        m.put("description", c.getDescription());
        m.put("addressText", c.getAddressText());
        m.put("latitude", c.getLatitude());
        m.put("longitude", c.getLongitude());
        m.put("status", c.getStatus().name());
        m.put("priority", c.getPriority().name());
        m.put("needsTriage", c.isNeedsTriage());
        m.put("routingIssueFlagged", c.isRoutingIssueFlagged());
        m.put("routingIssueNote", c.getRoutingIssueNote());
        m.put("aiSuggestedCategory", c.getAiSuggestedCategory());
        m.put("aiSuggestedPriority", c.getAiSuggestedPriority());
        m.put("aiSummary", c.getAiSummary());
        m.put("aiConfidence", c.getAiConfidence());
        m.put("aiReasoning", c.getAiReasoning());
        m.put("slaDeadline", c.getSlaDeadline());
        m.put("isOverdue", c.isOverdue());
        m.put("resolutionNotes", c.getResolutionNotes());
        m.put("isDemo", c.isDemo());
        m.put("createdAt", c.getCreatedAt());
        m.put("updatedAt", c.getUpdatedAt());
        return m;
    }
}
