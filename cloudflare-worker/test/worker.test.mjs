import assert from "node:assert/strict";
import { test } from "node:test";
import {
  checkAndIncrementRateLimit,
  getClientIp,
  handleRequest,
  hmacSha256Hex,
  sanitizeFilename,
  sanitizeMarkdownText,
} from "../src/worker.mjs";

function makeMemoryKv() {
  const store = new Map();
  return {
    async get(key) {
      return store.has(key) ? store.get(key) : null;
    },
    async put(key, val) {
      store.set(key, String(val));
    },
  };
}

function makeEnv(overrides = {}) {
  return {
    APP_REPO: "Carloj005/UNINA-INFORMATICA-Android",
    MATERIAL_REPO: "Carloj005/UNINA-INFORMATICA",
    UPLOADS_REPO: "Carloj005/UNINA-INFORMATICA-Uploads",
    APP_SIGNING_SECRET: "test-secret-key-123456",
    GITHUB_TOKEN: "ghp_test_token",
    MAX_FILE_BYTES: String(90 * 1024 * 1024),
    MAX_ATTACHMENTS: "8",
    IP_ISSUES_PER_HOUR: "2",
    IP_UPLOADS_PER_HOUR: "2",
    GLOBAL_ISSUES_PER_DAY: "60",
    GLOBAL_UPLOADS_PER_DAY: "250",
    RATE_LIMIT_KV: makeMemoryKv(),
    ...overrides,
  };
}

test("GET /v1/health returns presets, limits and security headers", async () => {
  const req = new Request("https://gw.example/v1/health");
  const resp = await handleRequest(req, makeEnv());
  assert.equal(resp.status, 200);
  assert.equal(resp.headers.get("X-Content-Type-Options"), "nosniff");
  assert.equal(resp.headers.get("Referrer-Policy"), "no-referrer");
  const json = await resp.json();
  assert.equal(json.ok, true);
  assert.equal(json.maxAttachments, 8);
  assert.equal(json.presets.length, 6);
});

test("sanitizeMarkdownText neutralizes @mentions while keeping emails", () => {
  const out = sanitizeMarkdownText("Segnalato da @mario per prof.rossi@unina.it <script>alert(1)</script>");
  assert.ok(out.includes("`@mario`"));
  assert.ok(out.includes("prof.rossi@unina.it"));
  assert.ok(!out.includes("<script>"));
});

test("sanitizeFilename cleans unicode and path traversal", () => {
  const res = sanitizeFilename("../../Appunti Reti (2026) èò.pdf");
  assert.equal(res.ext, ".pdf");
  assert.ok(!res.displayName.includes("/"));
  assert.ok(res.displayName.endsWith(".pdf"));
});

test("POST /v1/upload blocks dangerous executables and invalid signatures", async () => {
  const env = makeEnv();
  const ts = String(Math.floor(Date.now() / 1000));
  const badName = encodeURIComponent("virus.exe");
  const body = new TextEncoder().encode("MZ-fake");
  const sig = await hmacSha256Hex(env.APP_SIGNING_SECRET, `upload:${ts}:${badName}:${body.byteLength}`);

  const req = new Request("https://gw.example/v1/upload", {
    method: "POST",
    headers: {
      "Content-Length": String(body.byteLength),
      "Content-Type": "application/octet-stream",
      "X-Unina-Timestamp": ts,
      "X-Unina-Filename": badName,
      "X-Unina-Signature": sig,
      "CF-Connecting-IP": "1.2.3.4",
    },
    body,
  });
  const resp = await handleRequest(req, env);
  assert.equal(resp.status, 415);

  const badSigReq = new Request("https://gw.example/v1/upload", {
    method: "POST",
    headers: {
      "Content-Length": String(body.byteLength),
      "X-Unina-Timestamp": ts,
      "X-Unina-Filename": encodeURIComponent("screen.png"),
      "X-Unina-Signature": "0000",
    },
    body,
  });
  const badSigResp = await handleRequest(badSigReq, env);
  assert.equal(badSigResp.status, 401);
});

