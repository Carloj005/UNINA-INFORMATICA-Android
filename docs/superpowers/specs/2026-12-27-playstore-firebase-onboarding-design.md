# Design Spec — Play Store Readiness, Cybersecurity Hardening, Firebase Google Sync & New First-Run Experience

**Date:** 2026-12-27  
**Baseline:** `UNINA-INFORMATICA-Android` `v1.2.9-beta` (`c21a817`, `versionCode = 10209`)  
**Target Release:** Official `v1.0.0` / `v1.3.0` Play Store + GitHub dual-flavor readiness

## Intent & Why

Prepare **UNINA Informatica Android** for official Google Play Store publication while maintaining GitHub Releases sideload support, upgrading the first-run experience with an animated feature showcase and 3-way account onboarding (Local / GitHub / Google via Firebase Spark Free Tier), marking Flashcards as under development, and eliminating every Play Store policy and cybersecurity blocker.

## Goals

1. **Zero Play Store Policy Blockers**:
   - Dual Gradle product flavors (`play` and `github`) under `flavorDimensions += "distribution"`:
     - `play`: NO `REQUEST_INSTALL_PACKAGES` permission, `BuildConfig.ENABLE_SELF_UPDATE = false`, `BuildConfig.IS_BETA = false`, builds signed `.aab` (`bundlePlayRelease`) + exports R8 `mapping.txt`.
     - `github`: Keeps `REQUEST_INSTALL_PACKAGES` (in `app/src/github/AndroidManifest.xml`), `BuildConfig.ENABLE_SELF_UPDATE = true`, builds signed `.apk` (`assembleGithubRelease`).
   - `targetSdk = 36` (mandatory for new Google Play apps after Aug 31, 2026).
   - In-app **Delete Account & Cloud Data** (`SettingsScreen`) + public Privacy Policy & Data Deletion document (`docs/PRIVACY_POLICY.md`, linkable in Settings).
2. **Cybersecurity Hardening (Android + Cloudflare Worker)**:
   - Bounded streaming copy (`<= MAX_FILE_BYTES + 1`) on unknown-size attachments in `IssueGatewayClient.uploadAttachment` stored under `cacheDir/uploads/`, plus Markdown filename escaping & URL safety check in `buildLocalMarkdownBody`.
   - `UninaApp.cleanupTemporaryCachesAsync()` cleans `exports/`, `updates/`, `uploads/`, and stale `offline_docs/*.part` (`>24h`) without ever deleting finished offline documents.
   - `backup_rules.xml` and `data_extraction_rules.xml` exclude `unina_secure_tokens.xml` and Firebase Auth internal prefs.
   - `cloudflare-worker/src/worker.mjs`: validate `uploadBase` strictly on `https://uploads.github.com/`, use `env.IP_HASH_SALT || env.APP_SIGNING_SECRET` for IP hashing, rely strictly on `CF-Connecting-IP`, add security response headers (`X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer`).
3. **Google Sign-In + Cloud Firestore Backup (Firebase Spark 0 € Guaranteed)**:
   - Single compact document per user: `users/{uid}` storing `{ schemaVersion: 1, backupJson, updatedAtMs, updatedAt: serverTimestamp(), appVersionCode }`.
   - Airtight `firebase/firestore.rules` (authored via mandatory `firestore-rules-author`): default-deny, `allow get` only by owner (`list` denied), `hasOnly`/`hasAll`, `backupJson.size() <= 262144`, `updatedAt == request.time`, `allow delete` by owner, anonymous provider rejected.
   - Native Android Credential Manager (`androidx.credentials` + `googleid`) + Firebase BoM `35.3.0` (`firebase-auth`, `firebase-firestore`).
   - Conditional `com.google.gms.google-services` plugin application ONLY when `app/google-services.json` exists, so dev/open-source/CI builds stay 100% green before/without `google-services.json`, while runtime `FirebaseCloudService.isConfigured` gracefully disables Google buttons with an informative message when unconfigured.
   - Full bidirectional flow in `AppStateViewModel` + `SettingsScreen`: Sign in with Google -> auto-check Firestore `users/{uid}` -> restore if backup exists (preserving `lastSeenVersionCode`) or upload initial backup; manual "Salva su Cloud" / "Ripristina da Cloud" + debounced auto-sync when signed in; Sign Out; **Delete Account & Cloud Data** (deletes Firestore doc + deletes Firebase Auth user with re-auth fallback message if `FirebaseAuthRecentLoginRequiredException`).
4. **First-Run Animated Showcase + 3-Way Account Choice**:
   - Step 1 (**Animated Intro Showcase**): Smooth `HorizontalPager` with animated Michela Della Gatta visual cards showcasing all core capabilities (Oggi & orario live, Archivio & ricerca dentro i PDF, Corsi & Teams, Carriera/Libretto/Propedeuticità, Mappe & Pomodoro & Community, plus Flashcards explicitly badged **"In sviluppo"**), animated dot indicators, "Salta" top action, "Avanti" / "Inizia" bottom CTA.
   - Step 2 (**Account Choice Screen**): Clean 3-option picker with clear zero-cost privacy descriptions:
     - **Account locale** (default consigliato, tutto sul telefono, nessun login)
     - **Accedi con Google** (sync cloud gratuito su Firebase, ripristina subito i tuoi dati se già presenti)
     - **Collega GitHub** (OAuth Device Flow + backup su Gist privato + Issue firmate)
   - Step 3 (**Academic Setup**): Existing Year / Channel / Optional Pinned Courses screen (skipped automatically if the user restored an existing cloud backup from Google or GitHub!).
   - Also allow re-watching the animated showcase from `SettingsScreen` ("Rivedi presentazione app").
5. **Flashcards Marked "In sviluppo"**:
   - Clear `"In sviluppo"` badge/subtitle in `HubScreen` (`HubTile`), `CourseDetailScreen` (quiz orale button / caption), `FlashcardsScreen` (subtle top notice banner), and the Animated Intro Showcase.

## Non-Goals & Constraints

- **Zero paid tiers**: No Blaze plan, no Cloud Functions, no Cloud Storage, no paid analytics/ads.
- **Git LFS quota preservation**: Never introduce bulk folder downloads in `UninaApiClient`.
- **Michela Della Gatta Design System**: Preserve typography (`ArchivoFonts`), surfaces (`ext.tile`, `ext.deep`), borderless rows (`UninaDivider`), Light/Dark/AMOLED/Dynamic Color, edge-to-edge insets, and 360dp + 411dp responsiveness.
- **No breaking DB migrations**: Room DB stays `version = 1`; new user profile fields (`googleEmail`, `googleDisplayName`, `cloudSyncProvider`, `lastCloudSyncAtMs`, `introSeen`) stored cleanly in DataStore (`PreferencesStore` atomic `edit`).
