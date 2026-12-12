import email.EmailLog;
import email.EmailService;
import email.EmailTemplates;
import email.EmailTriggers;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * EmailServiceTest — plain-Java unit tests (no JUnit needed).
 *
 * Run:
 *   javac -cp sqlite-jdbc.jar *.java email/*.java EmailServiceTest.java
 *   java  -cp .;sqlite-jdbc.jar EmailServiceTest   (Windows)
 *   java  -cp .:sqlite-jdbc.jar EmailServiceTest   (Linux/Mac)
 *
 * Uses a named, shared in-memory SQLite DB so each JDBC connection sees the same tables.
 * Uses a FakeEmailService that captures sent emails instead of calling Brevo.
 */
public class EmailServiceTest {

    // ── Fake email service — captures calls instead of sending ───────────────
    static class FakeEmailService extends EmailService {
        final List<String[]> sent = new ArrayList<>(); // [eventType, recipient, subject]
        boolean shouldFail = false;

        FakeEmailService(EmailLog log) { super(log); }

        @Override
        public void sendAsync(String eventType, int requestId,
                              String toEmail, String toName,
                              String subject, String htmlBody, String textBody) {
            if (!log().claim(eventType, requestId, toEmail)) return;
            if (shouldFail) {
                log().record(eventType, requestId, toEmail, "failed", 3);
                return;
            }
            sent.add(new String[]{eventType, toEmail, subject, htmlBody});
            log().record(eventType, requestId, toEmail, "sent", 1);
        }

        // expose log for assertions
        EmailLog log() {
            try {
                var f = EmailService.class.getDeclaredField("log");
                f.setAccessible(true);
                return (EmailLog) f.get(this);
            } catch (Exception e) { throw new RuntimeException(e); }
        }
    }

    // ── In-memory DB setup ────────────────────────────────────────────────────
    static final String MEM_URL = "jdbc:sqlite:file:emailservice_test?mode=memory&cache=shared";

    static Connection sharedConn; // keep alive so :memory: isn't dropped

    static void setupDb() throws SQLException {
        sharedConn = DriverManager.getConnection(MEM_URL);
        sharedConn.createStatement().execute("PRAGMA foreign_keys = ON");
        sharedConn.createStatement().executeUpdate(
            "CREATE TABLE donors ("
          + "  id INTEGER PRIMARY KEY AUTOINCREMENT,"
          + "  full_name TEXT, blood_group TEXT, city TEXT, area TEXT,"
          + "  phone TEXT, email TEXT, last_donation DATE,"
          + "  is_available INTEGER DEFAULT 1, is_verified INTEGER DEFAULT 1,"
          + "  email_notifications INTEGER DEFAULT 1)"
        );
        sharedConn.createStatement().executeUpdate(
            "CREATE TABLE hospitals (id INTEGER PRIMARY KEY, name TEXT, city TEXT)"
        );
        sharedConn.createStatement().executeUpdate(
            "CREATE TABLE emergency_requests ("
          + "  id INTEGER PRIMARY KEY AUTOINCREMENT,"
          + "  hospital_id INTEGER, hospital_name TEXT, requester_name TEXT, requester_email TEXT,"
          + "  email_notifications INTEGER DEFAULT 1, city TEXT, area TEXT,"
          + "  blood_group TEXT, units_needed INTEGER, location TEXT,"
          + "  urgency TEXT, contact_phone TEXT, status TEXT DEFAULT 'open')"
        );
        sharedConn.createStatement().executeUpdate(
            "CREATE TABLE email_log ("
          + "  id INTEGER PRIMARY KEY AUTOINCREMENT,"
          + "  event_type TEXT, request_id INTEGER, recipient TEXT,"
          + "  status TEXT DEFAULT 'sent', attempts INTEGER DEFAULT 1,"
          + "  sent_at DATETIME DEFAULT CURRENT_TIMESTAMP,"
          + "  UNIQUE(event_type, request_id, recipient))"
        );
        sharedConn.createStatement().executeUpdate(
            "CREATE TABLE donor_responses ("
          + "  id INTEGER PRIMARY KEY AUTOINCREMENT,"
          + "  request_id INTEGER, donor_id INTEGER, response TEXT,"
          + "  UNIQUE(request_id, donor_id))"
        );
    }

