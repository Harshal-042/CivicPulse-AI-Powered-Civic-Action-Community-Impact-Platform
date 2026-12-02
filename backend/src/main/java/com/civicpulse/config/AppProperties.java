package com.civicpulse.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "civicpulse")
public record AppProperties(
        JwtProperties jwt,
        CorsProperties cors,
        UploadProperties upload,
        AiProperties ai
) {
    public record JwtProperties(String secret, long expirationMs) {}
    public record CorsProperties(List<String> allowedOrigins) {}
    public record UploadProperties(String dir, long maxBytes) {}
    public record AiProperties(boolean enabledDefault, String geminiApiKey, String model, int timeoutMs) {}
}
