package com.civicpulse.animalcare;

import com.civicpulse.security.CivicUserPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/animalcare")
public class AnimalCareController {

    private final AnimalCareService animalCareService;

    public AnimalCareController(AnimalCareService animalCareService) {
        this.animalCareService = animalCareService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> list(@AuthenticationPrincipal CivicUserPrincipal user) {
        return ResponseEntity.ok(Map.of("cases", animalCareService.listForUser(user)));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> submit(
            @AuthenticationPrincipal CivicUserPrincipal user,
            @RequestBody Map<String, Object> body
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(animalCareService.submitReport(user, body));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> detail(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user
    ) {
        return ResponseEntity.ok(animalCareService.getDetail(id, user));
    }

    @PostMapping("/{id}/accept")
    @PreAuthorize("hasAnyRole('ORGANIZATION_MEMBER', 'ADMIN')")
    public ResponseEntity<Map<String, String>> accept(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user,
            @RequestBody(required = false) Map<String, String> body
    ) {
        animalCareService.acceptCase(id, user, body != null ? body.get("responderName") : null);
        return ResponseEntity.ok(Map.of("message", "Rescue case accepted and assigned to your organization."));
    }

    @PostMapping("/{id}/decline")
    @PreAuthorize("hasAnyRole('ORGANIZATION_MEMBER', 'ADMIN')")
    public ResponseEntity<Map<String, String>> decline(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user,
            @RequestBody Map<String, String> body
    ) {
        animalCareService.declineCase(id, user, body.get("reason"));
        return ResponseEntity.ok(Map.of("message", "Rescue request declined with reason logged."));
    }

    @PatchMapping("/{id}/progress")
    @PreAuthorize("hasAnyRole('ORGANIZATION_MEMBER', 'ADMIN')")
    public ResponseEntity<Map<String, String>> progress(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user,
            @RequestBody Map<String, String> body
    ) {
        animalCareService.updateProgress(id, user, body);
        return ResponseEntity.ok(Map.of("message", "Rescue progress updated."));
    }
}
