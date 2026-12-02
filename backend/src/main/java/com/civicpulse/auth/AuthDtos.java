package com.civicpulse.auth;

import com.civicpulse.security.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record RegisterRequest(
            @NotBlank @Size(min = 2, max = 120) String fullName,
            @NotBlank @Email @Size(max = 180) String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            String phone,
            UserRole role,
            String wardCode,
            String organizationName,
            String registrationNumber
    ) {}

    public record ForgotPasswordRequest(
            @NotBlank @Email String email
    ) {}

    public record ProfileUpdateRequest(
            @NotBlank @Size(min = 2, max = 120) String fullName,
            String phone,
            String wardCode,
            @Size(max = 500) String bio,
            Boolean notifyInApp,
            Boolean notifySlaAlerts,
            Boolean notifyCampaignReminders
    ) {}

    public record UserSummary(
            Long id,
            String email,
            String fullName,
            UserRole role,
            Long departmentId,
            Long organizationId
    ) {}

    public record AuthResponse(
            String token,
            UserSummary user
    ) {}
}
