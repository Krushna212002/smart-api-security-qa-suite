package com.claimguard.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Renders the ClaimGuard 3-pane Developer API Workbench & Security Console HTML
 * and the OpenAPI 3.0.3 contract JSON.
 */
final class PortalAndSpecRenderer {

    private PortalAndSpecRenderer() {
    }

    static String renderHtmlPortal(InMemoryClaimStore store, int port) {
        String html = """
                <!DOCTYPE html>
                <html lang="en" data-theme="light">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <meta name="color-scheme" content="light dark">
                    <title>ClaimGuard API Workbench &amp; Security Console</title>
                    <link rel="preconnect" href="https://fonts.googleapis.com">
                    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
                    <link href="https://fonts.googleapis.com/css2?family=Fira+Code:wght@400;500;600&family=Inter:wght@400;500;600;700&family=Space+Grotesk:wght@500;600;700&display=swap" rel="stylesheet">
                    <style>
                        :root {
                            --bg: #F8FAFC;
                            --pane: #FFFFFF;
                            --subtle: #F1F5F9;
                            --hover: #F8FAFC;
                            --border: #E2E8F0;
                            --border-strong: #CBD5E1;
                            --ink: #0F172A;
                            --muted: #475569;
                            --muted-2: #64748B;
                            --accent: #2563EB;
                            --accent-hover: #1D4ED8;
                            --accent-soft: rgba(37, 99, 235, 0.08);
                            --get: #0D9488;
                            --get-soft: rgba(13, 148, 136, 0.11);
                            --post: #2563EB;
                            --post-soft: rgba(37, 99, 235, 0.11);
                            --warn: #D97706;
                            --warn-soft: rgba(217, 119, 6, 0.12);
                            --del: #E11D48;
                            --del-soft: rgba(225, 29, 72, 0.11);
                            --ok: #16A34A;
                            --ok-soft: rgba(22, 163, 74, 0.11);
                            --code-bg: #F8FAFC;
                            --syn-key: #0F172A;
                            --syn-str: #0D9488;
                            --syn-num: #2563EB;
                            --syn-bool: #D97706;
                            --syn-null: #E11D48;
                            --shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
                        }
                        [data-theme="dark"] {
                            --bg: #0D1117;
                            --pane: #161B22;
                            --subtle: #21262D;
                            --hover: #1F242C;
                            --border: #30363D;
                            --border-strong: #484F58;
                            --ink: #E6EDF3;
                            --muted: #8B949E;
                            --muted-2: #6E7681;
                            --accent: #2563EB;
                            --accent-hover: #3B82F6;
                            --accent-soft: rgba(37, 99, 235, 0.16);
                            --get: #2DD4BF;
                            --get-soft: rgba(45, 212, 191, 0.14);
                            --post: #60A5FA;
                            --post-soft: rgba(96, 165, 250, 0.15);
                            --warn: #FBBF24;
                            --warn-soft: rgba(251, 191, 36, 0.14);
                            --del: #FB7185;
                            --del-soft: rgba(251, 113, 133, 0.14);
                            --ok: #4ADE80;
                            --ok-soft: rgba(74, 222, 128, 0.14);
                            --code-bg: #0D1117;
                            --syn-key: #93C5FD;
                            --syn-str: #5EEAD4;
                            --syn-num: #60A5FA;
                            --syn-bool: #FBBF24;
                            --syn-null: #FB7185;
                            --shadow: none;
                        }
                        * { box-sizing: border-box; margin: 0; padding: 0; }
                        html, body { height: 100%; }
                        body {
                            font-family: 'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
                            background: var(--bg);
                            color: var(--ink);
                            font-size: 13px;
                            line-height: 1.5;
                            display: flex;
                            flex-direction: column;
                            overflow: hidden;
                        }
                        h1, h2, h3, .font-head {
                            font-family: 'Space Grotesk', -apple-system, BlinkMacSystemFont, sans-serif;
                        }
                        code, pre, textarea, .mono {
                            font-family: 'Fira Code', ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
                        }
                        /* Header */
                        .topbar {
                            min-height: 54px;
                            background: var(--pane);
                            border-bottom: 1px solid var(--border);
                            display: flex;
                            align-items: center;
                            justify-content: space-between;
                            flex-wrap: wrap;
                            padding: 8px 16px;
                            gap: 10px 12px;
                        }
                        .brand {
                            display: flex;
                            align-items: center;
                            gap: 10px;
                            min-width: 0;
                        }
                        .shield {
                            width: 28px;
                            height: 28px;
                            border-radius: 7px;
                            background: var(--accent);
                            color: #FFFFFF;
                            display: grid;
                            place-items: center;
                            flex-shrink: 0;
                        }
                        .brand-title {
                            font-size: 15px;
                            font-weight: 700;
                            letter-spacing: -0.02em;
                            white-space: nowrap;
                        }
                        .pill {
                            display: inline-flex;
                            align-items: center;
                            gap: 6px;
                            height: 26px;
                            padding: 0 9px;
                            border-radius: 6px;
                            border: 1px solid var(--border);
                            background: var(--subtle);
                            color: var(--muted);
                            font-size: 11.5px;
                            font-weight: 500;
                            white-space: nowrap;
                        }
                        .health-dot {
                            width: 7px;
                            height: 7px;
                            border-radius: 50%;
                            background: var(--ok);
                            box-shadow: 0 0 0 3px var(--ok-soft);
                        }
                        .health-dot.down {
                            background: var(--del);
                            box-shadow: 0 0 0 3px var(--del-soft);
                        }
                        .top-controls {
                            display: flex;
                            align-items: center;
                            gap: 8px;
                            flex-wrap: wrap;
                        }
                        .auth-pill {
                            display: inline-flex;
                            align-items: center;
                            gap: 6px;
                            height: 28px;
                            padding: 0 10px;
                            border-radius: 6px;
                            border: 1px solid var(--border);
                            background: var(--subtle);
                            font-size: 12px;
                            font-weight: 500;
                        }
                        .auth-pill.active {
                            border-color: var(--accent);
                            background: var(--accent-soft);
                            color: var(--accent);
                        }
                        .btn {
                            display: inline-flex;
                            align-items: center;
                            justify-content: center;
                            gap: 6px;
                            height: 30px;
                            padding: 0 11px;
                            border-radius: 6px;
                            border: 1px solid var(--border);
                            background: var(--pane);
                            color: var(--ink);
                            font-family: inherit;
                            font-size: 12px;
                            font-weight: 500;
                            cursor: pointer;
                            transition: background 0.12s, border-color 0.12s;
                            white-space: nowrap;
                        }
                        .btn:hover { background: var(--subtle); border-color: var(--border-strong); }
                        .btn-sm { height: 26px; padding: 0 8px; font-size: 11.5px; }
                        .btn-primary {
                            background: var(--accent);
                            border-color: var(--accent);
                            color: #FFFFFF;
                            font-weight: 600;
                        }
                        .btn-primary:hover { background: var(--accent-hover); border-color: var(--accent-hover); }
                        .btn-primary:disabled { opacity: 0.7; cursor: wait; }
                        .role-switcher {
                            display: inline-flex;
                            border: 1px solid var(--border);
                            border-radius: 6px;
                            overflow: hidden;
                            background: var(--pane);
                        }
                        .role-btn {
                            border: none;
                            border-right: 1px solid var(--border);
                            background: transparent;
                            color: var(--muted);
                            height: 28px;
                            padding: 0 9px;
                            font-size: 11.5px;
                            font-weight: 500;
                            cursor: pointer;
                            font-family: inherit;
                        }
                        .role-btn:last-child { border-right: none; }
                        .role-btn:hover { background: var(--subtle); color: var(--ink); }
                        .role-btn.active { background: var(--accent-soft); color: var(--accent); font-weight: 600; }
                        /* 3-Pane Workspace */
                        .workbench {
                            flex: 1;
                            display: grid;
                            grid-template-columns: 290px minmax(360px, 1fr) minmax(380px, 1.05fr);
                            min-height: 0;
                        }
                        .pane {
                            background: var(--pane);
                            border-right: 1px solid var(--border);
                            display: flex;
                            flex-direction: column;
                            min-height: 0;
                        }
                        .pane:last-child { border-right: none; }
                        .pane-head {
                            padding: 10px 14px;
                            border-bottom: 1px solid var(--border);
                            display: flex;
                            align-items: center;
                            justify-content: space-between;
                            gap: 8px;
                            background: var(--pane);
                        }
                        .pane-title {
                            font-size: 12px;
                            font-weight: 600;
                            text-transform: uppercase;
                            letter-spacing: 0.05em;
                            color: var(--muted);
                        }
                        .pane-body {
                            flex: 1;
                            overflow-y: auto;
                            min-height: 0;
                        }
                        /* Sidebar */
                        .search-wrap {
                            padding: 10px 12px;
                            border-bottom: 1px solid var(--border);
                        }
                        .input {
                            width: 100%;
                            height: 32px;
                            padding: 0 10px;
                            border: 1px solid var(--border);
                            border-radius: 6px;
                            background: var(--bg);
                            color: var(--ink);
                            font-family: inherit;
                            font-size: 12.5px;
                            outline: none;
                        }
                        .input:focus { border-color: var(--accent); }
                        .nav-group { padding: 10px 8px 4px; }
                        .nav-group-label {
                            padding: 0 8px 6px;
                            font-size: 11px;
                            font-weight: 600;
                            text-transform: uppercase;
                            letter-spacing: 0.06em;
                            color: var(--muted-2);
                            display: flex;
                            align-items: center;
                            justify-content: space-between;
                        }
                        .nav-item {
                            width: 100%;
                            display: flex;
                            align-items: center;
                            gap: 8px;
                            padding: 7px 8px;
                            border: 1px solid transparent;
                            border-radius: 6px;
                            background: transparent;
                            color: var(--ink);
                            text-align: left;
                            cursor: pointer;
                            font-family: inherit;
                            font-size: 12px;
                            margin-bottom: 2px;
                        }
                        .nav-item:hover { background: var(--subtle); }
                        .nav-item.active {
                            background: var(--accent-soft);
                            border-color: rgba(37, 99, 235, 0.25);
                        }
                        .nav-label {
                            overflow: hidden;
                            text-overflow: ellipsis;
                            white-space: nowrap;
                            font-weight: 500;
                        }
                        .nav-sub {
                            display: block;
                            font-size: 11px;
                            color: var(--muted);
                            overflow: hidden;
                            text-overflow: ellipsis;
                            white-space: nowrap;
                        }
                        .sidebar-footer {
                            padding: 9px 12px;
                            border-top: 1px solid var(--border);
                            display: flex;
                            justify-content: space-between;
                            font-size: 11.5px;
                            color: var(--muted);
                            background: var(--subtle);
                        }
                        /* Method Badges */
                        .m-pill {
                            display: inline-flex;
                            align-items: center;
                            justify-content: center;
                            min-width: 54px;
                            height: 20px;
                            padding: 0 6px;
                            border-radius: 4px;
                            font-family: 'Fira Code', monospace;
                            font-size: 10.5px;
                            font-weight: 600;
                            letter-spacing: 0.02em;
                            flex-shrink: 0;
                        }
                        .m-GET { background: var(--get-soft); color: var(--get); }
                        .m-POST { background: var(--post-soft); color: var(--post); }
                        .m-PUT, .m-PATCH { background: var(--warn-soft); color: var(--warn); }
                        .m-DELETE { background: var(--del-soft); color: var(--del); }
                        /* Center Request Builder */
                        .req-meta {
                            padding: 12px 16px;
                            border-bottom: 1px solid var(--border);
                        }
                        .req-title-row {
                            display: flex;
                            align-items: center;
                            justify-content: space-between;
                            gap: 10px;
                            margin-bottom: 4px;
                        }
                        .req-title { font-size: 16px; font-weight: 700; letter-spacing: -0.01em; }
                        .req-desc { color: var(--muted); font-size: 12.5px; }
                        .url-bar {
                            display: flex;
                            align-items: center;
                            gap: 8px;
                            padding: 12px 16px;
                            border-bottom: 1px solid var(--border);
                            background: var(--bg);
                        }
                        .url-input-wrap {
                            flex: 1;
                            display: flex;
                            align-items: center;
                            gap: 8px;
                            height: 36px;
                            padding: 0 10px;
                            border: 1px solid var(--border);
                            border-radius: 7px;
                            background: var(--pane);
                        }
                        .url-input-wrap:focus-within { border-color: var(--accent); }
                        .url-input {
                            flex: 1;
                            border: none;
                            background: transparent;
                            color: var(--ink);
                            font-size: 12.5px;
                            outline: none;
                            min-width: 0;
                        }
                        .send-btn { height: 36px; padding: 0 16px; font-size: 12.5px; }
                        .spinner {
                            width: 12px;
                            height: 12px;
                            border: 2px solid rgba(255, 255, 255, 0.35);
                            border-top-color: #FFFFFF;
                            border-radius: 50%;
                            animation: spin 0.7s linear infinite;
                            display: none;
                        }
                        .loading .spinner { display: inline-block; }
                        @keyframes spin { to { transform: rotate(360deg); } }
                        /* Tabs */
                        .tabs {
                            display: flex;
                            align-items: center;
                            gap: 2px;
                            padding: 0 16px;
                            border-bottom: 1px solid var(--border);
                            background: var(--pane);
                        }
                        .tab-btn {
                            position: relative;
                            height: 38px;
                            padding: 0 12px;
                            border: none;
                            background: transparent;
                            color: var(--muted);
                            font-family: inherit;
                            font-size: 12.5px;
                            font-weight: 500;
                            cursor: pointer;
                        }
                        .tab-btn:hover { color: var(--ink); }
                        .tab-btn.active { color: var(--accent); font-weight: 600; }
                        .tab-btn.active::after {
                            content: '';
                            position: absolute;
                            left: 8px;
                            right: 8px;
                            bottom: 0;
                            height: 2px;
                            background: var(--accent);
                            border-radius: 2px 2px 0 0;
                        }
                        .tab-panel { display: none; padding: 14px 16px; }
                        .tab-panel.active { display: block; }
                        .section-bar {
                            display: flex;
                            align-items: center;
                            justify-content: space-between;
                            margin-bottom: 8px;
                            gap: 8px;
                        }
                        .section-label { font-size: 11.5px; font-weight: 600; color: var(--muted); text-transform: uppercase; letter-spacing: 0.04em; }
                        .chip-row { display: flex; flex-wrap: wrap; gap: 6px; margin-bottom: 12px; }
                        .chip {
                            padding: 3px 8px;
                            border-radius: 5px;
                            border: 1px solid var(--border);
                            background: var(--subtle);
                            color: var(--ink);
                            font-size: 11.5px;
                            cursor: pointer;
                        }
                        .chip:hover { border-color: var(--accent); color: var(--accent); }
                        .body-editor {
                            width: 100%;
                            min-height: 230px;
                            padding: 12px;
                            border: 1px solid var(--border);
                            border-radius: 7px;
                            background: var(--code-bg);
                            color: var(--ink);
                            font-size: 12.5px;
                            line-height: 1.55;
                            resize: vertical;
                            outline: none;
                        }
                        .body-editor:focus { border-color: var(--accent); }
                        .seg-group {
                            display: grid;
                            grid-template-columns: repeat(2, 1fr);
                            gap: 8px;
                            margin-bottom: 14px;
                        }
                        .seg-opt {
                            padding: 8px 10px;
                            border: 1px solid var(--border);
                            border-radius: 6px;
                            background: var(--bg);
                            cursor: pointer;
                            text-align: left;
                            font-family: inherit;
                            color: var(--ink);
                        }
                        .seg-opt strong { display: block; font-size: 12px; }
                        .seg-opt span { font-size: 11px; color: var(--muted); }
                        .seg-opt.active { border-color: var(--accent); background: var(--accent-soft); }
                        .kv-box {
                            border: 1px solid var(--border);
                            border-radius: 7px;
                            overflow: hidden;
                            margin-bottom: 12px;
                        }
                        .kv-row {
                            display: grid;
                            grid-template-columns: 140px 1fr;
                            border-bottom: 1px solid var(--border);
                            font-size: 12px;
                        }
                        .kv-row:last-child { border-bottom: none; }
                        .kv-k { padding: 7px 10px; background: var(--subtle); color: var(--muted); font-weight: 500; border-right: 1px solid var(--border); }
                        .kv-v { padding: 7px 10px; word-break: break-all; }
                        .account-card {
                            border: 1px solid var(--border);
                            border-radius: 7px;
                            padding: 10px 12px;
                            margin-bottom: 8px;
                            display: flex;
                            align-items: center;
                            justify-content: space-between;
                            gap: 10px;
                            background: var(--bg);
                        }
                        .account-card h4 { font-size: 13px; margin-bottom: 2px; }
                        .account-card p { font-size: 11.5px; color: var(--muted); }
                        /* Right Response Pane */
                        .res-status-bar {
                            padding: 10px 14px;
                            border-bottom: 1px solid var(--border);
                            display: flex;
                            align-items: center;
                            justify-content: space-between;
                            gap: 8px;
                            flex-wrap: wrap;
                            background: var(--bg);
                        }
                        .res-metrics { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
                        .status-badge {
                            display: inline-flex;
                            align-items: center;
                            height: 24px;
                            padding: 0 9px;
                            border-radius: 5px;
                            font-size: 12px;
                            font-weight: 600;
                        }
                        .s-2xx { background: var(--ok-soft); color: var(--ok); }
                        .s-4xx { background: var(--warn-soft); color: var(--warn); }
                        .s-401, .s-403, .s-5xx { background: var(--del-soft); color: var(--del); }
                        .s-idle { background: var(--subtle); color: var(--muted); }
                        .code-panel {
                            margin: 0;
                            padding: 14px 16px;
                            background: var(--code-bg);
                            border: 1px solid var(--border);
                            border-radius: 7px;
                            font-size: 12.5px;
                            line-height: 1.6;
                            overflow: auto;
                            max-height: calc(100vh - 255px);
                            white-space: pre-wrap;
                            word-break: break-word;
                        }
                        .tok-k { color: var(--syn-key); font-weight: 500; }
                        .tok-s { color: var(--syn-str); }
                        .tok-n { color: var(--syn-num); }
                        .tok-b { color: var(--syn-bool); font-weight: 600; }
                        .tok-z { color: var(--syn-null); font-weight: 600; }
                        .jwt-card {
                            border: 1px solid var(--border);
                            border-radius: 7px;
                            padding: 12px;
                            margin-bottom: 12px;
                            background: var(--bg);
                        }
                        .jwt-card-head {
                            display: flex;
                            align-items: center;
                            justify-content: space-between;
                            margin-bottom: 8px;
                        }
                        .jwt-card-title { font-size: 12px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.04em; color: var(--muted); }
                        .expiry-badge {
                            font-size: 11.5px;
                            padding: 2px 8px;
                            border-radius: 4px;
                            font-weight: 600;
                        }
                        /* History Strip */
                        .history-strip {
                            border-top: 1px solid var(--border);
                            background: var(--pane);
                            display: flex;
                            flex-direction: column;
                        }
                        .history-bar {
                            height: 34px;
                            padding: 0 14px;
                            display: flex;
                            align-items: center;
                            justify-content: space-between;
                            background: var(--subtle);
                            cursor: pointer;
                            user-select: none;
                        }
                        .history-list {
                            max-height: 128px;
                            overflow-y: auto;
                            display: flex;
                            flex-direction: column;
                            border-top: 1px solid var(--border);
                        }
                        .history-strip.collapsed .history-list { display: none; }
                        .hist-row {
                            display: grid;
                            grid-template-columns: 68px 1fr 90px 72px 76px;
                            align-items: center;
                            gap: 10px;
                            padding: 6px 14px;
                            border: none;
                            border-bottom: 1px solid var(--border);
                            background: transparent;
                            color: var(--ink);
                            text-align: left;
                            cursor: pointer;
                            font-family: inherit;
                            font-size: 12px;
                        }
                        .hist-row:last-child { border-bottom: none; }
                        .hist-row:hover { background: var(--subtle); }
                        .toast {
                            position: fixed;
                            right: 18px;
                            bottom: 48px;
                            background: var(--ink);
                            color: var(--bg);
                            padding: 8px 14px;
                            border-radius: 6px;
                            font-size: 12px;
                            font-weight: 500;
                            opacity: 0;
                            transform: translateY(6px);
                            pointer-events: none;
                            transition: opacity 0.16s, transform 0.16s;
                            z-index: 50;
                        }
                        .toast.show { opacity: 1; transform: translateY(0); }
                        @media (max-width: 1120px) {
                            body { overflow: auto; }
                            .workbench { grid-template-columns: 1fr; }
                            .pane { border-right: none; border-bottom: 1px solid var(--border); min-height: 360px; }
                            .code-panel { max-height: 420px; }
                        }
                    </style>
                </head>
                <body>
                    <header class="topbar">
                        <div class="brand">
                            <div class="shield" aria-hidden="true">
                                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                                    <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/>
                                    <path d="m9 12 2 2 4-4"/>
                                </svg>
                            </div>
                            <span class="brand-title font-head">ClaimGuard</span>
                            <span class="pill mono">v1.0.0 &bull; :{{PORT}}</span>
                            <span class="pill">INR (&#8377;)</span>
                            <button class="pill" id="health-pill" onclick="checkHealth()" title="Ping /api/v1/health" style="cursor:pointer;">
                                <span class="health-dot" id="health-dot"></span>
                                <span class="mono" id="health-text">Checking...</span>
                            </button>
                        </div>
                        <div class="top-controls">
                            <span class="auth-pill" id="auth-session-pill">Session: Unauthenticated</span>
                            <div class="role-switcher" aria-label="Quick Role Login Switcher">
                                <button class="role-btn" id="role-btn-admin" onclick="quickLogin('admin')">Admin</button>
                                <button class="role-btn" id="role-btn-c1" onclick="quickLogin('c1')">Customer 1</button>
                                <button class="role-btn" id="role-btn-c2" onclick="quickLogin('c2')">Customer 2</button>
                                <button class="role-btn" id="role-btn-out" onclick="signOut()">Clear</button>
                            </div>
                            <button class="btn btn-sm" onclick="copyCurl()">Copy cURL</button>
                            <button class="btn btn-sm" id="theme-toggle-btn" onclick="toggleTheme()">Dark Mode</button>
                        </div>
                    </header>

                    <main class="workbench">
                        <!-- Left Pane: Endpoint & Security Navigator -->
                        <section class="pane" aria-label="Endpoint Navigator">
                            <div class="pane-head">
                                <span class="pane-title">API &amp; Security Navigator</span>
                                <span class="mono" id="nav-preset-count" style="font-size:11px;color:var(--muted);">15 presets</span>
                            </div>
                            <div class="search-wrap">
                                <input class="input" id="nav-search" type="search" placeholder="Filter endpoints or probes..." oninput="renderNav()" />
                            </div>
                            <div class="pane-body" id="nav-list"></div>
                            <div class="sidebar-footer mono">
                                <span>Policies: {{POLICY_COUNT}}</span>
                                <span>Claims: {{CLAIM_COUNT}}</span>
                            </div>
                        </section>

                        <!-- Center Pane: Live Request Builder -->
                        <section class="pane" aria-label="Request Builder">
                            <div class="req-meta">
                                <div class="req-title-row">
                                    <h1 class="req-title" id="req-title">Health Check</h1>
                                    <span class="pill mono" id="req-access">Public</span>
                                </div>
                                <p class="req-desc" id="req-desc">Verify server availability and INR currency configuration.</p>
                            </div>

                            <div class="url-bar">
                                <div class="url-input-wrap">
                                    <span class="m-pill m-GET" id="req-method-pill">GET</span>
                                    <input class="url-input mono" id="req-path" type="text" value="/api/v1/health" spellcheck="false" />
                                </div>
                                <button class="btn btn-primary send-btn" id="send-btn" onclick="sendRequest()">
                                    <span class="spinner" aria-hidden="true"></span>
                                    <span id="send-btn-label">Send Request</span>
                                </button>
                            </div>

                            <div class="tabs" role="tablist">
                                <button class="tab-btn active" data-req-tab="body" onclick="switchReqTab('body')">Params / Body</button>
                                <button class="tab-btn" data-req-tab="auth" onclick="switchReqTab('auth')">Headers / Auth</button>
                                <button class="tab-btn" data-req-tab="login" onclick="switchReqTab('login')">Quick Auth Login</button>
                            </div>

                            <div class="pane-body">
                                <div class="tab-panel active" id="req-tab-body">
                                    <div id="path-chips-wrap" style="display:none;">
                                        <div class="section-bar">
                                            <span class="section-label">Path Resource Quick-Fill</span>
                                        </div>
                                        <div class="chip-row" id="path-chips"></div>
                                    </div>
                                    <div class="section-bar">
                                        <span class="section-label">JSON Request Body</span>
                                        <div style="display:flex;gap:6px;">
                                            <button class="btn btn-sm" onclick="formatBodyJson()">Format JSON</button>
                                            <button class="btn btn-sm" onclick="resetPresetBody()">Reset Sample</button>
                                        </div>
                                    </div>
                                    <textarea class="body-editor mono" id="req-body" spellcheck="false" placeholder="No JSON payload required for this method."></textarea>
                                </div>

                                <div class="tab-panel" id="req-tab-auth">
                                    <div class="section-bar">
                                        <span class="section-label">Security Probe Auth Mode</span>
                                    </div>
                                    <div class="seg-group">
                                        <button class="seg-opt active" data-auth-mode="valid" onclick="setAuthMode('valid')">
                                            <strong>Valid Bearer Token</strong>
                                            <span>Attach active session JWT</span>
                                        </button>
                                        <button class="seg-opt" data-auth-mode="strip" onclick="setAuthMode('strip')">
                                            <strong>Strip Auth Header</strong>
                                            <span>Simulates missing token (401)</span>
                                        </button>
                                        <button class="seg-opt" data-auth-mode="tamper" onclick="setAuthMode('tamper')">
                                            <strong>Tamper JWT Signature</strong>
                                            <span>Mutates signature byte (401)</span>
                                        </button>
                                        <button class="seg-opt" data-auth-mode="malformed" onclick="setAuthMode('malformed')">
                                            <strong>Malformed Token</strong>
                                            <span>Sends invalid JWT string (401)</span>
                                        </button>
                                    </div>
                                    <div class="section-bar">
                                        <span class="section-label">Effective Request Headers</span>
                                    </div>
                                    <div class="kv-box mono" id="effective-headers-box"></div>
                                </div>

                                <div class="tab-panel" id="req-tab-login">
                                    <div class="section-bar">
                                        <span class="section-label">Seeded Sandbox Accounts</span>
                                    </div>
                                    <div class="account-card">
                                        <div>
                                            <h4>Omkar Pendharkar <span class="pill mono">ADMIN</span></h4>
                                            <p class="mono">admin@claimguard.test &bull; Admin@123</p>
                                        </div>
                                        <button class="btn btn-primary btn-sm" onclick="quickLogin('admin')">Sign In</button>
                                    </div>
                                    <div class="account-card">
                                        <div>
                                            <h4>Atharva Kulkarni <span class="pill mono">CUSTOMER</span></h4>
                                            <p class="mono">atharva@claimguard.test &bull; Policy@123 &bull; POL-1001 (&#8377;5L)</p>
                                        </div>
                                        <button class="btn btn-primary btn-sm" onclick="quickLogin('c1')">Sign In</button>
                                    </div>
                                    <div class="account-card">
                                        <div>
                                            <h4>Snehal Patil <span class="pill mono">CUSTOMER</span></h4>
                                            <p class="mono">snehal@claimguard.test &bull; Policy@123 &bull; POL-1002 (&#8377;3L)</p>
                                        </div>
                                        <button class="btn btn-primary btn-sm" onclick="quickLogin('c2')">Sign In</button>
                                    </div>
                                    <div class="section-bar" style="margin-top:14px;">
                                        <span class="section-label">Custom Login</span>
                                    </div>
                                    <div style="display:grid;grid-template-columns:1fr 1fr auto;gap:8px;">
                                        <input class="input mono" id="custom-email" type="email" placeholder="email@claimguard.test" />
                                        <input class="input mono" id="custom-pass" type="password" placeholder="Password" />
                                        <button class="btn btn-primary" onclick="customLogin()">Login</button>
                                    </div>
                                </div>
                            </div>
                        </section>

                        <!-- Right Pane: Response & JWT Inspector -->
                        <section class="pane" aria-label="Response Inspector">
                            <div class="res-status-bar">
                                <div class="res-metrics">
                                    <span class="status-badge s-idle mono" id="res-status-badge">READY</span>
                                    <span class="pill mono" id="res-time-pill">-- ms</span>
                                    <span class="pill mono" id="res-size-pill">0 B</span>
                                </div>
                                <div style="display:flex;gap:6px;">
                                    <button class="btn btn-sm" onclick="copyResponseJson()">Copy JSON</button>
                                    <button class="btn btn-sm" onclick="copyCurl()">Copy cURL</button>
                                </div>
                            </div>

                            <div class="tabs" role="tablist">
                                <button class="tab-btn active" data-res-tab="body" onclick="switchResTab('body')">Response</button>
                                <button class="tab-btn" data-res-tab="headers" onclick="switchResTab('headers')">Headers</button>
                                <button class="tab-btn" data-res-tab="jwt" onclick="switchResTab('jwt')">JWT Decoder</button>
                            </div>

                            <div class="pane-body" style="padding:14px 16px;">
                                <div class="tab-panel active" id="res-tab-body" style="padding:0;">
                                    <pre class="code-panel" id="res-json-output">Select an endpoint or Security Probe on the left and click Send Request.</pre>
                                </div>

                                <div class="tab-panel" id="res-tab-headers" style="padding:0;">
                                    <div class="section-bar"><span class="section-label">Response Headers</span></div>
                                    <div class="kv-box mono" id="res-headers-box">
                                        <div class="kv-row"><div class="kv-k">Info</div><div class="kv-v">Send a request to inspect response headers.</div></div>
                                    </div>
                                </div>

                                <div class="tab-panel" id="res-tab-jwt" style="padding:0;">
                                    <div id="jwt-inspector-content"></div>
                                </div>
                            </div>
                        </section>
                    </main>

                    <!-- Bottom Collapsible Recent Request History Strip -->
                    <footer class="history-strip" id="history-strip">
                        <div class="history-bar" onclick="toggleHistory()">
                            <span class="pane-title" style="font-size:11px;">Recent Request History (<span id="history-count">0</span>)</span>
                            <div style="display:flex;align-items:center;gap:8px;">
                                <button class="btn btn-sm" onclick="event.stopPropagation(); clearHistory()">Clear</button>
                                <span class="mono" id="history-chevron" style="font-size:11px;color:var(--muted);">Collapse</span>
                            </div>
                        </div>
                        <div class="history-list" id="history-list">
                            <div style="padding:10px 14px;color:var(--muted);font-size:12px;">No requests executed in this session yet.</div>
                        </div>
                    </footer>

                    <div class="toast" id="toast" role="status" aria-live="polite"></div>

                    <script>
                        const ACCOUNTS = {
                            admin: { email: 'admin@claimguard.test', pass: 'Admin@123', label: 'ADMIN \u2022 Omkar Pendharkar' },
                            c1: { email: 'atharva@claimguard.test', pass: 'Policy@123', label: 'CUSTOMER \u2022 Atharva Kulkarni' },
                            c2: { email: 'snehal@claimguard.test', pass: 'Policy@123', label: 'CUSTOMER \u2022 Snehal Patil' }
                        };

                        const PRESETS = [
                            { id: 'health', group: 'System & Contract', name: 'Health Check', method: 'GET', path: '/api/v1/health', access: 'Public', desc: 'Verify server status and INR currency configuration.', body: '', authMode: 'valid' },
                            { id: 'openapi', group: 'System & Contract', name: 'OpenAPI 3.0 Spec', method: 'GET', path: '/openapi.json', access: 'Public', desc: 'Fetch machine-readable OpenAPI 3.0.3 JSON contract.', body: '', authMode: 'valid' },
                            { id: 'login', group: 'Authentication', name: 'Login & Issue JWT', method: 'POST', path: '/api/v1/auth/login', access: 'Public', desc: 'Authenticate credentials and automatically bind the issued Bearer JWT.', body: JSON.stringify({ email: 'atharva@claimguard.test', password: 'Policy@123' }, null, 2), authMode: 'strip' },
                            { id: 'policies-list', group: 'Policies', name: 'List Policies', method: 'GET', path: '/api/v1/policies', access: 'Bearer', desc: 'Customers see own policies; ADMIN sees all policies.', body: '', authMode: 'valid' },
                            { id: 'policy-get', group: 'Policies', name: 'Get Policy by ID', method: 'GET', path: '/api/v1/policies/POL-1001', access: 'Owner / ADMIN', desc: 'Enforces strict policy ownership (403 on cross-customer access, 404 if missing).', body: '', authMode: 'valid', chips: ['POL-1001', 'POL-1002', 'POL-1099', 'POL-9999'] },
                            { id: 'claims-list', group: 'Claims Lifecycle', name: 'List Claims', method: 'GET', path: '/api/v1/claims', access: 'Bearer', desc: 'Customers see own claims; ADMIN sees all claims.', body: '', authMode: 'valid' },
                            { id: 'claim-create', group: 'Claims Lifecycle', name: 'Create Claim', method: 'POST', path: '/api/v1/claims', access: 'Owner / ADMIN', desc: 'File an INR claim against an ACTIVE policy (201 Created).', body: JSON.stringify({ policyId: 'POL-1001', claimType: 'HOSPITALIZATION', amountInr: 32500.00, hospitalOrVendor: 'Ruby Hall Clinic, Pune', description: 'Daycare surgical procedure and diagnostics' }, null, 2), authMode: 'valid' },
                            { id: 'claim-get', group: 'Claims Lifecycle', name: 'Get Claim by ID', method: 'GET', path: '/api/v1/claims/CLM-1001', access: 'Owner / ADMIN', desc: 'Fetch claim details with BOLA ownership guard.', body: '', authMode: 'valid', chips: ['CLM-1001', 'CLM-1002', 'CLM-9999'] },
                            { id: 'claim-update', group: 'Claims Lifecycle', name: 'Update Submitted Claim', method: 'PUT', path: '/api/v1/claims/CLM-1001', access: 'Owner / ADMIN', desc: 'Update amountInr or description while status is SUBMITTED.', body: JSON.stringify({ amountInr: 48000.00, description: 'Updated itemized hospital bill in INR' }, null, 2), authMode: 'valid', chips: ['CLM-1001', 'CLM-1002'] },
                            { id: 'claim-decide', group: 'Claims Lifecycle', name: 'Admin Claim Decision', method: 'PATCH', path: '/api/v1/claims/CLM-1001/decision', access: 'ADMIN only', desc: 'Approve or reject a SUBMITTED claim (403 Forbidden for CUSTOMER).', body: JSON.stringify({ decision: 'APPROVED', reviewerNotes: 'Verified discharge summary and GST invoice' }, null, 2), authMode: 'valid', chips: ['CLM-1001', 'CLM-1002'] },
                            { id: 'claim-delete', group: 'Claims Lifecycle', name: 'Withdraw Claim', method: 'DELETE', path: '/api/v1/claims/CLM-1001', access: 'Owner / ADMIN', desc: 'Withdraw a SUBMITTED claim (200 OK).', body: '', authMode: 'valid', chips: ['CLM-1001'] },
                            { id: 'sec-401-missing', group: 'Security Probes', name: 'Missing Auth 401', method: 'GET', path: '/api/v1/policies', access: 'Probe -> 401', desc: 'Strips Authorization header to verify 401 Unauthorized error contract.', body: '', authMode: 'strip' },
                            { id: 'sec-401-tamper', group: 'Security Probes', name: 'Tampered JWT 401', method: 'GET', path: '/api/v1/claims', access: 'Probe -> 401', desc: 'Mutates JWT HMAC-SHA256 signature to verify 401 rejection.', body: '', authMode: 'tamper' },
                            { id: 'sec-403-rbac', group: 'Security Probes', name: 'Cross-User / RBAC 403', method: 'PATCH', path: '/api/v1/claims/CLM-1001/decision', access: 'Probe -> 403', desc: 'Attempts ADMIN decision (or switch to Customer 2 on POL-1001) to trigger 403 Forbidden.', body: JSON.stringify({ decision: 'APPROVED', reviewerNotes: 'RBAC escalation probe' }, null, 2), authMode: 'valid', autoRole: 'c1', chips: ['CLM-1001'] },
                            { id: 'sec-400-bad', group: 'Security Probes', name: 'Invalid Payload 400', method: 'POST', path: '/api/v1/claims', access: 'Probe -> 400', desc: 'Submits negative amountInr (-500.00) to verify boundary validation (400 Bad Request).', body: JSON.stringify({ policyId: 'POL-1001', claimType: 'DIAGNOSTICS', amountInr: -500.00, hospitalOrVendor: 'Test Diagnostics', description: 'Negative INR boundary probe' }, null, 2), authMode: 'valid', autoRole: 'c1' }
                        ];

                        const state = {
                            preset: PRESETS[0],
                            token: '',
                            activeRoleKey: '',
                            user: null,
                            authMode: 'valid',
                            lastResponseRaw: '',
                            lastResponseHeaders: {},
                            history: [],
                            createdClaimIds: []
                        };

                        function init() {
                            const savedTheme = localStorage.getItem('claimguard-theme') || 'light';
                            applyTheme(savedTheme);
                            renderNav();
                            selectPreset('health');
                            checkHealth();
                            renderJwtInspector();
                            setInterval(updateJwtCountdown, 1000);
                        }

                        function applyTheme(theme) {
                            document.documentElement.setAttribute('data-theme', theme);
                            localStorage.setItem('claimguard-theme', theme);
                            document.getElementById('theme-toggle-btn').textContent = theme === 'dark' ? 'Light Mode' : 'Dark Mode';
                        }

                        function toggleTheme() {
                            const curr = document.documentElement.getAttribute('data-theme') || 'light';
                            applyTheme(curr === 'dark' ? 'light' : 'dark');
                        }

                        async function checkHealth() {
                            const dot = document.getElementById('health-dot');
                            const txt = document.getElementById('health-text');
                            const t0 = performance.now();
                            try {
                                const res = await fetch('/api/v1/health');
                                const ms = Math.round(performance.now() - t0);
                                if (res.ok) {
                                    dot.classList.remove('down');
                                    txt.textContent = 'UP \u2022 ' + ms + ' ms';
                                } else {
                                    dot.classList.add('down');
                                    txt.textContent = 'ERR ' + res.status;
                                }
                            } catch (e) {
                                dot.classList.add('down');
                                txt.textContent = 'DOWN';
                            }
                        }

                        function renderNav() {
                            document.getElementById('nav-preset-count').textContent = PRESETS.length + ' presets';
                            const q = (document.getElementById('nav-search').value || '').trim().toLowerCase();
                            const groups = ['System & Contract', 'Authentication', 'Policies', 'Claims Lifecycle', 'Security Probes'];
                            const container = document.getElementById('nav-list');
                            let html = '';
                            for (const g of groups) {
                                const items = PRESETS.filter(p => p.group === g && (
                                    !q || p.name.toLowerCase().includes(q) || p.path.toLowerCase().includes(q) || p.method.toLowerCase().includes(q)
                                ));
                                if (!items.length) continue;
                                html += '<div class="nav-group"><div class="nav-group-label"><span>' + escapeHtml(g) + '</span><span>' + items.length + '</span></div>';
                                for (const p of items) {
                                    const activeCls = state.preset.id === p.id ? ' active' : '';
                                    html += '<button class="nav-item' + activeCls + '" onclick="selectPreset(\\'' + p.id + '\\')">' +
                                        '<span class="m-pill m-' + p.method + '">' + p.method + '</span>' +
                                        '<span style="min-width:0;flex:1;">' +
                                            '<span class="nav-label">' + escapeHtml(p.name) + '</span>' +
                                            '<span class="nav-sub mono">' + escapeHtml(p.path) + '</span>' +
                                        '</span></button>';
                                }
                                html += '</div>';
                            }
                            container.innerHTML = html || '<div style="padding:16px;color:var(--muted);">No matching endpoints.</div>';
                        }

                        async function selectPreset(id) {
                            const p = PRESETS.find(x => x.id === id);
                            if (!p) return;
                            state.preset = p;
                            document.getElementById('req-title').textContent = p.name;
                            document.getElementById('req-access').textContent = p.access;
                            document.getElementById('req-desc').textContent = p.desc;
                            const mPill = document.getElementById('req-method-pill');
                            mPill.textContent = p.method;
                            mPill.className = 'm-pill m-' + p.method;
                            document.getElementById('req-path').value = p.path;
                            document.getElementById('req-body').value = p.body || '';
                            setAuthMode(p.authMode || 'valid');
                            renderPathChips(p);
                            renderNav();
                            if (p.autoRole && (!state.token || state.activeRoleKey !== p.autoRole)) {
                                await quickLogin(p.autoRole, true);
                            }
                        }

                        function renderPathChips(p) {
                            const wrap = document.getElementById('path-chips-wrap');
                            const box = document.getElementById('path-chips');
                            const extra = p.path.includes('CLM-') ? state.createdClaimIds : [];
                            const chips = [...(p.chips || []), ...extra];
                            if (!chips.length) {
                                wrap.style.display = 'none';
                                box.innerHTML = '';
                                return;
                            }
                            wrap.style.display = 'block';
                            box.innerHTML = [...new Set(chips)].map(id =>
                                '<button class="chip mono" onclick="applyResourceId(\\'' + escapeHtml(id) + '\\')">' + escapeHtml(id) + '</button>'
                            ).join('');
                        }

                        function applyResourceId(id) {
                            const input = document.getElementById('req-path');
                            input.value = input.value.replace(/(POL|CLM)-[A-Za-z0-9-]+/, id);
                        }

                        function resetPresetBody() {
                            document.getElementById('req-body').value = state.preset.body || '';
                        }

                        function formatBodyJson() {
                            const el = document.getElementById('req-body');
                            const raw = el.value.trim();
                            if (!raw) return;
                            try {
                                el.value = JSON.stringify(JSON.parse(raw), null, 2);
                                showToast('JSON formatted');
                            } catch (e) {
                                showToast('Invalid JSON: ' + e.message);
                            }
                        }

                        function switchReqTab(tab) {
                            document.querySelectorAll('[data-req-tab]').forEach(b => b.classList.toggle('active', b.getAttribute('data-req-tab') === tab));
                            ['body', 'auth', 'login'].forEach(t => document.getElementById('req-tab-' + t).classList.toggle('active', t === tab));
                            if (tab === 'auth') renderEffectiveHeaders();
                        }

                        function switchResTab(tab) {
                            document.querySelectorAll('[data-res-tab]').forEach(b => b.classList.toggle('active', b.getAttribute('data-res-tab') === tab));
                            ['body', 'headers', 'jwt'].forEach(t => document.getElementById('res-tab-' + t).classList.toggle('active', t === tab));
                        }

                        function setAuthMode(mode) {
                            state.authMode = mode;
                            document.querySelectorAll('[data-auth-mode]').forEach(b => b.classList.toggle('active', b.getAttribute('data-auth-mode') === mode));
                            renderEffectiveHeaders();
                        }

                        function effectiveToken() {
                            if (state.authMode === 'strip') return null;
                            if (state.authMode === 'malformed') return 'malformed.jwt.payload.extra';
                            if (state.authMode === 'tamper') {
                                const base = state.token || 'eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJVU1ItQ1VTVC0wMSJ9.invalidSigA';
                                const last = base.charAt(base.length - 1);
                                return base.slice(0, -1) + (last === 'A' ? 'B' : 'A');
                            }
                            return state.token || null;
                        }

                        function renderEffectiveHeaders() {
                            const tok = effectiveToken();
                            const method = document.getElementById('req-method-pill').textContent;
                            const rows = [
                                ['Accept', 'application/json']
                            ];
                            if (method !== 'GET' && method !== 'DELETE') {
                                rows.push(['Content-Type', 'application/json']);
                            }
                            if (tok) {
                                rows.push(['Authorization', 'Bearer ' + tok]);
                            } else {
                                rows.push(['Authorization', '<omitted>']);
                            }
                            document.getElementById('effective-headers-box').innerHTML = rows.map(r =>
                                '<div class="kv-row"><div class="kv-k">' + escapeHtml(r[0]) + '</div><div class="kv-v">' + escapeHtml(r[1]) + '</div></div>'
                            ).join('');
                        }

                        async function quickLogin(roleKey, silent) {
                            const acc = ACCOUNTS[roleKey];
                            if (!acc) return;
                            await performLogin(acc.email, acc.pass, roleKey, silent);
                        }

                        async function customLogin() {
                            const email = document.getElementById('custom-email').value.trim();
                            const pass = document.getElementById('custom-pass').value;
                            if (!email || !pass) {
                                showToast('Enter email and password');
                                return;
                            }
                            await performLogin(email, pass, '', false);
                        }

                        async function performLogin(email, password, roleKey, silent) {
                            try {
                                const res = await fetch('/api/v1/auth/login', {
                                    method: 'POST',
                                    headers: { 'Content-Type': 'application/json' },
                                    body: JSON.stringify({ email, password })
                                });
                                const data = await res.json();
                                if (!res.ok) {
                                    showToast('Login failed: ' + (data.message || res.status));
                                    return;
                                }
                                state.token = data.token;
                                state.user = data.user;
                                state.activeRoleKey = roleKey;
                                updateSessionUi();
                                renderEffectiveHeaders();
                                renderJwtInspector();
                                if (!silent) {
                                    showToast('Signed in as ' + data.user.role + ' (' + data.user.name + ')');
                                }
                            } catch (e) {
                                showToast('Login error: ' + e.message);
                            }
                        }

                        function signOut() {
                            state.token = '';
                            state.user = null;
                            state.activeRoleKey = '';
                            updateSessionUi();
                            renderEffectiveHeaders();
                            renderJwtInspector();
                            showToast('Auth session cleared');
                        }

                        function updateSessionUi() {
                            const pill = document.getElementById('auth-session-pill');
                            if (state.user) {
                                pill.textContent = state.user.role + ' \u2022 ' + state.user.name;
                                pill.classList.add('active');
                            } else {
                                pill.textContent = 'Session: Unauthenticated';
                                pill.classList.remove('active');
                            }
                            ['admin', 'c1', 'c2'].forEach(k => {
                                document.getElementById('role-btn-' + k).classList.toggle('active', state.activeRoleKey === k);
                            });
                        }

                        async function sendRequest() {
                            const btn = document.getElementById('send-btn');
                            const method = document.getElementById('req-method-pill').textContent.trim();
                            const path = document.getElementById('req-path').value.trim() || '/';
                            const rawBody = document.getElementById('req-body').value.trim();
                            const headers = { 'Accept': 'application/json' };
                            const tok = effectiveToken();
                            if (tok) headers['Authorization'] = 'Bearer ' + tok;

                            const opts = { method, headers };
                            if (method !== 'GET' && method !== 'DELETE' && rawBody) {
                                headers['Content-Type'] = 'application/json';
                                opts.body = rawBody;
                            }

                            btn.disabled = true;
                            btn.classList.add('loading');
                            const t0 = performance.now();
                            try {
                                const res = await fetch(path, opts);
                                const ms = Math.round(performance.now() - t0);
                                const text = await res.text();
                                const bytes = new TextEncoder().encode(text).length;

                                const resHeaders = {};
                                res.headers.forEach((v, k) => { resHeaders[k] = v; });

                                if (path === '/api/v1/auth/login' && res.ok) {
                                    try {
                                        const loginData = JSON.parse(text);
                                        if (loginData.token) {
                                            state.token = loginData.token;
                                            state.user = loginData.user;
                                            state.activeRoleKey = '';
                                            updateSessionUi();
                                            renderJwtInspector();
                                        }
                                    } catch (_) {}
                                }
                                if (path === '/api/v1/claims' && method === 'POST' && res.status === 201) {
                                    try {
                                        const created = JSON.parse(text);
                                        if (created.claimId) state.createdClaimIds.unshift(created.claimId);
                                    } catch (_) {}
                                }

                                renderResponse(res.status, res.statusText, ms, bytes, text, resHeaders);
                                addHistory({ method, path, status: res.status, statusText: res.statusText, ms, bytes, body: rawBody, authMode: state.authMode, resText: text, resHeaders });
                            } catch (e) {
                                renderResponse(0, 'NETWORK_ERROR', Math.round(performance.now() - t0), 0, JSON.stringify({ error: e.message }, null, 2), {});
                            } finally {
                                btn.disabled = false;
                                btn.classList.remove('loading');
                            }
                        }

                        function renderResponse(status, statusText, ms, bytes, text, resHeaders) {
                            state.lastResponseRaw = text;
                            state.lastResponseHeaders = resHeaders;
                            const badge = document.getElementById('res-status-badge');
                            badge.textContent = status ? (status + ' ' + statusText) : 'ERROR';
                            badge.className = 'status-badge mono ' + statusClass(status);
                            document.getElementById('res-time-pill').textContent = ms + ' ms';
                            document.getElementById('res-size-pill').textContent = bytes >= 1024 ? (bytes / 1024).toFixed(2) + ' KB' : bytes + ' B';

                            const out = document.getElementById('res-json-output');
                            try {
                                const parsed = JSON.parse(text);
                                const pretty = JSON.stringify(parsed, null, 2);
                                state.lastResponseRaw = pretty;
                                out.innerHTML = highlightJson(pretty);
                            } catch (_) {
                                out.textContent = text || '<empty response>';
                            }

                            const hEntries = Object.entries(resHeaders);
                            document.getElementById('res-headers-box').innerHTML = hEntries.length
                                ? hEntries.map(([k, v]) => '<div class="kv-row"><div class="kv-k">' + escapeHtml(k) + '</div><div class="kv-v">' + escapeHtml(v) + '</div></div>').join('')
                                : '<div class="kv-row"><div class="kv-k">Headers</div><div class="kv-v">None captured</div></div>';
                        }

                        function statusClass(code) {
                            if (code >= 200 && code < 300) return 's-2xx';
                            if (code === 401 || code === 403 || code >= 500) return 's-5xx';
                            if (code >= 400) return 's-4xx';
                            return 's-idle';
                        }

                        function highlightJson(jsonStr) {
                            const re = /("(\\\\u[a-zA-Z0-9]{4}|\\\\[^u]|[^\\\\"])*"(\\s*:)?|\\b(true|false|null)\\b|-?\\d+(?:\\.\\d*)?(?:[eE][+\\-]?\\d+)?)/g;
                            let out = '';
                            let last = 0;
                            let m;
                            while ((m = re.exec(jsonStr)) !== null) {
                                out += escapeHtml(jsonStr.slice(last, m.index));
                                const tok = m[0];
                                let cls = 'tok-n';
                                if (tok.startsWith('"')) {
                                    cls = tok.endsWith(':') ? 'tok-k' : 'tok-s';
                                } else if (tok === 'true' || tok === 'false') {
                                    cls = 'tok-b';
                                } else if (tok === 'null') {
                                    cls = 'tok-z';
                                }
                                out += '<span class="' + cls + '">' + escapeHtml(tok) + '</span>';
                                last = re.lastIndex;
                            }
                            out += escapeHtml(jsonStr.slice(last));
                            return out;
                        }

                        function decodeJwtPart(b64Url) {
                            const b64 = b64Url.replace(/-/g, '+').replace(/_/g, '/');
                            const pad = b64 + '==='.slice((b64.length + 3) % 4);
                            return JSON.parse(decodeURIComponent(escape(atob(pad))));
                        }

                        function renderJwtInspector() {
                            const box = document.getElementById('jwt-inspector-content');
                            const tok = state.token;
                            if (!tok) {
                                box.innerHTML = '<div class="jwt-card"><p style="color:var(--muted);">No active Bearer JWT in session. Use <strong>Admin</strong>, <strong>Customer 1</strong>, or <strong>Customer 2</strong> in the header or <strong>Quick Auth Login</strong> tab to sign in and inspect decoded claims.</p></div>';
                                return;
                            }
                            try {
                                const parts = tok.split('.');
                                const header = decodeJwtPart(parts[0]);
                                const payload = decodeJwtPart(parts[1]);
                                box.innerHTML =
                                    '<div class="jwt-card">' +
                                        '<div class="jwt-card-head"><span class="jwt-card-title">JWT Header</span><span class="pill mono">' + escapeHtml(header.alg || 'HS256') + '</span></div>' +
                                        '<pre class="code-panel" style="max-height:130px;">' + highlightJson(JSON.stringify(header, null, 2)) + '</pre>' +
                                    '</div>' +
                                    '<div class="jwt-card">' +
                                        '<div class="jwt-card-head"><span class="jwt-card-title">JWT Payload Claims</span><span class="expiry-badge mono" id="jwt-exp-badge" data-exp="' + (payload.exp || 0) + '">Calculating...</span></div>' +
                                        '<div class="kv-box mono" style="margin-bottom:10px;">' +
                                            '<div class="kv-row"><div class="kv-k">role</div><div class="kv-v">' + escapeHtml(payload.role || '') + '</div></div>' +
                                            '<div class="kv-row"><div class="kv-k">sub</div><div class="kv-v">' + escapeHtml(payload.sub || '') + '</div></div>' +
                                            '<div class="kv-row"><div class="kv-k">email</div><div class="kv-v">' + escapeHtml(payload.email || '') + '</div></div>' +
                                            '<div class="kv-row"><div class="kv-k">iat / exp</div><div class="kv-v">' + (payload.iat || '') + ' / ' + (payload.exp || '') + '</div></div>' +
                                        '</div>' +
                                        '<pre class="code-panel" style="max-height:200px;">' + highlightJson(JSON.stringify(payload, null, 2)) + '</pre>' +
                                    '</div>';
                                updateJwtCountdown();
                            } catch (e) {
                                box.innerHTML = '<div class="jwt-card">Unable to decode token: ' + escapeHtml(e.message) + '</div>';
                            }
                        }

                        function updateJwtCountdown() {
                            const badge = document.getElementById('jwt-exp-badge');
                            if (!badge) return;
                            const exp = Number(badge.getAttribute('data-exp') || 0);
                            const rem = exp - Math.floor(Date.now() / 1000);
                            if (rem <= 0) {
                                badge.textContent = 'EXPIRED';
                                badge.className = 'expiry-badge mono s-5xx';
                            } else {
                                const m = Math.floor(rem / 60);
                                const s = rem % 60;
                                badge.textContent = m + 'm ' + String(s).padStart(2, '0') + 's left';
                                badge.className = 'expiry-badge mono s-2xx';
                            }
                        }

                        function addHistory(entry) {
                            entry.ts = new Date().toLocaleTimeString();
                            state.history.unshift(entry);
                            if (state.history.length > 25) state.history.pop();
                            renderHistory();
                        }

                        function renderHistory() {
                            document.getElementById('history-count').textContent = state.history.length;
                            const list = document.getElementById('history-list');
                            if (!state.history.length) {
                                list.innerHTML = '<div style="padding:10px 14px;color:var(--muted);font-size:12px;">No requests executed in this session yet.</div>';
                                return;
                            }
                            list.innerHTML = state.history.map((h, i) =>
                                '<button class="hist-row" onclick="loadHistory(' + i + ')">' +
                                    '<span class="m-pill m-' + h.method + '">' + h.method + '</span>' +
                                    '<span class="mono" style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">' + escapeHtml(h.path) + '</span>' +
                                    '<span class="status-badge mono ' + statusClass(h.status) + '" style="justify-content:center;">' + h.status + '</span>' +
                                    '<span class="mono" style="color:var(--muted);text-align:right;">' + h.ms + ' ms</span>' +
                                    '<span class="mono" style="color:var(--muted-2);text-align:right;">' + escapeHtml(h.ts) + '</span>' +
                                '</button>'
                            ).join('');
                        }

                        function loadHistory(idx) {
                            const h = state.history[idx];
                            if (!h) return;
                            const mPill = document.getElementById('req-method-pill');
                            mPill.textContent = h.method;
                            mPill.className = 'm-pill m-' + h.method;
                            document.getElementById('req-path').value = h.path;
                            document.getElementById('req-body').value = h.body || '';
                            setAuthMode(h.authMode || 'valid');
                            renderResponse(h.status, h.statusText, h.ms, h.bytes, h.resText, h.resHeaders);
                            showToast('Loaded from history');
                        }

                        function clearHistory() {
                            state.history = [];
                            renderHistory();
                        }

                        function toggleHistory() {
                            const strip = document.getElementById('history-strip');
                            const collapsed = strip.classList.toggle('collapsed');
                            document.getElementById('history-chevron').textContent = collapsed ? 'Expand' : 'Collapse';
                        }

                        function buildCurlCommand() {
                            const method = document.getElementById('req-method-pill').textContent.trim();
                            const path = document.getElementById('req-path').value.trim() || '/';
                            const body = document.getElementById('req-body').value.trim();
                            const tok = effectiveToken();
                            const parts = ['curl -i -X ' + method + ' "' + window.location.origin + path + '"'];
                            if (tok) parts.push('  -H "Authorization: Bearer ' + tok + '"');
                            if (method !== 'GET' && method !== 'DELETE' && body) {
                                parts.push('  -H "Content-Type: application/json"');
                                parts.push("  -d '" + body.replace(/'/g, "'\\''") + "'");
                            }
                            return parts.join(' \\\\' + String.fromCharCode(10));
                        }

                        async function copyCurl() {
                            await copyText(buildCurlCommand(), 'cURL command copied');
                        }

                        async function copyResponseJson() {
                            if (!state.lastResponseRaw) {
                                showToast('No response to copy');
                                return;
                            }
                            await copyText(state.lastResponseRaw, 'Response JSON copied');
                        }

                        async function copyText(txt, msg) {
                            try {
                                await navigator.clipboard.writeText(txt);
                                showToast(msg);
                            } catch (_) {
                                showToast('Clipboard unavailable');
                            }
                        }

                        function showToast(msg) {
                            const t = document.getElementById('toast');
                            t.textContent = msg;
                            t.classList.add('show');
                            clearTimeout(window.__toastTimer);
                            window.__toastTimer = setTimeout(() => t.classList.remove('show'), 2200);
                        }

                        function escapeHtml(s) {
                            return String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
                        }

                        init();
                    </script>
                </body>
                </html>
                """;
        return html
                .replace("{{PORT}}", String.valueOf(port))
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
