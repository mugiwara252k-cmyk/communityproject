import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import email.EmailLog;
import email.EmailService;
import email.EmailTriggers;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

/**
 * Loopback-only JSON API for the Java/SQLite backend.
 * The existing static portal is not connected to these endpoints.
 */
public final class ApiServer {

    private static final int MAX_BODY_BYTES = 64 * 1024;
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final String[] BLOOD_GROUPS =
        {"A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-"};

    private final DatabaseManager db;
    private final String apiToken;

    private ApiServer(DatabaseManager db, String apiToken) {
        this.db = db;
        this.apiToken = apiToken;
    }

    public static void main(String[] args) throws Exception {
        String dbUrl = envOrDefault("BLOODLINK_DB_URL", "jdbc:sqlite:bloodlink.db");
        String schemaPath = envOrDefault("BLOODLINK_SCHEMA_PATH", "BloodDonorDB.sql");
        String apiToken = System.getenv("BLOODLINK_API_TOKEN");
        int port = Integer.parseInt(envOrDefault("BLOODLINK_API_PORT", "8080"));

        String schema = Files.readString(Paths.get(schemaPath), StandardCharsets.UTF_8);
        DatabaseManager db = new DatabaseManager(dbUrl);
        if (!db.initSchema(schema)) {
            throw new IllegalStateException("Could not initialize the BloodLink database.");
        }

        EmailLog log = new EmailLog(dbUrl);
        EmailService emailService = new EmailService(log);
        db.setTriggers(new EmailTriggers(dbUrl, emailService, log));

        HttpServer server = HttpServer.create(
            new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 0);
        ApiServer api = new ApiServer(db, apiToken);
        server.createContext("/", api::handle);
        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();
        System.out.println("[API] Listening on http://127.0.0.1:" + port);
    }

    private void handle(HttpExchange exchange) throws IOException {
        try {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();
            if ("GET".equals(method) && "/health".equals(path)) {
                respond(exchange, 200, "{\"status\":\"ok\"}");
                return;
            }
            if (!isAuthorized(exchange)) {
                respond(exchange, apiToken == null || apiToken.isBlank() ? 503 : 401,
                        "{\"error\":\"API authorization is required\"}");
                return;
            }

            if ("POST".equals(method) && "/api/donors".equals(path)) {
                createDonor(exchange);
            } else if ("POST".equals(method) && "/api/requests".equals(path)) {
                createRequest(exchange);
            } else if ("PUT".equals(method) && path.matches("/api/donors/\\d+/availability")) {
                updateAvailability(exchange, idFromPath(path));
            } else if ("PATCH".equals(method) && path.matches("/api/donors/\\d+/email-notifications")) {
                updateDonorEmailPreference(exchange, idFromPath(path));
            } else if ("PATCH".equals(method) && path.matches("/api/donors/\\d+/verification")) {
                updateDonorVerification(exchange, idFromPath(path));
            } else if ("PATCH".equals(method) && path.matches("/api/requests/\\d+/email-notifications")) {
                updateRequesterEmailPreference(exchange, idFromPath(path));
            } else if ("POST".equals(method) && path.matches("/api/requests/\\d+/accept")) {
                acceptRequest(exchange, idFromPath(path));
            } else {
                respond(exchange, 404, "{\"error\":\"Route not found\"}");
            }
        } catch (IllegalArgumentException e) {
            respond(exchange, 400, jsonError(e.getMessage()));
        } catch (RuntimeException e) {
            System.err.println("[API] Request failed: " + e.getMessage());
            respond(exchange, 500, "{\"error\":\"The request could not be completed\"}");
        } finally {
            exchange.close();
        }
    }

