# CivicPulse — AI-Powered Civic Action & Community Impact Platform

**Report problems. Coordinate action. Prove impact.**

CivicPulse is an independent Java Full-Stack civic engagement platform connecting citizens, volunteers, NGOs/community organizations, and municipal departments across eight cohesive operational modules.

> **Disclaimer:** CivicPulse is an independent civic technology portfolio platform, not an officially affiliated government portal. All pre-seeded municipal departments, wards, organizations, and demo accounts are sample evaluation records explicitly labeled in the database and UI.

---

## Core Features (Eight Interconnected Modules)

1. **Civic Issues** — Pin public infrastructure grievances on an interactive Leaflet map, detect nearby duplicates, receive advisory AI triage, route deterministically across wards & departments, track SLA deadlines, and enforce two-stage closure (`RESOLVED` → `CLOSED`) with citizen reopen and feedback rights.
2. **AnimalCare** — Report injured, sick, abandoned, or trapped community animals with non-diagnostic AI intake guidance. Public listings display approximate zones only; exact street addresses and coordinates remain masked until a **verified** animal rescue organization explicitly accepts dispatch.
3. **Green & Environment** — Launch capacity-locked environmental campaigns (`PESSIMISTIC_WRITE`), manage volunteer registrations and attendance hours, record waste/sapling outcomes, and log 30/90/180-day ecological follow-ups.
4. **CommunityAid (`₹0` Cash Policy)** — Coordinate strictly non-cash physical equipment, veterinary supplies, transport, and volunteer hours by linking community offers to verified organization requests through tracked handovers (`COMMITTED` → `IN_HANDOVER` → `CONFIRMED_FULFILLED`).
5. **Organization Portal** — Manage organization profiles, service zones, team member rosters, AnimalCare intake availability, and verification documents (gated on Administrator approval before privileged workflows).
6. **Department Workspace** — Provide department-scoped queues, officer workload balancing, manual triage, routing-issue flags, historical precedent lookups, and scheduled SLA breach monitoring.
7. **Impact Stories & Map** — Publish before/after community outcome stories with AI-assisted summaries grounded strictly in recorded metrics and explicit provenance badges (`VERIFIED`, `SELF_REPORTED`, `DEMO`).
8. **Admin & Analytics** — Govern users, roles, department/organization assignments, organization verification, municipal departments, hybrid routing rules, SLA policies, story moderation, public contact inquiries, AI toggles, and immutable audit logs.

---

## Technology Stack

| Layer | Technology |
|---|---|
| **Frontend** | Angular 19 (Standalone Components, Signals, RxJS, Reactive Forms), TypeScript 5.7, Tailwind CSS v4, Angular Material, Lucide Icons, Leaflet + OpenStreetMap |
| **Backend** | Java 21 LTS, Spring Boot 3.5.0, Spring Web, Spring Validation, Spring Actuator, Springdoc OpenAPI / Swagger UI |
| **Security** | Spring Security (Stateless JWT via `jjwt` 0.12.6, BCrypt-10, `@PreAuthorize` RBAC, service-layer ownership isolation) |
| **AI Integration** | Spring AI (`1.1.2` / `spring-ai-starter-model-google-genai`) for Google Gemini, with deterministic rule-based fallbacks |
| **Database** | PostgreSQL 16 + PostGIS 3.4, Spring Data JPA / Hibernate (`ddl-auto: validate`), Flyway (`V1` schema + `V2` seed data) |
| **Testing & Tooling** | Maven, JUnit 5, Mockito, MockMvc, Jasmine / Karma |

---

## Architecture Overview

```mermaid
flowchart LR
    UI["Angular 19 SPA<br/>(Port 4200 · In-Memory JWT)"] -->|"/api/* REST + Bearer JWT"| API["Spring Boot 3.5 Backend<br/>(Port 8080 · Spring Security RBAC)"]
    API --> Routing["HybridRoutingService &amp;<br/>SlaMonitorService"]
    API --> AI["GeminiAiService<br/>(Spring AI + Rule Fallbacks)"]
    API --> Storage["FileStorageService<br/>(Magic-Byte + UUID Guard)"]
    API --> DB[("PostgreSQL 16 + PostGIS 3.4<br/>Flyway · 27 Tables + GIST")]
    AI -->|"Optional GEMINI_API_KEY"| Gemini["Google Gemini API"]
```

Further documentation:
- [docs/PRODUCT_VISION.md](./docs/PRODUCT_VISION.md) — Original product vision, 8 modules, 6 roles, and principles
- [docs/ARCHITECTURE.md](./docs/ARCHITECTURE.md) — System design and security guarantees
- [docs/DATABASE.md](./docs/DATABASE.md) — Schema, PostGIS spatial columns, and Flyway migrations
- [docs/API.md](./docs/API.md) — REST endpoint catalog

---

## Role & Permission Matrix

| Capability | Citizen | Volunteer | Org Member | Dept Officer | Supervisor | Admin |
|---|---|---|---|---|---|---|
| Public Issue / Campaign / Impact / Zone Explorers | Yes | Yes | Yes | Yes | Yes | Yes |
| Submit Civic Issues, Reopen & Rate Resolved | Yes | Yes | Yes | Yes | Yes | Yes |
| Department Complaint Updates & Evidence | — | — | — | Own Dept | Own Dept | All |
| Triage, Assign Officers & Close (`CLOSED`) | — | — | — | — | Own Dept | All |
| AnimalCare Report / Verified Rescue Dispatch | Report | Report | Verified Rescue Org | — | — | Full |
| Campaigns & CommunityAid Requests (Verified Org) | Join / Offer | Join / Offer | Verified Org | — | — | Full |
| Impact Story Drafting & Submission | — | — | Verified Org | — | Yes | Yes |
| Governance, User/Org/Rule/SLA/Audit Management | — | — | — | Analytics | Analytics | Full |

