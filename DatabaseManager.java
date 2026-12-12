import email.EmailTriggers;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * DatabaseManager — JDBC layer for BloodLink (SQLite).
 *
 * Compile:  javac -cp sqlite-jdbc.jar DatabaseManager.java DonorEligibility.java Main.java email/*.java
 * Run:      java  -cp .:sqlite-jdbc.jar Main
 * JAR:      https://github.com/xerial/sqlite-jdbc/releases  (sqlite-jdbc-3.x.x.jar)
 */
public class DatabaseManager {

    private final String dbUrl;

    // Injected by the active entry point; null-safe for the console demo.
    private EmailTriggers triggers;

    public DatabaseManager() {
        this("jdbc:sqlite:bloodlink.db");
    }

    public DatabaseManager(String dbUrl) {
        this.dbUrl = dbUrl;
    }

    public void setTriggers(EmailTriggers triggers) {
        this.triggers = triggers;
    }

    public boolean setDonorEmailNotifications(int donorId, boolean enabled) {
        return updateEmailNotifications("donors", donorId, enabled);
    }

    public boolean setRequesterEmailNotifications(int requestId, boolean enabled) {
        return updateEmailNotifications("emergency_requests", requestId, enabled);
    }

    public boolean setDonorVerified(int donorId, boolean verified) {
        try (Connection conn = connect()) {
            boolean wasVerified;
            boolean available;
            String blood;
            String city;
            String area;
            try (PreparedStatement query = conn.prepareStatement(
                    "SELECT is_verified,is_available,blood_group,city,area FROM donors WHERE id=?")) {
                query.setInt(1, donorId);
                try (ResultSet rs = query.executeQuery()) {
                    if (!rs.next()) return false;
                    wasVerified = rs.getInt("is_verified") == 1;
                    available = rs.getInt("is_available") == 1;
                    blood = rs.getString("blood_group");
                    city = rs.getString("city");
                    area = rs.getString("area");
                }
            }
            try (PreparedStatement update = conn.prepareStatement(
                    "UPDATE donors SET is_verified=? WHERE id=?")) {
                update.setInt(1, verified ? 1 : 0);
                update.setInt(2, donorId);
                if (update.executeUpdate() == 0) return false;
            }
            if (verified && !wasVerified && available && triggers != null) {
                triggers.onDonorAvailable(donorId, blood, city, area);
            }
            return true;
        } catch (SQLException e) {
            System.err.println("[DB] donor verification update failed: " + e.getMessage());
            return false;
        }
    }

    private boolean updateEmailNotifications(String table, int id, boolean enabled) {
        String sql = "UPDATE " + table + " SET email_notifications=? WHERE id=?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, enabled ? 1 : 0);
            ps.setInt(2, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            System.err.println("[DB] email notification preference update failed: " + e.getMessage());
            return false;
        }
    }

    // ── Connection ─────────────────────────────────────────────────────────────
    private Connection connect() throws SQLException {
        Connection conn = DriverManager.getConnection(dbUrl);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
        return conn;
    }

    // ── Init: run schema SQL ───────────────────────────────────────────────────
    public boolean initSchema(String schemaSql) {
        try (Connection conn = connect(); Statement st = conn.createStatement()) {
            for (String stmt : schemaSql.split(";")) {
                String s = stmt.trim();
                if (!s.isEmpty()) st.execute(s);
            }
            ensureEmailSchema(conn);
            System.out.println("[DB] Schema initialised.");
            return true;
        } catch (SQLException e) {
            System.err.println("[DB] Schema error: " + e.getMessage());
            return false;
        }
    }

