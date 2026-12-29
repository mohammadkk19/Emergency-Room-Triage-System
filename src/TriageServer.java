import com.sun.net.httpserver.*;
import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class TriageServer {
    static final TriageQueue queue = new TriageQueue();

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 8080), 0);
        server.createContext("/api/", TriageServer::handleApi);
        server.createContext("/", TriageServer::handleFile);
        server.start();
        System.out.println("Server running at http://localhost:8080  (Ctrl+C to stop)");
        try {
            java.awt.Desktop.getDesktop().browse(URI.create("http://localhost:8080"));
        } catch (Exception e) {
            System.out.println("Open the link in your browser.");
        }
    }

    static void handleApi(HttpExchange ex) throws IOException {
        String action = ex.getRequestURI().getPath().substring(5);
        Map<String, String> data = readForm(ex);
        String id = data.getOrDefault("id", "").trim().toUpperCase();
        String message = "";
        int foundIndex = -1;
        boolean ok = true;
        try {
            if (!action.equals("list") && !ex.getRequestMethod().equals("POST"))
                throw new IllegalArgumentException("Use POST for this action.");
            switch (action) {
                case "admit":
                    queue.admit(id, data.getOrDefault("name", "").trim(), severity(data));
                    message = "Patient " + id + " admitted.";
                    break;
                case "serve":
                    Patient p = queue.serveNext();
                    message = "Now serving " + p.name + " (" + p.id + ").";
                    break;
                case "update":
                    queue.updateSeverity(id, severity(data));
                    message = "Severity of " + id + " updated.";
                    break;
                case "remove":
                    queue.remove(id);
                    message = "Patient " + id + " removed.";
                    break;
                case "search":
                    foundIndex = queue.find(id);
                    message = "Patient " + id + " is at heap index " + foundIndex + ".";
                    break;
                case "list":
                    break;
                default:
                    throw new IllegalArgumentException("Unknown action.");
            }
        } catch (IllegalArgumentException e) {
            ok = false;
            message = e.getMessage();
        }
        StringJoiner rows = new StringJoiner(",", "[", "]");
        for (Patient p : queue.getAll()) {
            rows.add("{\"id\":" + quote(p.id) + ",\"name\":" + quote(p.name)
                    + ",\"severity\":" + p.severity + ",\"arrival\":" + p.sequence + "}");
        }
        send(ex, 200, "application/json", ("{\"ok\":" + ok + ",\"message\":" + quote(message)
                + ",\"found\":" + foundIndex + ",\"patients\":" + rows + "}")
                .getBytes(StandardCharsets.UTF_8));
    }

    static int severity(Map<String, String> data) {
        try {
            return Integer.parseInt(data.getOrDefault("severity", ""));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Severity must be from 1 to 5.");
        }
    }

    static Map<String, String> readForm(HttpExchange ex) throws IOException {
        Map<String, String> map = new HashMap<>();
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        for (String pair : body.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) map.put(kv[0], URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
        }
        return map;
    }

    static String quote(String s) {
        StringBuilder out = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            if (c == '"' || c == '\\') out.append('\\').append(c);
            else if (c < 32) out.append(' ');
            else out.append(c);
        }
        return out.append('"').toString();
    }

    static void handleFile(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        String file = path.equals("/") ? "index.html" : path.substring(1);
        if (!file.matches("index\\.html|style\\.css|script\\.js")) {
            send(ex, 404, "text/plain", "Not found".getBytes());
            return;
        }
        String type = file.endsWith(".css") ? "text/css" : file.endsWith(".js") ? "text/javascript" : "text/html";
        send(ex, 200, type, Files.readAllBytes(Paths.get("frontend", file)));
    }

    static void send(HttpExchange ex, int code, String type, byte[] body) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        ex.sendResponseHeaders(code, body.length);
        ex.getResponseBody().write(body);
        ex.close();
    }
}