    static void clearTables() throws SQLException {
        for (String t : new String[]{"donors","emergency_requests","email_log","donor_responses"})
            sharedConn.createStatement().executeUpdate("DELETE FROM " + t);
    }

    static int insertDonor(String name, String blood, String city, String area,
                            String email, String lastDonation,
                            int available, int notifications) throws SQLException {
        PreparedStatement ps = sharedConn.prepareStatement(
            "INSERT INTO donors(full_name,blood_group,city,area,phone,email,"
          + "last_donation,is_available,is_verified,email_notifications) "
          + "VALUES(?,?,?,?,?,?,?,?,1,?)", Statement.RETURN_GENERATED_KEYS);
        ps.setString(1, name);   ps.setString(2, blood);
        ps.setString(3, city);   ps.setString(4, area);
        ps.setString(5, "+910000000000"); ps.setString(6, email);
        ps.setString(7, lastDonation);
        ps.setInt(8, available); ps.setInt(9, notifications);
        ps.executeUpdate();
        return ps.getGeneratedKeys().getInt(1);
    }

    static int insertRequest(String blood, String location, String urgency,
                              String requesterEmail) throws SQLException {
        PreparedStatement ps = sharedConn.prepareStatement(
            "INSERT INTO emergency_requests"
          + "(requester_name,requester_email,blood_group,units_needed,location,urgency,contact_phone) "
          + "VALUES('Dr. Test',?,?,2,?,?,'0000000000')", Statement.RETURN_GENERATED_KEYS);
        ps.setString(1, requesterEmail); ps.setString(2, blood);
        ps.setString(3, location);       ps.setString(4, urgency);
        ps.executeUpdate();
        return ps.getGeneratedKeys().getInt(1);
    }

    // ── Test runner ───────────────────────────────────────────────────────────
    static int passed = 0, failed = 0;

    static void test(String name, Runnable body) {
        try {
            clearTables();
            body.run();
            System.out.println("  ✅ PASS: " + name);
            passed++;
        } catch (AssertionError | Exception e) {
            System.out.println("  ❌ FAIL: " + name + " — " + e.getMessage());
            failed++;
        }
    }

    static void assertEqual(Object expected, Object actual, String msg) {
        if (!expected.equals(actual))
            throw new AssertionError(msg + " — expected: " + expected + ", got: " + actual);
    }

