-- CivicPulse India (Maharashtra) Reference & Demonstration Configuration (V2)
INSERT INTO app_settings (setting_key, setting_value) VALUES
    ('ai_enabled', 'true'),
    ('platform_notice', 'Demonstration Environment (India · Maharashtra) — Sample municipal wards, departments, NGOs, and civic records are explicitly labeled.');

INSERT INTO departments (code, name, description, contact_email, is_demo_entity) VALUES
    ('ROADS', 'Road Maintenance Department (Demo)', 'Maintains municipal tar & concrete roads, potholes, speed-breakers, and pedestrian footpaths.', 'roads.demo@civicpulse.in', TRUE),
    ('WATER', 'Water Supply Department (Demo)', 'Manages municipal potable water pipelines, overhead tank valves, and street-level leakages.', 'water.demo@civicpulse.in', TRUE),
    ('SANITATION', 'Sanitation & Solid Waste Department (Demo)', 'Oversees door-to-door waste collection, community bins, and public swachhata facilities.', 'sanitation.demo@civicpulse.in', TRUE),
    ('ELECTRICAL', 'Electrical & Street Lighting Department (Demo)', 'Maintains LED streetlamps, high-mast junction poles, and school-zone pedestrian beacons.', 'electrical.demo@civicpulse.in', TRUE),
    ('DRAINAGE', 'Stormwater & Drainage Engineering Department (Demo)', 'Clears monsoon stormwater chambers, nallah gratings, and waterlogged chowks.', 'drainage.demo@civicpulse.in', TRUE),
    ('ACCESSIBILITY', 'Public Footpath & Accessibility Cell (Demo)', 'Audits tactile paving, wheelchair curb ramps, and barrier-free civic crossings.', 'access.demo@civicpulse.in', TRUE);

INSERT INTO jurisdictions (code, name, center_lat, center_lng, radius_km, min_lat, max_lat, min_lng, max_lng, description, is_demo) VALUES
    ('WARD-1', 'Pune · Shivajinagar & Deccan (PMC)', 18.5204, 73.8567, 6.0, 18.470, 18.570, 73.800, 73.910, 'Deccan Gymkhana, FC Road, JM Road, and Mula-Mutha riverfront corridor (Demo Ward).', TRUE),
    ('WARD-2', 'Mumbai · Dadar & Worli (BMC G-South)', 19.0178, 72.8478, 6.0, 18.970, 19.065, 72.805, 72.890, 'Dadar TT, Shivaji Park, Lower Parel, and Worli Sea Face civic sector (Demo Ward).', TRUE),
    ('WARD-3', 'Nashik · Panchavati & Godavari Ghat (NMC)', 20.0059, 73.7897, 6.0, 19.960, 20.055, 73.740, 73.840, 'Godavari riverfront ghats, College Road, and Panchavati civic zone (Demo Ward).', TRUE),
    ('WARD-4', 'Yeola · Station Road & Town Core (Yeola MC)', 20.0422, 74.4894, 4.5, 20.010, 20.075, 74.455, 74.525, 'Yeola Station Road, Paithani weavers market, and municipal bus stand zone (Demo Ward).', TRUE),
    ('WARD-5', 'Nagpur · Sitabuldi & Ambazari (NMC)', 21.1458, 79.0882, 6.5, 21.100, 21.195, 79.035, 79.140, 'Sitabuldi Zero Mile, Dharampeth, and Ambazari Lake catchment (Demo Ward).', TRUE),
    ('WARD-6', 'Chhatrapati Sambhajinagar · CIDCO & Kranti Chowk (CSMC)', 19.8762, 75.3433, 6.0, 19.830, 19.925, 75.290, 75.395, 'Kranti Chowk, Jalna Road, and CIDCO Town Centre civic sector (Demo Ward).', TRUE);

INSERT INTO complaint_categories (code, name, description, default_priority) VALUES
    ('POTHOLES', 'Potholes', 'Deep tar/concrete road craters, sunken manhole surrounds, and monsoon road damage.', 'HIGH'),
    ('DAMAGED_ROADS', 'Damaged Roads', 'Cracked carriageways, broken paver blocks, and uneven pedestrian footpaths.', 'MEDIUM'),
    ('BROKEN_STREETLIGHTS', 'Broken Streetlights', 'LED streetlamp outages, exposed junction boxes, or dark school/bus-stop crossings.', 'MEDIUM'),
    ('GARBAGE_ACCUMULATION', 'Garbage Accumulation', 'Overflowing community waste points, uncleared debris, and unsegregated dumping.', 'MEDIUM'),
    ('WATER_LEAKAGE', 'Water Leakage', 'Leaking municipal supply mains, broken valve chambers, and continuous potable water loss.', 'HIGH'),
    ('BLOCKED_DRAINS', 'Blocked Drains', 'Clogged stormwater chambers, silted roadside gutters, and monsoon waterlogging.', 'HIGH'),
    ('ACCESSIBILITY_BARRIERS', 'Accessibility Barriers', 'Missing wheelchair curb ramps, encroached tactile tiles, and blocked footpaths.', 'HIGH'),
    ('PUBLIC_SANITATION', 'Public Sanitation', 'Public toilet maintenance issues, open drain odour, and market hygiene hazards.', 'HIGH'),
    ('OTHER_INFRA', 'Other Infrastructure Issues', 'Damaged bus-stop shelters, park benches, signage, or uncategorized civic assets.', 'LOW');

