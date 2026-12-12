import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * DonorEligibility — Java section of BloodLink
 * Rules: age 18-65, weight >= 50 kg, 90-day cooldown after last donation.
 */
public class DonorEligibility {

    private static final int MIN_AGE       = 18;
    private static final int MAX_AGE       = 65;
    private static final int MIN_WEIGHT_KG = 50;
    private static final int COOLDOWN_DAYS = 90;

    // ── Result record ──────────────────────────────────────────────────────────
    public static class EligibilityResult {
        public final boolean eligible;
        public final String  message;
        public final int     daysUntilEligible; // 0 if already eligible

        EligibilityResult(boolean eligible, String message, int daysUntilEligible) {
            this.eligible          = eligible;
            this.message           = message;
            this.daysUntilEligible = daysUntilEligible;
        }

        @Override
        public String toString() {
            return String.format("[%s] %s%s",
                eligible ? "ELIGIBLE" : "INELIGIBLE",
                message,
                daysUntilEligible > 0 ? " (" + daysUntilEligible + " days left)" : "");
        }
    }

    // ── Main check ─────────────────────────────────────────────────────────────
    public EligibilityResult check(int age, double weightKg, LocalDate lastDonation) {

        if (age < MIN_AGE || age > MAX_AGE)
            return fail("Age must be between " + MIN_AGE + " and " + MAX_AGE + ".", 0);

        if (weightKg < MIN_WEIGHT_KG)
            return fail("Weight must be at least " + MIN_WEIGHT_KG + " kg.", 0);

        if (lastDonation != null) {
            long daysSince = ChronoUnit.DAYS.between(lastDonation, LocalDate.now());
            if (daysSince < COOLDOWN_DAYS) {
                int daysLeft = (int)(COOLDOWN_DAYS - daysSince);
                return fail("Must wait " + daysLeft + " more day(s) after last donation.", daysLeft);
            }
        }

        return pass("Eligible to donate blood.");
    }

    // ── Helpers ────────────────────────────────────────────────────────────────
    private EligibilityResult pass(String msg)            { return new EligibilityResult(true,  msg, 0); }
    private EligibilityResult fail(String msg, int days)  { return new EligibilityResult(false, msg, days); }
}
