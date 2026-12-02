package com.claimguard.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

/**
 * Lightweight HMAC-SHA256 JWT utility built exclusively on standard JDK crypto APIs.
 * Reads an optional signing secret from the CLAIMGUARD_JWT_SECRET environment variable
 * or generates a cryptographically strong runtime key when unset.
 */
public final class JwtUtil {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Base64.Encoder BASE64_URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder BASE64_URL_DECODER = Base64.getUrlDecoder();
    private static final byte[] SIGNING_KEY = resolveSigningKey();

    private JwtUtil() {
    }

    public record JwtClaims(String userId, String name, String email, String role, long expEpochSeconds) {
    }

    public static final class JwtAuthenticationException extends RuntimeException {
        public JwtAuthenticationException(String message) {
            super(message);
        }
    }

    private static byte[] resolveSigningKey() {
        String configured = System.getenv("CLAIMGUARD_JWT_SECRET");
        if (configured != null && !configured.isBlank()) {
            return configured.getBytes(StandardCharsets.UTF_8);
        }
        byte[] randomKey = new byte[32];
        new SecureRandom().nextBytes(randomKey);
        return randomKey;
    }

    public static String generateToken(String userId, String name, String email, String role, long ttlSeconds) {
        try {
            long now = Instant.now().getEpochSecond();
            long exp = now + ttlSeconds;

            ObjectNode header = MAPPER.createObjectNode();
            header.put("alg", "HS256");
            header.put("typ", "JWT");

            ObjectNode payload = MAPPER.createObjectNode();
            payload.put("sub", userId);
            payload.put("name", name);
            payload.put("email", email);
            payload.put("role", role);
            payload.put("iat", now);
            payload.put("exp", exp);

            String encodedHeader = BASE64_URL_ENCODER.encodeToString(MAPPER.writeValueAsBytes(header));
            String encodedPayload = BASE64_URL_ENCODER.encodeToString(MAPPER.writeValueAsBytes(payload));
            String signingInput = encodedHeader + "." + encodedPayload;
            String signature = sign(signingInput);
            return signingInput + "." + signature;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate JWT token", e);
        }
    }

    public static JwtClaims validateToken(String token) {
        if (token == null || token.isBlank()) {
            throw new JwtAuthenticationException("Missing bearer token");
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3 || parts[0].isBlank() || parts[1].isBlank() || parts[2].isBlank()) {
            throw new JwtAuthenticationException("Malformed JWT token structure");
        }

        String signingInput = parts[0] + "." + parts[1];
        byte[] expectedSignature;
        byte[] actualSignature;
        try {
            expectedSignature = BASE64_URL_DECODER.decode(sign(signingInput));
            actualSignature = BASE64_URL_DECODER.decode(parts[2]);
        } catch (IllegalArgumentException e) {
            throw new JwtAuthenticationException("Malformed base64url JWT segment");
        }

        if (!MessageDigest.isEqual(expectedSignature, actualSignature)) {
            throw new JwtAuthenticationException("Invalid JWT signature");
        }

        try {
            byte[] payloadBytes = BASE64_URL_DECODER.decode(parts[1]);
            JsonNode payload = MAPPER.readTree(payloadBytes);
            String userId = requiredText(payload, "sub");
            String name = requiredText(payload, "name");
            String email = requiredText(payload, "email");
            String role = requiredText(payload, "role");
            if (!payload.hasNonNull("exp")) {
                throw new JwtAuthenticationException("Missing expiration claim in JWT");
            }
            long exp = payload.get("exp").asLong();
            if (Instant.now().getEpochSecond() >= exp) {
                throw new JwtAuthenticationException("JWT token has expired");
            }
            return new JwtClaims(userId, name, email, role, exp);
        } catch (JwtAuthenticationException e) {
            throw e;
        } catch (Exception e) {
            throw new JwtAuthenticationException("Malformed JWT payload");
        }
    }

    private static String requiredText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull() || value.asText().isBlank()) {
            throw new JwtAuthenticationException("Missing required JWT claim: " + field);
        }
        return value.asText();
    }

    private static String sign(String data) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(SIGNING_KEY, HMAC_ALGORITHM));
            byte[] rawHmac = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return BASE64_URL_ENCODER.encodeToString(rawHmac);
        } catch (Exception e) {
            throw new IllegalStateException("HMAC-SHA256 signing error", e);
        }
    }
}
