package com.claimguard.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Renders the dark-themed HTML API Explorer portal and OpenAPI 3.0 contract JSON.
 */
final class PortalAndSpecRenderer {

    private PortalAndSpecRenderer() {
    }

    static String renderHtmlPortal(InMemoryClaimStore store, int port) {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>ClaimGuard InsurTech API Explorer</title>
                    <style>
                        :root {
                            --bg: #0b1120;
                            --surface: #111827;
                            --surface-alt: #1e293b;
                            --border: #334155;
                            --text: #f8fafc;
                            --muted: #94a3b8;
                            --accent: #38bdf8;
                            --green: #22c55e;
                            --amber: #f59e0b;
                            --red: #ef4444;
                            --purple: #a855f7;
                        }
                        * { box-sizing: border-box; margin: 0; padding: 0; }
                        body {
                            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                            background: var(--bg);
                            color: var(--text);
                            line-height: 1.6;
                            padding: 2rem;
                        }
                        .container { max-width: 1120px; margin: 0 auto; }
                        header {
                            display: flex;
                            justify-content: space-between;
                            align-items: center;
                            border-bottom: 1px solid var(--border);
                            padding-bottom: 1.25rem;
                            margin-bottom: 1.75rem;
                            flex-wrap: wrap;
                            gap: 1rem;
                        }
                        h1 { font-size: 1.75rem; color: var(--accent); }
                        .subtitle { color: var(--muted); font-size: 0.95rem; }
                        .badge {
                            display: inline-flex;
                            align-items: center;
                            gap: 0.5rem;
                            background: rgba(34, 197, 94, 0.15);
                            color: var(--green);
                            border: 1px solid rgba(34, 197, 94, 0.4);
                            padding: 0.4rem 0.9rem;
                            border-radius: 999px;
                            font-weight: 600;
                            font-size: 0.85rem;
                        }
                        .grid {
                            display: grid;
                            grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
                            gap: 1rem;
                            margin-bottom: 2rem;
                        }
                        .card {
                            background: var(--surface);
                            border: 1px solid var(--border);
                            border-radius: 10px;
                            padding: 1.25rem;
                        }
                        .card-label { color: var(--muted); font-size: 0.8rem; text-transform: uppercase; letter-spacing: 0.05em; }
                        .card-value { font-size: 1.6rem; font-weight: 700; margin-top: 0.35rem; color: var(--text); }
                        h2 { font-size: 1.2rem; margin: 1.5rem 0 0.75rem; color: var(--text); }
                        table {
                            width: 100%;
                            border-collapse: collapse;
                            background: var(--surface);
                            border: 1px solid var(--border);
                            border-radius: 10px;
                            overflow: hidden;
                            margin-bottom: 1.75rem;
                        }
                        th, td {
                            text-align: left;
                            padding: 0.75rem 1rem;
                            border-bottom: 1px solid var(--border);
                            font-size: 0.9rem;
                        }
                        th { background: var(--surface-alt); color: var(--muted); font-weight: 600; }
                        tr:last-child td { border-bottom: none; }
                        code {
                            background: var(--surface-alt);
                            padding: 0.15rem 0.45rem;
                            border-radius: 4px;
                            font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
                            font-size: 0.85rem;
                            color: #e2e8f0;
                        }
                        .method {
                            display: inline-block;
                            min-width: 68px;
                            text-align: center;
                            padding: 0.2rem 0.5rem;
                            border-radius: 4px;
                            font-weight: 700;
                            font-size: 0.75rem;
                            font-family: ui-monospace, monospace;
                        }
                        .get { background: rgba(56, 189, 248, 0.15); color: var(--accent); }
                        .post { background: rgba(34, 197, 94, 0.15); color: var(--green); }
                        .put { background: rgba(245, 158, 11, 0.15); color: var(--amber); }
                        .patch { background: rgba(168, 85, 247, 0.15); color: var(--purple); }
                        .delete { background: rgba(239, 68, 68, 0.15); color: var(--red); }
                        .actions { display: flex; gap: 0.75rem; margin-bottom: 1rem; flex-wrap: wrap; }
                        button {
                            background: var(--accent);
                            color: #0b1120;
                            border: none;
                            padding: 0.55rem 1rem;
                            border-radius: 6px;
                            font-weight: 600;
                            cursor: pointer;
                        }
                        button:hover { opacity: 0.9; }
                        pre {
                            background: #020617;
                            border: 1px solid var(--border);
                            border-radius: 8px;
                            padding: 1rem;
                            overflow-x: auto;
                            font-size: 0.85rem;
                            color: #cbd5e1;
                            min-height: 90px;
                        }
                    </style>
                </head>
                <body>
                <div class="container">
                    <header>
                        <div>
                            <h1>ClaimGuard InsurTech Claims &amp; Policy API</h1>
                            <p class="subtitle">Embedded High-Concurrency Java 21 REST Service &bull; Base URL: <code>http://localhost:{{PORT}}</code></p>
                        </div>
                        <span class="badge">&#9679; STATUS: UP &bull; CURRENCY: INR (&#8377;)</span>
                    </header>

                    <div class="grid">
                        <div class="card">
                            <div class="card-label">Seeded Policies</div>
                            <div class="card-value">{{POLICY_COUNT}}</div>
                        </div>
                        <div class="card">
                            <div class="card-label">Active Claims in Store</div>
                            <div class="card-value">{{CLAIM_COUNT}}</div>
                        </div>
                        <div class="card">
                            <div class="card-label">Total Seeded Coverage</div>
                            <div class="card-value">&#8377;10,50,000</div>
                        </div>
                        <div class="card">
                            <div class="card-label">Auth Mechanism</div>
                            <div class="card-value">HMAC-SHA256 JWT</div>
                        </div>
                    </div>

                    <h2>Seeded Demo Accounts</h2>
                    <table>
                        <thead>
                            <tr><th>Role</th><th>Account Holder</th><th>Email</th><th>Password</th><th>Policy &amp; Limit (&#8377;)</th></tr>
                        </thead>
                        <tbody>
                            <tr>
                                <td><code>ADMIN</code></td>
                                <td>Omkar Pendharkar</td>
                                <td><code>admin@claimguard.test</code></td>
                                <td><code>Admin@123</code></td>
                                <td>Full Claims &amp; Policy Oversight</td>
                            </tr>
                            <tr>
                                <td><code>CUSTOMER</code></td>
                                <td>Atharva Kulkarni</td>
                                <td><code>atharva@claimguard.test</code></td>
                                <td><code>Policy@123</code></td>
                                <td><code>POL-1001</code> (&#8377;500,000.00 ACTIVE), <code>POL-1099</code> (&#8377;250,000.00 LAPSED)</td>
                            </tr>
                            <tr>
                                <td><code>CUSTOMER</code></td>
                                <td>Snehal Patil</td>
                                <td><code>snehal@claimguard.test</code></td>
                                <td><code>Policy@123</code></td>
                                <td><code>POL-1002</code> (&#8377;300,000.00 ACTIVE)</td>
                            </tr>
                        </tbody>
                    </table>

                    <h2>Interactive Endpoint Probe</h2>
                    <div class="actions">
                        <button onclick="probe('/api/v1/health')">Check /api/v1/health</button>
                        <button onclick="probe('/openapi.json')">Fetch /openapi.json</button>
                    </div>
                    <pre id="probe-output">Click a button above to inspect live API responses.</pre>

                    <h2>REST API Endpoint Reference</h2>
                    <table>
                        <thead>
                            <tr><th>Method</th><th>Path</th><th>Access</th><th>Description</th></tr>
                        </thead>
                        <tbody>
                            <tr><td><span class="method get">GET</span></td><td><code>/api/v1/health</code></td><td>Public</td><td>Service health check &amp; INR currency status</td></tr>
                            <tr><td><span class="method get">GET</span></td><td><code>/openapi.json</code></td><td>Public</td><td>OpenAPI 3.0 contract definition</td></tr>
                            <tr><td><span class="method post">POST</span></td><td><code>/api/v1/auth/login</code></td><td>Public</td><td>Authenticate user and issue Bearer JWT</td></tr>
                            <tr><td><span class="method get">GET</span></td><td><code>/api/v1/policies</code></td><td>Bearer</td><td>List policies (scoped to owner or all for ADMIN)</td></tr>
                            <tr><td><span class="method get">GET</span></td><td><code>/api/v1/policies/{policyId}</code></td><td>Owner / ADMIN</td><td>Fetch policy details with BOLA enforcement</td></tr>
                            <tr><td><span class="method post">POST</span></td><td><code>/api/v1/claims</code></td><td>Owner / ADMIN</td><td>Submit a new claim in INR against an ACTIVE policy</td></tr>
                            <tr><td><span class="method get">GET</span></td><td><code>/api/v1/claims</code></td><td>Bearer</td><td>List claims (scoped to owner or all for ADMIN)</td></tr>
                            <tr><td><span class="method get">GET</span></td><td><code>/api/v1/claims/{claimId}</code></td><td>Owner / ADMIN</td><td>Fetch single claim with strict BOLA check</td></tr>
                            <tr><td><span class="method put">PUT</span></td><td><code>/api/v1/claims/{claimId}</code></td><td>Owner / ADMIN</td><td>Update amount/description while SUBMITTED</td></tr>
                            <tr><td><span class="method patch">PATCH</span></td><td><code>/api/v1/claims/{claimId}/decision</code></td><td>ADMIN only</td><td>Approve or reject a submitted claim</td></tr>
                            <tr><td><span class="method delete">DELETE</span></td><td><code>/api/v1/claims/{claimId}</code></td><td>Owner / ADMIN</td><td>Withdraw a SUBMITTED claim</td></tr>
                        </tbody>
                    </table>
                </div>
                <script>
                    async function probe(path) {
                        const out = document.getElementById('probe-output');
                        out.textContent = 'Requesting ' + path + '...';
                        try {
                            const res = await fetch(path);
                            const json = await res.json();
                            out.textContent = JSON.stringify(json, null, 2);
                        } catch (err) {
                            out.textContent = 'Request failed: ' + err.message;
                        }
                    }
                </script>
                </body>
                </html>
                """.replace("{{PORT}}", String.valueOf(port))
                .replace("{{POLICY_COUNT}}", String.valueOf(store.policyCount()))
                .replace("{{CLAIM_COUNT}}", String.valueOf(store.claimCount()));
    }

    static String renderOpenApiJson(ObjectMapper mapper, int port) {
        try {
            ObjectNode root = mapper.createObjectNode();
            root.put("openapi", "3.0.3");

            ObjectNode info = root.putObject("info");
            info.put("title", "ClaimGuard InsurTech Claims & Policy API");
            info.put("version", "1.0.0");
            info.put("description", "REST API for policy inspection, INR claim lifecycle management, RBAC/BOLA security enforcement, and automated QA verification.");

            ArrayNode servers = root.putArray("servers");
            servers.addObject().put("url", "http://localhost:" + port).put("description", "Local ClaimGuard API Server");

            ObjectNode components = root.putObject("components");
            ObjectNode securitySchemes = components.putObject("securitySchemes");
            ObjectNode bearer = securitySchemes.putObject("bearerAuth");
            bearer.put("type", "http");
            bearer.put("scheme", "bearer");
            bearer.put("bearerFormat", "JWT");

            ObjectNode paths = root.putObject("paths");
            addOperation(paths, "/api/v1/health", "get", "Service health check", false, "200");
            addOperation(paths, "/api/v1/auth/login", "post", "Authenticate and issue JWT", false, "200");
            addOperation(paths, "/api/v1/policies", "get", "List accessible policies", true, "200");
            addOperation(paths, "/api/v1/policies/{policyId}", "get", "Get policy by ID", true, "200");
            addOperation(paths, "/api/v1/claims", "get", "List accessible claims", true, "200");
            addOperation(paths, "/api/v1/claims", "post", "Submit a new claim", true, "201");
            addOperation(paths, "/api/v1/claims/{claimId}", "get", "Get claim by ID", true, "200");
            addOperation(paths, "/api/v1/claims/{claimId}", "put", "Update submitted claim", true, "200");
            addOperation(paths, "/api/v1/claims/{claimId}", "delete", "Withdraw submitted claim", true, "200");
            addOperation(paths, "/api/v1/claims/{claimId}/decision", "patch", "Admin approve/reject claim", true, "200");

            return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(root);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to build OpenAPI specification", e);
        }
    }

    private static void addOperation(
            ObjectNode paths,
            String path,
            String method,
            String summary,
            boolean secured,
            String okStatus
    ) {
        ObjectNode pathItem = paths.has(path) ? (ObjectNode) paths.get(path) : paths.putObject(path);
        ObjectNode op = pathItem.putObject(method);
        op.put("summary", summary);
        if (secured) {
            ArrayNode sec = op.putArray("security");
            sec.addObject().putArray("bearerAuth");
        }
        ObjectNode responses = op.putObject("responses");
        responses.putObject(okStatus).put("description", "Success");
        if (secured) {
            responses.putObject("401").put("description", "Unauthorized");
            responses.putObject("403").put("description", "Forbidden");
        }
    }
}
