# Play Store Readiness, Cybersecurity, Firebase Google Sync & Animated First-Run Plan

> **For agentic workers:** Implement strictly phase-by-phase with unit tests (`--rerun-tasks`), Release R8 build verification, and Android 15 emulator visual QA after each phase. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Ship Play Store-ready dual-flavor builds (`play` `.aab` + `github` `.apk`), complete OWASP/Worker cybersecurity hardening, add Spark-free Firebase Auth (Google) + single-document Firestore sync with Account Deletion, build the animated first-run showcase + 3-way account picker, and mark Flashcards as `"In sviluppo"`.

**Architecture:** Three clean incremental phases committed locally on `main` and independently audited between phases: Phase 1 (Cybersecurity + Play/GitHub flavors + `targetSdk = 36` + Flashcards `"In sviluppo"`), Phase 2 (Firebase Auth Google Sign-In + single-doc Firestore sync + Account Deletion + Settings integration), Phase 3 (Animated `HorizontalPager` Showcase + 3-way Account Onboarding + Play Store polish).

**Tech Stack:** Kotlin 2.1, Jetpack Compose Material 3, Gradle Flavors (`play`/`github`), Firebase Android BoM `35.3.0` (`firebase-auth`, `firebase-firestore`), AndroidX Credential Manager `1.5.0` + `googleid:1.2.1`, Google Services plugin `4.6.0` (conditional), DataStore Preferences, Room, Cloudflare Workers.

**Spec:** `docs/superpowers/specs/2026-12-27-playstore-firebase-onboarding-design.md`

## Global Constraints

- `targetSdk = 36`, `compileSdk = 36`, `minSdk = 26`.
- `play` flavor MUST NOT declare `REQUEST_INSTALL_PACKAGES` and MUST have `BuildConfig.ENABLE_SELF_UPDATE = false` and `BuildConfig.IS_BETA = false`.
- `github` flavor MUST keep `REQUEST_INSTALL_PACKAGES` in `app/src/github/AndroidManifest.xml` and `BuildConfig.ENABLE_SELF_UPDATE = true`.
- Firebase integration MUST stay 100% Spark Free Tier (1 doc `users/{uid}`, `backupJson <= 256 KB`, zero Cloud Functions) and MUST compile cleanly even when `app/google-services.json` is absent.
- `firebase/firestore.rules` is authored exclusively by the `firestore-rules-author` specialist subagent — never hand-modified outside review.
- Every UI change verified in Light + Dark on 411dp & 360dp emulator screenshots with `0 FATAL EXCEPTION`.

## Review Focus

- `play` merged manifest MUST be inspected (`build/intermediates/merged_manifest/playRelease/processPlayReleaseMainManifest/AndroidManifest.xml`) to guarantee `REQUEST_INSTALL_PACKAGES` is 100% absent.
- Unknown-size `ContentProvider` upload (`sizeBytes == 0`) > 90 MB MUST abort immediately during streaming copy and delete its temp file without writing > 90 MB to disk.
- Signing in with Google when `google-services.json` is missing MUST never crash `FirebaseApp.getInstance()` — must surface clean user message via `isConfigured == false`.
- Restoring a cloud backup from Google or GitHub MUST preserve `lastSeenVersionCode` and never loop back to onboarding or wipe current account metadata.
- Rotating during Animated Intro, Account Picker, or Google/GitHub auth flows MUST preserve pager page, selected mode, and pending auth state via `rememberSaveable`.

---

### Phase 1: Cybersecurity Hardening, Play/GitHub Flavors, `targetSdk = 36` & Flashcards "In sviluppo"

**Files:**
- Modify: `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/backup_rules.xml`, `app/src/main/res/xml/data_extraction_rules.xml`, `app/src/main/res/xml/file_paths.xml`, `.gitignore`, `.github/workflows/android-ci.yml`
- Create: `app/src/github/AndroidManifest.xml`
- Modify: `app/src/main/java/it/unina/informatica/app/UninaApp.kt`, `app/src/main/java/it/unina/informatica/app/data/repository/ContentHelpers.kt`, `app/src/main/java/it/unina/informatica/app/data/remote/IssueGatewayClient.kt`, `app/src/main/java/it/unina/informatica/app/ui/AppStateViewModel.kt`, `app/src/main/java/it/unina/informatica/app/ui/screens/HomeScreen.kt`, `app/src/main/java/it/unina/informatica/app/ui/screens/CommunityAndSettingsScreens.kt`, `app/src/main/java/it/unina/informatica/app/ui/screens/HubScreen.kt`, `app/src/main/java/it/unina/informatica/app/ui/screens/CoursesScreen.kt`, `app/src/main/java/it/unina/informatica/app/ui/screens/StudyScreens.kt`, `app/src/main/java/it/unina/informatica/app/work/SyncAndNotifyWorker.kt`
- Modify: `cloudflare-worker/src/worker.mjs`, `cloudflare-worker/test/worker.test.mjs`
- Test: `app/src/test/java/it/unina/informatica/app/IssueGatewayClientTest.kt`, `app/src/test/java/it/unina/informatica/app/ContentHelpersTest.kt`