-- Default SLA Policies across all 9 categories and 4 priorities
INSERT INTO sla_policies (category_id, priority, acknowledge_hours, resolve_hours)
SELECT c.id, p.priority, p.ack_h, p.res_h
FROM complaint_categories c
CROSS JOIN (
    VALUES
        ('CRITICAL', 2, 12),
        ('HIGH', 6, 36),
        ('MEDIUM', 12, 72),
        ('LOW', 24, 120)
) AS p(priority, ack_h, res_h);

-- Configurable Hybrid Routing Rules (Intentionally leaving OTHER_INFRA unmapped to demonstrate Manual Triage)
INSERT INTO routing_rules (category_id, jurisdiction_id, department_id, priority_order, notes)
SELECT c.id, j.id, d.id, 1, 'Pune Shivajinagar & Deccan potholes routed to Road Maintenance Department (Demo)'
FROM complaint_categories c, jurisdictions j, departments d
WHERE c.code = 'POTHOLES' AND j.code = 'WARD-1' AND d.code = 'ROADS';

INSERT INTO routing_rules (category_id, jurisdiction_id, department_id, priority_order, notes)
SELECT c.id, j.id, d.id, 1, 'Yeola water leakage routed to Water Supply Department (Demo)'
FROM complaint_categories c, jurisdictions j, departments d
WHERE c.code = 'WATER_LEAKAGE' AND j.code = 'WARD-4' AND d.code = 'WATER';

INSERT INTO routing_rules (category_id, jurisdiction_id, department_id, priority_order, notes)
SELECT c.id, NULL, d.id, 10, 'Statewide municipal fallback rule for ' || c.name
FROM complaint_categories c
JOIN departments d ON (
    (c.code IN ('POTHOLES', 'DAMAGED_ROADS') AND d.code = 'ROADS') OR
    (c.code = 'BROKEN_STREETLIGHTS' AND d.code = 'ELECTRICAL') OR
    (c.code IN ('GARBAGE_ACCUMULATION', 'PUBLIC_SANITATION') AND d.code = 'SANITATION') OR
    (c.code = 'WATER_LEAKAGE' AND d.code = 'WATER') OR
    (c.code = 'BLOCKED_DRAINS' AND d.code = 'DRAINAGE') OR
    (c.code = 'ACCESSIBILITY_BARRIERS' AND d.code = 'ACCESSIBILITY')
);

INSERT INTO organizations (
    name, org_type, registration_number, description, contact_email, contact_phone,
    operating_hours, supported_services, supported_animal_cases, service_zones,
    verification_status, verification_notes, is_accepting_cases, is_demo
) VALUES
    ('Sahyadri Pashu Seva Trust (Demo)', 'ANIMAL_RESCUE', 'NGO-MH-AC-2024-108',
     'Sample demonstration veterinary triage and street animal rescue collective operating ambulance vans across Pune, Mumbai, Nashik, and Yeola corridors.',
     'dispatch@sahyadripashu.demo', '+91 20 2553 4120', '06:00 - 23:00 IST Daily',
     'Emergency Street Dog & Cattle Rescue, Shelter Transfer, Clinic Stabilization',
     'INJURED,SICK,TRAPPED,ABANDONED,SHELTER_NEEDED', 'WARD-1,WARD-2,WARD-3,WARD-4',
     'VERIFIED', 'Sample demonstration NGO registration record (fictional entity for evaluation).', TRUE, TRUE),
    ('Mula-Mutha & Godavari River Collective (Demo)', 'ENVIRONMENT', 'NGO-MH-ENV-2023-412',
     'Sample demonstration volunteer watershed coalition coordinating ghat cleanups, plastic weighing audits, and riparian reed restoration in Pune, Nashik, and Nagpur.',
     'stewards@rivercollective.demo', '+91 20 2612 8840', '07:00 - 18:00 IST Tue-Sun',
     'River Ghat Cleanup, Lake Restoration, Monsoon Drain Awareness', '', 'WARD-1,WARD-3,WARD-5',
     'VERIFIED', 'Sample demonstration environmental collective record (fictional entity for evaluation).', TRUE, TRUE),
    ('Harit Maharashtra Urban Forestry Trust (Demo)', 'ENVIRONMENT', 'NGO-MH-ENV-2025-089',
     'Sample demonstration native tree-planting network tracking 30, 90, and 180-day neem, banyan, and karanj sapling survival across Nashik, Yeola, and Chhatrapati Sambhajinagar.',
     'forestry@haritmaharashtra.demo', '+91 2559 266 310', '08:00 - 17:00 IST Mon-Sat',
     'Native Sapling Plantation, Tree-Guard Stewardship, Survival Audits', '', 'WARD-3,WARD-4,WARD-6',
     'VERIFIED', 'Sample demonstration urban forestry record (fictional entity for evaluation).', TRUE, TRUE),
    ('Vidarbha Nagarik Sahayata Mandal (Demo)', 'COMMUNITY_AID', 'NGO-MH-AID-2026-019',
     'Sample demonstration mutual-aid trust coordinating non-cash mobility aids, cleanup tools, and volunteer transport across Nagpur and Chhatrapati Sambhajinagar.',
     'aid@vidarbhasahayata.demo', '+91 712 254 7790', '09:30 - 18:30 IST Mon-Sat',
     'Non-Cash Equipment Sharing, Volunteer Transport, Citizen Support', '', 'WARD-5,WARD-6',
     'UNDER_REVIEW', 'Demonstration record awaiting admin verification review.', TRUE, TRUE);
