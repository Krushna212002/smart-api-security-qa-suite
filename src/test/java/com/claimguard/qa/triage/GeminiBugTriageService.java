package com.claimguard.qa.triage;

import com.claimguard.qa.framework.ApiContextHolder.ApiSnapshot;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;

/**
 * AI-assisted Jira bug triage service powered by the Gemini API with a deterministic fallback.
 * Reads GEMINI_API_KEY and GEMINI_MODEL strictly from environment variables.
 */
public class GeminiBugTriageService {

    private static final String DEFAULT_MODEL = "gemini-2.5-flash";
    private static final String GEMINI_ENDPOINT_TEMPLATE =
            "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent";

    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public String generateJiraBugReport(String testName, Throwable failure, ApiSnapshot snapshot) {
        String errorMessage = failure != null && failure.getMessage() != null
                ? failure.getMessage()
                : (failure != null ? failure.getClass().getSimpleName() : "Assertion failure without message");
        return generateJiraBugReport(testName, errorMessage, snapshot);
    }

    public String generateJiraBugReport(String testName, String errorMessage, ApiSnapshot snapshot) {
        String apiKey = System.getenv("GEMINI_API_KEY");
        String model = resolveModel();

        if (apiKey != null && !apiKey.isBlank()) {
            try {
                String aiReport = callGeminiApi(apiKey.trim(), model, testName, errorMessage, snapshot);
                if (aiReport != null && !aiReport.isBlank() && hasRequiredSections(aiReport)) {
                    return aiReport;
                }
            } catch (Exception ignored) {
                // Fall back cleanly to deterministic triage report when Gemini API is unavailable
            }
        }
        return buildDeterministicReport(testName, errorMessage, snapshot, model);
    }

    private String resolveModel() {
        String envModel = System.getenv("GEMINI_MODEL");
        return (envModel != null && !envModel.isBlank()) ? envModel.trim() : DEFAULT_MODEL;
    }

    private String callGeminiApi(
            String apiKey,
            String model,
            String testName,
            String errorMessage,
            ApiSnapshot snapshot
    ) throws Exception {
        String prompt = buildPrompt(testName, errorMessage, snapshot);

        ObjectNode requestBody = mapper.createObjectNode();
        ArrayNode contents = requestBody.putArray("contents");
        ObjectNode userTurn = contents.addObject();
        userTurn.put("role", "user");
        userTurn.putArray("parts").addObject().put("text", prompt);

        ObjectNode generationConfig = requestBody.putObject("generationConfig");
        generationConfig.put("temperature", 0.2);
        generationConfig.put("maxOutputTokens", 1024);

        String endpoint = String.format(GEMINI_ENDPOINT_TEMPLATE, model);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json; charset=UTF-8")
                .header("x-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(requestBody), StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() != 200) {
            return null;
        }

        JsonNode root = mapper.readTree(response.body());
        JsonNode textNode = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
        if (textNode.isMissingNode() || textNode.asText().isBlank()) {
            return null;
        }
        return textNode.asText().trim() + System.lineSeparator() + System.lineSeparator()
                + "_Triage Engine: Gemini AI (`" + model + "`)_";
    }

    private String buildPrompt(String testName, String errorMessage, ApiSnapshot snapshot) {
        String method = snapshot != null ? snapshot.method() : "N/A";
        String uri = snapshot != null ? snapshot.uri() : "N/A";
        int status = snapshot != null ? snapshot.statusCode() : 0;
        String reqBody = snapshot != null ? snapshot.requestBody() : "<empty>";
        String resBody = snapshot != null ? snapshot.responseBody() : "<empty>";

        return """
                You are a Senior API Security & QA Triage Engineer. Generate a concise, production-ready Markdown Jira Bug Report for the following automated API test failure.
                Include these exact section headings:
                ## Jira Bug Report
                ### Summary
                ### Severity
                ### Priority
                ### Environment
                ### Root Cause Diagnosis
                ### Steps to Reproduce
                ### Expected vs Actual
                Include bold labels **Expected Result:** and **Actual Result:** under Expected vs Actual.
                ### API Evidence

                Test Case: %s
                Failure Message: %s
                HTTP Method: %s
                Endpoint URI: %s
                HTTP Status Code: %d
                Request Payload: %s
                Response Payload: %s
                """.formatted(testName, errorMessage, method, uri, status, reqBody, resBody);
    }