- [ ] **Step 1: Add dual flavors (`play` & `github`) + `targetSdk = 36` + manifest split**
  - Remove `<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />` from `app/src/main/AndroidManifest.xml`.
  - Add `app/src/github/AndroidManifest.xml` declaring ONLY `REQUEST_INSTALL_PACKAGES`.
  - In `app/build.gradle.kts`: set `targetSdk = 36`, add `flavorDimensions += "distribution"` with `play` (`ENABLE_SELF_UPDATE = false`, `IS_BETA = false`) and `github` (`ENABLE_SELF_UPDATE = true`, `IS_BETA = true`).
  - Gate all in-app APK updater UI (`HomeScreen`, `SettingsScreen`), worker update notification (`SyncAndNotifyWorker`), and `AppStateViewModel.downloadAndInstallUpdate` behind `BuildConfig.ENABLE_SELF_UPDATE`.
  - Update `.gitignore` to ignore `app/google-services.json`, `app/src/*/google-services.json`.
  - Update `.github/workflows/android-ci.yml` to run `testGithubDebugUnitTest` + `testPlayDebugUnitTest`, decode optional `GOOGLE_SERVICES_JSON_BASE64`, build `assembleGithubRelease` (APK) + `bundlePlayRelease` (AAB + `mapping.txt` artifact), and verify `REQUEST_INSTALL_PACKAGES` absence in `playRelease` merged manifest.
- [ ] **Step 2: Android security & cache hygiene hardening**
  - Update `backup_rules.xml` & `data_extraction_rules.xml` to exclude `unina_secure_tokens.xml` and Firebase Auth/AppCheck shared prefs (`com.google.firebase.auth.api.Store.*.xml`, `com.google.android.gms.appid.xml`).
  - In `IssueGatewayClient.kt`: add `copyBounded(input, destFile, maxBytes)` (streaming copy aborting immediately if `> MAX_FILE_BYTES`, storing temp files in `File(context.cacheDir, "uploads")`), plus `sanitizeMarkdownLinkLabel(name)` escaping `[` `]` `\r` `\n` and validating `att.url` with `ContentHelpers.isSafeWebUrl` in `buildLocalMarkdownBody`.
  - In `ContentHelpers.kt` & `UninaApp.kt`: add `cleanupStaleFilesMatching(dir, maxAgeMs, suffix)` and clean `cacheDir/uploads` + stale `filesDir/offline_docs/*.part` (`>24h`) in `cleanupTemporaryCachesAsync()`.
  - Add unit tests in `IssueGatewayClientTest.kt` and `ContentHelpersTest.kt`.
- [ ] **Step 3: Cloudflare Worker security hardening + tests**
  - In `cloudflare-worker/src/worker.mjs`: enforce `uploadBase` starts with `https://uploads.github.com/`, use `env.IP_HASH_SALT || env.APP_SIGNING_SECRET || "ip-salt-unina"` for IP hashing, trust only `CF-Connecting-IP` (drop spoofable `X-Forwarded-For` fallback), add `X-Content-Type-Options: nosniff` and `Referrer-Policy: no-referrer` on all `jsonResponse` calls.
  - Add unit tests in `cloudflare-worker/test/worker.test.mjs` and run `node --test`.
- [ ] **Step 4: Mark Flashcards as `"In sviluppo"` + Privacy link in Settings**
  - `HubScreen.kt`: tag Flashcard tile with `"In sviluppo · Ripasso orale"`.
  - `CoursesScreen.kt`: label quiz button `"Quiz orale (Beta)"` or badge `"In sviluppo"`.
  - `StudyScreens.kt`: add clean non-intrusive `"In sviluppo"` badge/notice card at top of `FlashcardsScreen`.
  - `SettingsScreen` (`CommunityAndSettingsScreens.kt`): add `"Privacy e cancellazione dati"` row opening the Privacy Policy URL.
- [ ] **Step 5: Verify Phase 1**
  - Run `./gradlew testGithubDebugUnitTest testPlayDebugUnitTest --rerun-tasks assembleGithubRelease bundlePlayRelease --no-daemon` + `node --test cloudflare-worker/test/worker.test.mjs`.
  - Inspect `playRelease` merged manifest to confirm ZERO `REQUEST_INSTALL_PACKAGES`.
  - Verify on `unina_api35` emulator (screenshots `/tmp/unina_shots_p1/`) and commit Phase 1 locally on `main`.

