import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Local test double for the Brevo send endpoint; it never sends email. */
public final class FakeEmailInbox {

    private static final List<String> messages = new CopyOnWriteArrayList<>();

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("FAKE_EMAIL_PORT", "8025"));
        HttpServer server = HttpServer.create(
            new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 0);
        server.createContext("/v3/smtp/email", FakeEmailInbox::capture);
        server.createContext("/messages", FakeEmailInbox::listMessages);
        server.setExecutor(null);
        server.start();
        System.out.println("[FakeInbox] Listening at http://127.0.0.1:" + port + "/messages");
    }

    private static void capture(HttpExchange exchange) throws IOException {
        try {
            if (!"POST".equals(exchange.getRequestMethod())) {
                respond(exchange, 405, "{\"error\":\"Use POST\"}");
                return;
            }
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int count;
            while ((count = exchange.getRequestBody().read(buffer)) != -1) {
                body.write(buffer, 0, count);
                if (body.size() > 64 * 1024) {
                    respond(exchange, 413, "{\"error\":\"Message too large\"}");
                    return;
                }
            }
            String message = body.toString(StandardCharsets.UTF_8.name());
            messages.add(message);
            System.out.println("[FakeInbox] Captured message #" + messages.size());
            respond(exchange, 201, "{\"messageId\":\"fake-" + messages.size() + "\"}");
        } finally {
            exchange.close();
        }
    }

    private static void listMessages(HttpExchange exchange) throws IOException {
        try {
            if (!"GET".equals(exchange.getRequestMethod())) {
                respond(exchange, 405, "{\"error\":\"Use GET\"}");
                return;
            }
            StringBuilder output = new StringBuilder("{\"messages\":[");
            for (int i = 0; i < messages.size(); i++) {
                if (i > 0) output.append(',');
                output.append(messages.get(i));
            }
            output.append("]}");
            respond(exchange, 200, output.toString());
        } finally {
            exchange.close();
        }
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
