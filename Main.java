import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class Main {

    private static final String FILE_NAME = "users.csv";
    private static final int PORT = 8080;
    private static final String HEADER = "Name,Email,Password,Skill,Want\n";

    public static void main(String[] args) throws Exception {
        createFileIfNotExists();

        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/", new RequestHandler());
        server.setExecutor(null);
        server.start();

        System.out.println("Server running at http://localhost:" + PORT);
    }

    // ================= USER MODEL =================
    static class User {
        private String name, email, password, skill, want;

        public User(String name, String email, String password, String skill, String want) {
            this.name = sanitize(name);
            this.email = sanitize(email);
            this.password = sanitize(password);
            this.skill = sanitize(skill);
            this.want = sanitize(want);
        }

        public String getName() { return name; }
        public String getEmail() { return email; }
        public String getPassword() { return password; }
        public String getSkill() { return skill; }
        public String getWant() { return want; }

        public String toCSV() {
            return String.join(",", name, email, password, skill, want);
        }

        public static User fromCSV(String line) {
            String[] parts = line.split(",", 5);
            if (parts.length < 5) return null;
            return new User(parts[0], parts[1], parts[2], parts[3], parts[4]);
        }

        private static String sanitize(String value) {
            return value == null ? "" : value.replace(",", " ").trim();
        }
    }

    // ================= REQUEST HANDLER =================
    static class RequestHandler implements HttpHandler {

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();

            switch (path) {
                case "/signup":
                    if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                        sendResponse(exchange, "Method Not Allowed", 405);
                        return;
                    }
                    handleSignup(exchange);
                    break;

                case "/login":
                    if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                        sendResponse(exchange, "Method Not Allowed", 405);
                        return;
                    }
                    handleLogin(exchange);
                    break;

                case "/matches":
                    handleMatches(exchange);
                    break;

                case "/update":
                    if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                        sendResponse(exchange, "Method Not Allowed", 405);
                        return;
                    }
                    handleUpdate(exchange);
                    break;

                default:
                    serveStaticFile(exchange, path);
            }
        }

        // ---------------- SIGNUP ----------------
        private void handleSignup(HttpExchange exchange) throws IOException {
            Map<String, String> data = parseFormData(exchange);
            String email = data.get("email");

            if (emailExists(email)) {
                sendResponse(exchange, "exists", 200);
                return;
            }

            User user = new User(
                    data.get("name"),
                    email,
                    data.get("password"),
                    data.get("skill"),
                    data.get("want")
            );

            try (BufferedWriter writer = new BufferedWriter(new FileWriter(FILE_NAME, true))) {
                writer.write(user.toCSV());
                writer.newLine();
            }

            sendResponse(exchange, "ok", 200);
        }

        // ---------------- LOGIN ----------------
        private void handleLogin(HttpExchange exchange) throws IOException {
            Map<String, String> data = parseFormData(exchange);
            String email = data.get("email");
            String password = data.get("password");

            try (BufferedReader reader = new BufferedReader(new FileReader(FILE_NAME))) {
                reader.readLine();
                String line;

                while ((line = reader.readLine()) != null) {
                    User user = User.fromCSV(line);
                    if (user != null &&
                        user.getEmail().equalsIgnoreCase(email) &&
                        user.getPassword().equals(password)) {

                        String response = String.join(",",
                                user.getName(),
                                user.getEmail(),
                                user.getSkill(),
                                user.getWant());

                        sendResponse(exchange, response, 200);
                        return;
                    }
                }
            }

            sendResponse(exchange, "error", 200);
        }

        // ---------------- MATCHES ----------------
        private void handleMatches(HttpExchange exchange) throws IOException {
            Map<String, String> params = parseQuery(exchange.getRequestURI().getQuery());
            String email = params.get("email");

            if (email == null) {
                sendResponse(exchange, "", 200);
                return;
            }

            List<User> users = new ArrayList<>();
            User currentUser = null;

            try (BufferedReader reader = new BufferedReader(new FileReader(FILE_NAME))) {
                reader.readLine();
                String line;
                while ((line = reader.readLine()) != null) {
                    User user = User.fromCSV(line);
                    if (user != null) {
                        users.add(user);
                        if (user.getEmail().equalsIgnoreCase(email)) {
                            currentUser = user;
                        }
                    }
                }
            }

            if (currentUser == null) {
                sendResponse(exchange, "", 200);
                return;
            }

            String mySkill = normalize(currentUser.getSkill());
            String myWant = normalize(currentUser.getWant());

            StringBuilder matches = new StringBuilder();

            for (User user : users) {
                if (user.getEmail().equalsIgnoreCase(email)) continue;

                String otherSkill = normalize(user.getSkill());
                String otherWant = normalize(user.getWant());

                if (otherSkill.equals(myWant) && otherWant.equals(mySkill)) {
                    matches.append(String.join(",",
                            user.getName(),
                            user.getEmail(),
                            user.getSkill(),
                            user.getWant()))
                           .append(";");
                }
            }

            sendResponse(exchange, matches.toString(), 200);
        }

        // ---------------- UPDATE ----------------
        private void handleUpdate(HttpExchange exchange) throws IOException {
            Map<String, String> data = parseFormData(exchange);
            String email = data.get("email");

            Path input = Paths.get(FILE_NAME);
            Path temp = Paths.get("temp_users.csv");

            try (BufferedReader reader = Files.newBufferedReader(input);
                 BufferedWriter writer = Files.newBufferedWriter(temp)) {

                String header = reader.readLine();
                writer.write(header);
                writer.newLine();

                String line;
                while ((line = reader.readLine()) != null) {
                    User user = User.fromCSV(line);
                    if (user != null && user.getEmail().equalsIgnoreCase(email)) {
                        user = new User(
                                user.getName(),
                                user.getEmail(),
                                user.getPassword(),
                                data.get("skill"),
                                data.get("want"));
                    }
                    if (user != null) {
                        writer.write(user.toCSV());
                        writer.newLine();
                    }
                }
            }

            Files.move(temp, input, StandardCopyOption.REPLACE_EXISTING);
            sendResponse(exchange, "updated", 200);
        }

        // ---------------- STATIC FILES ----------------
        private void serveStaticFile(HttpExchange exchange, String path) throws IOException {
            String filePath = "/".equals(path) ? "/index.html" : path;
            Path file = Paths.get("." + filePath);

            if (!Files.exists(file)) {
                sendResponse(exchange, "404 Not Found", 404);
                return;
            }

            String contentType = getContentType(filePath);
            byte[] content = Files.readAllBytes(file);

            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, content.length);
            exchange.getResponseBody().write(content);
            exchange.close();
        }

        private String getContentType(String filePath) {
            if (filePath.endsWith(".css")) return "text/css";
            if (filePath.endsWith(".js")) return "application/javascript";
            if (filePath.endsWith(".png")) return "image/png";
            if (filePath.endsWith(".jpg") || filePath.endsWith(".jpeg")) return "image/jpeg";
            if (filePath.endsWith(".svg")) return "image/svg+xml";
            return "text/html";
        }

        // ---------------- UTILITIES ----------------
        private String normalize(String value) {
            return value == null ? "" : value.trim().toLowerCase();
        }

        private Map<String, String> parseFormData(HttpExchange exchange) throws IOException {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> formData = new HashMap<>();

            for (String pair : body.split("&")) {
                String[] keyValue = pair.split("=", 2);
                if (keyValue.length == 2) {
                    formData.put(
                        keyValue[0],
                        URLDecoder.decode(keyValue[1], StandardCharsets.UTF_8)
                    );
                }
            }
            return formData;
        }

        private Map<String, String> parseQuery(String query) {
            Map<String, String> params = new HashMap<>();
            if (query == null) return params;

            for (String pair : query.split("&")) {
                String[] keyValue = pair.split("=", 2);
                if (keyValue.length == 2) {
                    params.put(
                        keyValue[0],
                        URLDecoder.decode(keyValue[1], StandardCharsets.UTF_8)
                    );
                }
            }
            return params;
        }

        private boolean emailExists(String email) throws IOException {
            try (BufferedReader reader = new BufferedReader(new FileReader(FILE_NAME))) {
                reader.readLine();
                String line;
                while ((line = reader.readLine()) != null) {
                    User user = User.fromCSV(line);
                    if (user != null && user.getEmail().equalsIgnoreCase(email)) {
                        return true;
                    }
                }
            }
            return false;
        }

        private void sendResponse(HttpExchange exchange, String message, int status) throws IOException {
            byte[] response = message.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
            exchange.sendResponseHeaders(status, response.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response);
            }
        }
    }

    private static void createFileIfNotExists() throws IOException {
        File file = new File(FILE_NAME);
        if (!file.exists()) {
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
                writer.write(HEADER);
            }
        }
    }
}