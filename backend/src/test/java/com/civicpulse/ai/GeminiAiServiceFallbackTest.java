package com.civicpulse.ai;

import com.civicpulse.common.AppSettingRepository;
import com.civicpulse.complaint.Complaint;
import com.civicpulse.complaint.ComplaintRepository;
import com.civicpulse.complaint.ComplaintStatus;
import com.civicpulse.config.AppProperties;
import com.civicpulse.department.ComplaintCategory;
import com.civicpulse.department.ComplaintCategoryRepository;
import com.civicpulse.department.DepartmentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class GeminiAiServiceFallbackTest {

    private ComplaintRepository complaintRepository;
    private GeminiAiService aiService;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties(
                new AppProperties.JwtProperties("test-secret-01234567890123456789012345", 3600000L),
                new AppProperties.CorsProperties(List.of("http://localhost:4200")),
                new AppProperties.UploadProperties("./target/test-uploads", 5_242_880L),
                new AppProperties.AiProperties(true, "", "gemini-2.5-flash", 5000)
        );
        AppSettingRepository settingRepo = mock(AppSettingRepository.class);
        when(settingRepo.findById("ai_enabled")).thenReturn(Optional.empty());

        ComplaintCategoryRepository catRepo = mock(ComplaintCategoryRepository.class);
        when(catRepo.findByActiveTrueOrderByIdAsc()).thenReturn(List.of(new ComplaintCategory()));

        complaintRepository = mock(ComplaintRepository.class);
        aiService = new GeminiAiService(
                props, settingRepo, catRepo, complaintRepository,
                mock(DepartmentRepository.class), new ObjectMapper()
        );
    }

    @Test
    void classifiesPotholeAndWaterBurstUsingDeterministicFallback() {
        GeminiAiService.ComplaintClassification pothole = aiService.classifyComplaint(
                "Deep pothole on busy highway", "Large asphalt crater causing sudden braking."
        );
        assertThat(pothole.source()).isEqualTo("RULE_FALLBACK");
        assertThat(pothole.suggestedCategoryCode()).isEqualTo("POTHOLES");
        assertThat(pothole.suggestedPriority()).isEqualTo("HIGH");

        GeminiAiService.ComplaintClassification water = aiService.classifyComplaint(
                "Burst water main flooding", "Gushing water pipe leak on Yeola Station Road."
        );
        assertThat(water.suggestedCategoryCode()).isEqualTo("WATER_LEAKAGE");
        assertThat(water.suggestedPriority()).isEqualTo("CRITICAL");
    }

    @Test
    void animalCareGuidanceExplicitlyDisclaimsVeterinaryDiagnosis() {
        GeminiAiService.AnimalClassification result = aiService.classifyAnimalCase(
                "Dog", "Stray dog bleeding near traffic intersection"
        );
        assertThat(result.source()).isEqualTo("RULE_FALLBACK");
        assertThat(result.suggestedCaseType()).isEqualTo("INJURED");
        assertThat(result.suggestedUrgency()).isEqualTo("CRITICAL");
        assertThat(result.guidanceNote()).containsIgnoringCase("Not a veterinary diagnosis");
    }

    @Test
    void duplicateDetectionScoresNearbyTextOverlap() {
        Complaint existing = new Complaint();
        ReflectionTestUtils.setField(existing, "id", 12L);
        existing.setTrackingId("CP-2026-00142");
        existing.setTitle("Deep pothole near Fergusson College crosswalk");
        existing.setDescription("Asphalt crater on FC Road near college crossing");
        existing.setAddressText("FC Road, Shivajinagar, Pune");
        existing.setStatus(ComplaintStatus.IN_PROGRESS);

        when(complaintRepository.findNearbyOpenCandidates(1L, 18.5229, 73.8414)).thenReturn(List.of(existing));

        Map<String, Object> dup = aiService.findDuplicateComplaints(
                1L, "Large pothole on FC Road crosswalk", "Asphalt crater near college crossing", 18.5229, 73.8414
        );
        @SuppressWarnings("unchecked")
        List<GeminiAiService.DuplicateCandidate> list = (List<GeminiAiService.DuplicateCandidate>) dup.get("potentialDuplicates");
        assertThat(list).hasSize(1);
        assertThat(list.get(0).trackingId()).isEqualTo("CP-2026-00142");
    }
}
