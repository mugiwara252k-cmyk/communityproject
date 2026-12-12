-- ============================================================
--  BloodLink — Email Service Migration
--  Run once on an existing database; ApiServer applies these additions at startup.
-- ============================================================

-- Run once on existing databases. New databases get these columns from BloodDonorDB.sql.
-- 1. Matching and contact fields
ALTER TABLE donors ADD COLUMN area TEXT;
ALTER TABLE donors ADD COLUMN email_notifications INTEGER NOT NULL DEFAULT 1;
ALTER TABLE emergency_requests ADD COLUMN hospital_name TEXT;
ALTER TABLE emergency_requests ADD COLUMN requester_email TEXT;
ALTER TABLE emergency_requests ADD COLUMN email_notifications INTEGER NOT NULL DEFAULT 1;
ALTER TABLE emergency_requests ADD COLUMN city TEXT;
ALTER TABLE emergency_requests ADD COLUMN area TEXT;

-- 3. Email log — unique key prevents duplicate sends
CREATE TABLE IF NOT EXISTS email_log (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    event_type   TEXT    NOT NULL,
    request_id   INTEGER NOT NULL,
    recipient    TEXT    NOT NULL,
    status       TEXT    NOT NULL DEFAULT 'pending',
    attempts     INTEGER NOT NULL DEFAULT 0,
    sent_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(event_type, request_id, recipient)
);

CREATE INDEX IF NOT EXISTS idx_email_log_hour ON email_log(event_type, recipient, sent_at);

-- 4. Add emails to seed donors (UPDATE existing rows by phone)
UPDATE donors SET email = 'arjun.sharma@example.com'  WHERE phone = '+919876543210';
UPDATE donors SET email = 'priya.nair@example.com'    WHERE phone = '+919123456789';
UPDATE donors SET email = 'rahul.verma@example.com'   WHERE phone = '+918765432109';
UPDATE donors SET email = 'sneha.reddy@example.com'   WHERE phone = '+919988776655';
UPDATE donors SET email = 'vikram.singh@example.com'  WHERE phone = '+919345678901';
UPDATE donors SET email = 'ananya.iyer@example.com'   WHERE phone = '+918877665544';
UPDATE donors SET email = 'karan.mehta@example.com'   WHERE phone = '+917766554433';
UPDATE donors SET email = 'divya.pillai@example.com'  WHERE phone = '+916655443322';