    static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    // ── Tests ─────────────────────────────────────────────────────────────────
    public static void main(String[] args) throws Exception {
        setupDb();
        EmailLog log = new EmailLog(MEM_URL) {
            @Override public boolean isRateLimited(String recipient) {
                try {
                    PreparedStatement ps = sharedConn.prepareStatement(
                        "SELECT COUNT(*) FROM email_log WHERE event_type='request_alert' "
                      + "AND recipient=? AND status='sent'");
                    ps.setString(1, recipient);
                    ResultSet rs = ps.executeQuery();
                    return rs.next() && rs.getInt(1) >= 3;
                } catch (SQLException ex) { return false; }
            }
            @Override public void record(String e, int r, String rec, String s, int a) {
                try {
                    PreparedStatement ps = sharedConn.prepareStatement(
                        "INSERT OR REPLACE INTO email_log"
                      + "(event_type,request_id,recipient,status,attempts,sent_at) "
                      + "VALUES(?,?,?,?,?,datetime('now'))");
                    ps.setString(1,e); ps.setInt(2,r); ps.setString(3,rec);
                    ps.setString(4,s); ps.setInt(5,a);
                    ps.executeUpdate();
                } catch (SQLException ex) { System.err.println(ex.getMessage()); }
            }
        };

        System.out.println("\n=== BloodLink Email Service Tests ===\n");

        // 1. No matching donors in city
        test("No matching donors — no emails sent", () -> {
            try {
                int reqId = insertRequest("O-", "Pune", "urgent", "req@test.com");
                // Only an A+ donor exists — incompatible with O-
                insertDonor("Donor A", "A+", "Pune", null, "a@test.com", null, 1, 1);
                FakeEmailService fake = new FakeEmailService(log);
                EmailTriggers t = new EmailTriggers(MEM_URL, fake, log) {};
                t.onRequestCreated(reqId, "O-", 1, "City Hospital", "Pune", "urgent");
                Thread.sleep(200);
                assertEqual(0, fake.sent.size(), "email count");
            } catch (Exception e) { throw new RuntimeException(e); }
        });

        // 2. Ineligible donor (donated 30 days ago — still in cooldown)
        test("Ineligible donor (cooldown) — no email sent", () -> {
            try {
                int reqId = insertRequest("O+", "Mumbai", "critical", "req@test.com");
                // last_donation 30 days ago = still in 90-day cooldown
                String recent = java.time.LocalDate.now().minusDays(30).toString();
                insertDonor("Recent Donor", "O+", "Mumbai", null, "recent@test.com", recent, 1, 1);
                FakeEmailService fake = new FakeEmailService(log);
                EmailTriggers t = new EmailTriggers(MEM_URL, fake, log) {};
                t.onRequestCreated(reqId, "O+", 1, "Hospital", "Mumbai", "critical");
                Thread.sleep(200);
                assertEqual(0, fake.sent.size(), "email count");
            } catch (Exception e) { throw new RuntimeException(e); }
        });

        // 3. Paused donor (is_available = 0)
        test("Paused donor — no email sent", () -> {
            try {
                int reqId = insertRequest("B+", "Delhi", "normal", "req@test.com");
                insertDonor("Paused Donor", "B+", "Delhi", null, "paused@test.com", null, 0, 1);
                FakeEmailService fake = new FakeEmailService(log);
                EmailTriggers t = new EmailTriggers(MEM_URL, fake, log) {};
                t.onRequestCreated(reqId, "B+", 1, "Hospital", "Delhi", "normal");
                Thread.sleep(200);
                assertEqual(0, fake.sent.size(), "email count");
            } catch (Exception e) { throw new RuntimeException(e); }
        });

        // 4. Incompatible blood group
        test("Incompatible blood group — no email sent", () -> {
            try {
                int reqId = insertRequest("AB-", "Chennai", "urgent", "req@test.com");
                // O+ cannot donate to AB-
                insertDonor("Wrong Blood", "O+", "Chennai", null, "wrong@test.com", null, 1, 1);
                FakeEmailService fake = new FakeEmailService(log);
                EmailTriggers t = new EmailTriggers(MEM_URL, fake, log) {};
                t.onRequestCreated(reqId, "AB-", 1, "Hospital", "Chennai", "urgent");
                Thread.sleep(200);
                assertEqual(0, fake.sent.size(), "email count");
            } catch (Exception e) { throw new RuntimeException(e); }
        });

        // 5. Duplicate send prevented
        test("Duplicate send prevented by email_log", () -> {
            try {
                int reqId = insertRequest("O+", "Kolkata", "urgent", "req@test.com");
                insertDonor("Good Donor", "O+", "Kolkata", null, "good@test.com", null, 1, 1);
                FakeEmailService fake = new FakeEmailService(log);
                EmailTriggers t = new EmailTriggers(MEM_URL, fake, log) {};
                t.onRequestCreated(reqId, "O+", 1, "Hospital", "Kolkata", "urgent");
                Thread.sleep(200);
                int firstCount = fake.sent.size();
                // Fire again for same request — should be blocked by dedup
                t.onRequestCreated(reqId, "O+", 1, "Hospital", "Kolkata", "urgent");
                Thread.sleep(200);
                assertEqual(firstCount, fake.sent.size(), "no new emails on duplicate trigger");
            } catch (Exception e) { throw new RuntimeException(e); }
        });

        test("Donor request alerts are capped at three per hour", () -> {
            try {
                insertDonor("Rate Limited Donor", "O+", "Kolkata", null,
                    "limit@test.com", null, 1, 1);
                FakeEmailService fake = new FakeEmailService(log);
                EmailTriggers t = new EmailTriggers(MEM_URL, fake, log) {};
                for (int i = 0; i < 4; i++) {
                    int reqId = insertRequest("O+", "Kolkata", "urgent", "req@test.com");
                    t.onRequestCreated(reqId, "O+", 1, "Hospital", "Kolkata", "urgent");
                }
                assertEqual(3, fake.sent.size(), "email count");
            } catch (Exception e) { throw new RuntimeException(e); }
        });

        // 6. Email provider failure — request creation still succeeds
        test("Email provider failure does not break request creation", () -> {
            try {
                int reqId = insertRequest("A+", "Hyderabad", "normal", "req@test.com");
                insertDonor("Donor", "A+", "Hyderabad", null, "d@test.com", null, 1, 1);
                FakeEmailService fake = new FakeEmailService(log);
                fake.shouldFail = true;
                EmailTriggers t = new EmailTriggers(MEM_URL, fake, log) {};
                // Must not throw
                t.onRequestCreated(reqId, "A+", 1, "Hospital", "Hyderabad", "normal");
                Thread.sleep(200);
                // reqId was returned before trigger — request exists
                assertTrue(reqId > 0, "request was created despite email failure");
            } catch (Exception e) { throw new RuntimeException(e); }
        });

        // 7. Phone number only in accept email, NOT in request alert or donor available
        test("Phone number only in donor-accepted email", () -> {
            String alertHtml = EmailTemplates.requestAlertHtml(
                "Arjun", "O+", 2, "Hospital", "Area", "urgent", "http://link");
            String availHtml = EmailTemplates.donorAvailableHtml(
                "Dr. Test", "Arjun", "O+", "Area", "Hospital", "http://link");
            String acceptHtml = EmailTemplates.donorAcceptedHtml(
                "Dr. Test", "Arjun Sharma", "O+", "Area", "+919876543210", "Hospital");

            assertTrue(!alertHtml.contains("+919876543210"),
                "request alert must NOT contain phone");
            assertTrue(!availHtml.contains("+919876543210"),
                "donor available must NOT contain phone");
            assertTrue(acceptHtml.contains("+919876543210"),
                "donor accepted MUST contain phone");
        });

        // 8. Unsubscribed donor skipped
        test("Unsubscribed donor (email_notifications=0) — no email sent", () -> {
            try {
                int reqId = insertRequest("B-", "Jaipur", "urgent", "req@test.com");
                insertDonor("Unsub Donor", "B-", "Jaipur", null, "unsub@test.com", null, 1, 0);
                FakeEmailService fake = new FakeEmailService(log);
                EmailTriggers t = new EmailTriggers(MEM_URL, fake, log) {};
                t.onRequestCreated(reqId, "B-", 1, "Hospital", "Jaipur", "urgent");
                Thread.sleep(200);
                assertEqual(0, fake.sent.size(), "email count");
            } catch (Exception e) { throw new RuntimeException(e); }
        });

        test("Unsubscribed requester receives no donor-available email", () -> {
            try {
                int reqId = insertRequest("O+", "Bengaluru", "urgent", "req@test.com");
                sharedConn.createStatement().executeUpdate(
                    "UPDATE emergency_requests SET email_notifications=0 WHERE id=" + reqId);
                int donorId = insertDonor("Available Donor", "O+", "Bengaluru",
                    "Koramangala", "donor@test.com", null, 1, 1);
                FakeEmailService fake = new FakeEmailService(log);
                EmailTriggers t = new EmailTriggers(MEM_URL, fake, log) {};
                t.onDonorAvailable(donorId, "O+", "Bengaluru", "Koramangala");
                Thread.sleep(200);
                assertEqual(0, fake.sent.size(), "email count");
            } catch (Exception e) { throw new RuntimeException(e); }
        });

        test("Available compatible donor notifies requester in same city", () -> {
            try {
                insertRequest("A+", "Bengaluru", "urgent", "req@test.com");
                int donorId = insertDonor("Available Donor", "O+", "Bengaluru",
                    "Koramangala", "donor@test.com", null, 1, 1);
                FakeEmailService fake = new FakeEmailService(log);
                EmailTriggers t = new EmailTriggers(MEM_URL, fake, log) {};
                t.onDonorAvailable(donorId, "O+", "Bengaluru", "Koramangala");
                Thread.sleep(200);
                assertEqual(1, fake.sent.size(), "email count");
                assertEqual("donor_available", fake.sent.get(0)[0], "event type");
            } catch (Exception e) { throw new RuntimeException(e); }
        });

        test("Paused or recently-donated donor does not notify requester", () -> {
            try {
                insertRequest("A+", "Bengaluru", "urgent", "req@test.com");
                int pausedId = insertDonor("Paused Donor", "O+", "Bengaluru",
                    "Central", "paused@test.com", null, 0, 1);
                int recentId = insertDonor("Recent Donor", "O+", "Bengaluru",
                    "Central", "recent@test.com",
                    java.time.LocalDate.now().minusDays(30).toString(), 1, 1);
                FakeEmailService fake = new FakeEmailService(log);
                EmailTriggers t = new EmailTriggers(MEM_URL, fake, log) {};
                t.onDonorAvailable(pausedId, "O+", "Bengaluru", "Central");
                t.onDonorAvailable(recentId, "O+", "Bengaluru", "Central");
                assertEqual(0, fake.sent.size(), "email count");
            } catch (Exception e) { throw new RuntimeException(e); }
        });

        // Eligible donor in same city gets email
        test("Eligible compatible donor in same city receives email", () -> {
            try {
                int reqId = insertRequest("O+", "Bengaluru", "critical", "req@test.com");
                insertDonor("Arjun Sharma", "O+", "Bengaluru", "Koramangala",
                    "arjun@test.com", null, 1, 1);
                FakeEmailService fake = new FakeEmailService(log);
                EmailTriggers t = new EmailTriggers(MEM_URL, fake, log) {};
                t.onRequestCreated(reqId, "O+", 2, "Manipal Hospital", "Bengaluru", "critical");
                Thread.sleep(300);
                assertEqual(1, fake.sent.size(), "email count");
                assertEqual("request_alert", fake.sent.get(0)[0], "event type");
                assertEqual("arjun@test.com", fake.sent.get(0)[1], "recipient");
                assertTrue(fake.sent.get(0)[2].contains("O+"), "subject contains blood group");
            } catch (Exception e) { throw new RuntimeException(e); }
        });

        test("No eligible same-city donor widens search to other cities", () -> {
            try {
                int reqId = insertRequest("O-", "Pune", "urgent", "req@test.com");
                insertDonor("Out-of-city Donor", "O-", "Mumbai", null,
                    "mumbai@test.com", null, 1, 1);
                FakeEmailService fake = new FakeEmailService(log);
                EmailTriggers t = new EmailTriggers(MEM_URL, fake, log) {};
                t.onRequestCreated(reqId, "O-", 1, "Hospital", "Pune", "urgent");
                Thread.sleep(200);
                assertEqual(1, fake.sent.size(), "email count");
                assertEqual("mumbai@test.com", fake.sent.get(0)[1], "recipient");
            } catch (Exception e) { throw new RuntimeException(e); }
        });

        // ── Summary ───────────────────────────────────────────────────────────
        System.out.println("\n─────────────────────────────────────────");
        System.out.println("Results: " + passed + " passed, " + failed + " failed");
        System.out.println("─────────────────────────────────────────");
        if (failed > 0) System.exit(1);
    }
}