    private boolean hasRequiredSections(String report) {
        return report.contains("Summary")
                && report.contains("Severity")
                && report.contains("Priority")
                && report.contains("Steps to Reproduce")
                && report.contains("Expected Result")
                && report.contains("Actual Result");
    }

    private String buildDeterministicReport(
            String testName,
            String errorMessage,
            ApiSnapshot snapshot,
            String configuredModel
    ) {
        String method = snapshot != null ? snapshot.method() : "UNKNOWN";
        String uri = snapshot != null ? snapshot.uri() : "N/A";
        int status = snapshot != null ? snapshot.statusCode() : 0;
        String reqBody = snapshot != null ? snapshot.requestBody() : "<empty>";
        String resBody = snapshot != null ? snapshot.responseBody() : "<empty>";
        String capturedAt = snapshot != null ? snapshot.capturedAt() : Instant.now().toString();

        String severity = classifySeverity(status, errorMessage);
        String priority = "Critical".equals(severity) ? "P1 - Blocker"
                : ("High".equals(severity) ? "P2 - High" : "P3 - Medium");
        String diagnosis = diagnoseFailure(status, errorMessage, method, uri);

        return """
                ## Jira Bug Report: %s

                ### Summary
                [%s] Automated API verification failed on `%s %s` (HTTP %d) during `%s`

                ### Severity
                %s

                ### Priority
                %s

                ### Environment
                - **Service:** ClaimGuard InsurTech Claims & Policy API (Java 21)
                - **Currency:** INR (`₹`)
                - **Timestamp (UTC):** %s
                - **Triage Mode:** Deterministic Fallback (Configured Gemini Model: `%s`)

                ### Root Cause Diagnosis
                %s

                ### Steps to Reproduce
                1. Start the embedded ClaimGuard API server on port `8086`.
                2. Execute `%s %s` with the captured request context and authorization state.
                3. Evaluate response status code, JSON schema contract, and business/security assertions in `%s`.

                ### Expected vs Actual
                - **Expected Result:** Endpoint `%s %s` should satisfy all security, RBAC/BOLA, boundary, and schema contract assertions for `%s`.
                - **Actual Result:** Request returned HTTP `%d` and failed assertion: `%s`.

                ### API Evidence
                - **HTTP Method:** `%s`
                - **Request URI:** `%s`
                - **HTTP Status:** `%d`
                - **Assertion Error:** `%s`

                **Request Body:**
                ```json
                %s
                ```

                **Response Body:**
                ```json
                %s
                ```
                """.formatted(
                testName,
                severity.toUpperCase(), method, uri, status, testName,
                severity,
                priority,
                capturedAt, configuredModel,
                diagnosis,
                method, uri, testName,
                method, uri, testName,
                status, sanitizeInline(errorMessage),
                method, uri, status, sanitizeInline(errorMessage),
                reqBody,
                resBody
        );
    }

    private String classifySeverity(int status, String errorMessage) {
        String lower = errorMessage != null ? errorMessage.toLowerCase() : "";
        if (status >= 500 || lower.contains("500") || lower.contains("internal server error")) {
            return "Critical";
        }
        if (status == 401 || status == 403 || lower.contains("bola") || lower.contains("forbidden") || lower.contains("unauthorized")) {
            return "High";
        }
        return "Medium";
    }

    private String diagnoseFailure(int status, String errorMessage, String method, String uri) {
        if (status >= 500) {
            return "Server-side unhandled exception or internal processing fault (`HTTP " + status + "`) encountered on `"
                    + method + " " + uri + "`. Inspect server exception handling and input validation guards.";
        }
        if (status == 403 || status == 401) {
            return "Access control or JWT authentication boundary discrepancy observed (`HTTP " + status + "`) on `"
                    + method + " " + uri + "`. Verify RBAC role guard, BOLA ownership check, or token validation logic.";
        }
        return "Contract, status code, or business rule assertion mismatch (`" + sanitizeInline(errorMessage)
                + "`) observed for `" + method + " " + uri + "`.";
    }

    private String sanitizeInline(String text) {
        if (text == null || text.isBlank()) {
            return "Unknown failure";
        }
        return text.replaceAll("\\s+", " ").trim();
    }
}