test("POST /v1/upload creates monthly release if missing and streams asset", async () => {
  const env = makeEnv();
  const calls = [];
  const fakeFetch = async (url, init) => {
    calls.push({ url, method: init.method });
    if (url.includes("/releases/tags/inbox-")) {
      return new Response("Not Found", { status: 404 });
    }
    if (url.endsWith("/releases") && init.method === "POST") {
      return new Response(
        JSON.stringify({
          id: 99,
          upload_url: "https://uploads.github.com/repos/Carloj005/UNINA-INFORMATICA-Uploads/releases/99/assets{?name,label}",
        }),
        { status: 201 },
      );
    }
    if (url.startsWith("https://uploads.github.com/")) {
      return new Response(
        JSON.stringify({
          id: 555,
          browser_download_url: "https://github.com/Carloj005/UNINA-INFORMATICA-Uploads/releases/download/inbox-2026-12/abcd1234_bug.png",
        }),
        { status: 201 },
      );
    }
    throw new Error(`Unexpected URL ${url}`);
  };

  const ts = String(Math.floor(Date.now() / 1000));
  const fname = encodeURIComponent("bug.png");
  const bytes = new Uint8Array([137, 80, 78, 71]);
  const sig = await hmacSha256Hex(env.APP_SIGNING_SECRET, `upload:${ts}:${fname}:${bytes.byteLength}`);

  const req = new Request("https://gw.example/v1/upload", {
    method: "POST",
    headers: {
      "Content-Length": String(bytes.byteLength),
      "Content-Type": "image/png",
      "X-Unina-Timestamp": ts,
      "X-Unina-Filename": fname,
      "X-Unina-Signature": sig,
      "CF-Connecting-IP": "10.0.0.1",
    },
    body: bytes,
  });

  const resp = await handleRequest(req, env, fakeFetch);
  assert.equal(resp.status, 201);
  const data = await resp.json();
  assert.equal(data.ok, true);
  assert.equal(data.isImage, true);
  assert.equal(data.isVideo, false);
  assert.equal(calls.length, 3);
});

test("POST /v1/issue routes presets, validates attachments, and enforces IP rate limit", async () => {
  const env = makeEnv({ IP_ISSUES_PER_HOUR: "1" });
  const createdPayloads = [];
  const fakeFetch = async (url, init) => {
    createdPayloads.push({ url, body: JSON.parse(init.body) });
    return new Response(
      JSON.stringify({ number: 42, html_url: "https://github.com/Carloj005/UNINA-INFORMATICA/issues/42" }),
      { status: 201 },
    );
  };

  const payload = JSON.stringify({
    preset: "share_material",
    title: "Appunti Reti Finzi",
    description: "Condivido appunti completi delle lezioni.",
    course: "Reti e Programmazione Distribuita",
    prof: "Prof. Alberto Finzi",
    category: "appunti",
    contact: "@studente_unina",
    attachments: [
      {
        url: "https://github.com/Carloj005/UNINA-INFORMATICA-Uploads/releases/download/inbox-2026-12/abcd_reti.pdf",
        name: "reti.pdf",
        size: 120400,
      },
    ],
  });
  const ts = String(Math.floor(Date.now() / 1000));
  const sig = await hmacSha256Hex(env.APP_SIGNING_SECRET, `issue:${ts}:${payload}`);

  const req1 = new Request("https://gw.example/v1/issue", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "X-Unina-Timestamp": ts,
      "X-Unina-Signature": sig,
      "CF-Connecting-IP": "9.9.9.9",
    },
    body: payload,
  });
  const resp1 = await handleRequest(req1, env, fakeFetch);
  assert.equal(resp1.status, 201);
  const out1 = await resp1.json();
  assert.equal(out1.issueNumber, 42);
  assert.equal(createdPayloads[0].url, "https://api.github.com/repos/Carloj005/UNINA-INFORMATICA/issues");
  assert.ok(createdPayloads[0].body.title.startsWith("[Materiale] "));
  assert.ok(createdPayloads[0].body.body.includes("`@studente_unina`"));
  assert.deepEqual(createdPayloads[0].body.labels, ["enhancement", "materiale", "from-app"]);

  // Seconda richiesta dallo stesso IP nella stessa ora -> 429
  const req2 = new Request("https://gw.example/v1/issue", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "X-Unina-Timestamp": ts,
      "X-Unina-Signature": sig,
      "CF-Connecting-IP": "9.9.9.9",
    },
    body: payload,
  });
  const resp2 = await handleRequest(req2, env, fakeFetch);
  assert.equal(resp2.status, 429);

  // Allegato da dominio esterno non autorizzato -> 400
  const evilPayload = JSON.stringify({
    preset: "bug_app",
    title: "Test allegato esterno",
    description: "Provo a iniettare un URL esterno",
    attachments: [{ url: "https://evil.example/malware.png", name: "x.png", size: 100 }],
  });
  const evilSig = await hmacSha256Hex(env.APP_SIGNING_SECRET, `issue:${ts}:${evilPayload}`);
  const evilReq = new Request("https://gw.example/v1/issue", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "X-Unina-Timestamp": ts,
      "X-Unina-Signature": evilSig,
      "CF-Connecting-IP": "8.8.8.8",
    },
    body: evilPayload,
  });
  const evilResp = await handleRequest(evilReq, env, fakeFetch);
  assert.equal(evilResp.status, 400);
});