    private void createDonor(HttpExchange exchange) throws IOException {
        Map<String, Object> input = readJson(exchange);
        String name = requiredText(input, "full_name");
        String blood = requiredText(input, "blood_group");
        String city = requiredText(input, "city");
        String phone = requiredText(input, "phone");
        String email = requiredText(input, "email");
        String area = optionalText(input, "area");
        int age = integer(input, "age");
        double weight = decimal(input, "weight_kg");
        boolean available = booleanValue(input, "available", true);
        boolean emailNotifications = booleanValue(input, "email_notifications", true);
        LocalDate lastDonation = dateValue(input, "last_donation");

        validateBloodGroup(blood);
        validateEmail(email);
        if (age < 18 || age > 65) throw new IllegalArgumentException("age must be from 18 to 65");
        if (weight < 50) throw new IllegalArgumentException("weight_kg must be at least 50");

        int id = db.addDonor(name, age, blood, weight, city, area, phone, email,
                             lastDonation, available, emailNotifications);
        if (id < 1) {
            respond(exchange, 500, "{\"error\":\"Donor could not be saved\"}");
            return;
        }
        respond(exchange, 201, "{\"id\":" + id + "}");
    }

    private void createRequest(HttpExchange exchange) throws IOException {
        Map<String, Object> input = readJson(exchange);
        String name = requiredText(input, "requester_name");
        String email = requiredText(input, "requester_email");
        String blood = requiredText(input, "blood_group");
        String hospital = requiredText(input, "hospital");
        String city = requiredText(input, "city");
        String area = optionalText(input, "area");
        String urgency = requiredText(input, "urgency").toLowerCase();
        String phone = requiredText(input, "contact_phone");
        boolean emailNotifications = booleanValue(input, "email_notifications", true);
        int units = integer(input, "units_needed");

        validateBloodGroup(blood);
        validateEmail(email);
        if (units < 1 || units > 10) throw new IllegalArgumentException("units_needed must be from 1 to 10");
        if (!"critical".equals(urgency) && !"urgent".equals(urgency) && !"normal".equals(urgency)) {
            throw new IllegalArgumentException("urgency must be critical, urgent, or normal");
        }

        int id = db.addRequest(name, email, blood, units, hospital, city, area,
                               urgency, phone, emailNotifications);
        if (id < 1) {
            respond(exchange, 500, "{\"error\":\"Request could not be saved\"}");
            return;
        }
        respond(exchange, 201, "{\"id\":" + id + "}");
    }

    private void updateAvailability(HttpExchange exchange, int donorId) throws IOException {
        boolean available = booleanValue(readJson(exchange), "available", false);
        if (!db.setDonorAvailable(donorId, available)) {
            respond(exchange, 404, "{\"error\":\"Donor not found or update failed\"}");
            return;
        }
        respond(exchange, 200, "{\"updated\":true}");
    }

    private void updateDonorEmailPreference(HttpExchange exchange, int donorId) throws IOException {
        boolean enabled = requiredBoolean(readJson(exchange), "email_notifications");
        if (!db.setDonorEmailNotifications(donorId, enabled)) {
            respond(exchange, 404, "{\"error\":\"Donor not found or update failed\"}");
            return;
        }
        respond(exchange, 200, "{\"updated\":true}");
    }

    private void updateDonorVerification(HttpExchange exchange, int donorId) throws IOException {
        boolean verified = requiredBoolean(readJson(exchange), "verified");
        if (!db.setDonorVerified(donorId, verified)) {
            respond(exchange, 404, "{\"error\":\"Donor not found or update failed\"}");
            return;
        }
        respond(exchange, 200, "{\"updated\":true}");
    }

    private void updateRequesterEmailPreference(HttpExchange exchange, int requestId) throws IOException {
        boolean enabled = requiredBoolean(readJson(exchange), "email_notifications");
        if (!db.setRequesterEmailNotifications(requestId, enabled)) {
            respond(exchange, 404, "{\"error\":\"Request not found or update failed\"}");
            return;
        }
        respond(exchange, 200, "{\"updated\":true}");
    }

    private void acceptRequest(HttpExchange exchange, int requestId) throws IOException {
        int donorId = integer(readJson(exchange), "donor_id");
        if (!db.recordResponse(requestId, donorId, "accepted")) {
            respond(exchange, 404, "{\"error\":\"Request or donor not found\"}");
            return;
        }
        respond(exchange, 200, "{\"accepted\":true}");
    }

