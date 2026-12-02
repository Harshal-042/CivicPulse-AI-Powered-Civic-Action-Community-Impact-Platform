package com.civicpulse.auth;

import com.civicpulse.audit.AuditService;
import com.civicpulse.auth.AuthDtos.*;
import com.civicpulse.common.ApiException;
import com.civicpulse.department.DepartmentRepository;
import com.civicpulse.organization.OrgType;
import com.civicpulse.organization.Organization;
import com.civicpulse.organization.OrganizationRepository;
import com.civicpulse.organization.VerificationStatus;
import com.civicpulse.security.CivicUserPrincipal;
import com.civicpulse.security.JwtService;
import com.civicpulse.security.UserRole;
import com.civicpulse.user.User;
import com.civicpulse.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;

    public AuthService(
            UserRepository userRepository,
            OrganizationRepository organizationRepository,
            DepartmentRepository departmentRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuditService auditService
    ) {
        this.userRepository = userRepository;
        this.organizationRepository = organizationRepository;
        this.departmentRepository = departmentRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String normalizedEmail = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }

        // Prevent privilege escalation: self-registration only permits CITIZEN, VOLUNTEER, ORGANIZATION_MEMBER
        UserRole chosenRole = (req.role() != null && req.role().isSelfRegistrable())
                ? req.role()
                : UserRole.CITIZEN;

        Long organizationId = null;
        if (chosenRole == UserRole.ORGANIZATION_MEMBER && req.organizationName() != null && !req.organizationName().isBlank()) {
            Organization org = new Organization();
            org.setName(req.organizationName().trim());
            org.setOrgType(OrgType.MULTI_PURPOSE);
            String regNo = req.registrationNumber() != null && !req.registrationNumber().isBlank()
                    ? req.registrationNumber().trim()
                    : "NGO-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            org.setRegistrationNumber(regNo);
            org.setDescription("Newly registered civic partner organization pending verification.");
            org.setContactEmail(normalizedEmail);
            org.setVerificationStatus(VerificationStatus.PENDING);
            org.setDemo(false);
            organizationId = organizationRepository.save(org).getId();
        }

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setPhone(req.phone() != null ? req.phone().trim() : null);
        user.setRole(chosenRole);
        user.setOrganizationId(organizationId);
        user.setWardCode(req.wardCode() != null && !req.wardCode().isBlank() ? req.wardCode().trim() : "WARD-1");
        user.setDemo(false);
        User saved = userRepository.save(user);

        CivicUserPrincipal principal = toPrincipal(saved);
        String token = jwtService.generateToken(principal);
        auditService.record(principal, "USER_REGISTERED", "user", saved.getId(),
                "Registered new " + chosenRole.name() + " account.");

        return new AuthResponse(token, toSummary(saved));
    }

    public AuthResponse login(LoginRequest req) {
        String normalizedEmail = req.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }
        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This account has been suspended by an administrator.");
        }

        CivicUserPrincipal principal = toPrincipal(user);
        String token = jwtService.generateToken(principal);
        auditService.record(principal, "USER_LOGIN", "user", user.getId(), "Authenticated via JWT login.");
        return new AuthResponse(token, toSummary(user));
    }

    public Map<String, String> forgotPassword(ForgotPasswordRequest req) {
        String normalized = req.email().trim().toLowerCase();
        userRepository.findByEmailIgnoreCase(normalized).ifPresent(u -> {
            String ref = UUID.randomUUID().toString().substring(0, 8);
            auditService.record(null, "PASSWORD_RESET_REQUESTED", "user", u.getId(),
                    "Password reset token queued in local demonstration mail log (ref: " + ref + ").");
        });
        return Map.of(
                "message",
                "If an account exists for that email, password reset instructions have been queued in the local demonstration log."
        );
    }

    public Map<String, Object> getProfile(CivicUserPrincipal principal) {
        User u = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User profile not found."));

        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("id", u.getId());
        profile.put("fullName", u.getFullName());
        profile.put("email", u.getEmail());
        profile.put("phone", u.getPhone());
        profile.put("role", u.getRole().name());
        profile.put("departmentId", u.getDepartmentId());
        profile.put("organizationId", u.getOrganizationId());
        profile.put("wardCode", u.getWardCode());
        profile.put("bio", u.getBio());
        profile.put("notifyInApp", u.isNotifyInApp());
        profile.put("notifySlaAlerts", u.isNotifySlaAlerts());
        profile.put("notifyCampaignReminders", u.isNotifyCampaignReminders());
        profile.put("isDemo", u.isDemo());
        profile.put("createdAt", u.getCreatedAt());

        if (u.getDepartmentId() != null) {
            departmentRepository.findById(u.getDepartmentId())
                    .ifPresent(d -> profile.put("departmentName", d.getName()));
        }
        if (u.getOrganizationId() != null) {
            organizationRepository.findById(u.getOrganizationId()).ifPresent(o -> {
                profile.put("organizationName", o.getName());
                profile.put("orgVerificationStatus", o.getVerificationStatus().name());
            });
        }
        return profile;
    }

    @Transactional
    public Map<String, Object> updateProfile(CivicUserPrincipal principal, ProfileUpdateRequest req) {
        User u = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User profile not found."));
        u.setFullName(req.fullName().trim());
        u.setPhone(req.phone() != null ? req.phone().trim() : null);
        u.setWardCode(req.wardCode() != null ? req.wardCode().trim() : null);
        u.setBio(req.bio() != null ? req.bio().trim() : null);
        if (req.notifyInApp() != null) u.setNotifyInApp(req.notifyInApp());
        if (req.notifySlaAlerts() != null) u.setNotifySlaAlerts(req.notifySlaAlerts());
        if (req.notifyCampaignReminders() != null) u.setNotifyCampaignReminders(req.notifyCampaignReminders());
        userRepository.save(u);
        return getProfile(principal);
    }

    private CivicUserPrincipal toPrincipal(User u) {
        return new CivicUserPrincipal(
                u.getId(), u.getEmail(), u.getFullName(), u.getPasswordHash(),
                u.getRole(), u.getDepartmentId(), u.getOrganizationId(), u.isActive()
        );
    }

    private UserSummary toSummary(User u) {
        return new UserSummary(
                u.getId(), u.getEmail(), u.getFullName(), u.getRole(), u.getDepartmentId(), u.getOrganizationId()
        );
    }
}