test("getClientIp trusts only CF-Connecting-IP and ignores X-Forwarded-For", () => {
  const spoofedReq = new Request("https://gw.example/v1/issue", {
    headers: { "X-Forwarded-For": "203.0.113.5, 198.51.100.1" },
  });
  assert.equal(getClientIp(spoofedReq), "unknown");

  const cfReq = new Request("https://gw.example/v1/issue", {
    headers: {
      "CF-Connecting-IP": "198.51.100.42",
      "X-Forwarded-For": "203.0.113.5",
    },
  });
  assert.equal(getClientIp(cfReq), "198.51.100.42");
});

test("checkAndIncrementRateLimit uses configurable salt for IP hashing", async () => {
  const keysA = [];
  const keysB = [];
  const kvA = {
    async get() { return null; },
    async put(key) { keysA.push(key); },
  };
  const kvB = {
    async get() { return null; },
    async put(key) { keysB.push(key); },
  };
  const nowMs = Date.UTC(2026, 11, 27, 12, 0, 0);
  await checkAndIncrementRateLimit(kvA, {
    scope: "issue",
    ip: "1.2.3.4",
    ipLimit: 5,
    globalLimit: 60,
    salt: "salt-alpha",
    nowMs,
  });
  await checkAndIncrementRateLimit(kvB, {
    scope: "issue",
    ip: "1.2.3.4",
    ipLimit: 5,
    globalLimit: 60,
    salt: "salt-beta",
    nowMs,
  });
  const ipKeyA = keysA.find((k) => k.includes(":ip:"));
  const ipKeyB = keysB.find((k) => k.includes(":ip:"));
  assert.ok(ipKeyA && ipKeyB);
  assert.notEqual(ipKeyA, ipKeyB);
});

test("POST /v1/upload blocks non-GitHub upload_url to prevent token SSRF", async () => {
  const env = makeEnv();
  const calledUrls = [];
  const fakeFetch = async (url) => {
    calledUrls.push(url);
    if (url.includes("/releases/tags/inbox-")) {
      return new Response(
        JSON.stringify({
          id: 77,
          upload_url: "https://evil.example/steal-token{?name,label}",
        }),
        { status: 200 },
      );
    }
    throw new Error(`Must never forward token to ${url}`);
  };

  const ts = String(Math.floor(Date.now() / 1000));
  const fname = encodeURIComponent("doc.pdf");
  const bytes = new Uint8Array([37, 80, 68, 70]);
  const sig = await hmacSha256Hex(env.APP_SIGNING_SECRET, `upload:${ts}:${fname}:${bytes.byteLength}`);

  const req = new Request("https://gw.example/v1/upload", {
    method: "POST",
    headers: {
      "Content-Length": String(bytes.byteLength),
      "Content-Type": "application/pdf",
      "X-Unina-Timestamp": ts,
      "X-Unina-Filename": fname,
      "X-Unina-Signature": sig,
      "CF-Connecting-IP": "10.0.0.9",
    },
    body: bytes,
  });
  const resp = await handleRequest(req, env, fakeFetch);
  assert.equal(resp.status, 502);
  assert.equal(resp.headers.get("X-Content-Type-Options"), "nosniff");
  assert.equal(resp.headers.get("Referrer-Policy"), "no-referrer");
  assert.equal(calledUrls.length, 1);
});
