package com.civicpulse.campaign;

import com.civicpulse.security.CivicUserPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/campaigns")
public class CampaignController {

    private final CampaignService campaignService;

    public CampaignController(CampaignService campaignService) {
        this.campaignService = campaignService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> list(@AuthenticationPrincipal CivicUserPrincipal user) {
        return ResponseEntity.ok(Map.of("campaigns", campaignService.listCampaigns(user)));
    }

    @GetMapping("/my-registrations")
    public ResponseEntity<Map<String, Object>> myRegistrations(@AuthenticationPrincipal CivicUserPrincipal user) {
        return ResponseEntity.ok(Map.of("registrations", campaignService.myRegistrations(user)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> detail(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user
    ) {
        return ResponseEntity.ok(campaignService.getDetail(id, user));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ORGANIZATION_MEMBER', 'ADMIN')")
    public ResponseEntity<Map<String, Object>> create(
            @AuthenticationPrincipal CivicUserPrincipal user,
            @RequestBody Map<String, Object> body
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("campaign", campaignService.createCampaign(user, body)));
    }

    @PostMapping("/{id}/register")
    public ResponseEntity<Map<String, String>> register(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user
    ) {
        campaignService.registerVolunteer(id, user);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "Registered for campaign successfully."));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<Map<String, String>> cancel(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user
    ) {
        campaignService.cancelRegistration(id, user);
        return ResponseEntity.ok(Map.of("message", "Campaign participation cancelled."));
    }

    @PostMapping("/{id}/attendance")
    public ResponseEntity<Map<String, String>> attendance(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user,
            @RequestBody Map<String, Object> body
    ) {
        campaignService.recordAttendance(id, user, body);
        return ResponseEntity.ok(Map.of("message", "Attendance and field evidence recorded."));
    }

    @PatchMapping("/{id}/metrics")
    @PreAuthorize("hasAnyRole('ORGANIZATION_MEMBER', 'ADMIN')")
    public ResponseEntity<Map<String, String>> metrics(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user,
            @RequestBody Map<String, Object> body
    ) {
        campaignService.updateMetrics(id, user, body);
        return ResponseEntity.ok(Map.of("message", "Campaign metrics updated."));
    }

    @PostMapping("/{id}/followups")
    @PreAuthorize("hasAnyRole('ORGANIZATION_MEMBER', 'VOLUNTEER', 'ADMIN')")
    public ResponseEntity<Map<String, String>> followups(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user,
            @RequestBody Map<String, Object> body
    ) {
        campaignService.recordFollowup(id, user, body);
        Object days = body.get("milestoneDays");
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", days + "-day follow-up recorded."));
    }
}
