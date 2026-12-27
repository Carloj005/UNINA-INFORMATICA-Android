/**
 * UNINA Informatica — Cloudflare Worker Gateway per Issue & Allegati senza account GitHub.
 *
 * Architettura 0 € garantiti (zero carta di credito):
 * - Cloudflare Workers Free Tier + KV Free Tier (rate-limit per IP e cap giornaliero)
 * - GitHub Release Assets su repo pubblico dedicato (release mensili `inbox-YYYY-MM`)
 * - GitHub Issues REST API con Fine-Grained PAT a permessi minimi
 */

const GITHUB_API = "https://api.github.com";
const USER_AGENT = "UNINA-INFORMATICA-IssuesGateway/1.0";
const DEFAULT_MAX_FILE_BYTES = 90 * 1024 * 1024; // 90 MB
const DEFAULT_MAX_ATTACHMENTS = 8;
const SIGNATURE_WINDOW_SEC = 300; // +-5 minuti

export const BLOCKED_EXTENSIONS = new Set([
  ".exe", ".apk", ".bat", ".cmd", ".com", ".msi", ".dll", ".scr",
  ".vbs", ".vbe", ".jse", ".wsf", ".wsh", ".ps1", ".psm1",
  ".dmg", ".pkg", ".appimage", ".hta", ".lnk", ".pif", ".cpl", ".reg",
  ".msp", ".deb", ".rpm",
]);

export const IMAGE_EXTENSIONS = new Set([
  ".png", ".jpg", ".jpeg", ".webp", ".gif",
]);

export const VIDEO_EXTENSIONS = new Set([
  ".mp4", ".webm", ".mov", ".mkv", ".m4v", ".3gp",
]);

export function buildPresets(env) {
  const appRepo = env.APP_REPO || "Carloj005/UNINA-INFORMATICA-Android";
  const materialRepo = env.MATERIAL_REPO || "Carloj005/UNINA-INFORMATICA";
  return {
    bug_app: {
      id: "bug_app",
      label: "Bug App",
      repo: appRepo,
      titlePrefix: "[Bug App]",
      labels: ["bug", "beta-feedback", "from-app"],
    },
    feature_app: {
      id: "feature_app",
      label: "Idea / Funzionalità App",
      repo: appRepo,
      titlePrefix: "[Idea App]",
      labels: ["enhancement", "from-app"],
    },
    share_material: {
      id: "share_material",
      label: "Condividi Materiale",
      repo: materialRepo,
      titlePrefix: "[Materiale]",
      labels: ["enhancement", "materiale", "from-app"],
    },
    request_material: {
      id: "request_material",
      label: "Richiedi Materiale",
      repo: materialRepo,
      titlePrefix: "[Richiesta]",
      labels: ["enhancement", "richiesta", "from-app"],
    },
    teams_code: {
      id: "teams_code",
      label: "Codice Teams",
      repo: materialRepo,
      titlePrefix: "[Teams]",
      labels: ["teams", "from-app"],
    },
    portal_error: {
      id: "portal_error",
      label: "Errore Portale / Calendario",
      repo: materialRepo,
      titlePrefix: "[Errore]",
      labels: ["bug", "from-app"],
    },
  };
}

function jsonResponse(payload, status = 200, extraHeaders = {}) {
  return new Response(JSON.stringify(payload), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": "no-store",
      "X-Content-Type-Options": "nosniff",
      "Referrer-Policy": "no-referrer",
      ...extraHeaders,
    },
  });
}

export function extractExtension(filename) {
  const clean = String(filename || "").trim().split(/[\\/]/).pop() || "";
  const dot = clean.lastIndexOf(".");
  if (dot <= 0 || dot === clean.length - 1) return "";
  return clean.slice(dot).toLowerCase();
}

