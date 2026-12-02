package com.claimguard.api;

import com.claimguard.api.InMemoryClaimStore.ClaimRecord;
import com.claimguard.api.InMemoryClaimStore.PolicyRecord;
import com.claimguard.api.InMemoryClaimStore.UserAccount;
import com.claimguard.api.JwtUtil.JwtAuthenticationException;
import com.claimguard.api.JwtUtil.JwtClaims;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Embedded Java 21 virtual-thread HTTP server exposing the ClaimGuard InsurTech Claims & Policy REST API.
 */
public final class ClaimGuardApiServer {

    public static final int DEFAULT_PORT = 8086;
    private static final long TOKEN_TTL_SECONDS = 3600L;

    private final int port;
    private final InMemoryClaimStore store;
    private final ObjectMapper mapper;
    private HttpServer server;

    public ClaimGuardApiServer() {
        this(DEFAULT_PORT);
    }

    public ClaimGuardApiServer(int port) {
        this.port = port;
        this.store = new InMemoryClaimStore();
        this.mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    public synchronized void start() throws IOException {
        if (server != null) {
            return;
        }
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/", this::handleRequest);
        server.start();
    }

    public synchronized void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    public void resetStore() {
        store.reset();
    }

    public int getPort() {
        return server != null ? server.getAddress().getPort() : port;
    }

    public static void main(String[] args) throws Exception {
        int resolvedPort = DEFAULT_PORT;
        String envPort = System.getenv("CLAIMGUARD_PORT");
        if (envPort != null && !envPort.isBlank()) {
            resolvedPort = Integer.parseInt(envPort.trim());
        }

        ClaimGuardApiServer apiServer = new ClaimGuardApiServer(resolvedPort);
        apiServer.start();
        System.out.printf("ClaimGuard API Server listening on http://localhost:%d%n", apiServer.getPort());

        CountDownLatch shutdownLatch = new CountDownLatch(1);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            apiServer.stop();
            shutdownLatch.countDown();
        }, "claimguard-shutdown"));
        shutdownLatch.await();
    }

    private void handleRequest(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase();
        String path = exchange.getRequestURI().getPath();
        try {
            if ("OPTIONS".equals(method)) {
                addCorsHeaders(exchange);
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if ("/".equals(path) && "GET".equals(method)) {
                sendText(exchange, 200, "text/html; charset=UTF-8", PortalAndSpecRenderer.renderHtmlPortal(store, getPort()));
                return;
            }
            if ("/openapi.json".equals(path) && "GET".equals(method)) {
                sendText(exchange, 200, "application/json; charset=UTF-8", PortalAndSpecRenderer.renderOpenApiJson(mapper, getPort()));
                return;
            }
            if ("/api/v1/health".equals(path)) {
                if (!"GET".equals(method)) {
                    sendError(exchange, 405, "Method Not Allowed", "Supported method: GET", path);
                    return;
                }
                ObjectNode health = mapper.createObjectNode();
                health.put("status", "UP");
                health.put("service", "ClaimGuard API");
                health.put("currency", "INR");
                sendJson(exchange, 200, health);
                return;
            }
            if ("/api/v1/auth/login".equals(path)) {
                if (!"POST".equals(method)) {
                    sendError(exchange, 405, "Method Not Allowed", "Supported method: POST", path);
                    return;
                }
                handleLogin(exchange, path);
                return;
            }

            if (path.startsWith("/api/v1/policies")) {
                Optional<JwtClaims> auth = authenticateRequest(exchange, path);
                if (auth.isEmpty()) {
                    return;
                }
                handlePoliciesRoute(exchange, method, path, auth.get());
                return;
            }

            if (path.startsWith("/api/v1/claims")) {
                Optional<JwtClaims> auth = authenticateRequest(exchange, path);
                if (auth.isEmpty()) {
                    return;
                }
                handleClaimsRoute(exchange, method, path, auth.get());
                return;
            }

            sendError(exchange, 404, "Not Found", "No endpoint mapped for " + path, path);
        } catch (Exception ex) {
            sendError(exchange, 500, "Internal Server Error", ex.getMessage() != null ? ex.getMessage() : "Unexpected error", path);
        } finally {
            exchange.close();
        }
    }

    private void handleLogin(HttpExchange exchange, String path) throws IOException {
        JsonNode body = readJsonBody(exchange);
        if (body == null || !body.isObject()) {
            sendError(exchange, 400, "Bad Request", "Malformed JSON request body", path);
            return;
        }
        String email = textOrNull(body, "email");
        String password = textOrNull(body, "password");

        Optional<UserAccount> userOpt = store.authenticate(email, password);
        if (userOpt.isEmpty()) {
            sendError(exchange, 401, "Unauthorized", "Invalid email or password", path);
            return;
        }

        UserAccount user = userOpt.get();
        String token = JwtUtil.generateToken(user.id(), user.name(), user.email(), user.role(), TOKEN_TTL_SECONDS);

        ObjectNode response = mapper.createObjectNode();
        response.put("token", token);
        response.put("tokenType", "Bearer");
        response.put("expiresInSeconds", TOKEN_TTL_SECONDS);
        ObjectNode userNode = response.putObject("user");
        userNode.put("id", user.id());
        userNode.put("name", user.name());
        userNode.put("email", user.email());
        userNode.put("role", user.role());

        sendJson(exchange, 200, response);
    }

    private Optional<JwtClaims> authenticateRequest(HttpExchange exchange, String path) throws IOException {
        String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
        if (authHeader == null || authHeader.isBlank()) {
            sendError(exchange, 401, "Unauthorized", "Missing Authorization header", path);
            return Optional.empty();
        }
        if (!authHeader.startsWith("Bearer ")) {
            sendError(exchange, 401, "Unauthorized", "Authorization header must use Bearer scheme", path);
            return Optional.empty();
        }
        String token = authHeader.substring("Bearer ".length()).trim();
        try {
            return Optional.of(JwtUtil.validateToken(token));
        } catch (JwtAuthenticationException ex) {
            sendError(exchange, 401, "Unauthorized", ex.getMessage(), path);
            return Optional.empty();
        }
    }

    private void handlePoliciesRoute(HttpExchange exchange, String method, String path, JwtClaims auth) throws IOException {
        boolean isAdmin = isAdmin(auth);
        if ("/api/v1/policies".equals(path)) {
            if (!"GET".equals(method)) {
                sendError(exchange, 405, "Method Not Allowed", "Supported method: GET", path);
                return;
            }
            List<PolicyRecord> list = store.listPoliciesForUser(auth.userId(), isAdmin);
            sendJson(exchange, 200, list);
            return;
        }

        String prefix = "/api/v1/policies/";
        if (path.startsWith(prefix)) {
            String policyId = path.substring(prefix.length());
            if (policyId.isBlank() || policyId.contains("/")) {
                sendError(exchange, 404, "Not Found", "Policy resource not found", path);
                return;
            }
            if (!"GET".equals(method)) {
                sendError(exchange, 405, "Method Not Allowed", "Supported method: GET", path);
                return;
            }
            Optional<PolicyRecord> policyOpt = store.findPolicy(policyId);
            if (policyOpt.isEmpty()) {
                sendError(exchange, 404, "Not Found", "Policy not found: " + policyId, path);
                return;
            }
            PolicyRecord policy = policyOpt.get();
            if (!isAdmin && !policy.ownerUserId().equals(auth.userId())) {
                sendError(exchange, 403, "Forbidden", "Access denied to policy " + policyId, path);
                return;
            }
            sendJson(exchange, 200, policy);
            return;
        }

        sendError(exchange, 404, "Not Found", "No policy endpoint mapped for " + path, path);
    }

    private void handleClaimsRoute(HttpExchange exchange, String method, String path, JwtClaims auth) throws IOException {
        boolean isAdmin = isAdmin(auth);

        if ("/api/v1/claims".equals(path)) {
            if ("GET".equals(method)) {
                sendJson(exchange, 200, store.listClaimsForUser(auth.userId(), isAdmin));
                return;
            }
            if ("POST".equals(method)) {
                handleCreateClaim(exchange, path, auth, isAdmin);
                return;
            }
            sendError(exchange, 405, "Method Not Allowed", "Supported methods: GET, POST", path);
            return;
        }

        String prefix = "/api/v1/claims/";
        if (!path.startsWith(prefix)) {
            sendError(exchange, 404, "Not Found", "No claim endpoint mapped for " + path, path);
            return;
        }

        String remainder = path.substring(prefix.length());
        if (remainder.endsWith("/decision")) {
            String claimId = remainder.substring(0, remainder.length() - "/decision".length());
            if (claimId.isBlank() || claimId.contains("/")) {
                sendError(exchange, 404, "Not Found", "Claim resource not found", path);
                return;
            }
            if (!"PATCH".equals(method)) {
                sendError(exchange, 405, "Method Not Allowed", "Supported method: PATCH", path);
                return;
            }
            handleClaimDecision(exchange, path, claimId, isAdmin);
            return;
        }

        if (remainder.isBlank() || remainder.contains("/")) {
            sendError(exchange, 404, "Not Found", "Claim resource not found", path);
            return;
        }

        switch (method) {
            case "GET" -> handleGetClaim(exchange, path, remainder, auth, isAdmin);
            case "PUT" -> handleUpdateClaim(exchange, path, remainder, auth, isAdmin);
            case "DELETE" -> handleDeleteClaim(exchange, path, remainder, auth, isAdmin);
            default -> sendError(exchange, 405, "Method Not Allowed", "Supported methods: GET, PUT, DELETE", path);
        }
    }

    private void handleCreateClaim(HttpExchange exchange, String path, JwtClaims auth, boolean isAdmin) throws IOException {
        JsonNode body = readJsonBody(exchange);
        if (body == null || !body.isObject()) {
            sendError(exchange, 400, "Bad Request", "Malformed JSON request body", path);
            return;
        }

        String policyId = textOrNull(body, "policyId");
        String claimType = textOrNull(body, "claimType");
        String hospitalOrVendor = textOrNull(body, "hospitalOrVendor");
        String description = textOrNull(body, "description");
        BigDecimal amountInr = decimalOrNull(body, "amountInr");

        if (isBlank(policyId) || isBlank(claimType) || isBlank(hospitalOrVendor) || isBlank(description) || amountInr == null) {
            sendError(exchange, 400, "Bad Request", "policyId, claimType, amountInr, hospitalOrVendor, and description are required", path);
            return;
        }

        Optional<PolicyRecord> policyOpt = store.findPolicy(policyId);
        if (policyOpt.isEmpty()) {
            sendError(exchange, 404, "Not Found", "Policy not found: " + policyId, path);
            return;
        }
        PolicyRecord policy = policyOpt.get();

        if (!isAdmin && !policy.ownerUserId().equals(auth.userId())) {
            sendError(exchange, 403, "Forbidden", "Cannot file a claim under another customer's policy", path);
            return;
        }

        if (!"ACTIVE".equalsIgnoreCase(policy.status())) {
            sendError(exchange, 409, "Conflict", "Policy " + policyId + " is not ACTIVE (status: " + policy.status() + ")", path);
            return;
        }

        if (amountInr.compareTo(BigDecimal.ZERO) <= 0 || amountInr.compareTo(policy.coverageLimitInr()) > 0) {
            sendError(exchange, 400, "Bad Request",
                    "amountInr must be > 0 and <= policy coverageLimitInr (" + policy.coverageLimitInr() + ")", path);
            return;
        }

        ClaimRecord created = store.createClaim(policy.policyId(), policy.ownerUserId(), claimType, amountInr, hospitalOrVendor, description);
        sendJson(exchange, 201, created);
    }

    private void handleGetClaim(HttpExchange exchange, String path, String claimId, JwtClaims auth, boolean isAdmin) throws IOException {
        Optional<ClaimRecord> claimOpt = store.findClaim(claimId);
        if (claimOpt.isEmpty()) {
            sendError(exchange, 404, "Not Found", "Claim not found: " + claimId, path);
            return;
        }
        ClaimRecord claim = claimOpt.get();
        if (!isAdmin && !claim.userId().equals(auth.userId())) {
            sendError(exchange, 403, "Forbidden", "Access denied to claim " + claimId, path);
            return;
        }
        sendJson(exchange, 200, claim);
    }

    private void handleUpdateClaim(HttpExchange exchange, String path, String claimId, JwtClaims auth, boolean isAdmin) throws IOException {
        Optional<ClaimRecord> existingOpt = store.findClaim(claimId);
        if (existingOpt.isEmpty()) {
            sendError(exchange, 404, "Not Found", "Claim not found: " + claimId, path);
            return;
        }
        ClaimRecord existing = existingOpt.get();
        if (!isAdmin && !existing.userId().equals(auth.userId())) {
            sendError(exchange, 403, "Forbidden", "Cannot update another customer's claim", path);
            return;
        }
        if (!"SUBMITTED".equalsIgnoreCase(existing.status())) {
            sendError(exchange, 409, "Conflict", "Claim " + claimId + " cannot be modified in status " + existing.status(), path);
            return;
        }

        JsonNode body = readJsonBody(exchange);
        if (body == null || !body.isObject()) {
            sendError(exchange, 400, "Bad Request", "Malformed JSON request body", path);
            return;
        }

        BigDecimal newAmount = body.has("amountInr") ? decimalOrNull(body, "amountInr") : existing.amountInr();
        String newDescription = body.has("description") ? textOrNull(body, "description") : existing.description();

        if (newAmount == null || isBlank(newDescription)) {
            sendError(exchange, 400, "Bad Request", "Valid amountInr and non-blank description are required", path);
            return;
        }

        PolicyRecord policy = store.findPolicy(existing.policyId())
                .orElseThrow(() -> new IllegalStateException("Policy missing for claim " + claimId));
        if (newAmount.compareTo(BigDecimal.ZERO) <= 0 || newAmount.compareTo(policy.coverageLimitInr()) > 0) {
            sendError(exchange, 400, "Bad Request",
                    "amountInr must be > 0 and <= policy coverageLimitInr (" + policy.coverageLimitInr() + ")", path);
            return;
        }

        AtomicReference<String> conflictError = new AtomicReference<>();
        ClaimRecord updated = store.computeClaim(claimId, current -> {
            if (!"SUBMITTED".equalsIgnoreCase(current.status())) {
                conflictError.set("Claim " + claimId + " cannot be modified in status " + current.status());
                return current;
            }
            return new ClaimRecord(
                    current.claimId(),
                    current.policyId(),
                    current.userId(),
                    current.claimType(),
                    newAmount.setScale(2, RoundingMode.HALF_UP),
                    current.currency(),
                    current.hospitalOrVendor(),
                    newDescription.trim(),
                    current.status(),
                    current.reviewerNotes(),
                    current.createdAt(),
                    Instant.now().toString()
            );
        });

        if (updated == null) {
            sendError(exchange, 404, "Not Found", "Claim not found: " + claimId, path);
            return;
        }
        if (conflictError.get() != null) {
            sendError(exchange, 409, "Conflict", conflictError.get(), path);
            return;
        }
        sendJson(exchange, 200, updated);
    }

    private void handleClaimDecision(HttpExchange exchange, String path, String claimId, boolean isAdmin) throws IOException {
        if (!isAdmin) {
            sendError(exchange, 403, "Forbidden", "Only ADMIN users can decide claims", path);
            return;
        }

        Optional<ClaimRecord> existingOpt = store.findClaim(claimId);
        if (existingOpt.isEmpty()) {
            sendError(exchange, 404, "Not Found", "Claim not found: " + claimId, path);
            return;
        }

        JsonNode body = readJsonBody(exchange);
        if (body == null || !body.isObject()) {
            sendError(exchange, 400, "Bad Request", "Malformed JSON request body", path);
            return;
        }
        String decision = textOrNull(body, "decision");
        String reviewerNotes = textOrNull(body, "reviewerNotes");
        if (decision == null || (!"APPROVED".equalsIgnoreCase(decision) && !"REJECTED".equalsIgnoreCase(decision))) {
            sendError(exchange, 400, "Bad Request", "decision must be APPROVED or REJECTED", path);
            return;
        }

        String normalizedDecision = decision.toUpperCase();
        AtomicReference<String> conflictError = new AtomicReference<>();
        ClaimRecord updated = store.computeClaim(claimId, current -> {
            if (!"SUBMITTED".equalsIgnoreCase(current.status())) {
                conflictError.set("Claim " + claimId + " already decided with status " + current.status());
                return current;
            }
            return new ClaimRecord(
                    current.claimId(),
                    current.policyId(),
                    current.userId(),
                    current.claimType(),
                    current.amountInr(),
                    current.currency(),
                    current.hospitalOrVendor(),
                    current.description(),
                    normalizedDecision,
                    reviewerNotes != null ? reviewerNotes.trim() : "",
                    current.createdAt(),
                    Instant.now().toString()
            );
        });

        if (updated == null) {
            sendError(exchange, 404, "Not Found", "Claim not found: " + claimId, path);
            return;
        }
        if (conflictError.get() != null) {
            sendError(exchange, 409, "Conflict", conflictError.get(), path);
            return;
        }
        sendJson(exchange, 200, updated);
    }

    private void handleDeleteClaim(HttpExchange exchange, String path, String claimId, JwtClaims auth, boolean isAdmin) throws IOException {
        Optional<ClaimRecord> existingOpt = store.findClaim(claimId);
        if (existingOpt.isEmpty()) {
            sendError(exchange, 404, "Not Found", "Claim not found: " + claimId, path);
            return;
        }
        ClaimRecord existing = existingOpt.get();
        if (!isAdmin && !existing.userId().equals(auth.userId())) {
            sendError(exchange, 403, "Forbidden", "Cannot withdraw another customer's claim", path);
            return;
        }
        if (!"SUBMITTED".equalsIgnoreCase(existing.status())) {
            sendError(exchange, 409, "Conflict", "Cannot withdraw claim in status " + existing.status(), path);
            return;
        }

        Optional<ClaimRecord> deleted = store.deleteClaim(claimId);
        if (deleted.isEmpty()) {
            sendError(exchange, 404, "Not Found", "Claim not found: " + claimId, path);
            return;
        }

        ObjectNode confirmation = mapper.createObjectNode();
        confirmation.put("message", "Claim withdrawn successfully");
        confirmation.put("claimId", claimId);
        confirmation.put("status", "WITHDRAWN");
        sendJson(exchange, 200, confirmation);
    }

    private boolean isAdmin(JwtClaims auth) {
        return "ADMIN".equalsIgnoreCase(auth.role());
    }

    private JsonNode readJsonBody(HttpExchange exchange) {
        try (InputStream is = exchange.getRequestBody()) {
            byte[] bytes = is.readAllBytes();
            if (bytes.length == 0) {
                return null;
            }
            return mapper.readTree(bytes);
        } catch (Exception e) {
            return null;
        }
    }

    private static String textOrNull(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return (value != null && !value.isNull() && value.isTextual()) ? value.asText() : null;
    }

    private static BigDecimal decimalOrNull(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull() || !value.isNumber()) {
            return null;
        }
        return value.decimalValue();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private void sendError(HttpExchange exchange, int status, String error, String message, String path) throws IOException {
        ObjectNode body = mapper.createObjectNode();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status);
        body.put("error", error);
        body.put("message", message);
        body.put("path", path);
        sendJson(exchange, status, body);
    }

    private void sendJson(HttpExchange exchange, int status, Object payload) throws IOException {
        String json = mapper.writeValueAsString(payload);
        sendText(exchange, status, "application/json; charset=UTF-8", json);
    }

    private void sendText(HttpExchange exchange, int status, String contentType, String content) throws IOException {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        addCorsHeaders(exchange);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, PATCH, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }
}
