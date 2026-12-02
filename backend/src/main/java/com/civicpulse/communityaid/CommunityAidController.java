package com.civicpulse.communityaid;

import com.civicpulse.security.CivicUserPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/communityaid")
public class CommunityAidController {

    private final CommunityAidService communityAidService;

    public CommunityAidController(CommunityAidService communityAidService) {
        this.communityAidService = communityAidService;
    }

    @GetMapping("/requests")
    public ResponseEntity<Map<String, Object>> list() {
        return ResponseEntity.ok(communityAidService.listAll());
    }

    @PostMapping("/requests")
    @PreAuthorize("hasAnyRole('ORGANIZATION_MEMBER', 'ADMIN')")
    public ResponseEntity<Map<String, Object>> createRequest(
            @AuthenticationPrincipal CivicUserPrincipal user,
            @RequestBody Map<String, String> body
    ) {
        Long id = communityAidService.createRequest(user, body);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", id, "message", "Non-cash resource request published."
        ));
    }

    @PostMapping("/offers")
    public ResponseEntity<Map<String, Object>> createOffer(
            @AuthenticationPrincipal CivicUserPrincipal user,
            @RequestBody Map<String, String> body
    ) {
        Long id = communityAidService.createOffer(user, body);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", id, "message", "Community support offer posted."
        ));
    }

    @PostMapping("/fulfillments")
    public ResponseEntity<Map<String, String>> commit(
            @AuthenticationPrincipal CivicUserPrincipal user,
            @RequestBody Map<String, Object> body
    ) {
        communityAidService.commitFulfillment(user, body);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "CommunityAid commitment recorded."));
    }

    @PatchMapping("/fulfillments/{id}")
    @PreAuthorize("hasAnyRole('ORGANIZATION_MEMBER', 'ADMIN')")
    public ResponseEntity<Map<String, String>> updateHandover(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user,
            @RequestBody Map<String, String> body
    ) {
        String status = String.valueOf(body.get("handoverStatus"));
        communityAidService.updateHandover(id, user, status, body.get("handoverNote"));
        return ResponseEntity.ok(Map.of("message", "Fulfillment updated to " + status + "."));
    }
}
