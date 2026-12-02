package com.claimguard.api;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Thread-safe in-memory data store for ClaimGuard users, policies, and claims.
 * Supports deterministic resets for isolated automated test suites and high-concurrency k6 runs.
 */
public final class InMemoryClaimStore {

    public record UserAccount(String id, String name, String email, String password, String role) {
    }

    public record PolicyRecord(
            String policyId,
            String ownerUserId,
            String holderName,
            String planName,
            BigDecimal coverageLimitInr,
            String currency,
            String status
    ) {
    }

    public record ClaimRecord(
            String claimId,
            String policyId,
            String userId,
            String claimType,
            BigDecimal amountInr,
            String currency,
            String hospitalOrVendor,
            String description,
            String status,
            String reviewerNotes,
            String createdAt,
            String updatedAt
    ) {
    }

    private final Map<String, UserAccount> usersByEmail = new ConcurrentHashMap<>();
    private final Map<String, PolicyRecord> policies = new ConcurrentHashMap<>();
    private final Map<String, ClaimRecord> claims = new ConcurrentHashMap<>();
    private final AtomicInteger claimSequence = new AtomicInteger(1000);

    public InMemoryClaimStore() {
        reset();
    }

    /**
     * Restores all seeded accounts, policies, and baseline claims deterministically.
     */
    public synchronized void reset() {
        usersByEmail.clear();
        policies.clear();
        claims.clear();
        claimSequence.set(1000);

        usersByEmail.put("admin@claimguard.test",
                new UserAccount("USR-ADMIN-01", "Omkar Pendharkar", "admin@claimguard.test", "Admin@123", "ADMIN"));
        usersByEmail.put("atharva@claimguard.test",
                new UserAccount("USR-CUST-01", "Atharva Kulkarni", "atharva@claimguard.test", "Policy@123", "CUSTOMER"));
        usersByEmail.put("snehal@claimguard.test",
                new UserAccount("USR-CUST-02", "Snehal Patil", "snehal@claimguard.test", "Policy@123", "CUSTOMER"));

        policies.put("POL-1001", new PolicyRecord(
                "POL-1001",
                "USR-CUST-01",
                "Atharva Kulkarni",
                "ClaimGuard Comprehensive Health Shield",
                new BigDecimal("500000.00"),
                "INR",
                "ACTIVE"
        ));
        policies.put("POL-1002", new PolicyRecord(
                "POL-1002",
                "USR-CUST-02",
                "Snehal Patil",
                "ClaimGuard Essential Care Plus",
                new BigDecimal("300000.00"),
                "INR",
                "ACTIVE"
        ));
        policies.put("POL-1099", new PolicyRecord(
                "POL-1099",
                "USR-CUST-01",
                "Atharva Kulkarni",
                "ClaimGuard Legacy Term Cover",
                new BigDecimal("250000.00"),
                "INR",
                "LAPSED"
        ));

        String now = Instant.now().toString();
        String clm1 = nextClaimId();
        claims.put(clm1, new ClaimRecord(
                clm1,
                "POL-1001",
                "USR-CUST-01",
                "HOSPITALIZATION",
                new BigDecimal("45000.00"),
                "INR",
                "Sahyadri Super Speciality Hospital, Pune",
                "In-patient laparoscopic appendectomy and diagnostics",
                "SUBMITTED",
                null,
                now,
                now
        ));

        String clm2 = nextClaimId();
        claims.put(clm2, new ClaimRecord(
                clm2,
                "POL-1002",
                "USR-CUST-02",
                "DIAGNOSTICS",
                new BigDecimal("18500.00"),
                "INR",
                "Jupiter Hospital, Thane",
                "Pre-operative cardiac MRI and blood panel",
                "APPROVED",
                "Verified discharge summary and itemized GST invoice",
                now,
                now
        ));
    }

    public Optional<UserAccount> authenticate(String email, String password) {
        if (email == null || password == null) {
            return Optional.empty();
        }
        UserAccount user = usersByEmail.get(email.trim().toLowerCase());
        if (user == null || !user.password().equals(password)) {
            return Optional.empty();
        }
        return Optional.of(user);
    }

    public List<PolicyRecord> listPoliciesForUser(String userId, boolean isAdmin) {
        return policies.values().stream()
                .filter(p -> isAdmin || p.ownerUserId().equals(userId))
                .sorted(Comparator.comparing(PolicyRecord::policyId))
                .toList();
    }

    public Optional<PolicyRecord> findPolicy(String policyId) {
        if (policyId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(policies.get(policyId));
    }

    public List<ClaimRecord> listClaimsForUser(String userId, boolean isAdmin) {
        return claims.values().stream()
                .filter(c -> isAdmin || c.userId().equals(userId))
                .sorted(Comparator.comparing(ClaimRecord::claimId))
                .toList();
    }

    public Optional<ClaimRecord> findClaim(String claimId) {
        if (claimId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(claims.get(claimId));
    }

    public ClaimRecord createClaim(
            String policyId,
            String userId,
            String claimType,
            BigDecimal amountInr,
            String hospitalOrVendor,
            String description
    ) {
        String id = nextClaimId();
        String now = Instant.now().toString();
        ClaimRecord record = new ClaimRecord(
                id,
                policyId,
                userId,
                claimType.trim(),
                amountInr.setScale(2, RoundingMode.HALF_UP),
                "INR",
                hospitalOrVendor.trim(),
                description.trim(),
                "SUBMITTED",
                null,
                now,
                now
        );
        claims.put(id, record);
        return record;
    }

    public ClaimRecord saveClaim(ClaimRecord updated) {
        claims.put(updated.claimId(), updated);
        return updated;
    }

    public ClaimRecord computeClaim(String claimId, java.util.function.UnaryOperator<ClaimRecord> updater) {
        return claims.computeIfPresent(claimId, (id, existing) -> updater.apply(existing));
    }

    public Optional<ClaimRecord> deleteClaim(String claimId) {
        return Optional.ofNullable(claims.remove(claimId));
    }

    public int policyCount() {
        return policies.size();
    }

    public int claimCount() {
        return claims.size();
    }

    private String nextClaimId() {
        return "CLM-" + claimSequence.incrementAndGet();
    }
}
