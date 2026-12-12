-- ============================================================
--  BloodLink — Community Blood Donor Registry
--  Database: SQLite  (compatible with MySQL / PostgreSQL)
-- ============================================================

PRAGMA foreign_keys = ON;

-- ── 1. DONORS ────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS donors (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    full_name       TEXT    NOT NULL,
    age             INTEGER NOT NULL CHECK(age BETWEEN 18 AND 65),
    blood_group     TEXT    NOT NULL CHECK(blood_group IN ('A+','A-','B+','B-','O+','O-','AB+','AB-')),
    weight_kg       REAL    NOT NULL CHECK(weight_kg >= 50),
    city            TEXT    NOT NULL,
    area            TEXT,
    phone           TEXT    NOT NULL UNIQUE,
    email           TEXT,
    email_notifications INTEGER NOT NULL DEFAULT 1,
    last_donation   DATE,                        -- NULL = never donated
    is_available    INTEGER NOT NULL DEFAULT 1,  -- 1 = available, 0 = not
    is_verified     INTEGER NOT NULL DEFAULT 0,  -- admin verified
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- ── 2. HOSPITALS ─────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS hospitals (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    name            TEXT    NOT NULL,
    city            TEXT    NOT NULL,
    address         TEXT,
    contact_phone   TEXT    NOT NULL,
    is_verified     INTEGER NOT NULL DEFAULT 0,
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- ── 3. EMERGENCY REQUESTS ────────────────────────────────────
CREATE TABLE IF NOT EXISTS emergency_requests (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    hospital_id     INTEGER REFERENCES hospitals(id) ON DELETE SET NULL,
    hospital_name   TEXT,
    requester_name  TEXT    NOT NULL,
    requester_email TEXT,
    email_notifications INTEGER NOT NULL DEFAULT 1,
    blood_group     TEXT    NOT NULL CHECK(blood_group IN ('A+','A-','B+','B-','O+','O-','AB+','AB-')),
    units_needed    INTEGER NOT NULL CHECK(units_needed BETWEEN 1 AND 10),
    location        TEXT    NOT NULL,
    city            TEXT,
    area            TEXT,
    urgency         TEXT    NOT NULL CHECK(urgency IN ('critical','urgent','normal')),
    contact_phone   TEXT    NOT NULL,
    notes           TEXT,
    status          TEXT    NOT NULL DEFAULT 'open'
                            CHECK(status IN ('open','fulfilled','expired','cancelled')),
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
    expires_at      DATETIME
);

-- ── 4. DONOR RESPONSES ───────────────────────────────────────
CREATE TABLE IF NOT EXISTS donor_responses (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    request_id      INTEGER NOT NULL REFERENCES emergency_requests(id) ON DELETE CASCADE,
    donor_id        INTEGER NOT NULL REFERENCES donors(id) ON DELETE CASCADE,
    response        TEXT    NOT NULL CHECK(response IN ('accepted','declined','pending')),
    responded_at    DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(request_id, donor_id)   -- one response per donor per request
);

-- ── 5. NOTIFICATIONS ─────────────────────────────────────────
CREATE TABLE IF NOT EXISTS notifications (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    donor_id        INTEGER NOT NULL REFERENCES donors(id) ON DELETE CASCADE,
    request_id      INTEGER NOT NULL REFERENCES emergency_requests(id) ON DELETE CASCADE,
    channel         TEXT    NOT NULL CHECK(channel IN ('sms','email','whatsapp')),
    status          TEXT    NOT NULL DEFAULT 'sent' CHECK(status IN ('sent','delivered','failed')),
    sent_at         DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- ── EMAIL LOG ─────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS email_log (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    event_type   TEXT    NOT NULL,
    request_id   INTEGER NOT NULL,
    recipient    TEXT    NOT NULL,
    status       TEXT    NOT NULL DEFAULT 'pending'
                         CHECK(status IN ('pending','sent','failed','rate_limited')),
    attempts     INTEGER NOT NULL DEFAULT 0,
    sent_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(event_type, request_id, recipient)
);

-- ── 7. ADMIN USERS ────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS admins (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    username        TEXT    NOT NULL UNIQUE,
    password_hash   TEXT    NOT NULL,   -- store bcrypt hash, never plain text
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- ── INDEXES ──────────────────────────────────────────────────
CREATE INDEX IF NOT EXISTS idx_donors_blood    ON donors(blood_group);
CREATE INDEX IF NOT EXISTS idx_donors_city     ON donors(city);
CREATE INDEX IF NOT EXISTS idx_donors_avail    ON donors(is_available);
CREATE INDEX IF NOT EXISTS idx_req_blood       ON emergency_requests(blood_group);
CREATE INDEX IF NOT EXISTS idx_req_status      ON emergency_requests(status);
CREATE INDEX IF NOT EXISTS idx_resp_request    ON donor_responses(request_id);
CREATE INDEX IF NOT EXISTS idx_email_log_hour  ON email_log(event_type, recipient, sent_at);

-- ── SEED DATA ────────────────────────────────────────────────
INSERT OR IGNORE INTO hospitals(name, city, address, contact_phone, is_verified) VALUES
  ('Manipal Hospital',  'Whitefield',  '98 HAL Airport Rd',    '+918012345678', 1),
  ('Fortis Hospital',   'Indiranagar', '154/9 Bannerghatta Rd', '+918098765432', 1),
  ('Apollo Hospital',   'Koramangala', '154 Koramangala 6th Blk','+918055556666',1);

INSERT OR IGNORE INTO donors(full_name, age, blood_group, weight_kg, city, phone, last_donation, is_available, is_verified) VALUES
  ('Arjun Sharma',  28, 'O+',  72, 'Koramangala', '+919876543210', '2024-09-01', 1, 1),
  ('Priya Nair',    24, 'A+',  58, 'Indiranagar',  '+919123456789', NULL,         1, 1),
  ('Rahul Verma',   35, 'B+',  80, 'Whitefield',   '+918765432109', '2025-03-10', 0, 1),
  ('Sneha Reddy',   22, 'AB+', 55, 'Koramangala', '+919988776655', '2024-06-15', 1, 1),
  ('Vikram Singh',  30, 'O-',  90, 'HSR Layout',   '+919345678901', NULL,         1, 1),
  ('Ananya Iyer',   27, 'A-',  62, 'Indiranagar',  '+918877665544', '2024-11-20', 1, 1),
  ('Karan Mehta',   32, 'B-',  75, 'Whitefield',   '+917766554433', '2025-04-01', 0, 1),
  ('Divya Pillai',  26, 'O+',  60, 'HSR Layout',   '+916655443322', '2024-08-10', 1, 1);

INSERT OR IGNORE INTO emergency_requests(hospital_id, requester_name, blood_group, units_needed, location, urgency, contact_phone, status) VALUES
  (1, 'Dr. Meena',   'O+',  2, 'Whitefield',  'critical', '+918012345678', 'open'),
  (2, 'Dr. Suresh',  'AB-', 1, 'Indiranagar', 'urgent',   '+918098765432', 'open'),
  (3, 'Dr. Kavitha', 'B+',  3, 'Koramangala', 'normal',   '+918055556666', 'open');

-- ── USEFUL VIEWS ─────────────────────────────────────────────

-- Eligible donors (age ok, weight ok, 90-day cooldown passed)
CREATE VIEW IF NOT EXISTS eligible_donors AS
SELECT *
FROM   donors
WHERE  is_available = 1
  AND  is_verified  = 1
  AND  (last_donation IS NULL
        OR CAST(julianday('now') - julianday(last_donation) AS INTEGER) >= 90);

-- Open requests with hospital name
CREATE VIEW IF NOT EXISTS open_requests AS
SELECT er.*, h.name AS hospital_name
FROM   emergency_requests er
LEFT JOIN hospitals h ON h.id = er.hospital_id
WHERE  er.status = 'open';
