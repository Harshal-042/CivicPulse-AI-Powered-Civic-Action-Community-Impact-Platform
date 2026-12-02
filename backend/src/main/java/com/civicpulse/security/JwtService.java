package com.civicpulse.security;

import com.civicpulse.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtService(AppProperties properties) {
        String configured = properties.jwt().secret();
        byte[] keyBytes;
        if (configured == null || configured.isBlank()) {
            log.warn("JWT_SECRET is not configured; generating an ephemeral HMAC key. Tokens will not survive restarts.");
            keyBytes = new byte[32];
            new SecureRandom().nextBytes(keyBytes);
        } else {
            byte[] trimmed = configured.trim().getBytes(StandardCharsets.UTF_8);
            if (trimmed.length < 32) {
                throw new IllegalStateException("JWT_SECRET must be at least 32 bytes long.");
            }
            keyBytes = trimmed;
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.expirationMs = properties.jwt().expirationMs() > 0 ? properties.jwt().expirationMs() : 86_400_000L;
    }

    public String generateToken(CivicUserPrincipal principal) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("uid", principal.getId());
        claims.put("role", principal.getRole().name());
        claims.put("fullName", principal.getFullName());
        if (principal.getDepartmentId() != null) {
            claims.put("departmentId", principal.getDepartmentId());
        }
        if (principal.getOrganizationId() != null) {
            claims.put("organizationId", principal.getOrganizationId());
        }

        Date now = new Date();
        Date exp = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .claims(claims)
                .subject(principal.getEmail())
                .issuedAt(now)
                .expiration(exp)
                .signWith(signingKey)
                .compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