export function sanitizeFilename(rawName) {
  const base = String(rawName || "allegato.bin").trim().split(/[\\/]/).pop() || "allegato.bin";
  const ext = extractExtension(base);
  const stemRaw = ext ? base.slice(0, base.length - ext.length) : base;
  const stemClean = stemRaw
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .replace(/[^A-Za-z0-9._-]+/g, "_")
    .replace(/^_+|_+$/g, "")
    .slice(0, 72) || "allegato";
  const extClean = ext.replace(/[^.a-z0-9]/g, "").slice(0, 12);
  return {
    displayName: `${stemClean}${extClean}`,
    ext: extClean,
  };
}

export function randomHex(bytes = 4) {
  const arr = new Uint8Array(bytes);
  crypto.getRandomValues(arr);
  return Array.from(arr, (b) => b.toString(16).padStart(2, "0")).join("");
}

export async function hmacSha256Hex(secret, message) {
  const enc = new TextEncoder();
  const key = await crypto.subtle.importKey(
    "raw",
    enc.encode(secret),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"],
  );
  const sig = await crypto.subtle.sign("HMAC", key, enc.encode(message));
  return Array.from(new Uint8Array(sig), (b) => b.toString(16).padStart(2, "0")).join("");
}

export function timingSafeEqualHex(a, b) {
  if (typeof a !== "string" || typeof b !== "string" || a.length !== b.length || a.length === 0) {
    return false;
  }
  let diff = 0;
  for (let i = 0; i < a.length; i++) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}

export async function verifyAppSignature(request, secret, message, nowSec = Math.floor(Date.now() / 1000)) {
  if (!secret) {
    return { ok: false, status: 500, error: "Gateway non configurato (APP_SIGNING_SECRET mancante)." };
  }
  const tsRaw = request.headers.get("X-Unina-Timestamp") || "";
  const sig = (request.headers.get("X-Unina-Signature") || "").trim().toLowerCase();
  const ts = Number.parseInt(tsRaw, 10);
  if (!Number.isFinite(ts) || Math.abs(nowSec - ts) > SIGNATURE_WINDOW_SEC) {
    return { ok: false, status: 401, error: "Richiesta scaduta: controlla data e ora del dispositivo." };
  }
  const expected = await hmacSha256Hex(secret, message);
  if (!timingSafeEqualHex(sig, expected)) {
    return { ok: false, status: 401, error: "Firma richiesta non valida. Aggiorna l'app all'ultima versione." };
  }
  return { ok: true };
}

export function sanitizeMarkdownText(input, maxLen = 8000) {
  const trimmed = String(input || "").replace(/\r\n/g, "\n").trim().slice(0, maxLen);
  return trimmed
    // Evita ping GitHub involontari o spam (@username / @telegram_handle), preservando indirizzi email (foo@unina.it)
    .replace(/(^|[^A-Za-z0-9._%+-])@([A-Za-z0-9][A-Za-z0-9_-]{0,38})\b/g, "$1`@$2`")
    // Neutralizza tag HTML potenzialmente invasivi nel rendering Markdown
    .replace(/<(script|iframe|object|embed|style|form)\b[^>]*>/gi, "&lt;$1&gt;")
    .replace(/<\/(script|iframe|object|embed|style|form)>/gi, "&lt;/$1&gt;");
}

export function formatBytes(bytes) {
  const n = Number(bytes) || 0;
  if (n < 1024) return `${n} B`;
  const kb = n / 1024;
  if (kb < 1024) return `${kb.toFixed(1)} KB`;
  return `${(kb / 1024).toFixed(1)} MB`;
}

export function getClientIp(request) {
  const cfIp = request.headers.get("CF-Connecting-IP");
  if (cfIp) return cfIp.trim();
  return "unknown";
}

