package com.civicpulse.impact;

import com.civicpulse.audit.AuditService;
import com.civicpulse.common.ApiException;
import com.civicpulse.organization.Organization;
import com.civicpulse.organization.OrganizationRepository;
import com.civicpulse.organization.VerificationStatus;
import com.civicpulse.security.CivicUserPrincipal;
import com.civicpulse.security.UserRole;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/impact")
public class ImpactController {

    private final ImpactStoryRepository storyRepository;
    private final OrganizationRepository organizationRepository;
    private final AuditService auditService;

    public ImpactController(
            ImpactStoryRepository storyRepository,
            OrganizationRepository organizationRepository,
            AuditService auditService
    ) {
        this.storyRepository = storyRepository;
        this.organizationRepository = organizationRepository;
        this.auditService = auditService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> list() {
        return ResponseEntity.ok(Map.of("stories", storyRepository.findAllByOrderByCreatedAtDesc()));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ORGANIZATION_MEMBER', 'SUPERVISOR', 'ADMIN')")
    public ResponseEntity<Map<String, Object>> create(
            @AuthenticationPrincipal CivicUserPrincipal user,
            @RequestBody Map<String, Object> body
    ) {
        if (user.getRole() == UserRole.ORGANIZATION_MEMBER) {
            if (user.getOrganizationId() == null) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Organization membership is required to submit impact stories.");
            }
            Organization org = organizationRepository.findById(user.getOrganizationId())
                    .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Organization not found."));
            if (org.getVerificationStatus() != VerificationStatus.VERIFIED) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Only verified organizations can publish impact stories.");
            }
        }
        String title = String.valueOf(body.getOrDefault("title", "")).trim();
        String summary = String.valueOf(body.getOrDefault("summary", "")).trim();
        String narrative = String.valueOf(body.getOrDefault("fullNarrative", "")).trim();
        String loc = String.valueOf(body.getOrDefault("locationLabel", "")).trim();
        if (title.isEmpty() || summary.isEmpty() || narrative.isEmpty() || loc.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Title, summary, narrative, and location label are required.");
        }

        String requestedClass = String.valueOf(body.getOrDefault("dataClassification", "SELF_REPORTED"));
        String classification = "VERIFIED".equals(requestedClass) && user.getRole() == UserRole.ADMIN
                ? "VERIFIED" : ("DEMO".equals(requestedClass) ? "DEMO" : "SELF_REPORTED");
        String modStatus = user.getRole() == UserRole.ADMIN ? "PUBLISHED" : "PENDING";

        ImpactStory s = new ImpactStory();
        s.setTitle(title);
        s.setCategory(String.valueOf(body.getOrDefault("category", "Community Impact")));
        s.setSummary(summary);
        s.setFullNarrative(narrative);
        s.setLocationLabel(loc);
        s.setLatitude(body.get("latitude") instanceof Number n ? n.doubleValue() : 18.5204);
        s.setLongitude(body.get("longitude") instanceof Number n ? n.doubleValue() : 73.8567);
        s.setTimelineLabel(String.valueOf(body.getOrDefault("timelineLabel", "2026")));
        s.setVolunteersCount(body.get("volunteersCount") instanceof Number n ? n.intValue() : 0);
        s.setWasteCollectedKg(body.get("wasteCollectedKg") instanceof Number n ? n.doubleValue() : 0.0);
        s.setTreesPlanted(body.get("treesPlanted") instanceof Number n ? n.intValue() : 0);
        if (body.get("treeSurvivalPct") instanceof Number n) s.setTreeSurvivalPct(n.doubleValue());
        s.setDataClassification(classification);
        s.setModerationStatus(modStatus);
        s.setBeforeImage(body.get("beforeImage") instanceof String bi && !bi.isBlank()
                ? bi : "/assets/images/india_river_cleanup_drive.jpg");
        s.setAfterImage(body.get("afterImage") instanceof String ai && !ai.isBlank()
                ? ai : "/assets/images/india_hero_pune_riverfront.jpg");
        if (body.get("campaignId") instanceof Number cn) s.setCampaignId(cn.longValue());
        s.setSubmittedBy(user.getId());

        ImpactStory saved = storyRepository.save(s);
        auditService.record(user, "IMPACT_STORY_SUBMITTED", "impact_story", saved.getId(), title + " (" + modStatus + ")");
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", saved.getId(), "moderationStatus", modStatus));
    }

    @PatchMapping("/{id}/moderate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> moderate(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal admin,
            @RequestBody Map<String, String> body
    ) {
        String modStatus = String.valueOf(body.get("moderationStatus"));
        if (!Set.of("PENDING", "PUBLISHED", "ARCHIVED").contains(modStatus)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid moderation status.");
        }
        ImpactStory s = storyRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Impact story not found."));
        s.setModerationStatus(modStatus);
        String cls = body.get("dataClassification");
        if (cls != null && Set.of("VERIFIED", "SELF_REPORTED", "DEMO").contains(cls)) {
            s.setDataClassification(cls);
        }
        storyRepository.save(s);
        auditService.record(admin, "IMPACT_STORY_" + modStatus, "impact_story", id, "Classification: " + s.getDataClassification());
        return ResponseEntity.ok(Map.of("message", "Impact story moderation updated."));
    }
}
