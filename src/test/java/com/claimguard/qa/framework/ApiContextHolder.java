package com.claimguard.qa.framework;

import java.time.Instant;

/**
 * Thread-local holder storing the latest HTTP request/response context for automated failure triage.
 */
public final class ApiContextHolder {

    private static final ThreadLocal<ApiSnapshot> CURRENT = new ThreadLocal<>();

    private ApiContextHolder() {
    }

    public record ApiSnapshot(
            String method,
            String uri,
            int statusCode,
            String requestBody,
            String responseBody,
            String capturedAt
    ) {
        public static ApiSnapshot of(String method, String uri, int statusCode, String requestBody, String responseBody) {
            return new ApiSnapshot(
                    method,
                    uri,
                    statusCode,
                    sanitizeBody(requestBody),
                    trimBody(responseBody),
                    Instant.now().toString()
            );
        }

        private static String sanitizeBody(String body) {
            if (body == null || body.isBlank()) {
                return "<empty>";
            }
            return trimBody(body.replaceAll("\"password\"\\s*:\\s*\"[^\"]*\"", "\"password\":\"***\""));
        }

        private static String trimBody(String body) {
            if (body == null || body.isBlank()) {
                return "<empty>";
            }
            String trimmed = body.trim();
            return trimmed.length() > 1500 ? trimmed.substring(0, 1500) + "...(truncated)" : trimmed;
        }
    }

    public static void set(ApiSnapshot snapshot) {
        CURRENT.set(snapshot);
    }

    public static ApiSnapshot get() {
        return CURRENT.get();
    }

    public static void clear() {
        CURRENT.remove();
    }
}