export async function checkAndIncrementRateLimit(
  kv,
  { scope, ip, ipLimit, globalLimit, salt = "ip-salt-unina", nowMs = Date.now() },
) {
  if (!kv) return { ok: true };
  const date = new Date(nowMs);
  const dayKey = date.toISOString().slice(0, 10);
  const hourKey = date.toISOString().slice(0, 13); // YYYY-MM-DDTHH
  const ipHash = (await hmacSha256Hex(salt || "ip-salt-unina", ip)).slice(0, 16);

  const kvIpKey = `rl:${scope}:ip:${ipHash}:${hourKey}`;
  const kvGlobalKey = `rl:${scope}:global:${dayKey}`;

  const [ipCountRaw, globalCountRaw] = await Promise.all([
    kv.get(kvIpKey),
    kv.get(kvGlobalKey),
  ]);
  const ipCount = Number.parseInt(ipCountRaw || "0", 10) || 0;
  const globalCount = Number.parseInt(globalCountRaw || "0", 10) || 0;

  if (ipCount >= ipLimit) {
    return {
      ok: false,
      status: 429,
      error: `Hai raggiunto il limite orario di ${ipLimit} ${scope === "upload" ? "allegati" : "segnalazioni"}. Riprova tra un'ora.`,
    };
  }
  if (globalCount >= globalLimit) {
    return {
      ok: false,
      status: 429,
      error: "Limite giornaliero del servizio raggiunto per protezione anti-spam. Riprova domani.",
    };
  }

  await Promise.all([
    kv.put(kvIpKey, String(ipCount + 1), { expirationTtl: 7200 }),
    kv.put(kvGlobalKey, String(globalCount + 1), { expirationTtl: 172800 }),
  ]);
  return { ok: true };
}

function githubHeaders(token, extra = {}) {
  return {
    Authorization: `Bearer ${token}`,
    Accept: "application/vnd.github+json",
    "User-Agent": USER_AGENT,
    "X-GitHub-Api-Version": "2022-11-28",
    ...extra,
  };
}

export async function getOrCreateMonthlyRelease(fetchImpl, uploadsRepo, token, nowMs = Date.now()) {
  const ym = new Date(nowMs).toISOString().slice(0, 7); // YYYY-MM
  const tag = `inbox-${ym}`;

  const getResp = await fetchImpl(`${GITHUB_API}/repos/${uploadsRepo}/releases/tags/${tag}`, {
    method: "GET",
    headers: githubHeaders(token),
  });
  if (getResp.ok) {
    return await getResp.json();
  }
  if (getResp.status !== 404) {
    const errText = await getResp.text();
    throw new Error(`Lookup release ${tag} fallito (HTTP ${getResp.status}): ${errText.slice(0, 200)}`);
  }

  const createResp = await fetchImpl(`${GITHUB_API}/repos/${uploadsRepo}/releases`, {
    method: "POST",
    headers: githubHeaders(token, { "Content-Type": "application/json" }),
    body: JSON.stringify({
      tag_name: tag,
      name: `Allegati Studenti — ${ym}`,
      body: `Archivio mensile automatico degli allegati caricati tramite l'app Android UNINA Informatica (${ym}).`,
      draft: false,
      prerelease: false,
    }),
  });
  if (createResp.ok) {
    return await createResp.json();
  }
  // Race condition: un'altra richiesta ha appena creato il tag mensile
  if (createResp.status === 422) {
    const retry = await fetchImpl(`${GITHUB_API}/repos/${uploadsRepo}/releases/tags/${tag}`, {
      method: "GET",
      headers: githubHeaders(token),
    });
    if (retry.ok) return await retry.json();
  }
  const errText = await createResp.text();
  throw new Error(`Creazione release ${tag} fallita (HTTP ${createResp.status}): ${errText.slice(0, 200)}`);
}