---

### Phase 2: Firebase Auth (Google Sign-In) + Spark-Free Firestore Single-Doc Sync & Account Deletion

**Files:**
- Modify: `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`, `app/proguard-rules.pro`
- Create: `app/src/main/java/it/unina/informatica/app/data/remote/FirebaseCloudService.kt`, `app/src/test/java/it/unina/informatica/app/FirebaseCloudServiceTest.kt`
- Modify: `app/src/main/java/it/unina/informatica/app/data/model/LocalModels.kt`, `app/src/main/java/it/unina/informatica/app/data/local/PreferencesStore.kt`, `app/src/main/java/it/unina/informatica/app/UninaApp.kt`, `app/src/main/java/it/unina/informatica/app/ui/AppStateViewModel.kt`, `app/src/main/java/it/unina/informatica/app/ui/MainScaffold.kt`, `app/src/main/java/it/unina/informatica/app/ui/screens/CommunityAndSettingsScreens.kt`

- [ ] **Step 1: Add Firebase BoM `35.3.0` + Credential Manager `1.5.0` + `googleid:1.2.1` + conditional Google Services plugin `4.6.0`**
  - Add dependencies to `gradle/libs.versions.toml` and `app/build.gradle.kts`.
  - Apply `com.google.gms.google-services` conditionally ONLY when `file("google-services.json").exists()` (or flavor-specific `google-services.json` exists).
  - Add R8 keep rules for Firebase / Credentials if needed in `proguard-rules.pro`.
- [ ] **Step 2: Extend `UserProfile` & `PreferencesStore` atomically**
  - Add `googleEmail: String = ""`, `googleDisplayName: String = ""`, `lastCloudSyncAtMs: Long = 0L`, `introSeen: Boolean = false` to `UserProfile` with defaults so existing backups & DataStore remain 100% backward-compatible.
  - Update `PreferencesStore.mapToProfile` / `writeProfile` and `PreferencesStoreTest.kt`.
- [ ] **Step 3: Implement `FirebaseCloudService.kt` (Spark Free Tier, 1-doc `users/{uid}`)**
  - `isConfigured(context): Boolean` safely checks `FirebaseApp.getApps(context).isNotEmpty()` AND non-blank `default_web_client_id` string resource (never throws `IllegalStateException` when `google-services.json` is missing!).
  - `signInWithGoogle(activityContext: Context): Result<GoogleAccountInfo>` using AndroidX `CredentialManager` + `GetSignInWithGoogleOption` / `GetGoogleIdOption` -> `GoogleAuthProvider.getCredential(idToken, null)` -> `FirebaseAuth.signInWithCredential`.
  - `uploadBackup(backupJson: String, appVersionCode: Int): Result<Long>` validates `backupJson.toByteArray(UTF_8).size <= MAX_FIRESTORE_BACKUP_BYTES` (256 KB) and writes exact schema `{ schemaVersion: 1, backupJson, updatedAtMs, updatedAt: FieldValue.serverTimestamp(), appVersionCode }` to `users/{uid}`.
  - `downloadBackup(): Result<String?>` reads single doc `users/{uid}` (1 read!).
  - `signOut(context)` signs out FirebaseAuth + `CredentialManager.clearCredentialState`.
  - `deleteAccountAndCloudData(context): Result<Unit>` deletes `users/{uid}` in Firestore THEN calls `currentUser.delete()` (gracefully surfacing Italian message if recent re-login is needed).
  - Extract pure payload builder/validator helpers (`buildFirestoreBackupPayload`, `validateBackupPayloadSize`) covered by unit tests in `FirebaseCloudServiceTest.kt`.
- [ ] **Step 4: Wire `AppStateViewModel` & `SettingsScreen` Cloud Account UI**
  - Add `googleCloudState` (`busy`, `message`, `error`, `isConfigured`, `isSignedIn`, `email`, `displayName`), `signInWithGoogle(activityContext)`, `syncBackupToFirebase()`, `restoreBackupFromFirebase()`, `signOutGoogle()`, `deleteGoogleAccountAndData(activityContext)`.
  - On successful Google Sign-In: automatically check Firestore `users/{uid}` -> if backup exists, restore atomically via `repo.importBackupJson` (preserving Google info & `lastSeenVersionCode`); otherwise upload current local backup immediately.
  - Add **"Account Google (Cloud gratuito)"** section in `SettingsScreen` with Sign-In, Salva su Cloud, Ripristina, Disconnetti, and Play-mandatory **"Elimina account e dati cloud"** (with confirmation `AlertDialog`).
