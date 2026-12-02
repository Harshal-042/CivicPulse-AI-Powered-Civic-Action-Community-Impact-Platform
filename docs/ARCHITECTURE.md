# CivicPulse Architecture

See [PRODUCT_VISION.md](./PRODUCT_VISION.md) for the domain scope, 8 modules, and 6-role product model.

## System Overview

CivicPulse is a Java Full-Stack civic engagement, municipal issue routing, privacy-safe animal rescue, environmental campaign, and non-cash CommunityAid platform.

```text
+------------------------------------------------------------------+
|  Angular 19 Standalone SPA (TypeScript + Tailwind + Leaflet)     |
|  - Port 4200 (dev proxy /api -> http://localhost:8080)           |
|  - In-memory JWT signal store + HTTP Bearer interceptor          |
|  - Protected Blob downloads for authenticated /api/uploads/**    |
+---------------------------------+--------------------------------+
                                  | HTTPS / REST JSON
                                  v
+------------------------------------------------------------------+
|  Spring Boot 3.5.0 Backend (Java 21 LTS)                         |
|  - Spring Security (JWT jjwt + BCrypt + @PreAuthorize RBAC)      |
|  - Service-layer department & organization ownership guards      |
|  - HybridRoutingService (Ward containment + Rule + Triage)       |
|  - SlaMonitorService (@Scheduled periodic overdue checks)        |
|  - GeminiAiService (Spring AI Google GenAI + rule fallbacks)     |
|  - FileStorageService (magic-byte + MIME + 5 MB + UUID guard)    |
+---------------------------------+--------------------------------+
                                  | JPA / Hibernate / Flyway
                                  v
+------------------------------------------------------------------+
|  PostgreSQL 16 + PostGIS 3.4 (database/docker-compose.yml)       |
|  - V1__civicpulse_schema.sql (27 tables, triggers, GIST)         |
|  - V2__seed_reference_data.sql (wards, depts, SLA, rules)        |
+------------------------------------------------------------------+
```

## Key Architectural Guarantees

1. **Backend-Enforced RBAC & Tenant Isolation:** Every role check (`CITIZEN`, `VOLUNTEER`, `ORGANIZATION_MEMBER`, `DEPARTMENT_OFFICER`, `SUPERVISOR`, `ADMIN`) is enforced via Spring Security filter chains, `@PreAuthorize`, and service-layer department/organization ownership checks.
2. **Organization Verification Gates:** Unverified organizations (`PENDING`, `UNDER_REVIEW`, `REJECTED`, `SUSPENDED`) are blocked from accepting/declining AnimalCare cases, creating Green Campaigns, publishing CommunityAid requests, and submitting Impact Stories.
3. **Two-Stage Complaint Closure:** Department officers can mark issues `RESOLVED` with completion evidence, while only `SUPERVISOR` or `ADMIN` can verify and close (`CLOSED`). Reporting citizens retain `REOPENED` rights.
4. **Hybrid Deterministic + Spring AI Triage:** Google Gemini suggestions via Spring AI (`spring-ai-starter-model-google-genai`) are strictly advisory and fall back deterministically when `GEMINI_API_KEY` is absent or AI is disabled. Routing decisions come strictly from ward boundaries and configured `routing_rules`.
5. **AnimalCare Privacy Masking:** `/api/public/animalcare-zones` never exposes exact addresses, coordinates, or reporter IDs. Even authenticated rescue organizations only receive exact coordinates after explicit verified acceptance.
6. **Non-Cash CommunityAid & Protected Uploads:** CommunityAid restricts `resource_type` to physical supplies, equipment, transport, and volunteer hours (`₹0` cash). All file uploads undergo extension, MIME, and magic-byte validation and require JWT authentication to download.
