# CivicPulse REST API Reference (Spring Boot)

Interactive OpenAPI / Swagger UI is served by Springdoc at `http://localhost:8080/swagger-ui.html` (`GET /v3/api-docs`).

## Public Endpoints (No Authentication Required)

- `GET /api/health` — Backend liveness probe
- `GET /api/public/overview` — Live database counts and AI status
- `GET /api/public/categories`, `GET /api/public/jurisdictions`, `GET /api/public/departments`
- `GET /api/public/issues` — Filterable public civic issue list
- `GET /api/public/issues/track/{trackingId}` — Tracking lookup + chronological timeline
- `GET /api/public/campaigns`, `GET /api/public/organizations`, `GET /api/public/impact-stories`
- `GET /api/public/animalcare-zones` — Privacy-masked approximate zone feed (never exposes exact address/coordinates)
- `POST /api/public/contact` — Submit public onboarding/general inquiry (validated 10–2500 chars)

## Authentication & Profile

- `POST /api/auth/register` — Self-register (`CITIZEN`, `VOLUNTEER`, `ORGANIZATION_MEMBER` only)
- `POST /api/auth/login` — Returns JWT + user summary
- `POST /api/auth/forgot-password` — Logs local reset request in `audit_logs`
- `GET /api/auth/me`, `PATCH /api/auth/profile`

## Civic Complaints & Triage (`/api/complaints`)

- `GET /api/complaints` — Role- and department-scoped listing
- `POST /api/complaints` — Create report + run `HybridRoutingService` + advisory AI metadata
- `POST /api/complaints/check-duplicates` — Nearby lexical/spatial overlap check
- `GET /api/complaints/{id}` — Department/owner-scoped complaint detail, attachments, routing, assignment & status logs
- `GET /api/complaints/{id}/similar-cases` — Historical resolved precedents
- `PATCH /api/complaints/{id}/status` — State-machine enforced status updates (`SUPERVISOR`/`ADMIN` required for `CLOSED`)
- `POST /api/complaints/{id}/assign`, `POST /api/complaints/{id}/reassign-department`, `POST /api/complaints/{id}/flag-routing`
- `POST /api/complaints/{id}/reopen`, `POST /api/complaints/{id}/feedback`

## AnimalCare, Campaigns, CommunityAid, Organizations, Impact & Uploads

- `/api/animalcare` (`GET`, `POST`, `GET /{id}`, `POST /{id}/accept`, `POST /{id}/decline`, `PATCH /{id}/progress`) — Exact coordinates masked until verified rescue organization acceptance
- `/api/campaigns` (`GET`, `GET /my-registrations`, `GET /{id}`, `POST`, `POST /{id}/register`, `POST /{id}/cancel`, `POST /{id}/attendance`, `PATCH /{id}/metrics`, `POST /{id}/followups`)
- `/api/communityaid` (`GET /requests`, `POST /requests`, `POST /offers`, `POST /fulfillments`, `PATCH /fulfillments/{id}`)
- `/api/organizations` (`GET`, `GET /mine`, `GET /{id}/members`, `GET /{id}/documents`, `PATCH /{id}/profile`, `POST /{id}/documents`, `PATCH /{id}/verify`)
- `/api/impact` (`GET`, `POST`, `PATCH /{id}/moderate`)
- `/api/ai` (`GET /status`, `POST /classify-complaint`, `POST /classify-animal`, `POST /draft-campaign`, `POST /draft-impact`)
- `/api/uploads` (`POST`, `GET /{filename}`) — Both upload and download require JWT authentication; magic-byte validated (`JPG`, `PNG`, `WEBP`, `PDF`, max 5 MB)
- `/api/notifications` (`GET`, `PATCH /{id}/read`, `POST /read-all`)
- `/api/admin` (`/officers`, `/analytics`, `/users`, `/users/{id}`, `/routing-rules`, `/sla-policies`, `/sla-check`, `/departments`, `/inquiries`, `/audit-logs`, `/settings/ai`)