export function validateAttachments(attachments, uploadsRepo, maxAttachments) {
  if (!Array.isArray(attachments)) return [];
  if (attachments.length > maxAttachments) {
    throw new Error(`Massimo ${maxAttachments} allegati per segnalazione.`);
  }
  const allowedPrefix = `https://github.com/${uploadsRepo}/releases/download/`;
  const clean = [];
  for (const item of attachments) {
    if (!item || typeof item !== "object") continue;
    const url = String(item.url || "").trim();
    if (!url.startsWith(allowedPrefix) || /[\s()<>`"'\\]/.test(url)) {
      throw new Error("URL allegato non autorizzato.");
    }
    const { displayName, ext } = sanitizeFilename(item.name || "allegato");
    if (BLOCKED_EXTENSIONS.has(ext)) {
      throw new Error(`Estensione non consentita: ${ext}`);
    }
    clean.push({
      url,
      name: displayName,
      size: Math.max(0, Number(item.size) || 0),
      isImage: IMAGE_EXTENSIONS.has(ext),
      isVideo: VIDEO_EXTENSIONS.has(ext),
    });
  }
  return clean;
}

export function buildFormattedIssueBody({ presetCfg, data, attachments }) {
  const lines = [];
  lines.push(`**Tipo segnalazione:** ${presetCfg.label}`);
  if (data.course) lines.push(`**Corso:** ${sanitizeMarkdownText(data.course, 140)}`);
  if (data.prof) lines.push(`**Docente:** ${sanitizeMarkdownText(data.prof, 140)}`);
  if (data.category) lines.push(`**Categoria materiale:** ${sanitizeMarkdownText(data.category, 80)}`);
  if (data.teamsCode) lines.push(`**Codice / Link Teams:** \`${sanitizeMarkdownText(data.teamsCode, 200).replace(/`/g, "")}\``);
  if (data.contact) lines.push(`**Autore / Contatto:** ${sanitizeMarkdownText(data.contact, 120)}`);

  lines.push("");
  lines.push("### Descrizione");
  lines.push(sanitizeMarkdownText(data.description, 8000));

  if (attachments.length > 0) {
    lines.push("");
    lines.push("### Allegati");
    for (const att of attachments) {
      const sizeText = att.size > 0 ? ` (${formatBytes(att.size)})` : "";
      if (att.isImage) {
        lines.push(`![${att.name}](${att.url})`);
        lines.push(`- Immagine: [${att.name}](${att.url})${sizeText}`);
      } else if (att.isVideo) {
        lines.push(`- Video: [${att.name}](${att.url})${sizeText}`);
      } else {
        lines.push(`- File: [${att.name}](${att.url})${sizeText}`);
      }
    }
  }

  if (data.deviceInfo) {
    lines.push("");
    lines.push("<details>");
    lines.push("<summary>Diagnostica dispositivo</summary>");
    lines.push("");
    lines.push("```text");
    lines.push(String(data.deviceInfo).replace(/```/g, "").trim().slice(0, 600));
    lines.push("```");
    lines.push("</details>");
  }

  lines.push("");
  lines.push("---");
  lines.push("_Inviata dall'app Android UNINA Informatica (senza account GitHub)._");
  return lines.join("\n");
}

export async function handleUpload(request, env, fetchImpl = fetch) {
  if (!env.GITHUB_TOKEN) {
    return jsonResponse({ ok: false, error: "GITHUB_TOKEN non configurato sul Worker." }, 500);
  }
  const maxFileBytes = Number.parseInt(env.MAX_FILE_BYTES || "", 10) || DEFAULT_MAX_FILE_BYTES;
  const contentLength = Number.parseInt(request.headers.get("Content-Length") || "0", 10);
  if (!Number.isFinite(contentLength) || contentLength <= 0) {
    return jsonResponse({ ok: false, error: "File vuoto o Content-Length mancante." }, 400);
  }
  if (contentLength > maxFileBytes) {
    return jsonResponse(
      { ok: false, error: `File troppo grande: massimo ${Math.round(maxFileBytes / (1024 * 1024))} MB per allegato.` },
      413,
    );
  }

  const rawFilenameHeader = request.headers.get("X-Unina-Filename") || "";
  if (!rawFilenameHeader) {
    return jsonResponse({ ok: false, error: "Header X-Unina-Filename mancante." }, 400);
  }
  const ts = request.headers.get("X-Unina-Timestamp") || "";
  const sigCheck = await verifyAppSignature(
    request,
    env.APP_SIGNING_SECRET,
    `upload:${ts}:${rawFilenameHeader}:${contentLength}`,
  );
  if (!sigCheck.ok) {
    return jsonResponse({ ok: false, error: sigCheck.error }, sigCheck.status);
  }

  let decodedName = rawFilenameHeader;
  try {
    decodedName = decodeURIComponent(rawFilenameHeader);
  } catch {
    decodedName = rawFilenameHeader;
  }
  const { displayName, ext } = sanitizeFilename(decodedName);
  if (BLOCKED_EXTENSIONS.has(ext)) {
    return jsonResponse(
      { ok: false, error: `Tipo di file non consentito per sicurezza (${ext}). Comprimi eventuali sorgenti in uno ZIP.` },
      415,
    );
  }

  const rl = await checkAndIncrementRateLimit(env.RATE_LIMIT_KV, {
    scope: "upload",
    ip: getClientIp(request),
    ipLimit: Number.parseInt(env.IP_UPLOADS_PER_HOUR || "15", 10) || 15,
    globalLimit: Number.parseInt(env.GLOBAL_UPLOADS_PER_DAY || "250", 10) || 250,
    salt: env.IP_HASH_SALT || env.APP_SIGNING_SECRET || "ip-salt-unina",
  });
  if (!rl.ok) {
    return jsonResponse({ ok: false, error: rl.error }, rl.status);
  }

  const uploadsRepo = env.UPLOADS_REPO || "Carloj005/UNINA-INFORMATICA-Uploads";
  const release = await getOrCreateMonthlyRelease(fetchImpl, uploadsRepo, env.GITHUB_TOKEN);
  const uploadBase = String(release.upload_url || "").replace(/\{[^}]*\}/g, "");
  if (!uploadBase || !uploadBase.startsWith("https://uploads.github.com/")) {
    return jsonResponse({ ok: false, error: "Upload URL GitHub non valido o non autorizzato." }, 502);
  }

  const assetName = `${randomHex(4)}_${displayName}`;
  const contentType = request.headers.get("Content-Type") || "application/octet-stream";
  const uploadTarget = `${uploadBase}?name=${encodeURIComponent(assetName)}`;

  const ghResp = await fetchImpl(uploadTarget, {
    method: "POST",
    headers: githubHeaders(env.GITHUB_TOKEN, {
      "Content-Type": contentType,
      "Content-Length": String(contentLength),
    }),
    body: request.body,
  });

  const ghText = await ghResp.text();
  if (!ghResp.ok) {
    return jsonResponse(
      { ok: false, error: `Upload allegato fallito su GitHub (HTTP ${ghResp.status}): ${ghText.slice(0, 180)}` },
      502,
    );
  }

  const asset = JSON.parse(ghText);
  return jsonResponse(
    {
      ok: true,
      id: asset.id,
      name: displayName,
      assetName,
      url: asset.browser_download_url,
      size: contentLength,
      contentType,
      isImage: IMAGE_EXTENSIONS.has(ext),
      isVideo: VIDEO_EXTENSIONS.has(ext),
    },
    201,
  );
}

export async function handleCreateIssue(request, env, fetchImpl = fetch) {
  if (!env.GITHUB_TOKEN) {
    return jsonResponse({ ok: false, error: "GITHUB_TOKEN non configurato sul Worker." }, 500);
  }

  const rawBody = await request.text();
  if (!rawBody || rawBody.length > 64 * 1024) {
    return jsonResponse({ ok: false, error: "Payload segnalazione non valido o troppo grande." }, 400);
  }

  const ts = request.headers.get("X-Unina-Timestamp") || "";
  const sigCheck = await verifyAppSignature(
    request,
    env.APP_SIGNING_SECRET,
    `issue:${ts}:${rawBody}`,
  );
  if (!sigCheck.ok) {
    return jsonResponse({ ok: false, error: sigCheck.error }, sigCheck.status);
  }

  let data;
  try {
    data = JSON.parse(rawBody);
  } catch {
    return jsonResponse({ ok: false, error: "JSON non valido." }, 400);
  }

  const presets = buildPresets(env);
  const presetCfg = presets[String(data.preset || "").trim()];
  if (!presetCfg) {
    return jsonResponse({ ok: false, error: "Preset non valido." }, 400);
  }

  const rawTitle = String(data.title || "").trim();
  const rawDescription = String(data.description || "").trim();
  if (rawTitle.length < 4 || rawTitle.length > 160) {
    return jsonResponse({ ok: false, error: "Il titolo deve essere compreso tra 4 e 160 caratteri." }, 400);
  }
  if (rawDescription.length < 5 || rawDescription.length > 8000) {
    return jsonResponse({ ok: false, error: "La descrizione deve essere compresa tra 5 e 8000 caratteri." }, 400);
  }

  const uploadsRepo = env.UPLOADS_REPO || "Carloj005/UNINA-INFORMATICA-Uploads";
  const maxAttachments = Number.parseInt(env.MAX_ATTACHMENTS || "", 10) || DEFAULT_MAX_ATTACHMENTS;
  let cleanAttachments;
  try {
    cleanAttachments = validateAttachments(data.attachments || [], uploadsRepo, maxAttachments);
  } catch (err) {
    return jsonResponse({ ok: false, error: err.message }, 400);
  }

  const rl = await checkAndIncrementRateLimit(env.RATE_LIMIT_KV, {
    scope: "issue",
    ip: getClientIp(request),
    ipLimit: Number.parseInt(env.IP_ISSUES_PER_HOUR || "5", 10) || 5,
    globalLimit: Number.parseInt(env.GLOBAL_ISSUES_PER_DAY || "60", 10) || 60,
    salt: env.IP_HASH_SALT || env.APP_SIGNING_SECRET || "ip-salt-unina",
  });
  if (!rl.ok) {
    return jsonResponse({ ok: false, error: rl.error }, rl.status);
  }

  const hasPrefix = rawTitle.startsWith("[");
  const finalTitle = hasPrefix ? rawTitle : `${presetCfg.titlePrefix} ${rawTitle}`;
  const formattedBody = buildFormattedIssueBody({
    presetCfg,
    data,
    attachments: cleanAttachments,
  });

  const ghResp = await fetchImpl(`${GITHUB_API}/repos/${presetCfg.repo}/issues`, {
    method: "POST",
    headers: githubHeaders(env.GITHUB_TOKEN, { "Content-Type": "application/json" }),
    body: JSON.stringify({
      title: finalTitle.slice(0, 200),
      body: formattedBody,
      labels: presetCfg.labels,
    }),
  });

  const ghText = await ghResp.text();
  if (!ghResp.ok) {
    return jsonResponse(
      { ok: false, error: `Creazione Issue su GitHub fallita (HTTP ${ghResp.status}): ${ghText.slice(0, 180)}` },
      502,
    );
  }

  const issue = JSON.parse(ghText);
  return jsonResponse(
    {
      ok: true,
      issueNumber: issue.number,
      issueUrl: issue.html_url,
      repo: presetCfg.repo,
      preset: presetCfg.id,
    },
    201,
  );
}

export async function handleRequest(request, env, fetchImpl = fetch) {
  const url = new URL(request.url);
  if (request.method === "GET" && (url.pathname === "/v1/health" || url.pathname === "/")) {
    const presets = buildPresets(env);
    return jsonResponse({
      ok: true,
      service: "unina-issues-gateway",
      maxFileBytes: Number.parseInt(env.MAX_FILE_BYTES || "", 10) || DEFAULT_MAX_FILE_BYTES,
      maxAttachments: Number.parseInt(env.MAX_ATTACHMENTS || "", 10) || DEFAULT_MAX_ATTACHMENTS,
      presets: Object.values(presets).map((p) => ({
        id: p.id,
        label: p.label,
        repo: p.repo,
        labels: p.labels,
      })),
    });
  }

  if (request.method === "POST" && url.pathname === "/v1/upload") {
    return handleUpload(request, env, fetchImpl);
  }

  if (request.method === "POST" && url.pathname === "/v1/issue") {
    return handleCreateIssue(request, env, fetchImpl);
  }

  return jsonResponse({ ok: false, error: "Endpoint non trovato." }, 404);
}

export default {
  async fetch(request, env) {
    try {
      return await handleRequest(request, env, fetch);
    } catch (err) {
      return jsonResponse({ ok: false, error: err?.message || "Errore interno del gateway." }, 500);
    }
  },
};
