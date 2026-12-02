package com.civicpulse.communityaid;

import com.civicpulse.audit.AuditService;
import com.civicpulse.common.ApiException;
import com.civicpulse.organization.Organization;
import com.civicpulse.organization.OrganizationRepository;
import com.civicpulse.organization.VerificationStatus;
import com.civicpulse.security.CivicUserPrincipal;
import com.civicpulse.security.UserRole;
import com.civicpulse.user.User;
import com.civicpulse.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class CommunityAidService {

    private final ResourceRequestRepository requestRepository;
    private final ResourceOfferRepository offerRepository;
    private final ResourceFulfillmentRepository fulfillmentRepository;
    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public CommunityAidService(
            ResourceRequestRepository requestRepository,
            ResourceOfferRepository offerRepository,
            ResourceFulfillmentRepository fulfillmentRepository,
            OrganizationRepository organizationRepository,
            UserRepository userRepository,
            AuditService auditService
    ) {
        this.requestRepository = requestRepository;
        this.offerRepository = offerRepository;
        this.fulfillmentRepository = fulfillmentRepository;
        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    public Map<String, Object> listAll() {
        Map<Long, Organization> orgs = organizationRepository.findAll().stream()
                .collect(Collectors.toMap(Organization::getId, o -> o));
        Map<Long, String> userNames = userRepository.findAll().stream()
                .collect(Collectors.toMap(User::getId, User::getFullName));
        Map<Long, ResourceRequest> reqMap = requestRepository.findAll().stream()
                .collect(Collectors.toMap(ResourceRequest::getId, r -> r));

        List<Map<String, Object>> requests = requestRepository.findAllByOrderByCreatedAtDesc().stream().map(rr -> {
            Organization org = orgs.get(rr.getOrganizationId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rr.getId());
            m.put("organizationId", rr.getOrganizationId());
            m.put("organizationName", org != null ? org.getName() : "Organization");
            m.put("orgVerificationStatus", org != null ? org.getVerificationStatus().name() : null);
            m.put("title", rr.getTitle());
            m.put("resourceType", rr.getResourceType().name());
            m.put("quantityNeeded", rr.getQuantityNeeded());
            m.put("wardLabel", rr.getWardLabel());
            m.put("description", rr.getDescription());
            m.put("urgency", rr.getUrgency());
            m.put("status", rr.getStatus());
            m.put("fulfillmentCount", fulfillmentRepository.countByRequestIdAndHandoverStatusNot(rr.getId(), "CANCELLED"));
            m.put("isDemo", rr.isDemo());
            m.put("createdAt", rr.getCreatedAt());
            return m;
        }).toList();

        List<Map<String, Object>> offers = offerRepository.findAllByOrderByCreatedAtDesc().stream().map(ro -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", ro.getId());
            m.put("donorId", ro.getDonorId());
            m.put("donorName", userNames.getOrDefault(ro.getDonorId(), "Community Member"));
            m.put("title", ro.getTitle());
            m.put("resourceType", ro.getResourceType().name());
            m.put("quantityAvailable", ro.getQuantityAvailable());
            m.put("wardLabel", ro.getWardLabel());
            m.put("description", ro.getDescription());
            m.put("status", ro.getStatus());
            m.put("createdAt", ro.getCreatedAt());
            return m;
        }).toList();

        List<Map<String, Object>> fulfillments = fulfillmentRepository.findAllByOrderByCreatedAtDesc().stream().map(rf -> {
            ResourceRequest rr = reqMap.get(rf.getRequestId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rf.getId());
            m.put("requestId", rf.getRequestId());
            m.put("requestOrganizationId", rr != null ? rr.getOrganizationId() : null);
            m.put("requestTitle", rr != null ? rr.getTitle() : "Resource Request");
            m.put("offerId", rf.getOfferId());
            m.put("providerId", rf.getProviderId());
            m.put("providerName", userNames.getOrDefault(rf.getProviderId(), "Provider"));
            m.put("commitmentNote", rf.getCommitmentNote());
            m.put("handoverStatus", rf.getHandoverStatus());
            m.put("handoverNote", rf.getHandoverNote());
            m.put("createdAt", rf.getCreatedAt());
            return m;
        }).toList();

        return Map.of("requests", requests, "offers", offers, "fulfillments", fulfillments);
    }

    @Transactional
    public Long createRequest(CivicUserPrincipal user, Map<String, String> body) {
        Long orgId = user.getOrganizationId();
        if (user.getRole() == UserRole.ORGANIZATION_MEMBER) {
            if (orgId == null) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Organization membership required to post resource requests.");
            }
            Organization org = organizationRepository.findById(orgId)
                    .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Organization not found."));
            if (org.getVerificationStatus() != VerificationStatus.VERIFIED) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Only verified organizations can publish CommunityAid resource requests.");
            }
        } else if (orgId == null) {
            String rawOrgId = body.get("organizationId");
            if (rawOrgId != null && !rawOrgId.isBlank()) {
                try {
                    orgId = Long.parseLong(rawOrgId.trim());
                } catch (NumberFormatException ex) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid organization ID.");
                }
            } else {
                orgId = organizationRepository.findAll().stream()
                        .filter(o -> o.getVerificationStatus() == VerificationStatus.VERIFIED)
                        .map(Organization::getId)
                        .findFirst()
                        .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "No verified organization available for this request."));
            }
        }

        ResourceType type;
        try {
            type = ResourceType.valueOf(String.valueOf(body.get("resourceType")));
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Valid non-cash resource type is required.");
        }
        String title = trimToMax(body.get("title"), 160);
        String qty = trimToMax(body.get("quantityNeeded"), 100);
        String desc = trimToMax(body.get("description"), 1000);
        if (title.isEmpty() || qty.isEmpty() || desc.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Title, quantity needed, and description are required.");
        }

        ResourceRequest rr = new ResourceRequest();
        rr.setOrganizationId(orgId);
        rr.setCreatedBy(user.getId());
        rr.setTitle(title);
        rr.setResourceType(type);
        rr.setQuantityNeeded(qty);
        rr.setWardLabel(trimToMax(body.getOrDefault("wardLabel", "Ward 1"), 100));
        rr.setDescription(desc);
        String urg = body.getOrDefault("urgency", "MEDIUM").toUpperCase();
        rr.setUrgency(Set.of("LOW", "MEDIUM", "HIGH").contains(urg) ? urg : "MEDIUM");
        ResourceRequest saved = requestRepository.save(rr);

        auditService.record(user, "COMMUNITY_AID_REQUEST_CREATED", "resource_request", saved.getId(), title);
        return saved.getId();
    }

    @Transactional
    public Long createOffer(CivicUserPrincipal user, Map<String, String> body) {
        ResourceType type;
        try {
            type = ResourceType.valueOf(String.valueOf(body.get("resourceType")));
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Valid non-cash resource type is required.");
        }
        String title = trimToMax(body.get("title"), 160);
        String qty = trimToMax(body.get("quantityAvailable"), 100);
        String desc = trimToMax(body.get("description"), 1000);
        if (title.isEmpty() || qty.isEmpty() || desc.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Valid non-cash offer details are required.");
        }

        ResourceOffer offer = new ResourceOffer();
        offer.setDonorId(user.getId());
        offer.setTitle(title);
        offer.setResourceType(type);
        offer.setQuantityAvailable(qty);
        offer.setWardLabel(trimToMax(body.getOrDefault("wardLabel", "Metro Area"), 100));
        offer.setDescription(desc);
        return offerRepository.save(offer).getId();
    }

    @Transactional
    public void commitFulfillment(CivicUserPrincipal user, Map<String, Object> body) {
        if (!(body.get("requestId") instanceof Number reqNum)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Request ID is required.");
        }
        String note = trimToMax(body.get("commitmentNote"), 500);
        if (note.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Commitment note is required.");
        }
        Long requestId = reqNum.longValue();
        ResourceRequest req = requestRepository.findById(requestId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Resource request not found."));
        if ("FULFILLED".equals(req.getStatus()) || "CLOSED".equals(req.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This resource request is already closed or fulfilled.");
        }

        ResourceFulfillment rf = new ResourceFulfillment();
        rf.setRequestId(requestId);
        if (body.get("offerId") instanceof Number offerNum) {
            ResourceOffer offer = offerRepository.findById(offerNum.longValue())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Referenced community offer not found."));
            if (!"AVAILABLE".equals(offer.getStatus())) {
                throw new ApiException(HttpStatus.CONFLICT, "This community offer is already committed or completed.");
            }
            offer.setStatus("COMMITTED");
            offerRepository.save(offer);
            rf.setOfferId(offer.getId());
        }
        rf.setProviderId(user.getId());
        rf.setCommitmentNote(note);
        rf.setHandoverStatus("COMMITTED");
        fulfillmentRepository.save(rf);

        if ("OPEN".equals(req.getStatus())) {
            req.setStatus("PARTIALLY_MATCHED");
            requestRepository.save(req);
        }
        auditService.record(user, "COMMUNITY_AID_COMMITTED", "resource_request", requestId, note);
    }

    @Transactional
    public void updateHandover(Long id, CivicUserPrincipal user, String handoverStatus, String handoverNote) {
        if (!Set.of("IN_HANDOVER", "CONFIRMED_FULFILLED", "CANCELLED").contains(handoverStatus)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid handover status.");
        }
        ResourceFulfillment rf = fulfillmentRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Fulfillment record not found."));
        ResourceRequest req = requestRepository.findById(rf.getRequestId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Resource request not found."));

        if (user.getRole() == UserRole.ORGANIZATION_MEMBER
                && (user.getOrganizationId() == null || !Objects.equals(req.getOrganizationId(), user.getOrganizationId()))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only update handovers for your own organization's requests.");
        }

        rf.setHandoverStatus(handoverStatus);
        if (handoverNote != null && !handoverNote.isBlank()) {
            rf.setHandoverNote(trimToMax(handoverNote, 500));
        }
        rf.setConfirmedBy(user.getId());
        fulfillmentRepository.save(rf);

        if ("CONFIRMED_FULFILLED".equals(handoverStatus)) {
            req.setStatus("FULFILLED");
            requestRepository.save(req);
            if (rf.getOfferId() != null) {
                offerRepository.findById(rf.getOfferId()).ifPresent(offer -> {
                    offer.setStatus("COMPLETED");
                    offerRepository.save(offer);
                });
            }
        } else if ("CANCELLED".equals(handoverStatus) && rf.getOfferId() != null) {
            offerRepository.findById(rf.getOfferId()).ifPresent(offer -> {
                offer.setStatus("AVAILABLE");
                offerRepository.save(offer);
            });
        }
        auditService.record(user, "COMMUNITY_AID_HANDOVER_" + handoverStatus, "resource_fulfillment", id, rf.getHandoverNote());
    }

    private String trimToMax(Object value, int maxLen) {
        if (value == null) return "";
        String s = String.valueOf(value).trim();
        return s.length() > maxLen ? s.substring(0, maxLen) : s;
    }
}