    private void ensureEmailSchema(Connection conn) throws SQLException {
        ensureColumn(conn, "donors", "area", "TEXT");
        ensureColumn(conn, "donors", "email_notifications",
                     "INTEGER NOT NULL DEFAULT 1");
        ensureColumn(conn, "emergency_requests", "hospital_name", "TEXT");
        ensureColumn(conn, "emergency_requests", "requester_email", "TEXT");
        ensureColumn(conn, "emergency_requests", "email_notifications",
                     "INTEGER NOT NULL DEFAULT 1");
        ensureColumn(conn, "emergency_requests", "city", "TEXT");
        ensureColumn(conn, "emergency_requests", "area", "TEXT");
        try (Statement st = conn.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS email_log ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "event_type TEXT NOT NULL, request_id INTEGER NOT NULL,"
                + "recipient TEXT NOT NULL, status TEXT NOT NULL DEFAULT 'pending',"
                + "attempts INTEGER NOT NULL DEFAULT 0,"
                + "sent_at DATETIME DEFAULT CURRENT_TIMESTAMP,"
                + "UNIQUE(event_type, request_id, recipient))");
            st.execute("CREATE INDEX IF NOT EXISTS idx_email_log_hour "
                + "ON email_log(event_type, recipient, sent_at)");
            st.execute("CREATE INDEX IF NOT EXISTS idx_req_city_status "
                + "ON emergency_requests(city, status)");
        }
    }

    private void ensureColumn(Connection conn, String table, String column,
                              String definition) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) {
                if (column.equalsIgnoreCase(rs.getString("name"))) return;
            }
        }
        try (Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
        }
    }

    // ── Donor: insert ──────────────────────────────────────────────────────────
    public int addDonor(String name, int age, String blood, double weight,
                        String city, String phone, LocalDate lastDonation, boolean available) {
        return addDonor(name, age, blood, weight, city, null, phone, null, lastDonation, available);
    }

    public int addDonor(String name, int age, String blood, double weight,
                        String city, String area, String phone, String email,
                        LocalDate lastDonation, boolean available) {
        return addDonor(name, age, blood, weight, city, area, phone, email,
                        lastDonation, available, true);
    }

    public int addDonor(String name, int age, String blood, double weight,
                        String city, String area, String phone, String email,
                        LocalDate lastDonation, boolean available, boolean emailNotifications) {
        String sql = "INSERT INTO donors(full_name,age,blood_group,weight_kg,city,area,phone,email,"
                   + "last_donation,is_available,email_notifications) VALUES(?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setInt   (2, age);
            ps.setString(3, blood);
            ps.setDouble(4, weight);
            ps.setString(5, city);
            ps.setString(6, area);
            ps.setString(7, phone);
            ps.setString(8, email);
            ps.setString(9, lastDonation != null ? lastDonation.toString() : null);
            ps.setInt   (10, available ? 1 : 0);
            ps.setInt   (11, emailNotifications ? 1 : 0);
            ps.executeUpdate();
            int id;
            try (ResultSet rs = ps.getGeneratedKeys()) {
                id = rs.next() ? rs.getInt(1) : -1;
            }
            System.out.println("[DB] Donor added: " + name + " (id=" + id + ")");
            return id;
        } catch (SQLException e) {
            System.err.println("[DB] addDonor error: " + e.getMessage());
            return -1;
        }
    }

    // ── Donor: find eligible by blood group + city ─────────────────────────────
    public List<String> findEligibleDonors(String bloodGroup, String city) {
        // Compatible donor blood groups for the requested blood group
        String[] compatible = getCompatibleDonorGroups(bloodGroup);
        if (compatible.length == 0) return new ArrayList<>();
        String placeholders = String.join(",", java.util.Collections.nCopies(compatible.length, "?"));

        String sql = "SELECT full_name, blood_group, city, phone FROM eligible_donors "
                   + "WHERE blood_group IN (" + placeholders + ") "
                   + "AND LOWER(city) LIKE LOWER(?) "
                   + "ORDER BY blood_group";

        List<String> results = new ArrayList<>();
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < compatible.length; i++) ps.setString(i + 1, compatible[i]);
            ps.setString(compatible.length + 1, "%" + city + "%");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                results.add(String.format("%-20s | %-4s | %-15s | %s",
                    rs.getString("full_name"),
                    rs.getString("blood_group"),
                    rs.getString("city"),
                    rs.getString("phone")));
            }
        } catch (SQLException e) {
            System.err.println("[DB] findEligibleDonors error: " + e.getMessage());
        }
        return results;
    }

    // ── Emergency request: insert ──────────────────────────────────────────────
    public int addRequest(String requesterName, String blood, int units,
                          String location, String urgency, String phone) {
        return addRequest(requesterName, null, blood, units, location, location,
                          null, urgency, phone);
    }

    public int addRequest(String requesterName, String requesterEmail, String blood, int units,
                          String hospital, String city, String area, String urgency, String phone) {
        return addRequest(requesterName, requesterEmail, blood, units, hospital, city,
                          area, urgency, phone, true);
    }

    public int addRequest(String requesterName, String requesterEmail, String blood, int units,
                          String hospital, String city, String area, String urgency, String phone,
                          boolean emailNotifications) {
        String location = area == null || area.isBlank() ? city : area + ", " + city;
        String sql = "INSERT INTO emergency_requests"
                   + "(requester_name,requester_email,blood_group,units_needed,location,city,area,"
                   + "hospital_name,urgency,contact_phone,email_notifications) "
                   + "VALUES(?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, requesterName);
            ps.setString(2, requesterEmail);
            ps.setString(3, blood);
            ps.setInt   (4, units);
            ps.setString(5, location);
            ps.setString(6, city);
            ps.setString(7, area);
            ps.setString(8, hospital);
            ps.setString(9, urgency);
            ps.setString(10, phone);
            ps.setInt   (11, emailNotifications ? 1 : 0);
            ps.executeUpdate();
            int id;
            try (ResultSet rs = ps.getGeneratedKeys()) {
                id = rs.next() ? rs.getInt(1) : -1;
            }
            System.out.println("[DB] Emergency request added (id=" + id + ")");
            // Trigger email #1: alert compatible donors in the same city
            if (id > 0 && triggers != null) {
                triggers.onRequestCreated(id, blood, units, hospital, city, area, urgency);
            }
            return id;
        } catch (SQLException e) {
            System.err.println("[DB] addRequest error: " + e.getMessage());
            return -1;
        }
    }

    // ── Donor response: accept / decline ──────────────────────────────────────
    public boolean recordResponse(int requestId, int donorId, String response) {
        String sql = "INSERT OR REPLACE INTO donor_responses(request_id,donor_id,response) VALUES(?,?,?)";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt   (1, requestId);
            ps.setInt   (2, donorId);
            ps.setString(3, response);
            ps.executeUpdate();
            System.out.println("[DB] Response recorded: donor " + donorId + " -> " + response);
            // Trigger email #3: if donor accepted, email the requester with contact details
            if ("accepted".equals(response) && triggers != null) {
                triggers.onDonorAccepted(requestId, donorId);
            }
            return true;
        } catch (SQLException e) {
            System.err.println("[DB] recordResponse error: " + e.getMessage());
            return false;
        }
    }

    public boolean setDonorAvailable(int donorId, boolean available) {
        String sql = "SELECT is_available, is_verified, blood_group, city, area FROM donors WHERE id=?";
        try (Connection conn = connect(); PreparedStatement query = conn.prepareStatement(sql)) {
            query.setInt(1, donorId);
            String blood;
            String city;
            String area;
            boolean wasAvailable;
            boolean verified;
            try (ResultSet rs = query.executeQuery()) {
                if (!rs.next()) return false;
                wasAvailable = rs.getInt("is_available") == 1;
                verified = rs.getInt("is_verified") == 1;
                blood = rs.getString("blood_group");
                city = rs.getString("city");
                area = rs.getString("area");
            }
            try (PreparedStatement update = conn.prepareStatement(
                    "UPDATE donors SET is_available=? WHERE id=?")) {
                update.setInt(1, available ? 1 : 0);
                update.setInt(2, donorId);
                if (update.executeUpdate() == 0) return false;
            }
            if (available && !wasAvailable && verified && triggers != null) {
                triggers.onDonorAvailable(donorId, blood, city, area);
            }
            return true;
        } catch (SQLException e) {
            System.err.println("[DB] setDonorAvailable error: " + e.getMessage());
            return false;
        }
    }

    // ── Mark request fulfilled ─────────────────────────────────────────────────
    public void fulfillRequest(int requestId) {
        String sql = "UPDATE emergency_requests SET status='fulfilled' WHERE id=?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, requestId);
            ps.executeUpdate();
            System.out.println("[DB] Request " + requestId + " marked fulfilled.");
        } catch (SQLException e) {
            System.err.println("[DB] fulfillRequest error: " + e.getMessage());
        }
    }

    // ── List all open requests ─────────────────────────────────────────────────
    public void printOpenRequests() {
        String sql = "SELECT id, blood_group, units_needed, location, urgency, contact_phone FROM open_requests";
        try (Connection conn = connect(); Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            System.out.println("\n── Open Emergency Requests ──────────────────────────");
            System.out.printf("%-4s %-5s %-6s %-15s %-10s %s%n","ID","Blood","Units","Location","Urgency","Contact");
            System.out.println("─".repeat(60));
            while (rs.next()) {
                System.out.printf("%-4d %-5s %-6d %-15s %-10s %s%n",
                    rs.getInt("id"), rs.getString("blood_group"),
                    rs.getInt("units_needed"), rs.getString("location"),
                    rs.getString("urgency"), rs.getString("contact_phone"));
            }
        } catch (SQLException e) {
            System.err.println("[DB] printOpenRequests error: " + e.getMessage());
        }
    }

    // ── Blood compatibility map ────────────────────────────────────────────────
    private String[] getCompatibleDonorGroups(String recipientBlood) {
        switch (recipientBlood) {
            case "AB+": return new String[]{"AB+","AB-","A+","A-","B+","B-","O+","O-"};
            case "AB-": return new String[]{"AB-","A-","B-","O-"};
            case "A+":  return new String[]{"A+","A-","O+","O-"};
            case "A-":  return new String[]{"A-","O-"};
            case "B+":  return new String[]{"B+","B-","O+","O-"};
            case "B-":  return new String[]{"B-","O-"};
            case "O+":  return new String[]{"O+","O-"};
            case "O-":  return new String[]{"O-"};
            default:    return new String[]{};
        }
    }
}
