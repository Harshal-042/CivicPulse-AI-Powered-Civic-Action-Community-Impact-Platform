package com.civicpulse.routing;

import com.civicpulse.audit.AuditService;
import com.civicpulse.complaint.Complaint;
import com.civicpulse.complaint.ComplaintStatus;
import com.civicpulse.complaint.PriorityLevel;
import com.civicpulse.department.Department;
import com.civicpulse.department.DepartmentRepository;
import com.civicpulse.department.Jurisdiction;
import com.civicpulse.department.JurisdictionRepository;
import com.civicpulse.notification.NotificationService;
import com.civicpulse.security.CivicUserPrincipal;
import com.civicpulse.security.UserRole;
import com.civicpulse.user.User;
import com.civicpulse.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Service
public class HybridRoutingService {

    public record RoutingOutcome(
            Long jurisdictionId,
            Long departmentId,
            boolean needsTriage,
            Instant slaDeadline,
            String decisionType,
            String rationale
    ) {}

    private final JurisdictionRepository jurisdictionRepository;
    private final RoutingRuleRepository routingRuleRepository;
    private final RoutingHistoryRepository routingHistoryRepository;
    private final DepartmentRepository departmentRepository;
    private final SlaPolicyRepository slaPolicyRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public HybridRoutingService(
            JurisdictionRepository jurisdictionRepository,
            RoutingRuleRepository routingRuleRepository,
            RoutingHistoryRepository routingHistoryRepository,
            DepartmentRepository departmentRepository,
            SlaPolicyRepository slaPolicyRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            AuditService auditService
    ) {
        this.jurisdictionRepository = jurisdictionRepository;
        this.routingRuleRepository = routingRuleRepository;
        this.routingHistoryRepository = routingHistoryRepository;
        this.departmentRepository = departmentRepository;
        this.slaPolicyRepository = slaPolicyRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    public Optional<Jurisdiction> resolveJurisdiction(double latitude, double longitude) {
        Optional<Jurisdiction> postgisMatch = jurisdictionRepository.findContainingPoint(latitude, longitude);
        if (postgisMatch != null && postgisMatch.isPresent()) {
            return postgisMatch;
        }
        Optional<Jurisdiction> postgisRadius = jurisdictionRepository.findNearestWithinRadius(latitude, longitude);
        if (postgisRadius != null && postgisRadius.isPresent()) {
            return postgisRadius;
        }

        List<Jurisdiction> all = jurisdictionRepository.findAllByOrderByCodeAsc();
        for (Jurisdiction j : all) {
            if (latitude >= j.getMinLat() && latitude <= j.getMaxLat()
                    && longitude >= j.getMinLng() && longitude <= j.getMaxLng()) {
                return Optional.of(j);
            }
        }

        Jurisdiction best = null;
        double bestDistKm = Double.MAX_VALUE;
        for (Jurisdiction j : all) {
            double dLat = (latitude - j.getCenterLat()) * 111.0;
            double dLng = (longitude - j.getCenterLng()) * (111.32 * Math.cos(Math.toRadians(j.getCenterLat())));
            double distKm = Math.sqrt(dLat * dLat + dLng * dLng);
            if (distKm <= j.getRadiusKm() + 1.5 && distKm < bestDistKm) {
                bestDistKm = distKm;
                best = j;
            }
        }
        return Optional.ofNullable(best);
    }

    @Transactional
    public RoutingOutcome routeComplaint(
            Complaint complaint,
            String aiSuggestedCategory,
            CivicUserPrincipal actor
    ) {
        Optional<Jurisdiction> jurisdictionOpt = resolveJurisdiction(complaint.getLatitude(), complaint.getLongitude());

        int resolveHours = slaPolicyRepository
                .findByCategoryIdAndPriority(complaint.getCategoryId(), complaint.getPriority().name())
                .map(SlaPolicy::getResolveHours)
                .orElseGet(() -> defaultHours(complaint.getPriority()));
        Instant slaDeadline = Instant.now().plus(resolveHours, ChronoUnit.HOURS);

        RoutingRule matchedRule = null;
        Department matchedDept = null;
        String decisionType = "MANUAL_TRIAGE";
        String rationale;

        if (jurisdictionOpt.isPresent()) {
            Jurisdiction j = jurisdictionOpt.get();
            List<RoutingRule> specificRules = routingRuleRepository
                    .findByCategoryIdAndJurisdictionIdAndActiveTrueOrderByPriorityOrderAsc(complaint.getCategoryId(), j.getId());
            for (RoutingRule r : specificRules) {
                Optional<Department> deptOpt = departmentRepository.findById(r.getDepartmentId())
                        .filter(Department::isActive);
                if (deptOpt.isPresent()) {
                    matchedRule = r;
                    matchedDept = deptOpt.get();
                    decisionType = "RULE_MATCH";
                    break;
                }
            }

            if (matchedRule == null) {
                List<RoutingRule> fallbackRules = routingRuleRepository
                        .findByCategoryIdAndJurisdictionIdIsNullAndActiveTrueOrderByPriorityOrderAsc(complaint.getCategoryId());
                for (RoutingRule r : fallbackRules) {
                    Optional<Department> deptOpt = departmentRepository.findById(r.getDepartmentId())
                            .filter(Department::isActive);
                    if (deptOpt.isPresent()) {
                        matchedRule = r;
                        matchedDept = deptOpt.get();
                        decisionType = "FALLBACK_RULE";
                        break;
                    }
                }
            }
        }

        boolean needsTriage = jurisdictionOpt.isEmpty() || matchedRule == null || matchedDept == null;
        if (needsTriage) {
            decisionType = "MANUAL_TRIAGE";
            rationale = jurisdictionOpt.isEmpty()
                    ? "Coordinates fall outside configured service wards; routed to Supervisor/Admin manual triage."
                    : "No active routing rule configured for category and zone; routed to manual triage.";
        } else if ("RULE_MATCH".equals(decisionType)) {
            Jurisdiction j = jurisdictionOpt.get();
            rationale = "Matched jurisdiction " + j.getCode() + " (" + j.getName() + ") rule #"
                    + matchedRule.getId() + " -> " + matchedDept.getName() + ".";
        } else {
            Jurisdiction j = jurisdictionOpt.get();
            rationale = "Matched citywide fallback rule #" + matchedRule.getId() + " in "
                    + j.getCode() + " -> " + matchedDept.getName() + ".";
        }

        Long jurisdictionId = jurisdictionOpt.map(Jurisdiction::getId).orElse(null);
        Long departmentId = needsTriage ? null : matchedDept.getId();

        complaint.setJurisdictionId(jurisdictionId);
        complaint.setDepartmentId(departmentId);
        complaint.setNeedsTriage(needsTriage);
        complaint.setSlaDeadline(slaDeadline);
        complaint.setStatus(needsTriage ? ComplaintStatus.UNDER_REVIEW : ComplaintStatus.SUBMITTED);

        RoutingHistory hist = new RoutingHistory();
        hist.setComplaintId(complaint.getId());
        hist.setRuleId(matchedRule != null ? matchedRule.getId() : null);
        hist.setJurisdictionId(jurisdictionId);
        hist.setDepartmentId(departmentId);
        hist.setDecisionType(decisionType);
        hist.setRationale(rationale + (aiSuggestedCategory != null && !aiSuggestedCategory.isBlank()
                ? " (AI suggestion reviewed: " + aiSuggestedCategory + ")" : ""));
        hist.setDecidedBy(actor != null ? actor.getId() : null);
        routingHistoryRepository.save(hist);

        if (departmentId != null) {
            List<User> staff = userRepository.findByDepartmentIdAndRoleInAndActiveTrue(
                    departmentId, List.of(UserRole.SUPERVISOR, UserRole.DEPARTMENT_OFFICER));
            for (User u : staff) {
                notificationService.notify(
                        u.getId(),
                        "New Routed Complaint",
                        "A new complaint (" + complaint.getTrackingId() + ") entered your department queue.",
                        "COMPLAINT",
                        "complaint",
                        complaint.getId()
                );
            }
        } else {
            List<User> admins = userRepository.findByRoleInAndActiveTrue(List.of(UserRole.ADMIN, UserRole.SUPERVISOR));
            for (User u : admins) {
                notificationService.notify(
                        u.getId(),
                        "Complaint Requires Manual Triage",
                        complaint.getTrackingId() + ": " + rationale,
                        "TRIAGE",
                        "complaint",
                        complaint.getId()
                );
            }
        }

        auditService.record(actor, "COMPLAINT_ROUTED_" + decisionType, "complaint", complaint.getId(), rationale);
        return new RoutingOutcome(jurisdictionId, departmentId, needsTriage, slaDeadline, decisionType, rationale);
    }

    private int defaultHours(PriorityLevel priority) {
        return switch (priority) {
            case CRITICAL -> 12;
            case HIGH -> 36;
            case MEDIUM -> 72;
            case LOW -> 120;
        };
    }
}
