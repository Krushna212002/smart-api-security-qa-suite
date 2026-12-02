# ClaimGuard Smart API Security, Performance & Auto-Jira QA Suite

Enterprise-grade, self-contained API security verification, 50-VU load testing, contract validation, and AI-powered failure triage framework built with **Java 21**, **Maven**, **REST Assured**, **TestNG**, **Jackson**, **JSON Schema Validator**, **k6**, **Postman**, **Gemini API**, and **Allure**.

Live CI Allure Report: [https://krushna212002.github.io/smart-api-security-qa-suite/](https://krushna212002.github.io/smart-api-security-qa-suite/)

---

## Architecture

```mermaid
flowchart LR
    TestNG["TestNG + REST Assured Suite"] -->|"HTTP / JSON + JWT"| Server["Embedded ClaimGuard API (:8086)\nJava 21 Virtual Threads + ConcurrentHashMap"]
    k6["k6 50-VU Load Test"] -->|"Ramp 50 VUs / SLA Checks"| Server
    Postman["Postman v2.1 Collection"] -->|"Chained Auth & CRUD"| Server
    TestNG -->|"AllureRestAssured + ThreadLocal Capture"| Listener["AutoJiraBugListener"]
    Listener -->|"On Failure / Preview"| Gemini["GeminiBugTriageService\n(GEMINI_API_KEY + Deterministic Fallback)"]
    Gemini -->|"Markdown Bug Reports"| JiraOut["target/jira-bug-reports/ + Allure + GitHub Summary"]
```

### Key Architectural Highlights
- **Zero External Database Dependency:** Thread-safe in-memory data store (`ConcurrentHashMap`, `AtomicInteger`, Java 21 `Executors.newVirtualThreadPerTaskExecutor()`) with deterministic `reset()` isolation.
- **Zero Hardcoded Secrets:** JWT signing keys are derived dynamically at runtime (or via `CLAIMGUARD_JWT_SECRET`), and `GEMINI_API_KEY` / `GEMINI_MODEL` are read strictly from environment variables with an offline deterministic fallback.
- **Strict Object & Role Authorization:** Enforces HMAC-SHA256 JWT validation (`401`), Role-Based Access Control (`ADMIN` vs `CUSTOMER`), and Broken Object-Level Authorization / IDOR protection (`403`).

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| **Runtime & Build** | Java 21 (Virtual Threads), Apache Maven (UTF-8 enforced) |
| **Embedded REST API** | `com.sun.net.httpserver.HttpServer`, Standard JDK `javax.crypto.Mac` (HMAC-SHA256 JWT), OpenAPI 3.0 |
| **API Automation & Contracts** | REST Assured `5.5.0`, TestNG `7.10.2`, Jackson Databind `2.18.2`, JSON Schema Validator |
| **AI Bug Triage** | Gemini API (`gemini-2.5-flash` default) via `java.net.http.HttpClient` + Deterministic Fallback |
| **Performance Testing** | k6 (`50` Virtual Users, `p(95) < 500ms`, failure rate `< 1%`, check pass rate `> 99%`) |
| **Manual / CI API Runner** | Postman v2.1 Collection + Environment with automated token & resource chaining |
| **Reporting & CI/CD** | Allure Reports (`2.29.0`), GitHub Actions (`ci.yml`), GitHub Pages (`gh-pages`) |

---

## ClaimGuard API Endpoints (Port `8086`)

| Method | Endpoint | Access | Purpose |
| --- | --- | --- | --- |
| `GET` | `/` | Public | Interactive dark-themed HTML API Explorer |
| `GET` | `/openapi.json` | Public | OpenAPI 3.0.3 JSON contract |
| `GET` | `/api/v1/health` | Public | Health check (`status: UP`, `currency: INR`) |
| `POST` | `/api/v1/auth/login` | Public | Authenticate user (`ADMIN` or `CUSTOMER`) and issue Bearer JWT |
| `GET` | `/api/v1/policies` | Bearer | List policies (owner-scoped for `CUSTOMER`, all for `ADMIN`) |
| `GET` | `/api/v1/policies/{policyId}` | Owner / `ADMIN` | Fetch policy details (`403` on cross-customer access, `404` if missing) |
| `POST` | `/api/v1/claims` | Owner / `ADMIN` | Submit INR claim (`400` boundary error, `403` cross-policy, `409` non-active policy) |
| `GET` | `/api/v1/claims` | Bearer | List claims (owner-scoped for `CUSTOMER`, all for `ADMIN`) |
| `GET` | `/api/v1/claims/{claimId}` | Owner / `ADMIN` | Fetch single claim (`403` BOLA guard, `404` if missing) |
| `PUT` | `/api/v1/claims/{claimId}` | Owner / `ADMIN` | Update `amountInr` / `description` while `SUBMITTED` (`409` if decided) |
| `PATCH` | `/api/v1/claims/{claimId}/decision` | `ADMIN` only | Approve or reject a `SUBMITTED` claim (`403` for `CUSTOMER`) |
| `DELETE` | `/api/v1/claims/{claimId}` | Owner / `ADMIN` | Withdraw a `SUBMITTED` claim (`200` confirmation, `403` BOLA, `404` if missing) |

---

## Automated Test Coverage

| Test Suite | Coverage Scope |
| --- | --- |
| `AuthAndTokenSecurityTest` | Valid `ADMIN` & `CUSTOMER` login, `login-response-schema.json`, invalid credentials (`401`), missing `Authorization` header (`401`), malformed JWT (`401`), tampered signature (`401`), expired JWT (`401`) |
| `RbacAndBolaSecurityTest` | Cross-customer BOLA/IDOR blocks on `GET`/`PUT`/`DELETE /claims/{id}`, cross-policy `POST /claims` (`403`), customer privilege escalation attempt on `PATCH /decision` (`403`), `ADMIN` approval (`200`) |
| `ClaimCrudChainingE2ETest` | Full POJO-driven lifecycle chaining: Login -> Fetch Policy -> Create Claim -> Read -> Update -> Delete -> Verify `404` matching `error-response-schema.json` |
| `NegativeAndBoundaryValidationTest` | `@DataProvider` boundary checks (`0`, negative, over-coverage-limit INR amounts -> `400`), lapsed policy (`409`), missing IDs (`404`), post-approval edit (`409`) |
| `AutoJiraBugTriageUnitTest` | Verifies `GeminiBugTriageService` report structure (`Summary`, `Severity`, `Priority`, `Steps to Reproduce`, `Expected Result`, `Actual Result`) and saves `target/jira-bug-reports/sample-jira-triage-preview.md` |

---

## Local Execution Commands

### 1. Run the REST Assured Security & E2E Test Suite
```bash
mvn clean test
```
*(Optional: set `GEMINI_API_KEY` in your shell environment to enable live Gemini AI triage; otherwise the deterministic fallback runs automatically.)*

### 2. Run the Standalone Embedded API Server (Port `8086`)
```bash
mvn test-compile exec:java
```
Open `http://localhost:8086/` in your browser for the interactive API Explorer, or `http://localhost:8086/openapi.json` for the OpenAPI specification.

### 3. Run the 50-User k6 Performance & Load Test
With the API server running on port `8086`:
```bash
k6 run performance/k6-load-test.js
```
Outputs `target/k6-summary.json` and `target/k6-summary.md` and enforces:
- `p(95) < 500ms`
- `http_req_failed < 1%`
- `checks > 99%`

### 4. Generate & View the Allure Report
```bash
mvn allure:report
mvn allure:serve
```

---

## Postman Import Guide

1. Open Postman and import both files from `postman/`:
   - Collection: `postman/Smart-API-Security-Suite.postman_collection.json`
   - Environment: `postman/Local.postman_environment.json`
2. Select the **ClaimGuard Local Environment** in the top-right environment selector (`baseUrl` = `http://localhost:8086`).
3. Start the local server via `mvn test-compile exec:java`.
4. Click **Run collection** in Postman to execute all chained authentication, policy, claim CRUD, 401/403 RBAC/BOLA security, and admin approval tests automatically.
