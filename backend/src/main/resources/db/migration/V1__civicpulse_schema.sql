-- CivicPulse PostgreSQL + PostGIS Schema (V1)
CREATE EXTENSION IF NOT EXISTS postgis;

-- 1. Application Settings
CREATE TABLE app_settings (
    setting_key VARCHAR(80) PRIMARY KEY,
    setting_value VARCHAR(500) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2. Departments (Labeled Demonstration Municipal Departments)
CREATE TABLE departments (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(140) NOT NULL,
    description VARCHAR(500) NOT NULL,
    contact_email VARCHAR(160) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_demo_entity BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3. Jurisdictions / Civic Wards with PostGIS Spatial Geometry
CREATE TABLE jurisdictions (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(140) NOT NULL,
    center_lat DOUBLE PRECISION NOT NULL,
    center_lng DOUBLE PRECISION NOT NULL,
    radius_km DOUBLE PRECISION NOT NULL,
    min_lat DOUBLE PRECISION NOT NULL,
    max_lat DOUBLE PRECISION NOT NULL,
    min_lng DOUBLE PRECISION NOT NULL,
    max_lng DOUBLE PRECISION NOT NULL,
    description VARCHAR(500) NOT NULL,
    center_point GEOGRAPHY(Point, 4326),
    boundary_geom GEOMETRY(Polygon, 4326),
    is_demo BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_jurisdictions_boundary ON jurisdictions USING GIST (boundary_geom);
CREATE INDEX idx_jurisdictions_center ON jurisdictions USING GIST (center_point);

-- 4. Organizations (Animal Rescue, Environmental, Community Aid)
CREATE TABLE organizations (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    org_type VARCHAR(40) NOT NULL CHECK (org_type IN ('ANIMAL_RESCUE', 'ENVIRONMENT', 'COMMUNITY_AID', 'MULTI_PURPOSE')),
    registration_number VARCHAR(80) NOT NULL UNIQUE,
    description VARCHAR(1500) NOT NULL,
    contact_email VARCHAR(160) NOT NULL,
    contact_phone VARCHAR(40),
    operating_hours VARCHAR(140) NOT NULL DEFAULT '09:00 - 18:00',
    supported_services VARCHAR(400) NOT NULL DEFAULT '',
    supported_animal_cases VARCHAR(300) NOT NULL DEFAULT '',
    service_zones VARCHAR(240) NOT NULL DEFAULT '',
    verification_status VARCHAR(32) NOT NULL DEFAULT 'PENDING'
        CHECK (verification_status IN ('PENDING', 'UNDER_REVIEW', 'VERIFIED', 'REJECTED', 'SUSPENDED')),
    verification_notes VARCHAR(500),
    is_accepting_cases BOOLEAN NOT NULL DEFAULT TRUE,
    is_demo BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 5. Users
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    full_name VARCHAR(140) NOT NULL,
    email VARCHAR(180) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(40),
    role VARCHAR(32) NOT NULL
        CHECK (role IN ('CITIZEN', 'VOLUNTEER', 'ORGANIZATION_MEMBER', 'DEPARTMENT_OFFICER', 'SUPERVISOR', 'ADMIN')),
    department_id BIGINT REFERENCES departments(id) ON DELETE SET NULL,
    organization_id BIGINT REFERENCES organizations(id) ON DELETE SET NULL,
    ward_code VARCHAR(32),
    bio VARCHAR(600),
    notify_in_app BOOLEAN NOT NULL DEFAULT TRUE,
    notify_sla_alerts BOOLEAN NOT NULL DEFAULT TRUE,
    notify_campaign_reminders BOOLEAN NOT NULL DEFAULT TRUE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_users_role ON users(role);
CREATE INDEX idx_users_department ON users(department_id);
CREATE INDEX idx_users_organization ON users(organization_id);

-- 6. Organization Verification Documents
CREATE TABLE organization_documents (
    id BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    document_title VARCHAR(180) NOT NULL,
    file_name VARCHAR(200) NOT NULL,
    original_name VARCHAR(200) NOT NULL,
    uploaded_by BIGINT REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 7. Complaint Categories
CREATE TABLE complaint_categories (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(400) NOT NULL,
    default_priority VARCHAR(20) NOT NULL CHECK (default_priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

-- 8. SLA Policies
CREATE TABLE sla_policies (
    id BIGSERIAL PRIMARY KEY,
    category_id BIGINT NOT NULL REFERENCES complaint_categories(id) ON DELETE CASCADE,
    priority VARCHAR(20) NOT NULL CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    acknowledge_hours INTEGER NOT NULL,
    resolve_hours INTEGER NOT NULL,
    UNIQUE (category_id, priority)
);

-- 9. Configurable Hybrid Routing Rules
CREATE TABLE routing_rules (
    id BIGSERIAL PRIMARY KEY,
    category_id BIGINT NOT NULL REFERENCES complaint_categories(id) ON DELETE CASCADE,
    jurisdiction_id BIGINT REFERENCES jurisdictions(id) ON DELETE CASCADE,
    department_id BIGINT NOT NULL REFERENCES departments(id) ON DELETE CASCADE,
    priority_order INTEGER NOT NULL DEFAULT 10,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    notes VARCHAR(300),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_routing_rules_lookup ON routing_rules(category_id, jurisdiction_id, is_active, priority_order);

-- 10. Civic Complaints
CREATE TABLE complaints (
    id BIGSERIAL PRIMARY KEY,
    tracking_id VARCHAR(32) NOT NULL UNIQUE,
    citizen_id BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    category_id BIGINT NOT NULL REFERENCES complaint_categories(id) ON DELETE RESTRICT,
    department_id BIGINT REFERENCES departments(id) ON DELETE SET NULL,
    jurisdiction_id BIGINT REFERENCES jurisdictions(id) ON DELETE SET NULL,
    assigned_officer_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(2500) NOT NULL,
    address_text VARCHAR(260) NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    location_point GEOGRAPHY(Point, 4326),
    status VARCHAR(32) NOT NULL DEFAULT 'SUBMITTED'
        CHECK (status IN ('SUBMITTED', 'UNDER_REVIEW', 'ACKNOWLEDGED', 'ASSIGNED', 'IN_PROGRESS', 'ON_HOLD', 'RESOLVED', 'CLOSED', 'REJECTED', 'REOPENED')),
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM'
        CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    needs_triage BOOLEAN NOT NULL DEFAULT FALSE,
    routing_issue_flagged BOOLEAN NOT NULL DEFAULT FALSE,
    routing_issue_note VARCHAR(500),
    ai_suggested_category VARCHAR(40),
    ai_suggested_priority VARCHAR(20),
    ai_summary VARCHAR(400),
    ai_confidence DOUBLE PRECISION,
    ai_reasoning VARCHAR(500),
    sla_deadline TIMESTAMPTZ,
    is_overdue BOOLEAN NOT NULL DEFAULT FALSE,
    resolution_notes VARCHAR(1600),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_complaints_status ON complaints(status);
CREATE INDEX idx_complaints_department ON complaints(department_id);
CREATE INDEX idx_complaints_citizen ON complaints(citizen_id);
CREATE INDEX idx_complaints_overdue ON complaints(is_overdue, sla_deadline);
CREATE INDEX idx_complaints_geo ON complaints USING GIST (location_point);

-- 11. Complaint Attachments
CREATE TABLE complaint_attachments (
    id BIGSERIAL PRIMARY KEY,
    complaint_id BIGINT NOT NULL REFERENCES complaints(id) ON DELETE CASCADE,
    uploaded_by BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    file_name VARCHAR(200) NOT NULL,
    original_name VARCHAR(200) NOT NULL,
    mime_type VARCHAR(100) NOT NULL,
    size_bytes BIGINT NOT NULL,
    attachment_type VARCHAR(32) NOT NULL DEFAULT 'INITIAL_REPORT'
        CHECK (attachment_type IN ('INITIAL_REPORT', 'PROGRESS_UPDATE', 'COMPLETION_EVIDENCE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 12. Status History
CREATE TABLE status_history (
    id BIGSERIAL PRIMARY KEY,
    complaint_id BIGINT NOT NULL REFERENCES complaints(id) ON DELETE CASCADE,
    from_status VARCHAR(32),
    to_status VARCHAR(32) NOT NULL,
    changed_by BIGINT REFERENCES users(id) ON DELETE SET NULL,
    note VARCHAR(600),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 13. Assignment History
CREATE TABLE assignment_history (
    id BIGSERIAL PRIMARY KEY,
    complaint_id BIGINT NOT NULL REFERENCES complaints(id) ON DELETE CASCADE,
    officer_id BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    assigned_by BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    note VARCHAR(400),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 14. Routing History
CREATE TABLE routing_history (
    id BIGSERIAL PRIMARY KEY,
    complaint_id BIGINT NOT NULL REFERENCES complaints(id) ON DELETE CASCADE,
    rule_id BIGINT REFERENCES routing_rules(id) ON DELETE SET NULL,
    jurisdiction_id BIGINT REFERENCES jurisdictions(id) ON DELETE SET NULL,
    department_id BIGINT REFERENCES departments(id) ON DELETE SET NULL,
    decision_type VARCHAR(32) NOT NULL
        CHECK (decision_type IN ('RULE_MATCH', 'FALLBACK_RULE', 'MANUAL_TRIAGE', 'MANUAL_REASSIGNMENT')),
    rationale VARCHAR(600) NOT NULL,
    decided_by BIGINT REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 15. Citizen Feedback
CREATE TABLE feedback (
    id BIGSERIAL PRIMARY KEY,
    complaint_id BIGINT NOT NULL UNIQUE REFERENCES complaints(id) ON DELETE CASCADE,
    citizen_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    rating INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 16. AnimalCare Cases (Privacy-protected sensitive coordinates)
CREATE TABLE animal_cases (
    id BIGSERIAL PRIMARY KEY,
    case_code VARCHAR(32) NOT NULL UNIQUE,
    reporter_id BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    organization_id BIGINT REFERENCES organizations(id) ON DELETE SET NULL,
    assigned_responder VARCHAR(140),
    case_type VARCHAR(32) NOT NULL CHECK (case_type IN ('INJURED', 'SICK', 'TRAPPED', 'ABANDONED', 'SHELTER_NEEDED', 'OTHER')),
    species VARCHAR(100) NOT NULL,
    title VARCHAR(180) NOT NULL,
    description VARCHAR(1600) NOT NULL,
    public_zone_label VARCHAR(160) NOT NULL,
    exact_address VARCHAR(260) NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    location_point GEOGRAPHY(Point, 4326),
    urgency VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' CHECK (urgency IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    status VARCHAR(32) NOT NULL DEFAULT 'ORG_NOTIFIED'
        CHECK (status IN ('REPORTED', 'ORG_NOTIFIED', 'ACCEPTED', 'DECLINED', 'RESPONDER_DISPATCHED', 'RESCUED', 'TRANSFERRED_TO_CLINIC', 'CLOSED')),
    decline_reason VARCHAR(400),
    ai_suggested_case_type VARCHAR(32),
    ai_suggested_urgency VARCHAR(20),
    ai_guidance_note VARCHAR(400),
    photo_file VARCHAR(200),
    clinic_name VARCHAR(180),
    outcome_summary VARCHAR(600),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_animal_cases_status ON animal_cases(status);
CREATE INDEX idx_animal_cases_org ON animal_cases(organization_id);

-- 17. AnimalCare Progress Updates
CREATE TABLE animal_case_updates (
    id BIGSERIAL PRIMARY KEY,
    animal_case_id BIGINT NOT NULL REFERENCES animal_cases(id) ON DELETE CASCADE,
    updated_by BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    status VARCHAR(32) NOT NULL,
    note VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 18. Environmental Campaigns
CREATE TABLE campaigns (
    id BIGSERIAL PRIMARY KEY,
    slug VARCHAR(120) NOT NULL UNIQUE,
    organization_id BIGINT REFERENCES organizations(id) ON DELETE SET NULL,
    created_by BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    title VARCHAR(180) NOT NULL,
    campaign_type VARCHAR(40) NOT NULL
        CHECK (campaign_type IN ('RIVER_CLEANUP', 'LAKE_RESTORATION', 'TREE_PLANTATION', 'NEIGHBORHOOD_CLEANLINESS', 'BIODIVERSITY', 'PUBLIC_AWARENESS')),
    description VARCHAR(2500) NOT NULL,
    location_name VARCHAR(180) NOT NULL,
    jurisdiction_id BIGINT REFERENCES jurisdictions(id) ON DELETE SET NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    location_point GEOGRAPHY(Point, 4326),
    event_date DATE NOT NULL,
    schedule_text VARCHAR(100) NOT NULL,
    volunteer_limit INTEGER NOT NULL DEFAULT 30,
    equipment_requirements VARCHAR(400),
    cover_image VARCHAR(260),
    status VARCHAR(24) NOT NULL DEFAULT 'UPCOMING' CHECK (status IN ('UPCOMING', 'ACTIVE', 'COMPLETED', 'CANCELLED')),
    waste_collected_kg DOUBLE PRECISION NOT NULL DEFAULT 0,
    trees_planted INTEGER NOT NULL DEFAULT 0,
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 19. Volunteer Registrations
CREATE TABLE volunteer_registrations (
    id BIGSERIAL PRIMARY KEY,
    campaign_id BIGINT NOT NULL REFERENCES campaigns(id) ON DELETE CASCADE,
    volunteer_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status VARCHAR(24) NOT NULL DEFAULT 'REGISTERED' CHECK (status IN ('REGISTERED', 'CANCELLED', 'ATTENDED', 'NO_SHOW')),
    assigned_task VARCHAR(160),
    hours_logged DOUBLE PRECISION NOT NULL DEFAULT 0,
    evidence_note VARCHAR(500),
    evidence_file VARCHAR(200),
    registered_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (campaign_id, volunteer_id)
);

-- 20. Campaign 30/90/180-Day Ecological Follow-Ups
CREATE TABLE campaign_followups (
    id BIGSERIAL PRIMARY KEY,
    campaign_id BIGINT NOT NULL REFERENCES campaigns(id) ON DELETE CASCADE,
    milestone_days INTEGER NOT NULL CHECK (milestone_days IN (30, 90, 180)),
    recorded_by BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    survival_rate_pct DOUBLE PRECISION,
    waste_status_note VARCHAR(700) NOT NULL,
    verification_type VARCHAR(32) NOT NULL DEFAULT 'SELF_REPORTED' CHECK (verification_type IN ('SELF_REPORTED', 'VERIFIED')),
    photo_file VARCHAR(200),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 21. CommunityAid Non-Cash Resource Requests
CREATE TABLE resource_requests (
    id BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    created_by BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    title VARCHAR(160) NOT NULL,
    resource_type VARCHAR(32) NOT NULL CHECK (resource_type IN ('EQUIPMENT', 'TRANSPORT', 'VOLUNTEER_HOURS', 'SUPPLIES')),
    quantity_needed VARCHAR(100) NOT NULL,
    ward_label VARCHAR(100) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    urgency VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' CHECK (urgency IN ('LOW', 'MEDIUM', 'HIGH')),
    status VARCHAR(32) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'PARTIALLY_MATCHED', 'FULFILLED', 'CLOSED')),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 22. CommunityAid Resource Offers
CREATE TABLE resource_offers (
    id BIGSERIAL PRIMARY KEY,
    donor_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(160) NOT NULL,
    resource_type VARCHAR(32) NOT NULL CHECK (resource_type IN ('EQUIPMENT', 'TRANSPORT', 'VOLUNTEER_HOURS', 'SUPPLIES')),
    quantity_available VARCHAR(100) NOT NULL,
    ward_label VARCHAR(100) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'AVAILABLE' CHECK (status IN ('AVAILABLE', 'COMMITTED', 'COMPLETED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 23. CommunityAid Fulfillments
CREATE TABLE resource_fulfillments (
    id BIGSERIAL PRIMARY KEY,
    request_id BIGINT NOT NULL REFERENCES resource_requests(id) ON DELETE CASCADE,
    offer_id BIGINT REFERENCES resource_offers(id) ON DELETE SET NULL,
    provider_id BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    commitment_note VARCHAR(500) NOT NULL,
    handover_status VARCHAR(32) NOT NULL DEFAULT 'COMMITTED'
        CHECK (handover_status IN ('COMMITTED', 'IN_HANDOVER', 'CONFIRMED_FULFILLED', 'CANCELLED')),
    handover_note VARCHAR(500),
    confirmed_by BIGINT REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 24. Impact Stories
CREATE TABLE impact_stories (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    category VARCHAR(100) NOT NULL,
    summary VARCHAR(500) NOT NULL,
    full_narrative VARCHAR(3000) NOT NULL,
    location_label VARCHAR(140) NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    timeline_label VARCHAR(100) NOT NULL,
    volunteers_count INTEGER NOT NULL DEFAULT 0,
    waste_collected_kg DOUBLE PRECISION NOT NULL DEFAULT 0,
    trees_planted INTEGER NOT NULL DEFAULT 0,
    tree_survival_pct DOUBLE PRECISION,
    data_classification VARCHAR(32) NOT NULL DEFAULT 'SELF_REPORTED'
        CHECK (data_classification IN ('SELF_REPORTED', 'DEMO', 'VERIFIED')),
    moderation_status VARCHAR(24) NOT NULL DEFAULT 'PUBLISHED'
        CHECK (moderation_status IN ('PENDING', 'PUBLISHED', 'ARCHIVED')),
    before_image VARCHAR(260),
    after_image VARCHAR(260),
    campaign_id BIGINT REFERENCES campaigns(id) ON DELETE SET NULL,
    submitted_by BIGINT REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 25. Notifications
CREATE TABLE notifications (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(180) NOT NULL,
    message VARCHAR(600) NOT NULL,
    category VARCHAR(32) NOT NULL,
    reference_type VARCHAR(40),
    reference_id BIGINT,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notifications_user ON notifications(user_id, is_read, created_at DESC);

-- 26. Audit Logs
CREATE TABLE audit_logs (
    id BIGSERIAL PRIMARY KEY,
    actor_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    actor_email VARCHAR(180),
    actor_role VARCHAR(32),
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_id VARCHAR(60),
    details VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_logs_created ON audit_logs(created_at DESC);

-- 27. Public Contact Inquiries
CREATE TABLE contact_inquiries (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(140) NOT NULL,
    email VARCHAR(180) NOT NULL,
    topic VARCHAR(100) NOT NULL,
    message VARCHAR(2500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- PostGIS Triggers to keep geography points synchronized automatically with lat/lng
CREATE OR REPLACE FUNCTION sync_geography_point() RETURNS TRIGGER AS $$
BEGIN
    IF NEW.latitude IS NOT NULL AND NEW.longitude IS NOT NULL THEN
        NEW.location_point := ST_SetSRID(ST_MakePoint(NEW.longitude, NEW.latitude), 4326)::geography;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_complaints_geo BEFORE INSERT OR UPDATE ON complaints
    FOR EACH ROW EXECUTE FUNCTION sync_geography_point();

CREATE TRIGGER trg_animal_cases_geo BEFORE INSERT OR UPDATE ON animal_cases
    FOR EACH ROW EXECUTE FUNCTION sync_geography_point();

CREATE TRIGGER trg_campaigns_geo BEFORE INSERT OR UPDATE ON campaigns
    FOR EACH ROW EXECUTE FUNCTION sync_geography_point();

CREATE OR REPLACE FUNCTION sync_jurisdiction_geoms() RETURNS TRIGGER AS $$
BEGIN
    NEW.center_point := ST_SetSRID(ST_MakePoint(NEW.center_lng, NEW.center_lat), 4326)::geography;
    NEW.boundary_geom := ST_MakeEnvelope(NEW.min_lng, NEW.min_lat, NEW.max_lng, NEW.max_lat, 4326);
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_jurisdictions_geo BEFORE INSERT OR UPDATE ON jurisdictions
    FOR EACH ROW EXECUTE FUNCTION sync_jurisdiction_geoms();
