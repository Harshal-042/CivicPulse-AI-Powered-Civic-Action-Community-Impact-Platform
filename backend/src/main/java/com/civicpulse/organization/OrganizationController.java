package com.civicpulse.organization;

import com.civicpulse.common.ApiException;
import com.civicpulse.security.CivicUserPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/organizations")
public class OrganizationController {

    private final OrganizationService organizationService;

    public OrganizationController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> list() {
        return ResponseEntity.ok(Map.of("organizations", organizationService.listAll()));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('ORGANIZATION_MEMBER', 'ADMIN')")
    public ResponseEntity<Map<String, Object>> mine(@AuthenticationPrincipal CivicUserPrincipal user) {
        return ResponseEntity.ok(organizationService.getMine(user));
    }

    @GetMapping("/{id}/members")
    @PreAuthorize("hasAnyRole('ORGANIZATION_MEMBER', 'ADMIN')")
    public ResponseEntity<Map<String, Object>> members(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user
    ) {
        return ResponseEntity.ok(Map.of("members", organizationService.listMembers(id, user)));
    }

    @GetMapping("/{id}/documents")
    @PreAuthorize("hasAnyRole('ORGANIZATION_MEMBER', 'ADMIN')")
    public ResponseEntity<Map<String, Object>> documents(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user
    ) {
        return ResponseEntity.ok(Map.of("documents", organizationService.listDocuments(id, user)));
    }

    @PatchMapping("/{id}/profile")
    @PreAuthorize("hasAnyRole('ORGANIZATION_MEMBER', 'ADMIN')")
    public ResponseEntity<Map<String, Object>> updateProfile(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user,
            @RequestBody Map<String, Object> body
    ) {
        Organization updated = organizationService.updateProfile(id, user, body);
        return ResponseEntity.ok(Map.of("organization", updated));
    }

    @PostMapping("/{id}/documents")
    @PreAuthorize("hasAnyRole('ORGANIZATION_MEMBER', 'ADMIN')")
    public ResponseEntity<Map<String, String>> attachDocument(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user,
            @RequestBody Map<String, String> body
    ) {
        String title = body.get("documentTitle");
        String fileName = body.get("fileName");
        if (title == null || title.isBlank() || fileName == null || fileName.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Document title and uploaded file are required.");
        }
        organizationService.attachDocument(id, user, title, fileName, body.get("originalName"));
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "Verification document attached."));
    }

    @PatchMapping("/{id}/verify")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> verify(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal admin,
            @RequestBody Map<String, String> body
    ) {
        VerificationStatus status;
        try {
            status = VerificationStatus.valueOf(String.valueOf(body.get("verificationStatus")));
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid verification status.");
        }
        organizationService.verifyOrganization(id, admin, status, body.get("verificationNotes"));
        return ResponseEntity.ok(Map.of("message", "Organization marked " + status.name() + "."));
    }
}