    private boolean isAuthorized(HttpExchange exchange) {
        if (apiToken == null || apiToken.isBlank()) return false;
        String auth = exchange.getRequestHeaders().getFirst("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) return false;
        byte[] expected = apiToken.getBytes(StandardCharsets.UTF_8);
        byte[] supplied = auth.substring(7).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expected, supplied);
    }

    private static Map<String, Object> readJson(HttpExchange exchange) throws IOException {
        String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
        if (contentType == null || !contentType.toLowerCase().startsWith("application/json")) {
            throw new IllegalArgumentException("Content-Type must be application/json");
        }
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int total = 0;
        int count;
        while ((count = exchange.getRequestBody().read(buffer)) != -1) {
            total += count;
            if (total > MAX_BODY_BYTES) throw new IllegalArgumentException("Request body is too large");
            body.write(buffer, 0, count);
        }
        return JsonObject.parse(body.toString(StandardCharsets.UTF_8.name()));
    }

    private static String requiredText(Map<String, Object> input, String key) {
        String value = optionalText(input, key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(key + " is required");
        }
        return value;
    }

    private static String optionalText(Map<String, Object> input, String key) {
        Object value = input.get(key);
        if (value == null) return null;
        if (!(value instanceof String)) {
            throw new IllegalArgumentException(key + " must be a string");
        }
        String text = ((String) value).trim();
        return text.isEmpty() ? null : text;
    }

    private static int integer(Map<String, Object> input, String key) {
        Object value = input.get(key);
        if (!(value instanceof BigDecimal)) {
            throw new IllegalArgumentException(key + " must be an integer");
        }
        try {
            return ((BigDecimal) value).intValueExact();
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(key + " must be an integer");
        }
    }

    private static double decimal(Map<String, Object> input, String key) {
        Object value = input.get(key);
        if (!(value instanceof BigDecimal)) {
            throw new IllegalArgumentException(key + " must be a number");
        }
        double result = ((BigDecimal) value).doubleValue();
        if (Double.isInfinite(result) || Double.isNaN(result)) {
            throw new IllegalArgumentException(key + " must be a finite number");
        }
        return result;
    }

    private static boolean booleanValue(Map<String, Object> input, String key, boolean fallback) {
        if (!input.containsKey(key)) return fallback;
        Object value = input.get(key);
        if (!(value instanceof Boolean)) {
            throw new IllegalArgumentException(key + " must be a boolean");
        }
        return (Boolean) value;
    }

    private static boolean requiredBoolean(Map<String, Object> input, String key) {
        if (!input.containsKey(key)) {
            throw new IllegalArgumentException(key + " is required");
        }
        return booleanValue(input, key, false);
    }

    private static LocalDate dateValue(Map<String, Object> input, String key) {
        String value = optionalText(input, key);
        if (value == null || value.isBlank()) return null;
        try {
            return LocalDate.parse(value);
        } catch (java.time.format.DateTimeParseException e) {
            throw new IllegalArgumentException(key + " must use YYYY-MM-DD format");
        }
    }

    private static void validateBloodGroup(String blood) {
        for (String valid : BLOOD_GROUPS) {
            if (valid.equals(blood)) return;
        }
        throw new IllegalArgumentException("blood_group must be a valid ABO/Rh group");
    }

    private static void validateEmail(String email) {
        if (!EMAIL.matcher(email).matches()) {
            throw new IllegalArgumentException("email must be a valid email address");
        }
    }