---

## Database Structure

Schema and reference data are managed by Flyway in `backend/src/main/resources/db/migration/`:
- **`V1__civicpulse_schema.sql`** — 27 relational tables across Identity & Governance, Civic Issues, AnimalCare, Green Campaigns, CommunityAid, Organizations, and Impact Stories, with `CHECK` constraints, PostGIS `GEOGRAPHY(Point, 4326)` / `GEOMETRY(Polygon, 4326)` columns, PL/pgSQL spatial sync triggers, and GIST spatial indexes.
- **`V2__seed_reference_data.sql`** — Default settings, 6 sample municipal departments, 6 Maharashtra municipal wards (`WARD-1` through `WARD-6`: Pune, Mumbai, Nashik, Yeola, Nagpur, Chhatrapati Sambhajinagar), 9 civic categories, 36 SLA policies, deterministic routing rules (leaving `OTHER_INFRA` unmapped for manual triage), and 4 sample `(Demo)` NGOs.

---

## Screenshots

Screenshots are intentionally omitted until captured from a verified local run. To add them later, place PNG captures in [`docs/screenshots/`](./docs/screenshots/README.md):

- `docs/screenshots/home-portal.png` — Public portal, live ledger KPIs, tracking lookup, and Maharashtra map
- `docs/screenshots/report-issue.png` — Civic issue submission with GPS pin and advisory AI triage
- `docs/screenshots/complaints-workspace.png` — Complaints workspace with SLA deadline, evidence, and timelines
- `docs/screenshots/animalcare-dispatch.png` — Privacy-masked AnimalCare coordination queue
- `docs/screenshots/campaigns-impact.png` — Green Campaigns, follow-up milestones, and Impact drafting
- `docs/screenshots/admin-governance.png` — Admin verification, routing rules, SLA editor, and audit logs

---

## Seeded Demo Accounts (Development / Evaluation Only)

Demo seeding is **disabled by default** (`DEMO_SEED_ENABLED=false`) for production safety. Set `DEMO_SEED_ENABLED=true` in `.env` for local evaluation to seed the following demo accounts (default password `CivicPulse2026!`, configurable via `DEMO_USER_PASSWORD`):

| Role | Name | Email | Scope |
|---|---|---|---|
| Citizen | Aarav Deshmukh | `citizen@civicpulse.demo` | Pune · Shivajinagar Resident (`WARD-1`) |
| Volunteer | Riya Kulkarni | `volunteer@civicpulse.demo` | Mumbai · Field Volunteer (`WARD-2`) |
| Organization Member | Dr. Sneha Joshi | `org@civicpulse.demo` | Sahyadri Pashu Seva Trust (Demo) |
| Organization Member | Rohan Patil | `riverorg@civicpulse.demo` | Mula-Mutha & Godavari River Collective (Demo) |
| Department Officer | Vikram Shinde | `officer@civicpulse.demo` | Road Maintenance Department (Demo) |
| Department Officer | Suresh Jadhav | `officer.water@civicpulse.demo` | Water Supply Department · Yeola (Demo) |
| Supervisor | Meera Gokhale | `supervisor@civicpulse.demo` | Road Maintenance Supervisor (can close tickets) |
| Platform Admin | Arjun Kapoor | `admin@civicpulse.demo` | Full Governance, Routing Rules, SLA & Audit |

---

## Local Setup Instructions

### Prerequisites

- **Java 21 LTS** (`java -version`)
- **Maven 3.9+** (`mvn -version`)
- **Docker Desktop** (for PostgreSQL 16 + PostGIS 3.4)
- **Node.js 20+** and **npm 10+** (`node -v`, `npm -v`)

### 1. Configure Environment Variables

Copy `.env.example` to `.env` in the repository root and set secure local values for `DB_PASSWORD` and `JWT_SECRET` (at least 32 characters):

```powershell
Copy-Item .env.example .env
```

- `GEMINI_API_KEY` is optional. When omitted or blank, `GeminiAiService` automatically uses deterministic rule-based fallbacks.
- Keep `DEMO_SEED_ENABLED=true` for local demo data or set `false` for a clean schema.

### 2. Start PostgreSQL + PostGIS

```powershell
docker compose --env-file .env -f database/docker-compose.yml up -d
```

### 3. Run Backend Tests & Start Spring Boot (Port 8080)

Export or load the `.env` variables in your shell, then run:

```powershell
cd backend
mvn test
mvn spring-boot:run
```

Swagger UI is available at `http://localhost:8080/swagger-ui.html`.

### 4. Install & Start Angular Frontend (Port 4200)

```powershell
cd frontend
npm install
npm start
```

Open `http://localhost:4200` (proxies `/api/*` to `http://localhost:8080`).

### 5. Frontend Typecheck & Unit Tests

```powershell
cd frontend
npm run typecheck
npm test
```

---

## License

Released under the [MIT License](./LICENSE).
