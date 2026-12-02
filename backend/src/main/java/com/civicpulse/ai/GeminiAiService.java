package com.civicpulse.ai;

import com.civicpulse.common.AppSettingRepository;
import com.civicpulse.complaint.Complaint;
import com.civicpulse.complaint.ComplaintRepository;
import com.civicpulse.config.AppProperties;
import com.civicpulse.department.ComplaintCategory;
import com.civicpulse.department.ComplaintCategoryRepository;
import com.civicpulse.department.Department;
import com.civicpulse.department.DepartmentRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.genai.Client;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class GeminiAiService {

    private static final Logger log = LoggerFactory.getLogger(GeminiAiService.class);
    private static final Set<String> VALID_PRIORITIES = Set.of("LOW", "MEDIUM", "HIGH", "CRITICAL");
    private static final Set<String> VALID_ANIMAL_TYPES = Set.of(
            "INJURED", "SICK", "TRAPPED", "ABANDONED", "SHELTER_NEEDED", "OTHER"
    );

    public record AiStatus(boolean configured, boolean enabled) {}

    public record ComplaintClassification(
            String suggestedCategoryCode,
            String summary,
            String suggestedPriority,
            double confidence,
            String reasoning,
            String source
    ) {}

    public record AnimalClassification(
            String suggestedCaseType,
            String suggestedUrgency,
            String recommendedServiceType,
            String guidanceNote,
            String source
    ) {}

    public record DuplicateCandidate(
            Long id,
            String trackingId,
            String title,
            String status,
            String addressText,
            String similarityReason,
            double score
    ) {}

    public record CampaignDraft(String description, String equipmentSuggestions, String source) {}

    public record ImpactDraft(String summary, String verificationNote, String source) {}

    public record SimilarCaseItem(
            String trackingId,
            String title,
            String resolutionNotes,
            String departmentName,
            String relevanceReason
    ) {}

    private final AppProperties appProperties;
    private final AppSettingRepository settingRepository;
    private final ComplaintCategoryRepository categoryRepository;
    private final ComplaintRepository complaintRepository;
    private final DepartmentRepository departmentRepository;
    private final ObjectMapper objectMapper;
    private final ChatClient autoConfiguredChatClient;
    private volatile ChatClient cachedGeminiClient;
    private volatile String cachedApiKey;

    @Autowired
    public GeminiAiService(
            AppProperties appProperties,
            AppSettingRepository settingRepository,
            ComplaintCategoryRepository categoryRepository,
            ComplaintRepository complaintRepository,
            DepartmentRepository departmentRepository,
            ObjectMapper objectMapper,
            ObjectProvider<ChatClient.Builder> chatClientBuilderProvider
    ) {
        this.appProperties = appProperties;
        this.settingRepository = settingRepository;
        this.categoryRepository = categoryRepository;
        this.complaintRepository = complaintRepository;
        this.departmentRepository = departmentRepository;
        this.objectMapper = objectMapper;
        ChatClient.Builder builder = chatClientBuilderProvider != null ? chatClientBuilderProvider.getIfAvailable() : null;
        this.autoConfiguredChatClient = builder != null ? builder.build() : null;
    }

    public GeminiAiService(
            AppProperties appProperties,
            AppSettingRepository settingRepository,
            ComplaintCategoryRepository categoryRepository,
            ComplaintRepository complaintRepository,
            DepartmentRepository departmentRepository,
            ObjectMapper objectMapper
    ) {
        this(appProperties, settingRepository, categoryRepository, complaintRepository, departmentRepository, objectMapper, null);
    }

    public AiStatus getStatus() {
        String key = resolveApiKey();
        boolean configured = (key != null && !key.isBlank()) || autoConfiguredChatClient != null;
        boolean enabled = settingRepository.findById("ai_enabled")
                .map(s -> "true".equalsIgnoreCase(s.getSettingValue()))
                .orElse(appProperties.ai().enabledDefault());
        return new AiStatus(configured, enabled);
    }

    public ComplaintClassification classifyComplaint(String title, String description) {
        String cleanTitle = sanitize(title, 200);
        String cleanDesc = sanitize(description, 1500);
        List<ComplaintCategory> categories = categoryRepository.findByActiveTrueOrderByIdAsc();
        Set<String> validCodes = categories.stream().map(ComplaintCategory::getCode).collect(Collectors.toSet());

        AiStatus status = getStatus();
        if (status.enabled() && status.configured()) {
            try {
                String catList = categories.stream()
                        .map(c -> c.getCode() + ": " + c.getName() + " (" + c.getDescription() + ")")
                        .collect(Collectors.joining("\n"));

                String system = "You are a civic triage assistant. Return strictly JSON with keys: " +
                        "suggestedCategoryCode, summary, suggestedPriority (LOW|MEDIUM|HIGH|CRITICAL), confidence (0..1), reasoning. " +
                        "Never invent facts not in the report.";
                String userPrompt = "Classify this citizen civic infrastructure report using only the listed category codes.\nCategories:\n"
                        + catList + "\n\nTitle: " + cleanTitle + "\nDescription: " + cleanDesc;

                String jsonText = callGeminiJson(system, userPrompt);
                Map<String, Object> parsed = objectMapper.readValue(jsonText, new TypeReference<>() {});
                String code = String.valueOf(parsed.getOrDefault("suggestedCategoryCode", ""));
                if (validCodes.contains(code)) {
                    String prio = String.valueOf(parsed.getOrDefault("suggestedPriority", "MEDIUM")).toUpperCase();
                    if (!VALID_PRIORITIES.contains(prio)) prio = "MEDIUM";
                    double conf = parsed.get("confidence") instanceof Number n
                            ? Math.max(0.0, Math.min(1.0, n.doubleValue())) : 0.78;
                    return new ComplaintClassification(
                            code,
                            sanitize(String.valueOf(parsed.getOrDefault("summary", cleanTitle)), 240),
                            prio,
                            Math.round(conf * 100.0) / 100.0,
                            sanitize(String.valueOf(parsed.getOrDefault("reasoning", "Matched against category description.")), 300),
                            "SPRING_AI_GEMINI"
                    );
                }
            } catch (Exception ex) {
                log.warn("Spring AI Gemini complaint classification fallback triggered: {}", ex.getMessage());
            }
        }
        return fallbackClassifyComplaint(cleanTitle, cleanDesc);
    }

    public AnimalClassification classifyAnimalCase(String species, String description) {
        String cleanSpecies = sanitize(species, 80);
        String cleanDesc = sanitize(description, 1200);
        AiStatus status = getStatus();

        if (status.enabled() && status.configured()) {
            try {
                String system = "You assist animal rescue coordinators with intake triage ONLY. " +
                        "NEVER provide a veterinary medical diagnosis or prescribe treatment. " +
                        "Return strictly JSON with keys: suggestedCaseType (INJURED|SICK|TRAPPED|ABANDONED|SHELTER_NEEDED|OTHER), " +
                        "suggestedUrgency (LOW|MEDIUM|HIGH|CRITICAL), recommendedServiceType, guidanceNote.";
                String prompt = "Species: " + cleanSpecies + "\nSituation: " + cleanDesc;
                String jsonText = callGeminiJson(system, prompt);
                Map<String, Object> parsed = objectMapper.readValue(jsonText, new TypeReference<>() {});
                String type = String.valueOf(parsed.getOrDefault("suggestedCaseType", "OTHER")).toUpperCase();
                if (VALID_ANIMAL_TYPES.contains(type)) {
                    String urgency = String.valueOf(parsed.getOrDefault("suggestedUrgency", "MEDIUM")).toUpperCase();
                    if (!VALID_PRIORITIES.contains(urgency)) urgency = "MEDIUM";
                    String guidance = sanitize(String.valueOf(parsed.getOrDefault("guidanceNote", "")), 240)
                            + " (Note: AI triage is informational only and is not a veterinary diagnosis.)";
                    return new AnimalClassification(
                            type,
                            urgency,
                            sanitize(String.valueOf(parsed.getOrDefault("recommendedServiceType", "Verified Animal Rescue Dispatch")), 120),
                            guidance,
                            "SPRING_AI_GEMINI"
                    );
                }
            } catch (Exception ex) {
                log.warn("Spring AI Gemini AnimalCare fallback triggered: {}", ex.getMessage());
            }
        }

        String text = (cleanSpecies + " " + cleanDesc).toLowerCase();
        String caseType = "OTHER";
        String urgency = "MEDIUM";
        if (text.matches(".*(bleed|hit|car|limp|fracture|wound|injur).*")) {
            caseType = "INJURED";
            urgency = text.matches(".*(bleed|unconscious|traffic|road).*") ? "CRITICAL" : "HIGH";
        } else if (text.matches(".*(trap|stuck|drain|well|fence|roof|pipe).*")) {
            caseType = "TRAPPED";
            urgency = "HIGH";
        } else if (text.matches(".*(sick|weak|lethargic|fever|shiver).*")) {
            caseType = "SICK";
            urgency = "HIGH";
        } else if (text.matches(".*(abandon|box|left|puppy|kitten|stray).*")) {
            caseType = "ABANDONED";
        } else if (text.matches(".*(shelter|cold|rain|flood).*")) {
            caseType = "SHELTER_NEEDED";
        }
        return new AnimalClassification(
                caseType,
                urgency,
                "Verified Animal Welfare & Rescue Team",
                "Keep a calm distance, avoid unsafe handling, and wait for a verified organization to accept dispatch. (Not a veterinary diagnosis.)",
                "RULE_FALLBACK"
        );
    }

    public Map<String, Object> findDuplicateComplaints(Long categoryId, String title, String description, double lat, double lng) {
        List<Complaint> candidates = complaintRepository.findNearbyOpenCandidates(categoryId, lat, lng)
                .stream().limit(6).toList();
        if (candidates.isEmpty()) {
            return Map.of("potentialDuplicates", List.of(), "source", "RULE_FALLBACK");
        }

        Set<String> newTokens = Arrays.stream((title + " " + description).toLowerCase().split("\\W+"))
                .filter(w -> w.length() > 3)
                .collect(Collectors.toSet());

        List<DuplicateCandidate> scored = new ArrayList<>();
        for (Complaint c : candidates) {
            long overlap = Arrays.stream((c.getTitle() + " " + c.getDescription()).toLowerCase().split("\\W+"))
                    .filter(w -> w.length() > 3 && newTokens.contains(w))
                    .count();
            double score = Math.min(0.95, 0.55 + overlap * 0.08);
            if (score >= 0.60) {
                scored.add(new DuplicateCandidate(
                        c.getId(), c.getTrackingId(), c.getTitle(), c.getStatus().name(),
                        c.getAddressText(), "Same category within nearby radius (" + overlap + " matching terms).", score
                ));
            }
        }
        return Map.of("potentialDuplicates", scored, "source", "RULE_FALLBACK");
    }

    public CampaignDraft draftCampaignDescription(String title, String campaignType, String locationName, String goals) {
        String cleanTitle = sanitize(title, 180);
        String cleanLoc = sanitize(locationName, 160);
        String cleanGoals = sanitize(goals, 800);

        AiStatus status = getStatus();
        if (status.enabled() && status.configured()) {
            try {
                String system = "Write clear, grounded civic prose without exaggeration. Return strictly JSON with keys: description, equipmentSuggestions.";
                String prompt = "Title: " + cleanTitle + "\nType: " + campaignType + "\nLocation: " + cleanLoc + "\nGoals: " + cleanGoals;
                String jsonText = callGeminiJson(system, prompt);
                Map<String, Object> parsed = objectMapper.readValue(jsonText, new TypeReference<>() {});
                if (parsed.get("description") instanceof String d && !d.isBlank()) {
                    return new CampaignDraft(
                            sanitize(d, 1000),
                            sanitize(String.valueOf(parsed.getOrDefault("equipmentSuggestions", "Reusable work gloves, water bottle, sturdy shoes")), 300),
                            "SPRING_AI_GEMINI"
                    );
                }
            } catch (Exception ex) {
                log.warn("Spring AI Gemini campaign draft fallback: {}", ex.getMessage());
            }
        }

        return new CampaignDraft(
                cleanTitle + " takes place at " + cleanLoc + ". Volunteers will coordinate on site to address "
                        + (cleanGoals.isBlank() ? "scheduled restoration and cleanup tasks" : cleanGoals)
                        + " with local organizers and safety briefings provided before start.",
                "Heavy-duty gloves, reusable water bottle, sun protection, and closed-toe shoes.",
                "RULE_FALLBACK"
        );
    }

    public ImpactDraft draftImpactSummary(
            String campaignTitle, int volunteersCount, double wasteKg, int treesPlanted, Double survivalPct, String evidenceNotes
    ) {
        String cleanTitle = sanitize(campaignTitle, 180);
        String cleanNotes = sanitize(evidenceNotes, 900);

        AiStatus status = getStatus();
        if (status.enabled() && status.configured()) {
            try {
                String system = "STRICT RULE: Never invent statistics or achievements not explicitly given. Return strictly JSON with keys: summary, verificationNote.";
                String prompt = String.format(
                        "Campaign: %s\nVolunteers: %d\nWaste (kg): %.1f\nTrees: %d\nSurvival %%: %s\nNotes: %s",
                        cleanTitle, volunteersCount, wasteKg, treesPlanted, survivalPct != null ? survivalPct : "Not measured", cleanNotes
                );
                String jsonText = callGeminiJson(system, prompt);
                Map<String, Object> parsed = objectMapper.readValue(jsonText, new TypeReference<>() {});
                if (parsed.get("summary") instanceof String s && !s.isBlank()) {
                    return new ImpactDraft(
                            sanitize(s, 900),
                            sanitize(String.valueOf(parsed.getOrDefault("verificationNote", "Generated strictly from recorded logs.")), 240),
                            "SPRING_AI_GEMINI"
                    );
                }
            } catch (Exception ex) {
                log.warn("Spring AI Gemini impact draft fallback: {}", ex.getMessage());
            }
        }

        String summary = "Across " + cleanTitle + ", " + volunteersCount + " participating volunteers recorded "
                + wasteKg + " kg of waste removed and " + treesPlanted + " trees planted."
                + (survivalPct != null ? " Follow-up monitoring recorded " + survivalPct + "% sapling survival." : "")
                + " Field notes: " + (cleanNotes.isBlank() ? "Standard post-activity log submitted." : cleanNotes);

        return new ImpactDraft(
                summary,
                "Drafted deterministically from recorded campaign measurements; requires moderator review before verification badge.",
                "RULE_FALLBACK"
        );
    }

    public Map<String, Object> findSimilarHistoricalCases(Long complaintId) {
        Complaint target = complaintRepository.findById(complaintId).orElse(null);
        if (target == null) {
            return Map.of("similarCases", List.of(), "source", "RULE_FALLBACK");
        }
        List<Complaint> resolved = complaintRepository.findResolvedPrecedents(target.getCategoryId(), target.getId())
                .stream().limit(3).toList();
        Map<Long, String> deptNames = departmentRepository.findAll().stream()
                .collect(Collectors.toMap(Department::getId, Department::getName));

        List<SimilarCaseItem> items = resolved.stream().map(h -> new SimilarCaseItem(
                h.getTrackingId(),
                h.getTitle(),
                h.getResolutionNotes(),
                h.getDepartmentId() != null ? deptNames.getOrDefault(h.getDepartmentId(), "Department") : "General",
                "Resolved case in the same infrastructure category."
        )).toList();

        return Map.of("similarCases", items, "source", "RULE_FALLBACK");
    }

    private ComplaintClassification fallbackClassifyComplaint(String title, String description) {
        String text = (title + " " + description).toLowerCase();
        String code = "OTHER_INFRA";
        String priority = "MEDIUM";
        String reasoning = "Deterministic keyword triage fallback (AI unavailable or disabled).";

        if (text.matches(".*(pothole|crater|asphalt|sinkhole).*")) {
            code = "POTHOLES";
            priority = text.matches(".*(deep|accident|injury|highway|busy).*") ? "HIGH" : "MEDIUM";
            reasoning = "Keywords matched road surface pothole pattern.";
        } else if (text.matches(".*(water|pipe|leak|burst|main|flooding).*")) {
            code = "WATER_LEAKAGE";
            priority = text.matches(".*(burst|gushing|main|flood).*") ? "CRITICAL" : "HIGH";
            reasoning = "Keywords matched municipal water supply leakage.";
        } else if (text.matches(".*(drain|sewer|culvert|stormwater|manhole|clog).*")) {
            code = "BLOCKED_DRAINS";
            priority = text.matches(".*(overflow|manhole|open|rain).*") ? "HIGH" : "MEDIUM";
            reasoning = "Keywords matched stormwater or drainage blockage.";
        } else if (text.matches(".*(streetlight|lamp|dark|flicker|pole|lighting).*")) {
            code = "BROKEN_STREETLIGHTS";
            priority = text.matches(".*(intersection|school|crossing|dark).*") ? "HIGH" : "MEDIUM";
            reasoning = "Keywords matched public street lighting issue.";
        } else if (text.matches(".*(garbage|trash|waste|dump|bin|litter).*")) {
            code = "GARBAGE_ACCUMULATION";
            priority = text.matches(".*(rotting|overflow|days|blocked).*") ? "HIGH" : "MEDIUM";
            reasoning = "Keywords matched solid waste accumulation.";
        } else if (text.matches(".*(wheelchair|ramp|braille|tactile|accessibility|curb cut).*")) {
            code = "ACCESSIBILITY_BARRIERS";
            priority = "HIGH";
            reasoning = "Keywords matched public accessibility barrier.";
        } else if (text.matches(".*(toilet|restroom|sanitation|hygiene|sewage).*")) {
            code = "PUBLIC_SANITATION";
            priority = "HIGH";
            reasoning = "Keywords matched public sanitation concern.";
        } else if (text.matches(".*(road|pavement|sidewalk|curb|crack).*")) {
            code = "DAMAGED_ROADS";
            reasoning = "Keywords matched road or pavement damage.";
        }

        return new ComplaintClassification(
                code,
                title.length() > 140 ? title.substring(0, 140) : title,
                priority,
                0.72,
                reasoning,
                "RULE_FALLBACK"
        );
    }

    private String callGeminiJson(String systemInstruction, String userPrompt) {
        ChatClient client = resolveChatClient();
        String model = appProperties.ai().model() != null && !appProperties.ai().model().isBlank()
                ? appProperties.ai().model() : "gemini-2.5-flash";

        GoogleGenAiChatOptions options = GoogleGenAiChatOptions.builder()
                .model(model)
                .responseMimeType("application/json")
                .build();

        String raw = client.prompt()
                .system(systemInstruction)
                .user(userPrompt)
                .options(options)
                .call()
                .content();

        return stripJsonFences(raw);
    }

    private ChatClient resolveChatClient() {
        if (autoConfiguredChatClient != null) {
            return autoConfiguredChatClient;
        }
        String apiKey = resolveApiKey();
        if (cachedGeminiClient != null && Objects.equals(apiKey, cachedApiKey)) {
            return cachedGeminiClient;
        }
        synchronized (this) {
            if (cachedGeminiClient != null && Objects.equals(apiKey, cachedApiKey)) {
                return cachedGeminiClient;
            }
            String model = appProperties.ai().model() != null && !appProperties.ai().model().isBlank()
                    ? appProperties.ai().model() : "gemini-2.5-flash";
            Client genAiClient = Client.builder().apiKey(apiKey).build();
            GoogleGenAiChatOptions defaultOpts = GoogleGenAiChatOptions.builder()
                    .model(model)
                    .responseMimeType("application/json")
                    .build();
            GoogleGenAiChatModel chatModel = GoogleGenAiChatModel.builder()
                    .genAiClient(genAiClient)
                    .defaultOptions(defaultOpts)
                    .build();
            cachedGeminiClient = ChatClient.builder(chatModel).build();
            cachedApiKey = apiKey;
            return cachedGeminiClient;
        }
    }

    private String stripJsonFences(String raw) {
        if (raw == null || raw.isBlank()) return "{}";
        String trimmed = raw.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            if (firstNewline > 0) {
                trimmed = trimmed.substring(firstNewline + 1);
            }
            if (trimmed.endsWith("```")) {
                trimmed = trimmed.substring(0, trimmed.length() - 3);
            }
        }
        return trimmed.trim();
    }

    private String resolveApiKey() {
        String env = System.getenv("GEMINI_API_KEY");
        if (env != null && !env.isBlank()) return env.trim();
        return appProperties.ai().geminiApiKey() != null ? appProperties.ai().geminiApiKey().trim() : "";
    }

    private String sanitize(String input, int maxLen) {
        if (input == null) return "";
        String cleaned = input.replaceAll("\\s+", " ").trim();
        return cleaned.length() > maxLen ? cleaned.substring(0, maxLen) : cleaned;
    }
}