    private static int idFromPath(String path) {
        String[] parts = path.split("/");
        try {
            return Integer.parseInt(parts[3]);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid resource id");
        }
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    private static String jsonError(String message) {
        String escaped = message == null ? "Invalid request"
            : message.replace("\\", "\\\\").replace("\"", "\\\"")
                     .replace("\r", "\\r").replace("\n", "\\n");
        return "{\"error\":\"" + escaped + "\"}";
    }

    private static String envOrDefault(String key, String fallback) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static final class JsonObject {
        private final String text;
        private int index;

        private JsonObject(String text) {
            this.text = text;
        }

        static Map<String, Object> parse(String text) {
            JsonObject parser = new JsonObject(text);
            Map<String, Object> result = parser.object();
            parser.whitespace();
            if (parser.index != text.length()) throw new IllegalArgumentException("Invalid JSON");
            return result;
        }

        private Map<String, Object> object() {
            whitespace();
            expect('{');
            Map<String, Object> result = new LinkedHashMap<>();
            whitespace();
            if (take('}')) return result;
            while (true) {
                whitespace();
                String key = string();
                whitespace();
                expect(':');
                Object value = value();
                if (result.containsKey(key)) throw new IllegalArgumentException("Duplicate JSON field: " + key);
                result.put(key, value);
                whitespace();
                if (take('}')) return result;
                expect(',');
            }
        }

        private Object value() {
            whitespace();
            if (index >= text.length()) throw new IllegalArgumentException("Invalid JSON value");
            char current = text.charAt(index);
            if (current == '"') return string();
            if (current == 't' && literal("true")) return Boolean.TRUE;
            if (current == 'f' && literal("false")) return Boolean.FALSE;
            if (current == 'n' && literal("null")) return null;
            int start = index;
            if (current == '-') index++;
            while (index < text.length() && Character.isDigit(text.charAt(index))) index++;
            if (index < text.length() && text.charAt(index) == '.') {
                index++;
                while (index < text.length() && Character.isDigit(text.charAt(index))) index++;
            }
            if (index < text.length() && (text.charAt(index) == 'e' || text.charAt(index) == 'E')) {
                index++;
                if (index < text.length() && (text.charAt(index) == '+' || text.charAt(index) == '-')) index++;
                while (index < text.length() && Character.isDigit(text.charAt(index))) index++;
            }
            if (index == start) throw new IllegalArgumentException("Only scalar JSON fields are supported");
            try {
                return new BigDecimal(text.substring(start, index));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Invalid JSON number");
            }
        }

        private String string() {
            expect('"');
            StringBuilder result = new StringBuilder();
            while (index < text.length()) {
                char ch = text.charAt(index++);
                if (ch == '"') return result.toString();
                if (ch < 0x20) throw new IllegalArgumentException("Invalid character in JSON string");
                if (ch != '\\') {
                    result.append(ch);
                    continue;
                }
                if (index >= text.length()) throw new IllegalArgumentException("Invalid JSON escape");
                char escaped = text.charAt(index++);
                switch (escaped) {
                    case '"': result.append('"'); break;
                    case '\\': result.append('\\'); break;
                    case '/': result.append('/'); break;
                    case 'b': result.append('\b'); break;
                    case 'f': result.append('\f'); break;
                    case 'n': result.append('\n'); break;
                    case 'r': result.append('\r'); break;
                    case 't': result.append('\t'); break;
                    case 'u':
                        if (index + 4 > text.length()) throw new IllegalArgumentException("Invalid unicode escape");
                        try {
                            result.append((char) Integer.parseInt(text.substring(index, index + 4), 16));
                        } catch (NumberFormatException e) {
                            throw new IllegalArgumentException("Invalid unicode escape");
                        }
                        index += 4;
                        break;
                    default: throw new IllegalArgumentException("Invalid JSON escape");
                }
            }
            throw new IllegalArgumentException("Unterminated JSON string");
        }

        private boolean literal(String expected) {
            if (!text.startsWith(expected, index)) return false;
            index += expected.length();
            return true;
        }

        private void whitespace() {
            while (index < text.length() && Character.isWhitespace(text.charAt(index))) index++;
        }

        private boolean take(char expected) {
            if (index < text.length() && text.charAt(index) == expected) {
                index++;
                return true;
            }
            return false;
        }

        private void expect(char expected) {
            if (!take(expected)) throw new IllegalArgumentException("Invalid JSON; expected '" + expected + "'");
        }
    }
}
