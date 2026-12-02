# CivicPulse Database Design (PostgreSQL 16 + PostGIS 3.4)

Migrations are managed by Flyway under `backend/src/main/resources/db/migration/`:
- `V1__civicpulse_schema.sql` — 27 relational tables, check constraints, PostGIS `GEOGRAPHY(Point, 4326)` and `GEOMETRY(Polygon, 4326)` columns, PL/pgSQL spatial sync triggers, and GIST spatial indexes.
- `V2__seed_reference_data.sql` — Default settings, 6 Indian municipal departments, 6 Maharashtra municipal wards (Pune, Mumbai, Nashik, Yeola, Nagpur, Chhatrapati Sambhajinagar), 9 civic categories, 36 SLA policy rows, deterministic routing rules (leaving `OTHER_INFRA` unmapped for manual triage), and 4 sample Indian `(Demo)` organizations.

Demo accounts (configurable via `DEMO_USER_PASSWORD`, default `CivicPulse2026!`) and operational demonstration complaints, AnimalCare cases, campaigns, CommunityAid exchanges, impact stories, notifications, and audit logs are seeded idempotently on first boot by `DemoDataInitializer.java` **only when `DEMO_SEED_ENABLED=true`** (`civicpulse.seed.enabled=true`).

## Core Domain Tables
- **Identity & Governance**: `users`, `departments`, `jurisdictions`, `complaint_categories`, `routing_rules`, `sla_policies`, `app_settings`, `audit_logs`, `notifications`, `contact_inquiries`
- **Civic Issues**: `complaints`, `complaint_attachments`, `status_history`, `assignment_history`, `routing_history`, `feedback`
- **AnimalCare**: `animal_cases`, `animal_case_updates`
- **Green Campaigns**: `campaigns`, `volunteer_registrations`, `campaign_followups`
- **CommunityAid**: `resource_requests`, `resource_offers`, `resource_fulfillments`
- **Organizations & Impact**: `organizations`, `organization_documents`, `impact_stories`
