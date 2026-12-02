package com.civicpulse.ai;

import com.civicpulse.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final GeminiAiService aiService;

    public AiController(GeminiAiService aiService) {
        this.aiService = aiService;
    }

    @GetMapping("/status")
    public ResponseEntity<GeminiAiService.AiStatus> status() {
        return ResponseEntity.ok(aiService.getStatus());
    }

    @PostMapping("/classify-complaint")
    public ResponseEntity<GeminiAiService.ComplaintClassification> classifyComplaint(@RequestBody Map<String, String> body) {
        String title = body.getOrDefault("title", "").trim();
        if (title.length() < 4) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please enter a short issue title before requesting AI triage.");
        }
        return ResponseEntity.ok(aiService.classifyComplaint(title, body.getOrDefault("description", "")));
    }

    @PostMapping("/classify-animal")
    public ResponseEntity<GeminiAiService.AnimalClassification> classifyAnimal(@RequestBody Map<String, String> body) {
        String species = body.getOrDefault("species", "").trim();
        String description = body.getOrDefault("description", "").trim();
        if (species.isEmpty() || description.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Species and situation description are required.");
        }
        return ResponseEntity.ok(aiService.classifyAnimalCase(species, description));
    }

    @PostMapping("/draft-campaign")
    @PreAuthorize("hasAnyRole('ORGANIZATION_MEMBER', 'ADMIN')")
    public ResponseEntity<GeminiAiService.CampaignDraft> draftCampaign(@RequestBody Map<String, String> body) {
        String title = body.getOrDefault("title", "").trim();
        String locationName = body.getOrDefault("locationName", "").trim();
        if (title.isEmpty() || locationName.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Campaign title and location are required.");
        }
        return ResponseEntity.ok(aiService.draftCampaignDescription(
                title,
                body.getOrDefault("campaignType", "RIVER_CLEANUP"),
                locationName,
                body.getOrDefault("goals", "")
        ));
    }

    @PostMapping("/draft-impact")
    @PreAuthorize("hasAnyRole('ORGANIZATION_MEMBER', 'SUPERVISOR', 'ADMIN')")
    public ResponseEntity<GeminiAiService.ImpactDraft> draftImpact(@RequestBody Map<String, Object> body) {
        String campaignTitle = String.valueOf(body.getOrDefault("campaignTitle", "")).trim();
        if (campaignTitle.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Campaign title is required.");
        }
        int volunteers = body.get("volunteersCount") instanceof Number n ? n.intValue() : 0;
        double wasteKg = body.get("wasteCollectedKg") instanceof Number n ? n.doubleValue() : 0.0;
        int trees = body.get("treesPlanted") instanceof Number n ? n.intValue() : 0;
        Double survival = body.get("survivalPct") instanceof Number n ? n.doubleValue() : null;
        String notes = String.valueOf(body.getOrDefault("evidenceNotes", ""));
        return ResponseEntity.ok(aiService.draftImpactSummary(campaignTitle, volunteers, wasteKg, trees, survival, notes));
    }
}
