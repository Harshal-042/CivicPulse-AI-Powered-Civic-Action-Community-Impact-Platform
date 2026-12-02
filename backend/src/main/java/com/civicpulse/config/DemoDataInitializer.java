package com.civicpulse.config;

import com.civicpulse.animalcare.*;
import com.civicpulse.audit.AuditService;
import com.civicpulse.campaign.*;
import com.civicpulse.communityaid.*;
import com.civicpulse.complaint.*;
import com.civicpulse.department.*;
import com.civicpulse.impact.ImpactStory;
import com.civicpulse.impact.ImpactStoryRepository;
import com.civicpulse.notification.NotificationService;
import com.civicpulse.organization.*;
import com.civicpulse.routing.RoutingHistory;
import com.civicpulse.routing.RoutingHistoryRepository;
import com.civicpulse.security.UserRole;
import com.civicpulse.user.User;
import com.civicpulse.user.UserRepository;
import com.civicpulse.volunteer.RegistrationStatus;
import com.civicpulse.volunteer.VolunteerRegistration;
import com.civicpulse.volunteer.VolunteerRegistrationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(name = "civicpulse.seed.enabled", havingValue = "true", matchIfMissing = false)
public class DemoDataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final JurisdictionRepository jurisdictionRepository;
    private final ComplaintCategoryRepository categoryRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationDocumentRepository documentRepository;
    private final ComplaintRepository complaintRepository;
    private final StatusHistoryRepository statusHistoryRepository;
    private final AssignmentHistoryRepository assignmentHistoryRepository;
    private final RoutingHistoryRepository routingHistoryRepository;
    private final FeedbackRepository feedbackRepository;
    private final AnimalCaseRepository animalCaseRepository;
    private final AnimalCaseUpdateRepository animalCaseUpdateRepository;
    private final CampaignRepository campaignRepository;
    private final VolunteerRegistrationRepository registrationRepository;
    private final CampaignFollowupRepository followupRepository;
    private final ResourceRequestRepository resourceRequestRepository;
    private final ResourceOfferRepository resourceOfferRepository;
    private final ResourceFulfillmentRepository resourceFulfillmentRepository;
    private final ImpactStoryRepository impactStoryRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final PasswordEncoder passwordEncoder;
    private final String demoPassword;

    public DemoDataInitializer(
            UserRepository userRepository,
            DepartmentRepository departmentRepository,
            JurisdictionRepository jurisdictionRepository,
            ComplaintCategoryRepository categoryRepository,
            OrganizationRepository organizationRepository,
            OrganizationDocumentRepository documentRepository,
            ComplaintRepository complaintRepository,
            StatusHistoryRepository statusHistoryRepository,
            AssignmentHistoryRepository assignmentHistoryRepository,
            RoutingHistoryRepository routingHistoryRepository,
            FeedbackRepository feedbackRepository,
            AnimalCaseRepository animalCaseRepository,
            AnimalCaseUpdateRepository animalCaseUpdateRepository,
            CampaignRepository campaignRepository,
            VolunteerRegistrationRepository registrationRepository,
            CampaignFollowupRepository followupRepository,
            ResourceRequestRepository resourceRequestRepository,
            ResourceOfferRepository resourceOfferRepository,
            ResourceFulfillmentRepository resourceFulfillmentRepository,
            ImpactStoryRepository impactStoryRepository,
            NotificationService notificationService,
            AuditService auditService,
            PasswordEncoder passwordEncoder,
            @Value("${civicpulse.seed.demo-password:CivicPulse2026!}") String demoPassword
    ) {
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.jurisdictionRepository = jurisdictionRepository;
        this.categoryRepository = categoryRepository;
        this.organizationRepository = organizationRepository;
        this.documentRepository = documentRepository;
        this.complaintRepository = complaintRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.assignmentHistoryRepository = assignmentHistoryRepository;
        this.routingHistoryRepository = routingHistoryRepository;
        this.feedbackRepository = feedbackRepository;
        this.animalCaseRepository = animalCaseRepository;
        this.animalCaseUpdateRepository = animalCaseUpdateRepository;
        this.campaignRepository = campaignRepository;
        this.registrationRepository = registrationRepository;
        this.followupRepository = followupRepository;
        this.resourceRequestRepository = resourceRequestRepository;
        this.resourceOfferRepository = resourceOfferRepository;
        this.resourceFulfillmentRepository = resourceFulfillmentRepository;
        this.impactStoryRepository = impactStoryRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.passwordEncoder = passwordEncoder;
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        Map<String, Long> depts = departmentRepository.findAll().stream()
                .collect(Collectors.toMap(Department::getCode, Department::getId));
        Map<String, Long> wards = jurisdictionRepository.findAll().stream()
                .collect(Collectors.toMap(Jurisdiction::getCode, Jurisdiction::getId));
        Map<String, Long> cats = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(ComplaintCategory::getCode, ComplaintCategory::getId));
        Map<String, Long> orgs = organizationRepository.findAll().stream()
                .collect(Collectors.toMap(Organization::getRegistrationNumber, Organization::getId));

        if (depts.isEmpty() || wards.isEmpty() || cats.isEmpty() || orgs.isEmpty()) {
            return;
        }

        String demoHash = passwordEncoder.encode(demoPassword);
        Long deptRoads = depts.get("ROADS");
        Long deptWater = depts.get("WATER");
        Long deptSanitation = depts.get("SANITATION");
        Long deptElectrical = depts.get("ELECTRICAL");
        Long deptDrainage = depts.get("DRAINAGE");
        Long deptAccess = depts.get("ACCESSIBILITY");

        Long orgPaws = orgs.get("NGO-MH-AC-2024-108");
        Long orgRiver = orgs.get("NGO-MH-ENV-2023-412");
        Long orgForest = orgs.get("NGO-MH-ENV-2025-089");
        Long orgPending = orgs.get("NGO-MH-AID-2026-019");

        Long wPune = wards.get("WARD-1");
        Long wMumbai = wards.get("WARD-2");
        Long wNashik = wards.get("WARD-3");
        Long wYeola = wards.get("WARD-4");
        Long wNagpur = wards.get("WARD-5");
        Long wSambhajinagar = wards.get("WARD-6");

        User citizen = createUser(
                "Aarav Deshmukh", "citizen@civicpulse.demo", demoHash, "+91 98220 41580",
                UserRole.CITIZEN, null, null, "WARD-1",
                "Pune resident and daily bicycle commuter in Shivajinagar (Demo Account)."
        );
        User volunteer = createUser(
                "Riya Kulkarni", "volunteer@civicpulse.demo", demoHash, "+91 98691 72345",
                UserRole.VOLUNTEER, null, null, "WARD-2",
                "Weekend riverfront cleanup and native sapling volunteer across Mumbai & Pune (Demo Account)."
        );
        User orgMember = createUser(
                "Dr. Sneha Joshi", "org@civicpulse.demo", demoHash, "+91 98231 60492",
                UserRole.ORGANIZATION_MEMBER, null, orgPaws, "WARD-1",
                "Rescue Coordinator at Sahyadri Pashu Seva Trust (Demo Account)."
        );
        User riverOrgUser = createUser(
                "Rohan Patil", "riverorg@civicpulse.demo", demoHash, "+91 94222 83104",
                UserRole.ORGANIZATION_MEMBER, null, orgRiver, "WARD-3",
                "Watershed Lead at Mula-Mutha & Godavari River Collective (Demo Account)."
        );
        User officerRoads = createUser(
                "Vikram Shinde", "officer@civicpulse.demo", demoHash, "+91 97650 31822",
                UserRole.DEPARTMENT_OFFICER, deptRoads, null, "WARD-1",
                "Assistant Engineer, Road Maintenance Department (Demo Account)."
        );
        User officerElec = createUser(
                "Priya Nair", "officer.electrical@civicpulse.demo", demoHash, "+91 98204 55190",
                UserRole.DEPARTMENT_OFFICER, deptElectrical, null, "WARD-2",
                "Electrical Maintenance Engineer, Street Lighting Cell (Demo Account)."
        );
        User officerWater = createUser(
                "Suresh Jadhav", "officer.water@civicpulse.demo", demoHash, "+91 94230 61298",
                UserRole.DEPARTMENT_OFFICER, deptWater, null, "WARD-4",
                "Junior Engineer, Water Supply Department, Yeola & Nashik Sector (Demo Account)."
        );
        User supervisor = createUser(
                "Meera Gokhale", "supervisor@civicpulse.demo", demoHash, "+91 98501 29470",
                UserRole.SUPERVISOR, deptRoads, null, "WARD-1",
                "Zonal Supervisor, Road Maintenance Department (Demo Account)."
        );
        User admin = createUser(
                "Arjun Kapoor", "admin@civicpulse.demo", demoHash, "+91 99200 10001",
                UserRole.ADMIN, null, null, "WARD-1",
                "State CivicPulse Governance Administrator (Demo Account)."
        );

        OrganizationDocument doc = new OrganizationDocument();
        doc.setOrganizationId(orgPaws);
        doc.setDocumentTitle("Maharashtra Animal Welfare Trust Certificate (Sample Demo Doc)");
        doc.setFileName("demo-cert.pdf");
        doc.setOriginalName("sahyadri_pashu_seva_demo_2026.pdf");
        doc.setUploadedBy(orgMember.getId());
        documentRepository.save(doc);

        Instant now = Instant.now();

        // 1. Pune — In Progress Pothole
        Complaint c1 = createComplaint("CP-2026-00142", citizen.getId(), cats.get("POTHOLES"), deptRoads, wPune, officerRoads.getId(),
                "Deep tar pothole near Fergusson College Gate cycle track",
                "An 18-inch deep road cavity beside the bus bay on FC Road forces two-wheelers and cyclists into fast-moving lane traffic. Estimated cold-mix patch allocation: ₹18,500.",
                "Fergusson College Road, Shivajinagar, Pune 411004", 18.5229, 73.8414,
                ComplaintStatus.IN_PROGRESS, PriorityLevel.HIGH, false,
                "POTHOLES", "HIGH", "Deep pothole near FC Road cycle corridor posing two-wheeler swerve hazard.", 0.94,
                "Explicit road cavity on busy Pune arterial corridor.",
                now.plus(24, ChronoUnit.HOURS), false, null);

        // 2. Mumbai — Closed Streetlights
        Complaint c2 = createComplaint("CP-2026-00138", citizen.getId(), cats.get("BROKEN_STREETLIGHTS"), deptElectrical, wMumbai, officerElec.getId(),
                "Three LED streetlamp poles dark outside Dadar school crossing",
                "Poles #44, #45, and #46 along Dr. Annie Besant Road pedestrian zebra crossing near Balmohan Vidyamandir have remained dark after evening showers.",
                "Dr. Annie Besant Road, Dadar West, Mumbai 400028", 19.0185, 72.8386,
                ComplaintStatus.CLOSED, PriorityLevel.HIGH, false,
                "BROKEN_STREETLIGHTS", "HIGH", "Three consecutive streetlamp outages near Dadar school crossing.", 0.96,
                "High pedestrian safety risk at school zone crossing.",
                now.plus(48, ChronoUnit.HOURS), false,
                "Replaced feeder relay fuse and LED drivers across poles #44–#46 (₹12,400 maintenance log verified).");

        // 3. Pune — Overdue Critical Pothole / Utility Trench
        Complaint c3 = createComplaint("CP-2026-00145", citizen.getId(), cats.get("POTHOLES"), deptRoads, wPune, officerRoads.getId(),
                "Sunken trench collapse at Deccan Garware Bridge turning lane",
                "PMPML bus movement compressed the temporary cable trench backfill, leaving a 4-inch drop across the left turning bay. Estimated resurfacing cost: ₹34,000.",
                "Karve Road & Garware Bridge Approach, Deccan, Pune 411004", 18.5158, 73.8432,
                ComplaintStatus.ASSIGNED, PriorityLevel.CRITICAL, false,
                "POTHOLES", "CRITICAL", "Sunken utility trench disrupting PMPML bus turning bay at Deccan.", 0.91,
                "Critical public transit bottleneck failure.",
                now.minus(6, ChronoUnit.HOURS), true, null);

        // 4. Yeola — Water Supply Pipeline Leakage
        Complaint c4 = createComplaint("CP-2026-00147", citizen.getId(), cats.get("WATER_LEAKAGE"), deptWater, wYeola, officerWater.getId(),
                "Main potable water valve leakage near Yeola Station Road Chowk",
                "Continuous pressurised leakage from the 150mm cast-iron distribution valve is wasting treated water and pooling beside the handloom bazaar approach. Est. clamp repair: ₹9,200.",
                "Station Road, Near Municipal Bus Stand, Yeola 423401", 20.0428, 74.4882,
                ComplaintStatus.IN_PROGRESS, PriorityLevel.HIGH, false,
                "WATER_LEAKAGE", "HIGH", "Pressurised municipal water main valve leakage on Yeola Station Road.", 0.93,
                "Active potable water loss impacting Yeola ward supply.",
                now.plus(18, ChronoUnit.HOURS), false, null);

        // 5. Nashik — Blocked Stormwater Drain
        Complaint c5 = createComplaint("CP-2026-00149", citizen.getId(), cats.get("BLOCKED_DRAINS"), deptDrainage, wNashik, null,
                "Silted stormwater chamber causing waterlogging near Panchavati Karanja",
                "Plastic bags and silt have choked two roadside rainwater gratings near the market lane, causing ankle-deep stagnation during evening showers.",
                "Panchavati Karanja Lane, Nashik 422003", 20.0085, 73.7921,
                ComplaintStatus.SUBMITTED, PriorityLevel.HIGH, false,
                "BLOCKED_DRAINS", "HIGH", "Choked stormwater drain chamber near Panchavati market.", 0.89,
                "Drainage blockage causing active street waterlogging.",
                now.plus(24, ChronoUnit.HOURS), false, null);

        // 6. Mumbai — Resolved Footpath Slab
        Complaint c6 = createComplaint("CP-2026-00151", citizen.getId(), cats.get("DAMAGED_ROADS"), deptRoads, wMumbai, officerRoads.getId(),
                "Broken paver blocks and tilted slab near Dadar Kabutarkhana footpath",
                "Broken cement paver tiles along the eastern footpath created a tripping hazard for senior citizens visiting the market.",
                "Ranade Road Footpath, Dadar West, Mumbai 400028", 19.0199, 72.8431,
                ComplaintStatus.RESOLVED, PriorityLevel.MEDIUM, false,
                "DAMAGED_ROADS", "MEDIUM", "Dislodged footpath pavers creating pedestrian trip hazard.", 0.88,
                "Pedestrian corridor safety repair.",
                now.plus(48, ChronoUnit.HOURS), false,
                "Re-laid 18 sq.m interlocking paver blocks and levelled kerb edge (₹14,800 repair verified; awaiting supervisor closure).");

        // 7. Nagpur — Garbage Accumulation
        Complaint c7 = createComplaint("CP-2026-00153", volunteer.getId(), cats.get("GARBAGE_ACCUMULATION"), deptSanitation, wNagpur, null,
                "Overflowing secondary waste bin outside Sitabuldi Variety Square",
                "Commercial packaging waste has spilled onto the footpath beside the metro feeder stop for two consecutive mornings.",
                "Variety Square, Sitabuldi Main Road, Nagpur 440012", 21.1436, 79.0825,
                ComplaintStatus.ACKNOWLEDGED, PriorityLevel.MEDIUM, false,
                "GARBAGE_ACCUMULATION", "MEDIUM", "Overflowing waste collection point near Sitabuldi metro feeder.", 0.90,
                "Sanitation clearance required on high-footfall commercial stretch.",
                now.plus(42, ChronoUnit.HOURS), false, null);

        // 8. Chhatrapati Sambhajinagar — Accessibility Barrier
        Complaint c8 = createComplaint("CP-2026-00156", citizen.getId(), cats.get("ACCESSIBILITY_BARRIERS"), deptAccess, wSambhajinagar, null,
                "Missing wheelchair ramp and blocked tactile strip at Kranti Chowk crossing",
                "Newly raised median curb lacks a sloped wheelchair cut-out, forcing wheelchair users onto the main Jalna Road carriageway.",
                "Kranti Chowk Flyover Junction, Chhatrapati Sambhajinagar 431001", 19.8758, 75.3318,
                ComplaintStatus.SUBMITTED, PriorityLevel.HIGH, false,
                "ACCESSIBILITY_BARRIERS", "HIGH", "Missing wheelchair curb ramp at Kranti Chowk pedestrian island.", 0.87,
                "Accessibility barrier on primary civic intersection.",
                now.plus(30, ChronoUnit.HOURS), false, null);

        // 9. Nagpur — Manual Triage Queue (OTHER_INFRA)
        Complaint c9 = createComplaint("CP-2026-00159", volunteer.getId(), cats.get("OTHER_INFRA"), null, wNagpur, null,
                "Damaged bus-stop shade roof and leaning direction board at Ambazari Lake gate",
                "Corrugated shelter sheet is loose after gusty winds and the ward map board frame has rusted through at the base.",
                "Ambazari Lake Garden Entrance, Nagpur 440010", 21.1288, 79.0485,
                ComplaintStatus.UNDER_REVIEW, PriorityLevel.LOW, true,
                "OTHER_INFRA", "LOW", "Damaged bus-stop shelter roof and rusted direction board at Ambazari.", 0.84,
                "Public furniture/shelter maintenance queued for Supervisor manual triage.",
                now.plus(72, ChronoUnit.HOURS), false, null);

        saveStatusHistory(c1.getId(), null, "SUBMITTED", citizen.getId(), "Complaint submitted via CivicPulse India portal.");
        saveStatusHistory(c1.getId(), "SUBMITTED", "ACKNOWLEDGED", supervisor.getId(), "Reviewed by Road Maintenance Department (Pune PMC Demo).");
        saveStatusHistory(c1.getId(), "ACKNOWLEDGED", "ASSIGNED", supervisor.getId(), "Assigned to Assistant Engineer Vikram Shinde.");
        saveStatusHistory(c1.getId(), "ASSIGNED", "IN_PROGRESS", officerRoads.getId(), "Cold-mix crew mobilized with barricades (Est. ₹18,500).");

        saveStatusHistory(c2.getId(), null, "SUBMITTED", citizen.getId(), "Reported outside Dadar school crossing.");
        saveStatusHistory(c2.getId(), "SUBMITTED", "IN_PROGRESS", officerElec.getId(), "Electrical fault-finding team testing underground loop.");
        saveStatusHistory(c2.getId(), "IN_PROGRESS", "RESOLVED", officerElec.getId(), "Relay fuse & LED drivers replaced across poles #44–#46.");
        saveStatusHistory(c2.getId(), "RESOLVED", "CLOSED", supervisor.getId(), "Night luminance verification approved and ticket closed.");

        saveStatusHistory(c3.getId(), null, "SUBMITTED", citizen.getId(), "Reported at Deccan Garware Bridge turning lane.");
        saveStatusHistory(c3.getId(), "SUBMITTED", "ASSIGNED", supervisor.getId(), "Assigned priority repair squad (₹34,000 estimate).");

        saveStatusHistory(c4.getId(), null, "SUBMITTED", citizen.getId(), "Reported at Yeola Station Road Chowk.");
        saveStatusHistory(c4.getId(), "SUBMITTED", "IN_PROGRESS", officerWater.getId(), "Water Supply valve isolation clamp crew on site.");

        saveStatusHistory(c6.getId(), null, "SUBMITTED", citizen.getId(), "Submitted for Ranade Road footpath.");
        saveStatusHistory(c6.getId(), "SUBMITTED", "RESOLVED", officerRoads.getId(), "Interlocking paver repair finished; awaiting supervisor sign-off.");

        saveRoutingHistory(c1.getId(), wPune, deptRoads, "RULE_MATCH", "Matched WARD-1 (Pune) Potholes rule -> Road Maintenance Department (Demo).");
        saveRoutingHistory(c2.getId(), wMumbai, deptElectrical, "FALLBACK_RULE", "Matched statewide Streetlights rule in WARD-2 (Mumbai) -> Electrical & Street Lighting.");
        saveRoutingHistory(c3.getId(), wPune, deptRoads, "RULE_MATCH", "Matched WARD-1 (Pune) Potholes rule -> Road Maintenance Department (Demo).");
        saveRoutingHistory(c4.getId(), wYeola, deptWater, "RULE_MATCH", "Matched WARD-4 (Yeola) Water Leakage rule -> Water Supply Department (Demo).");
        saveRoutingHistory(c5.getId(), wNashik, deptDrainage, "FALLBACK_RULE", "Matched statewide Blocked Drains rule in WARD-3 (Nashik) -> Drainage Engineering.");
        saveRoutingHistory(c7.getId(), wNagpur, deptSanitation, "FALLBACK_RULE", "Matched statewide Garbage rule in WARD-5 (Nagpur) -> Sanitation & Solid Waste.");
        saveRoutingHistory(c8.getId(), wSambhajinagar, deptAccess, "FALLBACK_RULE", "Matched statewide Accessibility rule in WARD-6 (Chhatrapati Sambhajinagar).");
        saveRoutingHistory(c9.getId(), wNagpur, null, "MANUAL_TRIAGE", "Category Other Infrastructure has no automated rule; queued for Supervisor manual triage.");

        saveAssignment(c1.getId(), officerRoads.getId(), supervisor.getId(), "Assigned based on Pune Shivajinagar ward proximity.");
        saveAssignment(c3.getId(), officerRoads.getId(), supervisor.getId(), "Priority bus-corridor trench crew.");
        saveAssignment(c4.getId(), officerWater.getId(), supervisor.getId(), "Dispatched Yeola Water Supply valve technician.");

        Feedback fb = new Feedback();
        fb.setComplaintId(c2.getId());
        fb.setCitizenId(citizen.getId());
        fb.setRating(5);
        fb.setComment("Dadar school crosswalk streetlamps were restored within 42 hours. Much safer for evening pedestrians.");
        feedbackRepository.save(fb);

        // AnimalCare Demo Cases (Exact addresses masked on public endpoints)
        AnimalCase ac1 = new AnimalCase();
        ac1.setCaseCode("AC-2026-0041");
        ac1.setReporterId(citizen.getId());
        ac1.setOrganizationId(orgPaws);
        ac1.setAssignedResponder("Dr. Sneha Joshi & Sahyadri Van #2");
        ac1.setCaseType(AnimalCaseType.INJURED);
        ac1.setSpecies("Indian Pariah Dog (Adult)");
        ac1.setTitle("Limping community dog near Deccan Bus Stand shelter");
        ac1.setDescription("Alert but favouring left hind paw near footpath stall. Calm when offered water in a bowl by local shopkeepers.");
        ac1.setPublicZoneLabel("Pune · Shivajinagar & Deccan (Approximate Zone)");
        ac1.setExactAddress("Lane Behind Deccan Corner Tea Stall, JM Road, Pune 411004");
        ac1.setLatitude(18.5189);
        ac1.setLongitude(73.8445);
        ac1.setUrgency("HIGH");
        ac1.setStatus(AnimalCaseStatus.RESCUED);
        ac1.setAiSuggestedCaseType("INJURED");
        ac1.setAiSuggestedUrgency("HIGH");
        ac1.setAiGuidanceNote("Avoid sudden grabbing; keep traffic clear until rescue van arrives. (Not a veterinary diagnosis.)");
        ac1.setClinicName("Sahyadri Community Vet Clinic, Pune (Demo)");
        ac1.setOutcomeSummary("Safely transported to Sahyadri Community Vet Clinic for X-ray, dressing, and foster recovery.");
        ac1.setDemo(true);
        ac1 = animalCaseRepository.save(ac1);

        AnimalCase ac2 = new AnimalCase();
        ac2.setCaseCode("AC-2026-0044");
        ac2.setReporterId(volunteer.getId());
        ac2.setCaseType(AnimalCaseType.TRAPPED);
        ac2.setSpecies("Domestic Cat (Kitten)");
        ac2.setTitle("Kitten trapped inside dry roadside drainage grate in Yeola");
        ac2.setDescription("Continuous meowing heard inside recessed storm grating beside textile lane. Iron grating needs lifting bar.");
        ac2.setPublicZoneLabel("Yeola · Station Road & Town Core (Approximate Zone)");
        ac2.setExactAddress("Near Paithani Market Corner Culvert, Station Road, Yeola 423401");
        ac2.setLatitude(20.0431);
        ac2.setLongitude(74.4899);
        ac2.setUrgency("HIGH");
        ac2.setStatus(AnimalCaseStatus.ORG_NOTIFIED);
        ac2.setAiSuggestedCaseType("TRAPPED");
        ac2.setAiSuggestedUrgency("HIGH");
        ac2.setAiGuidanceNote("Do not pour water or pry alone; wait for verified rescue responder with lifting hook. (Not a veterinary diagnosis.)");
        ac2.setDemo(true);
        ac2 = animalCaseRepository.save(ac2);

        AnimalCase ac3 = new AnimalCase();
        ac3.setCaseCode("AC-2026-0047");
        ac3.setReporterId(citizen.getId());
        ac3.setOrganizationId(orgPaws);
        ac3.setAssignedResponder("Dadar Response Unit #1");
        ac3.setCaseType(AnimalCaseType.SICK);
        ac3.setSpecies("Indian Barn Owl");
        ac3.setTitle("Disoriented fledgling found near Dadar Shivaji Park garden wall");
        ac3.setDescription("Unable to gain altitude after morning crows mobbed it; resting safely inside ventilated cardboard box.");
        ac3.setPublicZoneLabel("Mumbai · Dadar & Worli (Approximate Zone)");
        ac3.setExactAddress("Gate 3 Tool Shed, Shivaji Park Perimeter, Dadar West, Mumbai 400028");
        ac3.setLatitude(19.0268);
        ac3.setLongitude(72.8384);
        ac3.setUrgency("MEDIUM");
        ac3.setStatus(AnimalCaseStatus.TRANSFERRED_TO_CLINIC);
        ac3.setAiSuggestedCaseType("SICK");
        ac3.setAiSuggestedUrgency("MEDIUM");
        ac3.setAiGuidanceNote("Keep ventilated box dark and quiet; do not force-feed water. (Not a veterinary diagnosis.)");
        ac3.setClinicName("Parel Avian Stabilization Ward (Demo)");
        ac3.setOutcomeSummary("Transferred to avian rehabilitation wing for hydration and wing check.");
        ac3.setDemo(true);
        ac3 = animalCaseRepository.save(ac3);

        saveAnimalUpdate(ac1.getId(), orgMember.getId(), "ACCEPTED", "Sahyadri Pashu Seva Trust (Demo) accepted dispatch and assigned Van #2.");
        saveAnimalUpdate(ac1.getId(), orgMember.getId(), "RESCUED", "Dog secured gently and admitted to Sahyadri Community Vet Clinic (Demo).");
        saveAnimalUpdate(ac2.getId(), volunteer.getId(), "ORG_NOTIFIED", "Case awaiting explicit acceptance by a verified animal rescue partner.");
        saveAnimalUpdate(ac3.getId(), orgMember.getId(), "TRANSFERRED_TO_CLINIC", "Avian unit handed over fledgling to Parel rehabilitation ward.");

        // Environmental Campaigns across Maharashtra
        Campaign camp1 = createCampaign("mula-mutha-riverfront-cleanup", orgRiver, riverOrgUser.getId(),
                "Mula-Mutha Riverfront Ghat Cleanup & Reed Planting", CampaignType.RIVER_CLEANUP,
                "Join Mula-Mutha & Godavari River Collective stewards to clear shoreline plastics along the Bund Garden ghat and plant 120 native riverine vetiver and reed clusters.",
                "Bund Garden Stone Ghat, Pune (WARD-1)", wPune, 18.5425, 73.8825, LocalDate.of(2026, 12, 12),
                "Saturday · 07:00 – 11:00 IST", 45, "Reusable cotton gloves, bamboo baskets, and weighed recyclable sacks provided on site.",
                "/assets/images/india_river_cleanup_drive.jpg", CampaignStatus.UPCOMING, 0.0, 0);

        Campaign camp2 = createCampaign("yeola-nashik-neem-corridor", orgForest, riverOrgUser.getId(),
                "Yeola Station Road & Nashik Neem-Banyan Corridor", CampaignType.TREE_PLANTATION,
                "Planting 60 hardy native neem, karanj, and banyan saplings with bamboo tree-guards along Yeola and Panchavati feeder avenues, backed by 30/90/180-day citizen watering checks.",
                "Yeola Station Road & Panchavati Link (WARD-4)", wYeola, 20.0418, 74.4910, LocalDate.of(2026, 12, 19),
                "Saturday · 07:30 – 11:30 IST", 30, "Spades, terracotta watering pots, neem-cake mulch, and bamboo tree-guards arranged on site.",
                "/assets/images/india_tree_plantation_drive.jpg", CampaignStatus.UPCOMING, 0.0, 0);

        Campaign camp3 = createCampaign("godavari-panchavati-basin-audit", orgRiver, riverOrgUser.getId(),
                "Godavari Panchavati Ghat Silt & Plastic Audit", CampaignType.LAKE_RESTORATION,
                "Completed post-monsoon river ghat cleanup removing 412.5 kg weighed plastic waste and establishing 85 native riparian shrubs along Panchavati bank.",
                "Godavari Ghat, Panchavati, Nashik (WARD-3)", wNashik, 20.0062, 73.7924, LocalDate.of(2026, 10, 18),
                "Completed · 34 Volunteers", 35, "Completed weighed waste manifest with 30-day survival verification.",
                "/assets/images/india_river_cleanup_drive.jpg", CampaignStatus.COMPLETED, 412.5, 85);

        Campaign camp4 = createCampaign("ambazari-nagpur-lake-stewardship", orgRiver, riverOrgUser.getId(),
                "Ambazari Lake Bund Cleanliness & Catchment Walk", CampaignType.NEIGHBORHOOD_CLEANLINESS,
                "Active pre-winter catchment sweep clearing single-use wrappers along the Ambazari overflow bund with NMC sanitation coordination.",
                "Ambazari Lake Overflow Bund, Nagpur (WARD-5)", wNagpur, 21.1268, 79.0445, LocalDate.of(2026, 12, 6),
                "Sunday · 07:00 – 10:30 IST", 40, "Reflective vests, waste tongs, and drinking water stations provided.",
                "/assets/images/india_hero_pune_riverfront.jpg", CampaignStatus.ACTIVE, 128.0, 0);

        VolunteerRegistration reg1 = new VolunteerRegistration();
        reg1.setCampaignId(camp1.getId());
        reg1.setVolunteerId(volunteer.getId());
        reg1.setStatus(RegistrationStatus.REGISTERED);
        reg1.setAssignedTask("Ghat Plastic Segregation & Weighing Desk");
        registrationRepository.save(reg1);

        VolunteerRegistration reg2 = new VolunteerRegistration();
        reg2.setCampaignId(camp3.getId());
        reg2.setVolunteerId(volunteer.getId());
        reg2.setStatus(RegistrationStatus.ATTENDED);
        reg2.setAssignedTask("Debris Weighing & Native Planting");
        reg2.setHoursLogged(4.5);
        reg2.setEvidenceNote("Logged 412.5 kg weighed debris across 14 segregated sacks at Panchavati Ghat.");
        registrationRepository.save(reg2);

        CampaignFollowup fu = new CampaignFollowup();
        fu.setCampaignId(camp3.getId());
        fu.setMilestoneDays(30);
        fu.setRecordedBy(riverOrgUser.getId());
        fu.setSurvivalRatePct(92.5);
        fu.setWasteStatusNote("79 of 85 planted native shrubs and vetiver clusters thriving; ghat steps clean.");
        fu.setVerificationType("VERIFIED");
        followupRepository.save(fu);

        // CommunityAid Non-Cash Exchange (₹0 cash handled; equipment/transport only)
        ResourceRequest rr1 = new ResourceRequest();
        rr1.setOrganizationId(orgPaws);
        rr1.setCreatedBy(orgMember.getId());
        rr1.setTitle("Folding Steel Dog Rescue Crates (Medium Size)");
        rr1.setResourceType(ResourceType.EQUIPMENT);
        rr1.setQuantityNeeded("6 Crates (Approx. ₹18,000 physical kit value · Non-Cash Only)");
        rr1.setWardLabel("Pune · Shivajinagar & Deccan (WARD-1)");
        rr1.setDescription("Need 6 clean folding transport crates for weekend ABC vaccination and clinic transfer drives in Pune. Non-cash equipment loan or physical donation only (₹0 financial transfers).");
        rr1.setUrgency("HIGH");
        rr1.setStatus("OPEN");
        rr1.setDemo(true);
        resourceRequestRepository.save(rr1);

        ResourceRequest rr2 = new ResourceRequest();
        rr2.setOrganizationId(orgRiver);
        rr2.setCreatedBy(riverOrgUser.getId());
        rr2.setTitle("Tata Ace / Pickup Tempo Hours for Ghat Waste Hauling");
        rr2.setResourceType(ResourceType.TRANSPORT);
        rr2.setQuantityNeeded("4 Hours (Dec 12 Morning · Approx. ₹2,500 fuel-equivalent trip)");
        rr2.setWardLabel("Pune · Bund Garden Ghat (WARD-1)");
        rr2.setDescription("Seeking a licensed volunteer driver with a light commercial pickup or hatchback to transport weighed riverfront recyclables to the PMC dry-waste center.");
        rr2.setUrgency("MEDIUM");
        rr2.setStatus("PARTIALLY_MATCHED");
        rr2.setDemo(true);
        rr2 = resourceRequestRepository.save(rr2);

        ResourceRequest rr3 = new ResourceRequest();
        rr3.setOrganizationId(orgForest);
        rr3.setCreatedBy(riverOrgUser.getId());
        rr3.setTitle("Bamboo Tree-Guards & Terracotta Watering Pots");
        rr3.setResourceType(ResourceType.SUPPLIES);
        rr3.setQuantityNeeded("40 Tree-Guards + 15 Pots (Yeola Plantation)");
        rr3.setWardLabel("Yeola · Station Road (WARD-4)");
        rr3.setDescription("Physical saplings protection supplies needed for Yeola Station Road avenue planting. Strict non-cash material handover.");
        rr3.setUrgency("MEDIUM");
        rr3.setStatus("OPEN");
        rr3.setDemo(true);
        resourceRequestRepository.save(rr3);

        ResourceOffer ro1 = new ResourceOffer();
        ro1.setDonorId(volunteer.getId());
        ro1.setTitle("Weekend Utility Pickup Tempo & 20 Heavy-Duty Shovels");
        ro1.setResourceType(ResourceType.TRANSPORT);
        ro1.setQuantityAvailable("1 Pickup + 20 Shovels");
        ro1.setWardLabel("Pune & Mumbai Corridor");
        ro1.setDescription("Available Saturday mornings (07:00–12:00 IST) to transport saplings, compost bags, or segregated dry waste.");
        ro1 = resourceOfferRepository.save(ro1);

        ResourceFulfillment rf1 = new ResourceFulfillment();
        rf1.setRequestId(rr2.getId());
        rf1.setOfferId(ro1.getId());
        rf1.setProviderId(volunteer.getId());
        rf1.setCommitmentNote("Committed utility pickup for Dec 12 10:00–12:00 IST haul to PMC dry-waste facility.");
        rf1.setHandoverStatus("COMMITTED");
        resourceFulfillmentRepository.save(rf1);

        // Impact Stories across Maharashtra
        createStory("Dadar School Crossing LED Lighting Restored in 42 Hours", "Public Safety & Lighting",
                "Citizen report CP-2026-00138 triggered automatic BMC G-South electrical routing, restoring three dark school crosswalk poles (₹12,400 logged maintenance).",
                "After parents flagged dark evening conditions outside the Dadar West school crossing, CivicPulse routed the intake to the demonstration Electrical & Street Lighting Department. Engineer Priya Nair isolated a corroded underground feeder relay, replaced the LED drivers, and logged completion photos approved by the zonal supervisor.",
                "Dadar West, Mumbai (WARD-2)", 19.0185, 72.8386, "Completed in 42h · ₹12,400 Demo Est.",
                0, 0, 0, null, "DEMO",
                "/assets/images/india_street_lighting_after.jpg", "/assets/images/india_street_lighting_after.jpg",
                null, officerElec.getId());

        createStory("Godavari Panchavati Ghat: 412.5 kg Plastic Cleared & 85 Native Shrubs Verified", "Watershed Restoration",
                "34 volunteers with Mula-Mutha & Godavari River Collective (Demo) weighed 412.5 kg of riverfront waste and logged 92.5% native plant survival at 30 days.",
                "Working across a 600-meter stone ghat stretch in Nashik Panchavati, volunteer crews weighed every segregated sack before municipal dry-waste drop-off. Thirty days post-drive, ecological coordinators audited all 85 native vetiver and riverine reed clusters, confirming 92.5% survival.",
                "Panchavati Ghat, Nashik (WARD-3)", 20.0062, 73.7924, "Oct–Nov 2026 · 30-Day Audit Complete",
                34, 412.5, 85, 92.5, "VERIFIED",
                "/assets/images/india_river_cleanup_drive.jpg", "/assets/images/india_hero_pune_riverfront.jpg",
                camp3.getId(), riverOrgUser.getId());

        createStory("Yeola & Nashik Neem Corridor: 48 Avenue Saplings Planted with Bamboo Guards", "Urban Forestry",
                "Local residents and Harit Maharashtra volunteers planted 48 climate-resilient neem and karanj saplings with citizen watering pledges.",
                "Using non-cash spade and tree-guard loans matched on CommunityAid, neighborhood volunteers planted 48 street saplings along warm feeder roads. Follow-up survival audits are scheduled at 30, 90, and 180 days.",
                "Yeola Station Road (WARD-4)", 20.0418, 74.4910, "Self-Reported · 90-Day Audit Pending",
                22, 38.0, 48, 89.0, "SELF_REPORTED",
                "/assets/images/india_tree_plantation_drive.jpg", "/assets/images/india_tree_plantation_drive.jpg",
                camp2.getId(), volunteer.getId());

        // Notifications
        notificationService.notify(citizen.getId(), "Complaint CP-2026-00142 In Progress",
                "Road Maintenance Engineer Vikram Shinde mobilized a cold-mix crew on FC Road, Shivajinagar (Pune).", "COMPLAINT", "complaint", c1.getId());
        notificationService.notify(citizen.getId(), "AnimalCare AC-2026-0041 Rescued",
                "Sahyadri Pashu Seva Trust (Demo) safely transferred the injured dog from Deccan to their Pune clinic.", "ANIMALCARE", "animal_case", ac1.getId());
        notificationService.notify(volunteer.getId(), "Upcoming Campaign Reminder",
                "Mula-Mutha Riverfront Ghat Cleanup starts Dec 12 at 07:00 IST in Pune.", "CAMPAIGN", "campaign", camp1.getId());
        notificationService.notify(orgMember.getId(), "New AnimalCare Dispatch Request",
                "Case AC-2026-0044 (Trapped Kitten in Yeola Station Road) is awaiting verified NGO acceptance.", "ANIMALCARE", "animal_case", ac2.getId());
        notificationService.notify(officerRoads.getId(), "SLA Alert on CP-2026-00145",
                "Critical priority Deccan Garware Bridge complaint has crossed its SLA deadline.", "SLA", "complaint", c3.getId());
        notificationService.notify(supervisor.getId(), "Completion Evidence Pending Closure",
                "Complaint CP-2026-00151 (Dadar Footpath Pavers) is Marked Resolved and awaits supervisor sign-off.", "COMPLAINT", "complaint", c6.getId());
        notificationService.notify(admin.getId(), "Organization Verification Pending",
                "Vidarbha Nagarik Sahayata Mandal (Demo) in Nagpur submitted documents for review.", "ORGANIZATION", "organization", orgPending);

        auditService.record(null, "DEMO_SEED_INITIALIZED", "system", admin.getId(),
                "Initialized CivicPulse India (Maharashtra) demonstration dataset across all 8 modules.");
    }

    private User createUser(String name, String email, String hash, String phone, UserRole role, Long deptId, Long orgId, String ward, String bio) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(hash);
        u.setPhone(phone);
        u.setRole(role);
        u.setDepartmentId(deptId);
        u.setOrganizationId(orgId);
        u.setWardCode(ward);
        u.setBio(bio);
        u.setDemo(true);
        return userRepository.save(u);
    }

    private Complaint createComplaint(
            String trackingId, Long citizenId, Long catId, Long deptId, Long jurId, Long officerId,
            String title, String desc, String address, double lat, double lng,
            ComplaintStatus status, PriorityLevel prio, boolean needsTriage,
            String aiCat, String aiPrio, String aiSummary, double aiConf, String aiReasoning,
            Instant slaDeadline, boolean overdue, String resNotes
    ) {
        Complaint c = new Complaint();
        c.setTrackingId(trackingId);
        c.setCitizenId(citizenId);
        c.setCategoryId(catId);
        c.setDepartmentId(deptId);
        c.setJurisdictionId(jurId);
        c.setAssignedOfficerId(officerId);
        c.setTitle(title);
        c.setDescription(desc);
        c.setAddressText(address);
        c.setLatitude(lat);
        c.setLongitude(lng);
        c.setStatus(status);
        c.setPriority(prio);
        c.setNeedsTriage(needsTriage);
        c.setAiSuggestedCategory(aiCat);
        c.setAiSuggestedPriority(aiPrio);
        c.setAiSummary(aiSummary);
        c.setAiConfidence(aiConf);
        c.setAiReasoning(aiReasoning);
        c.setSlaDeadline(slaDeadline);
        c.setOverdue(overdue);
        c.setResolutionNotes(resNotes);
        c.setDemo(true);
        return complaintRepository.save(c);
    }

    private void saveStatusHistory(Long complaintId, String from, String to, Long userId, String note) {
        StatusHistory sh = new StatusHistory();
        sh.setComplaintId(complaintId);
        sh.setFromStatus(from);
        sh.setToStatus(to);
        sh.setChangedBy(userId);
        sh.setNote(note);
        statusHistoryRepository.save(sh);
    }

    private void saveRoutingHistory(Long complaintId, Long jurId, Long deptId, String type, String rationale) {
        RoutingHistory rh = new RoutingHistory();
        rh.setComplaintId(complaintId);
        rh.setJurisdictionId(jurId);
        rh.setDepartmentId(deptId);
        rh.setDecisionType(type);
        rh.setRationale(rationale);
        routingHistoryRepository.save(rh);
    }

    private void saveAssignment(Long complaintId, Long officerId, Long byId, String note) {
        AssignmentHistory ah = new AssignmentHistory();
        ah.setComplaintId(complaintId);
        ah.setOfficerId(officerId);
        ah.setAssignedBy(byId);
        ah.setNote(note);
        assignmentHistoryRepository.save(ah);
    }

    private void saveAnimalUpdate(Long caseId, Long userId, String status, String note) {
        AnimalCaseUpdate u = new AnimalCaseUpdate();
        u.setAnimalCaseId(caseId);
        u.setUpdatedBy(userId);
        u.setStatus(status);
        u.setNote(note);
        animalCaseUpdateRepository.save(u);
    }

    private Campaign createCampaign(
            String slug, Long orgId, Long createdBy, String title, CampaignType type, String desc,
            String loc, Long jurId, double lat, double lng, LocalDate date, String sched,
            int limit, String equip, String img, CampaignStatus status, double wasteKg, int trees
    ) {
        Campaign c = new Campaign();
        c.setSlug(slug);
        c.setOrganizationId(orgId);
        c.setCreatedBy(createdBy);
        c.setTitle(title);
        c.setCampaignType(type);
        c.setDescription(desc);
        c.setLocationName(loc);
        c.setJurisdictionId(jurId);
        c.setLatitude(lat);
        c.setLongitude(lng);
        c.setEventDate(date);
        c.setScheduleText(sched);
        c.setVolunteerLimit(limit);
        c.setEquipmentRequirements(equip);
        c.setCoverImage(img);
        c.setStatus(status);
        c.setWasteCollectedKg(wasteKg);
        c.setTreesPlanted(trees);
        c.setDemo(true);
        return campaignRepository.save(c);
    }

    private void createStory(
            String title, String category, String summary, String narrative, String loc,
            double lat, double lng, String timeline, int volunteers, double waste, int trees,
            Double survival, String classification, String beforeImg, String afterImg, Long campId, Long by
    ) {
        ImpactStory s = new ImpactStory();
        s.setTitle(title);
        s.setCategory(category);
        s.setSummary(summary);
        s.setFullNarrative(narrative);
        s.setLocationLabel(loc);
        s.setLatitude(lat);
        s.setLongitude(lng);
        s.setTimelineLabel(timeline);
        s.setVolunteersCount(volunteers);
        s.setWasteCollectedKg(waste);
        s.setTreesPlanted(trees);
        s.setTreeSurvivalPct(survival);
        s.setDataClassification(classification);
        s.setModerationStatus("PUBLISHED");
        s.setBeforeImage(beforeImg);
        s.setAfterImage(afterImg);
        s.setCampaignId(campId);
        s.setSubmittedBy(by);
        impactStoryRepository.save(s);
    }
}