- [ ] **Step 5: Verify Phase 2**
  - Run unit tests + `assembleGithubRelease` + `bundlePlayRelease` (confirm green both without `google-services.json` and check R8 rules).
  - Verify `SettingsScreen` Google section & Account Deletion dialog on `unina_api35` emulator (screenshots `/tmp/unina_shots_p2/`) and commit locally on `main`.

---

### Phase 3: Animated First-Run App Showcase + 3-Way Account Choice Onboarding + Changelog

**Files:**
- Create: `app/src/main/java/it/unina/informatica/app/ui/screens/FirstRunFlowScreen.kt`
- Modify: `app/src/main/java/it/unina/informatica/app/ui/screens/OnboardingScreen.kt`, `app/src/main/java/it/unina/informatica/app/ui/MainScaffold.kt`, `app/src/main/java/it/unina/informatica/app/ui/screens/CommunityAndSettingsScreens.kt`, `app/src/main/java/it/unina/informatica/app/data/repository/AppChangelog.kt`, `app/src/test/java/it/unina/informatica/app/AppChangelogTest.kt`

- [ ] **Step 1: Build Animated First-Run Showcase (`IntroShowcaseStep`)**
  - 5 animated, responsive `HorizontalPager` slides in the Michela Della Gatta design system (rich vector/Compose motion: pulsing live indicator, staggered entrance cards, animated CFU bar, orbiting pins/icons — zero external Lottie bloat, respects smooth 60fps & 360dp/411dp):
    1. **Benvenuto in UNINA Informatica** (logo ufficiale + valore chiave: orario live, appelli DIETI, tutto offline).
    2. **Archivio, PDF e Corsi** (ricerca full-text nei PDF, viewer nativo, codici Teams e materiale per docente).
    3. **Carriera, Voto di laurea e Propedeuticità** (libretto interattivo, torre voto di laurea 110, grafo propedeuticità).
    4. **Mappe, Pomodoro e Community** (aule MSA/Via Claudio, timer studio, segnalazioni e contributi; + pillola **Flashcard orali · In sviluppo**).
    5. **Pronto a iniziare** (riepilogo privacy: i tuoi dati sono tuoi, scegli tu se tenerli solo sul telefono o sincronizzarli gratis).
  - Top `"Salta"` button, animated pill pager indicators, bottom `"Avanti"` / `"Continua"` CTA, full `rememberSaveable` state.
- [ ] **Step 2: Build 3-Way Account Choice (`AccountChoiceStep`)**
  - Clean 3-card selection screen immediately after the showcase (with `"Indietro"` to revisit showcase):
    1. **Account locale (Consigliato per iniziare subito)** — tutto sul telefono, zero login, backup JSON manuale.
    2. **Accedi con Google (Cloud gratuito)** — sincronizzazione automatica su Firebase piano Spark (0 €), ripristino istantaneo su nuovi dispositivi; mostra badge discreto se Firebase non è ancora collegato nella build locale.
    3. **Collega GitHub** — flusso OAuth Device Flow già integrato con codice dispositivo inline + copia/apri + ripristino automatico da Gist privato se presente.
  - Choosing Local proceeds to Academic Setup (Year / Channel / Pinned Courses).
  - Completing Google or GitHub auth checks for an existing cloud backup: if found, restores it and finishes onboarding straight into Home; if new account, proceeds to Academic Setup (Year / Channel / Pinned Courses) and syncs the new profile!
- [ ] **Step 3: Wire `MainScaffold` + "Rivedi presentazione" in `SettingsScreen` + Curated Changelog**
  - Route `!profile.onboardingDone` to `FirstRunFlowScreen` (wrapping `IntroShowcaseStep` -> `AccountChoiceStep` -> `OnboardingScreen` academic setup).
  - Add `"Rivedi presentazione app"` action in `SettingsScreen` so existing users can also replay the animated showcase anytime.
  - Prepare curated `AppChangelog` entry for the upcoming release (`10300` / `"1.3.0"` or `"1.3.0-rc1"` — confirm final version tag before release).
- [ ] **Step 4: Full Verification & Emulator QA**
  - Run full unit tests (`--rerun-tasks`), `assembleGithubRelease`, `bundlePlayRelease`, `node --test cloudflare-worker/test/worker.test.mjs`, and inspect `playRelease` merged manifest.
  - Capture emulator screenshots in `/tmp/unina_shots_p3/` covering all 5 animated intro slides (Light + Dark, 360dp + 411dp), Account Choice screen (Local / Google / GitHub), Academic Setup, Flashcards `"In sviluppo"` badges, and Settings Google Cloud + Privacy + Replay Intro!
