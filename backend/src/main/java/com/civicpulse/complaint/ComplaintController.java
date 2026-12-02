package com.civicpulse.complaint;

import com.civicpulse.ai.GeminiAiService;
import com.civicpulse.complaint.ComplaintDtos.*;
import com.civicpulse.security.CivicUserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {

    private final ComplaintService complaintService;
    private final GeminiAiService aiService;

    public ComplaintController(ComplaintService complaintService, GeminiAiService aiService) {
        this.complaintService = complaintService;
        this.aiService = aiService;
    }

    @PostMapping("/check-duplicates")
    public ResponseEntity<Map<String, Object>> checkDuplicates(@Valid @RequestBody DuplicateCheckRequest req) {
        return ResponseEntity.ok(aiService.findDuplicateComplaints(
                req.categoryId(), req.title(), req.description() != null ? req.description() : "",
                req.latitude(), req.longitude()
        ));
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> list(
            @AuthenticationPrincipal CivicUserPrincipal user,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String ward,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean overdue,
            @RequestParam(required = false) Boolean triageOnly
    ) {
        return ResponseEntity.ok(Map.of(
                "complaints",
                complaintService.listComplaints(user, status, ward, priority, search, overdue, triageOnly)
        ));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(
            @AuthenticationPrincipal CivicUserPrincipal user,
            @Valid @RequestBody CreateComplaintRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(complaintService.createComplaint(user, req));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> detail(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user
    ) {
        return ResponseEntity.ok(complaintService.getComplaintDetail(id, user));
    }

    @GetMapping("/{id}/similar-cases")
    @PreAuthorize("hasAnyRole('DEPARTMENT_OFFICER', 'SUPERVISOR', 'ADMIN')")
    public ResponseEntity<Map<String, Object>> similarCases(@PathVariable Long id) {
        return ResponseEntity.ok(aiService.findSimilarHistoricalCases(id));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('DEPARTMENT_OFFICER', 'SUPERVISOR', 'ADMIN')")
    public ResponseEntity<Map<String, Object>> updateStatus(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user,
            @Valid @RequestBody UpdateStatusRequest req
    ) {
        return ResponseEntity.ok(complaintService.updateStatus(id, user, req));
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
    public ResponseEntity<Map<String, String>> assignOfficer(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user,
            @Valid @RequestBody AssignOfficerRequest req
    ) {
        complaintService.assignOfficer(id, user, req);
        return ResponseEntity.ok(Map.of("message", "Officer assigned successfully."));
    }

    @PostMapping("/{id}/reassign-department")
    @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
    public ResponseEntity<Map<String, String>> reassignDepartment(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user,
            @Valid @RequestBody ReassignDepartmentRequest req
    ) {
        String deptName = complaintService.reassignDepartment(id, user, req);
        return ResponseEntity.ok(Map.of("message", "Complaint routed to " + deptName + "."));
    }

    @PostMapping("/{id}/flag-routing")
    @PreAuthorize("hasAnyRole('DEPARTMENT_OFFICER', 'SUPERVISOR')")
    public ResponseEntity<Map<String, String>> flagRouting(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user,
            @RequestBody(required = false) Map<String, String> body
    ) {
        complaintService.flagRouting(id, user, body != null ? body.get("note") : null);
        return ResponseEntity.ok(Map.of("message", "Routing issue flagged for supervisor triage."));
    }

    @PostMapping("/{id}/reopen")
    public ResponseEntity<Map<String, String>> reopen(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user,
            @RequestBody(required = false) Map<String, String> body
    ) {
        complaintService.reopenComplaint(id, user, body != null ? body.get("reason") : null);
        return ResponseEntity.ok(Map.of("message", "Complaint reopened for department re-inspection."));
    }

    @PostMapping("/{id}/feedback")
    public ResponseEntity<Map<String, String>> feedback(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user,
            @Valid @RequestBody FeedbackRequest req
    ) {
        complaintService.submitFeedback(id, user, req);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "Feedback saved."));
    }
}
