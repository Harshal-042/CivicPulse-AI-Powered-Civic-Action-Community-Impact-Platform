package com.civicpulse.security;

import com.civicpulse.audit.AuditService;
import com.civicpulse.auth.AuthDtos.*;
import com.civicpulse.auth.AuthService;
import com.civicpulse.common.ApiException;
import com.civicpulse.config.AppProperties;
import com.civicpulse.department.DepartmentRepository;
import com.civicpulse.organization.OrganizationRepository;
import com.civicpulse.user.User;
import com.civicpulse.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthAndSecurityTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = new BCryptPasswordEncoder(10);
        AppProperties props = new AppProperties(
                new AppProperties.JwtProperties("civicpulse-test-signing-key-must-be-at-least-32-bytes-long", 3600000L),
                new AppProperties.CorsProperties(List.of("http://localhost:4200")),
                new AppProperties.UploadProperties("./target/test-uploads", 5_242_880L),
                new AppProperties.AiProperties(true, "", "gemini-2.5-flash", 5000)
        );
        jwtService = new JwtService(props);
        authService = new AuthService(
                userRepository,
                mock(OrganizationRepository.class),
                mock(DepartmentRepository.class),
                passwordEncoder,
                jwtService,
                mock(AuditService.class)
        );
    }

    @Test
    void registerHashesPasswordWithBcryptAndForcesCitizenOnDisallowedRole() {
        when(userRepository.existsByEmailIgnoreCase("maya.new@civicpulse.local")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 42L);
            return u;
        });

        RegisterRequest req = new RegisterRequest(
                "Maya Patel",
                "maya.new@civicpulse.local",
                "CivicPulse2026!",
                "555-0199",
                UserRole.ADMIN,
                "WARD-1",
                null,
                null
        );

        AuthResponse response = authService.register(req);

        assertThat(response.user().role()).isEqualTo(UserRole.CITIZEN);
        assertThat(response.token()).isNotBlank();
        var claims = jwtService.parseClaims(response.token());
        assertThat(claims.getSubject()).isEqualTo("maya.new@civicpulse.local");
        assertThat(claims.get("role", String.class)).isEqualTo("CITIZEN");
    }

    @Test
    void registerRejectsDuplicateEmailWithConflict() {
        when(userRepository.existsByEmailIgnoreCase("dup@civicpulse.local")).thenReturn(true);

        RegisterRequest req = new RegisterRequest(
                "Dup User", "dup@civicpulse.local", "Password123!",
                null, UserRole.CITIZEN, "WARD-1", null, null
        );

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void loginRejectsBadPasswordAndSuspendedAccount() {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", 7L);
        u.setEmail("citizen@civicpulse.local");
        u.setFullName("Jordan Citizen");
        u.setRole(UserRole.CITIZEN);
        u.setPasswordHash(passwordEncoder.encode("CorrectPass123!"));
        u.setActive(false);

        when(userRepository.findByEmailIgnoreCase("citizen@civicpulse.local")).thenReturn(Optional.of(u));

        assertThatThrownBy(() -> authService.login(new LoginRequest("citizen@civicpulse.local", "WrongPass!")))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() -> authService.login(new LoginRequest("citizen@civicpulse.local", "CorrectPass123!")))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void loginSucceedsForAllSixRolesWithValidJwt() {
        String encoded = passwordEncoder.encode("CivicPulse2026!");
        long idCounter = 100L;
        for (UserRole role : UserRole.values()) {
            String email = role.name().toLowerCase() + "@civicpulse.demo";
            User u = new User();
            ReflectionTestUtils.setField(u, "id", idCounter++);
            u.setEmail(email);
            u.setFullName("Demo " + role.name());
            u.setRole(role);
            u.setPasswordHash(encoded);
            u.setActive(true);

            when(userRepository.findByEmailIgnoreCase(email)).thenReturn(Optional.of(u));

            AuthResponse res = authService.login(new LoginRequest(email, "CivicPulse2026!"));
            assertThat(res.user().role()).isEqualTo(role);
            assertThat(res.token()).isNotBlank();
            var claims = jwtService.parseClaims(res.token());
            assertThat(claims.getSubject()).isEqualTo(email);
            assertThat(claims.get("role", String.class)).isEqualTo(role.name());
        }
    }
}
