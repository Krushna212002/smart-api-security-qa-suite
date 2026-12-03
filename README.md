# ClaimGuard API Security, Performance & Auto-Jira QA Suite

## Overview

ClaimGuard is an embedded Java 21 InsurTech Claims & Policy REST API paired with an automated API security test suite, a 50-VU k6 load script, a Postman collection, and an automated failure triage listener.

- **In-memory backend:** Runs on `HttpServer` with Java 21 virtual threads, `ConcurrentHashMap`, and `AtomicInteger` (no external database required).
- **Interactive API Workbench:** Served at `http://localhost:8086/` with live request execution, security probes, JSON syntax highlighting, and client-side JWT inspection.
- **Failure triage:** `AutoJiraBugListener` captures the failing HTTP request/response context and generates a structured Markdown bug report under `target/jira-bug-reports/` via `GeminiBugTriageService` (uses `GEMINI_API_KEY` from the environment when set, or falls back offline deterministically).
- **Live Allure Report:** [https://krushna212002.github.io/smart-api-security-qa-suite/](https://krushna212002.github.io/smart-api-security-qa-suite/)

## Tech Stack

- **Backend:** Java 21, `com.sun.net.httpserver.HttpServer`, `javax.crypto.Mac` (HMAC-SHA256 JWT), Jackson `2.18.2`
- **API & Contract Testing:** REST Assured `5.5.0`, TestNG `7.10.2`, `json-schema-validator`, Allure `2.29.0`
- **Performance Testing:** k6 (`performance/k6-load-test.js`)
- **Manual / Runner Collection:** Postman v2.1 (`postman/Smart-API-Security-Suite.postman_collection.json`)
- **CI/CD:** GitHub Actions (`.github/workflows/ci.yml`) deploying Allure output to `gh-pages`

## Local Setup & Run Commands

### Prerequisites

- Java 21 JDK
- Apache Maven 3.9+
- k6 (optional, for load testing)

### Run the Automated Test Suite

```bash
mvn clean test
```

Optional environment variables for live AI triage:

```bash
export GEMINI_API_KEY="your-key"
export GEMINI_MODEL="gemini-2.5-flash"
```

### Start the API Server & Workbench UI

```bash
mvn test-compile exec:java
```

- API Workbench UI: `http://localhost:8086/`
- OpenAPI 3.0 Spec: `http://localhost:8086/openapi.json`
- Health Endpoint: `http://localhost:8086/api/v1/health`

### Run the 50-VU k6 Load Test

With the API server running on port `8086`:

```bash
k6 run performance/k6-load-test.js
```

Writes `target/k6-summary.json` and `target/k6-summary.md` and checks `p(95) < 500ms`, `http_req_failed < 1%`, and `checks > 99%`.

### Generate & View the Allure Report

```bash
mvn allure:report
mvn allure:serve
```

### Postman Import

1. Import `postman/Smart-API-Security-Suite.postman_collection.json` and `postman/Local.postman_environment.json`.
2. Select **ClaimGuard Local Environment** (`baseUrl = http://localhost:8086`).
3. Start the server (`mvn test-compile exec:java`) and run the collection.

## API & Security Test Matrix

### REST Endpoints (Port `8086`)

| Method | Path | Auth / Access | Expected Status Codes | Notes |
| --- | --- | --- | --- | --- |
| `GET` | `/` | Public | `200` | 3-pane API Workbench HTML |
| `GET` | `/openapi.json` | Public | `200` | OpenAPI 3.0.3 JSON spec |
| `GET` | `/api/v1/health` | Public | `200` | `{ "status": "UP", "service": "ClaimGuard API", "currency": "INR" }` |
| `POST` | `/api/v1/auth/login` | Public | `200`, `400`, `401` | Issues Bearer HMAC-SHA256 JWT |
| `GET` | `/api/v1/policies` | Bearer | `200`, `401` | Owner-filtered for `CUSTOMER`; all for `ADMIN` |
| `GET` | `/api/v1/policies/{policyId}` | Owner / `ADMIN` | `200`, `401`, `403`, `404` | BOLA check on cross-customer read |
| `GET` | `/api/v1/claims` | Bearer | `200`, `401` | Owner-filtered for `CUSTOMER`; all for `ADMIN` |
| `POST` | `/api/v1/claims` | Owner / `ADMIN` | `201`, `400`, `401`, `403`, `404`, `409` | Validates ownership, `ACTIVE` status, and INR limit |
| `GET` | `/api/v1/claims/{claimId}` | Owner / `ADMIN` | `200`, `401`, `403`, `404` | BOLA check on cross-customer read |
| `PUT` | `/api/v1/claims/{claimId}` | Owner / `ADMIN` | `200`, `400`, `401`, `403`, `404`, `409` | Editable only while `SUBMITTED` |
| `PATCH` | `/api/v1/claims/{claimId}/decision` | `ADMIN` only | `200`, `400`, `401`, `403`, `404`, `409` | Transitions claim to `APPROVED` or `REJECTED` |
| `DELETE` | `/api/v1/claims/{claimId}` | Owner / `ADMIN` | `200`, `401`, `403`, `404`, `409` | Withdraws `SUBMITTED` claim |

### TestNG Classes (`src/test/resources/testng.xml`)

| Test Class | Checks Covered |
| --- | --- |
| `AuthAndTokenSecurityTest` | Admin/Customer login schema (`200`), bad password (`401`), missing `Authorization` header (`401`), malformed JWT (`401`), tampered signature (`401`), expired JWT (`401`) |
| `RbacAndBolaSecurityTest` | Cross-customer `GET`/`PUT`/`DELETE /claims/{id}` (`403`), cross-customer policy read & claim creation (`403`), customer `PATCH /decision` escalation (`403`), Admin approval (`200`) |
| `ClaimCrudChainingE2ETest` | Chained login -> policy fetch -> claim create (`201`) -> read (`200`) -> update (`200`) -> withdraw (`200`) -> post-delete read (`404`) with JSON schema checks |
| `NegativeAndBoundaryValidationTest` | `@DataProvider` boundary amounts (`0`, negative, above coverage limit -> `400`), lapsed policy (`409`), missing IDs (`404`), editing approved claim (`409`) |
| `AutoJiraBugTriageUnitTest` | Verifies Jira Markdown report generation for simulated `500`/`403` failures and writes `target/jira-bug-reports/sample-jira-triage-preview.md` |

## Seeded Accounts

| Role | Name | Email | Password | Seeded Policies |
| --- | --- | --- | --- | --- |
| `ADMIN` | Omkar Pendharkar | `admin@claimguard.test` | `Admin@123` | All policies & claims |
| `CUSTOMER` | Atharva Kulkarni | `atharva@claimguard.test` | `Policy@123` | `POL-1001` (`ACTIVE`, INR 500,000.00), `POL-1099` (`LAPSED`, INR 250,000.00) |
| `CUSTOMER` | Snehal Patil | `snehal@claimguard.test` | `Policy@123` | `POL-1002` (`ACTIVE`, INR 300,000.00) |
