import email.EmailLog;
import email.EmailService;
import email.EmailTriggers;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;

/**
 * Main — BloodLink Java backend entry point.
 *
 * Environment variables required:
 *   BREVO_API_KEY      — your Brevo transactional email API key
 *   BREVO_SENDER_EMAIL — a verified sender address in Brevo
 *   BLOODLINK_BASE_URL — base URL for request links in emails (optional)
 *   BREVO_API_URL      — override for local email-provider testing (optional)
 *
 * How to run:
 *   javac -cp sqlite-jdbc.jar *.java email/*.java
 *   java  -cp .:sqlite-jdbc.jar Main          (Linux/Mac)
 *   java  -cp .;sqlite-jdbc.jar Main          (Windows)
 */
public class Main {

    private static final String DB_URL = "jdbc:sqlite:bloodlink.db";

    public static void main(String[] args) {

        DatabaseManager  db   = new DatabaseManager();
        DonorEligibility elig = new DonorEligibility();

        // ── Boot email service ─────────────────────────────────────────────────────────────
        EmailLog      emailLog  = new EmailLog(DB_URL);
        EmailService  emailSvc  = new EmailService(emailLog);
        EmailTriggers triggers  = new EmailTriggers(DB_URL, emailSvc, emailLog);
        db.setTriggers(triggers);  // inject — all 3 trigger points now active

        // ── 1. Init DB from SQL file ───────────────────────────────────────────
        System.out.println("=== BloodLink Java Backend ===\n");
        try {
            String schema = new String(Files.readAllBytes(Paths.get("BloodDonorDB.sql")));
            db.initSchema(schema);
        } catch (IOException e) {
            System.err.println("Could not read BloodDonorDB.sql: " + e.getMessage());
            return;
        }

        // ── 2. Eligibility checks ─────────────────────────────────────────────
        System.out.println("\n── Eligibility Checks ───────────────────────────────");

        // Case 1: valid donor, never donated
        printCheck(elig, 25, 65, null,                          "Valid, never donated");

        // Case 2: too young
        printCheck(elig, 16, 65, null,                          "Too young (16)");

        // Case 3: underweight
        printCheck(elig, 30, 45, null,                          "Underweight (45 kg)");

        // Case 4: donated 30 days ago (still in cooldown)
        printCheck(elig, 28, 70, LocalDate.now().minusDays(30), "Donated 30 days ago");

        // Case 5: donated 95 days ago (cooldown passed)
        printCheck(elig, 28, 70, LocalDate.now().minusDays(95), "Donated 95 days ago");

        // Case 6: too old
        printCheck(elig, 70, 70, null,                          "Too old (70)");

        // ── 3. Add a new donor ────────────────────────────────────────────────
        System.out.println("\n── Adding New Donor ─────────────────────────────────");
        int donorId = db.addDonor("Test User", 29, "O+", 68, "Koramangala",
                                  "+919000000001", null, true);

        // ── 4. Post emergency request ─────────────────────────────────────────
        System.out.println("\n── Posting Emergency Request ────────────────────────");
        int reqId = db.addRequest("Dr. Test", "O+", 2, "Koramangala", "critical", "+918000000001");

        // ── 5. Record donor response ──────────────────────────────────────────
        System.out.println("\n── Recording Donor Response ─────────────────────────");
        if (donorId > 0 && reqId > 0) {
            db.recordResponse(reqId, donorId, "accepted");
            db.fulfillRequest(reqId);
        }

        // ── 6. Search eligible donors ─────────────────────────────────────────
        System.out.println("\n── Eligible Donors for O+ in Koramangala ────────────");
        List<String> matches = db.findEligibleDonors("O+", "Koramangala");
        if (matches.isEmpty()) {
            System.out.println("No eligible donors found.");
        } else {
            System.out.printf("%-20s | %-4s | %-15s | %s%n", "Name", "BG", "City", "Phone");
            System.out.println("-".repeat(60));
            matches.forEach(System.out::println);
        }

        // ── 7. Print open requests ────────────────────────────────────────────
        db.printOpenRequests();

        System.out.println("\n=== Done ===");
    }

    private static void printCheck(DonorEligibility elig, int age, double weight,
                                   LocalDate last, String label) {
        DonorEligibility.EligibilityResult r = elig.check(age, weight, last);
        System.out.printf("  %-30s -> %s%n", label, r);
    }
}
