# CivicPulse — Product Vision & Domain Reference

> **Report problems. Coordinate action. Prove impact.**

## Purpose

CivicPulse is an AI-powered civic action and community impact platform designed to connect **citizens**, **volunteers**, **NGOs/community organizations**, and **government departments**. Its core objective is to help communities report civic problems, coordinate real-world solutions, manage non-cash community resources, and measure the actual impact of collective action.

CivicPulse is an **independent civic technology platform**, not an officially affiliated government application. All seeded wards, departments, organizations, and accounts in demonstration environments are explicitly labeled sample data.

---

## The Eight Interconnected Modules

1. **Civic Issues**
   Report and track public infrastructure and civic problems with location-based reporting, duplicate checking, deterministic department routing, SLA tracking, two-stage closure (`RESOLVED` → `CLOSED`), citizen reopen rights, and resolution feedback.
2. **AnimalCare**
   Report injured, sick, abandoned, or trapped animals and coordinate **verified** rescue organizations. Public views expose approximate zones only; exact street addresses and GPS coordinates are masked until a verified rescue trust explicitly accepts dispatch.
3. **Green & Environment**
   Organize tree planting, river/lake cleanup, and neighborhood restoration campaigns with capacity-locked volunteer registration, attendance/hours tracking, outcome metrics, and 30/90/180-day ecological follow-ups.
4. **CommunityAid**
   Connect people and organizations that need or offer **non-cash** resources (equipment, transport, supplies, and volunteer hours) with explicit offer matching and multi-step handover confirmation (`COMMITTED` → `IN_HANDOVER` → `CONFIRMED_FULFILLED`).
5. **Organization Portal**
   Allow NGOs and community organizations to manage their profile, service areas, team members, campaigns, resource requests, and verification documents.
6. **Department Workspace**
   Help government department officers and supervisors manage department-scoped complaints, officer assignments, manual triage, routing flags, service-level agreements (SLAs), and escalations.
7. **Impact Stories & Map**
   Showcase completed civic and environmental projects with geospatial pins, before/after evidence, participation metrics, and explicit provenance labels (`VERIFIED`, `SELF_REPORTED`, `DEMO`).
8. **Admin & Analytics**
   Manage platform users, roles, department/organization assignments, organization verification, municipal departments, hybrid routing rules, SLA policies, story moderation, contact inquiries, AI feature toggles, and immutable audit logs.

---

## Roles & Responsibilities

| Role | Primary Responsibilities | Scope & Boundaries |
|---|---|---|
| **Citizen** | Submit civic issues, track status, reopen unresolved fixes, submit resolution feedback, report AnimalCare cases, join campaigns, offer CommunityAid | Scoped to own complaints and own AnimalCare reports; self-registrable |
| **Volunteer** | Register for campaigns, log hours/evidence, submit 30/90/180-day follow-ups, post CommunityAid offers/commitments, report issues | Same private data isolation as Citizen; self-registrable |
| **Organization Member** | Manage linked organization profile/documents/members; when **verified**, accept/decline AnimalCare dispatches (if rescue-eligible), run campaigns, create CommunityAid requests, confirm handovers, draft Impact Stories | Strictly scoped to own `organizationId`; privileged workflows gated on `VERIFIED` status; self-registrable |
| **Department Officer** | View and update complaints routed/assigned to own department, upload completion evidence, flag wrong department routing, view similar resolved cases | Strictly scoped to own `departmentId`; cannot `CLOSED`-finalize tickets |
| **Supervisor** | Triage unmapped/flagged complaints, assign officers within own department, reassign departments, verify completion evidence and transition tickets to `CLOSED` | Scoped to own `departmentId` and manual triage queue; provisioned by Admin |
| **Platform Administrator** | Full platform governance: verify/suspend organizations, manage users/roles/departments, configure routing rules & SLA thresholds, moderate Impact Stories, review inquiries & audit logs | Full cross-module governance; provisioned only by seed/Admin |

---

## AI Policy (Advisory-Only with Deterministic Fallbacks)

- Google Gemini (integrated via **Spring AI**) assists with complaint classification/summaries, duplicate detection support, AnimalCare intake guidance (explicitly non-diagnostic), campaign drafting, and impact summary drafting grounded strictly in recorded metrics.
- AI **never** replaces human authority: routing decisions come deterministically from ward boundaries and configured `routing_rules`, and moderators/supervisors retain final sign-off.
- Every AI-assisted capability automatically falls back to deterministic rule-based logic when `GEMINI_API_KEY` is absent, Gemini is unreachable, or AI is disabled by an Administrator.

---

## Core Product Principles

1. **Independent Platform:** Clearly distinguish independent civic-tech tooling and demonstration records from official municipal portals.
2. **Privacy & Location Protection:** Never leak personal emails/IDs or sensitive AnimalCare coordinates publicly or to unverified/non-accepting parties.
3. **Verification Before Privilege:** Require `VERIFIED` organization status before granting rescue dispatch acceptance, campaign publishing, CommunityAid requests, or impact story submission.
4. **Ownership & Accountability:** Enforce department/organization ownership server-side on every read/write operation and record sensitive actions in `audit_logs`.
5. **Real Workflows Over Decorative UI:** Ensure every module is backed by persisted relational workflows and connected end-to-end across the platform.
