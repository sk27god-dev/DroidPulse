# DroidPulse Cloud Suite: Firebase Auth, Firestore Sync & Remote Config

Upgrade DroidPulse from a single-device telemetry and security monitor into a secure, cloud-connected system console powered by **Firebase Authentication** (Google Sign-In via Jetpack Credential Manager), **Cloud Firestore** (full multi-device sync for audits, threats, telemetry, and settings), and **Firebase Remote Config** (live risk thresholds, category weights, polling intervals, feature flags, and announcement banners).

---

## User Review & Critical Decisions

> [!IMPORTANT]
> All core product preferences were confirmed during discovery and are locked into this plan. Two platform checkpoints will occur automatically during execution—no manual configuration files are required from you up front.

- **Confirmed Decision 1 — Full Multi-Device Firestore Sync**: Permission audit reports, security & malware scan logs, device telemetry snapshots, registered device profiles, and app preferences will all sync under the signed-in user's private Firestore tree while keeping local Room/DataStore fast and offline-first.
- **Confirmed Decision 2 — Full Remote Config Control Surface**: Firebase Remote Config will dynamically control all four domains: risk scoring thresholds & extra threat rules, telemetry polling intervals & retention limits, permission audit high-risk category weights, and module feature flags / maintenance banners.
- **Confirmed Decision 3 — Dedicated Google Sign-In Entry Gate**: Users sign in with Google via Android's Jetpack Credential Manager on a Botanical Sage welcome screen before entering the 5-tab dashboard, with silent auto sign-in for returning users and strict session teardown on sign-out.

> [!NOTE]
> **Two Platform Checkpoints During Execution**:
> 1. **Firebase Terms & Backend Provisioning**: Immediately after you approve this plan, DroidPulse will extract the app's debug signing fingerprints and open AI Studio's **Firebase Setup** confirmation dialog to provision **Cloud Firestore** and **Firebase Auth (Google Sign-In)** for your app automatically.
> 2. **Firebase Remote Config Overrides**: The app ships with complete, production-ready in-app Remote Config defaults and real-time refresh listeners so every tuned value works immediately. Whenever you want to push live threshold changes, feature flags, or maintenance banners to devices without an app update, you can publish those parameter keys directly from the **Firebase Console → Remote Config**.

---

## 1. Overview & Core Concept

- **What It Does**: Adds an authenticated cloud layer and remote operations console to DroidPulse without sacrificing local responsiveness or Android privacy honesty. Every device signed into the same Google account registers a live device profile, mirrors security alerts, permission audit snapshots, telemetry health snapshots, and theme/polling preferences to Cloud Firestore, and dynamically adapts its risk scoring, threat definitions, polling cadence, and banners from Firebase Remote Config.
- **Target Audience / Persona**: Android power users, developers, and security-conscious multi-device owners who monitor more than one Android phone or tablet and want unified visibility into permission risks, malware scans, and hardware health—plus live tunability without shipping new APKs.
- **Key Value**:
  - **Zero-Loss Cloud History**: Reinstalling DroidPulse or switching phones restores preferences, permission audit history, security logs, and monitored device records automatically.
  - **Instant Policy & Threshold Agility**: Adjust critical/high risk cutoffs, permission category weights, polling intervals, and maintenance notices remotely via Firebase Remote Config while preserving safe offline defaults.
  - **Zero-Trust Privacy**: Every Firestore document is strictly isolated per Google UID and validated by hardened, emulator-tested Firestore Security Rules before deployment.

---

## 2. User Experience & Visual Design

### Key User Flows

1. **First-Time & Returning Sign-In Flow**:
   - On launch, DroidPulse displays a sleek Botanical Sage loading check while attempting silent auto sign-in (`GetGoogleIdOption`) for previously authorized accounts.
   - If unauthenticated, the user lands on the **DroidPulse Sign-In Screen** featuring the Botanical Shield emblem, concise value highlights (*Multi-Device Telemetry Sync*, *Cloud Permission Audit History*, *Live Risk Policies*), a prominent tactile **"Sign in with Google"** primary pill button (`GetSignInWithGoogleOption`), and clear inline error/retry feedback if sign-in is dismissed or fails.
   - Upon authentication, the root composable mounts the 5-tab dashboard scoped strictly to `key(uid)`, pulls synced preferences, registers/updates the current device profile in Firestore, and activates Remote Config parameters.
2. **Live Remote Config Banner & Adaptive Modules (Home & Diagnostics)**:
   - When `maintenance_banner_enabled` is active in Remote Config, a styled alert banner (tinted by severity: Info Cobalt, Warning Ochre, or Critical Crimson) appears cleanly at the top of the Home feed with a dismiss action.
   - Telemetry polling intervals (standard vs. Data Saver), history retention limits, Permission Audit risk weights/thresholds, and optional module switches (APK Scanner, Speed Test, Cloud Auto-Sync) seamlessly reflect the active Remote Config values with live indicators showing whether defaults or fetched cloud rules are active.
3. **Cloud Sync & Live Config Hub (Accessible from Home, Top Bar Profile, and Settings Sheet)**:
   - Displays the signed-in Google account card (display name, email, avatar initials, UID badge, and Sign Out button with clean confirmation).
   - **Synced Devices Deck**: Lists all Android devices registered under the user's account with device model, Android version, RAM/storage profile, last-synced relative timestamp, and latest health status pill.
   - **Cloud Records Overview**: Real-time counts and recent cloud entries for Permission Audit snapshots, Security & Malware logs, and synced Telemetry snapshots, plus a tactile **"Sync Now"** primary pill button for on-demand full cloud upload.
   - **Live Remote Config Inspector**: Transparent, read-only dashboard displaying the currently active Remote Config values (Risk Thresholds, Category Weights, Polling/Retention, Feature Flags), fetch status (`Default` vs. `Remote Active`), last fetch timestamp, and a **"Refresh Remote Config"** button.
4. **Automatic Cloud Sync Hooks Across Existing Screens**:
   - Running a **Permission Audit** automatically archives a concise risk-tier snapshot to Firestore (total scanned, critical/high/moderate/low counts, granted dangerous permissions, top flagged apps) and shows a subtle "Cloud Synced" status pill.
   - Running a **Malware Scan** or **APK Inspection** mirrors new security log entries to Firestore in real time and hydrates cloud history across devices.
   - Capturing a **Status Telemetry Snapshot** (or toggling preferences in **Settings**) syncs smoothly to Firestore without blocking local UI updates.

### Visual Identity & Theme

- **Aesthetic Direction**: Continues DroidPulse's **Botanical Sage Precision** aesthetic—organic warmth paired with disciplined hardware-console clarity, avoiding sterile gray forms or neon clutter.
- **Color Palette & Mood**:
  - *Botanical Sage Light (Default)*: Soft sage canvas (`#F5FCEF`), crisp elevated white cards (`#FFFFFF`), tinted inner tiles (`#EFF6EA`), deep organic olive primary (`#3D6700`) with luminous lime highlight (`#B6F56D`), cobalt blue (`#395CA7`) for cloud/network metrics, warm ochre (`#815200`) for elevated warnings, and crimson (`#BA1A1A`) for critical risk alerts.
  - *Botanical Forest Dark (Toggleable & Synced)*: Deep forest slate canvas (`#0F150E`), layered moss surfaces (`#161E14` / `#1C261A`), radiant lime primary (`#9BD854`), sky cobalt (`#B0C6FF`), amber (`#FFB95A`), and coral error (`#FFB4AB`).
  - Optional Material 3 Dynamic Color override remains supported and synced in user preferences.
- **Typography & Hierarchy**:
  - **Display & Headlines**: *Bricolage Grotesque* (Bold/ExtraBold, tight tracking, tabular numerals for big stats).
  - **Body & Controls**: *Plus Jakarta Sans* (Regular/SemiBold/Bold for crisp readability across settings and audit lists).
  - **Telemetry & Config Keys**: *JetBrains Mono* (tabular numerals for polling intervals, risk weights, scores, and timestamps).
- **Component Styling & Layout**:
  - 24–28dp rounded `BotanicalCard` containers, 18dp `BotanicalInnerTile` sub-panels, 3D-lip `TactilePillButton` CTAs, `StatusPillBadge` indicators, and adaptive `NavigationBar` (compact phones) / `NavigationRail` (medium/expanded tablets) with `enableEdgeToEdge()` and `WindowInsets.safeDrawing` throughout.
  - Every interactive button, chip, and list action meets the 48dp minimum touch target and provides clear TalkBack content descriptions and Compose `testTag`s.

### Interactive Feedback & Motion

- Smooth spring-based transitions (`AnimatedVisibility`) for Remote Config banners, expandable synced device cards, and Cloud Hub sync progress states.
- Clear loading, empty, offline/error recovery states (never crashing on transient network loss or Firestore permission changes), with non-blocking snackbar/inline confirmation for Sync Now, Remote Config refresh, and Sign Out.

---

## 3. Key Product Decisions & Trade-Offs

- **Decision 1 — Google Sign-In Only via Jetpack Credential Manager**:
  - *Chosen Approach*: Single-option `GetSignInWithGoogleOption` for interactive sign-in and separate single-option `GetGoogleIdOption` for silent startup auto sign-in, backed by Firebase Auth and `R.string.default_web_client_id`.
  - *Why*: Matches the provisioned Google Sign-In backend, keeps Android 16 (API 36) Credential Manager sheets responsive, and avoids insecure or unprovisioned anonymous/password fallbacks.
  - *Alternatives Considered*: Anonymous auth or Email/Password auth — explicitly unsupported by the environment and weaker for cross-device account continuity.
- **Decision 2 — Hybrid Offline-First Local + Cloud Firestore Sync (Named Database)**:
  - *Chosen Approach*: Keep local Room and DataStore as the instant low-latency engine for 2-second hardware telemetry and offline scans, while synchronizing durable records (preferences, device profile, permission audit snapshots, security logs, and telemetry snapshots) with the provisioned named Cloud Firestore database (`R.string.firestore_database_id`).
  - *Why*: Prevents excessive Firestore write amplification from high-frequency CPU/RAM polling while delivering full cross-device persistence, zero-loss history, and real-time sync where it matters most.
  - *Alternatives Considered*: Streaming every 2-second `/proc/stat` sample directly to Firestore — rejected to avoid quota exhaustion ("Denial of Wallet") and unnecessary battery drain.
- **Decision 3 — User-Scoped Subcollections Under `/users/{userId}/...` with Zero-Trust Rules**:
  - *Chosen Approach*: Store all user data under `/users/{userId}` and its typed subcollections (`preferences`, `devices`, `permissionAudits`, `securityLogs`, `telemetrySnapshots`), enforced by hardened `firestore.rules` with `isValid[Entity]()` schema helpers, strict `hasOnly()` key allowlists, server timestamps (`FieldValue.serverTimestamp()`), and local emulator unit tests (`firestore.test.js`) prior to deployment.
  - *Why*: Guarantees strict multi-tenant user isolation via the `{userId}` path wildcard without expensive cross-document `get()` lookups on list queries, and makes privilege escalation or payload poisoning mathematically impossible.
  - *Alternatives Considered*: Top-level flat collections with client-side filtering — higher risk of misconfigured list queries and less intuitive per-user data isolation.
- **Decision 4 — Typed Remote Config Domain Layer with Safe In-App Defaults**:
  - *Chosen Approach*: Wrap `Firebase.remoteConfig` (Firebase BoM 34.x, no `-ktx` subpackages) behind a Hilt-injected `RemoteConfigRepository` emitting an immutable `StateFlow<RemoteConfigValues>` backed by built-in defaults, real-time `ConfigUpdateListener`, and manual refresh.
  - *Why*: Keeps `ClassifyPermissionRiskUseCase`, `SystemMonitorRepository`, and UI screens 100% deterministic, unit-testable, and resilient offline while allowing live console overrides to take effect immediately when fetched.
  - *Alternatives Considered*: Calling `Firebase.remoteConfig` directly inside Composables or ViewModels — rejected because it breaks Clean Architecture and unit testability.

---

## 4. Technical Architecture & Data Strategy *(Technical Reference)*

### Architecture & Component Diagram

```text
┌──────────────────────────────────────────────────────────────────────────────┐
│                     DroidPulse Presentation Layer (Compose)                  │
│                                                                              │
│  ┌─────────────────────────┐          ┌───────────────────────────────────┐  │
│  │  AuthGate (MainActivity)│─signed─▶ │  key(uid) { DroidPulseScaffold }  │  │
│  │  • Silent Auto Sign-In  │   in     │  • 5 Tabs: Home, Status, Memory,  │  │
│  │  • Google Sign-In UI    │          │    Network, Processes             │  │
│  └───────────┬─────────────┘          │  • Detail: Threat Alerts,         │  │
│              │                        │    Permission Audit, Inspector    │  │
│              │                        │  • NEW: Cloud Sync & Live Config  │  │
│              │                        │  • Remote Config Banner on Home   │  │
│              │                        └─────────────────┬─────────────────┘  │
└──────────────┼──────────────────────────────────────────┼────────────────────┘
               │ UDF / MVI (StateFlow + Channel Effects)  │
               ▼                                          ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│                      Domain & UseCase Layer (Pure Kotlin)                    │
│                                                                              │
│  • AuthSession & Sign-Out Coordinator   • ClassifyPermissionRiskUseCase      │
│  • SyncCloudStateUseCase                  (consumes live RemoteConfigWeights)│
│  • ObserveRemoteConfigUseCase           • Security & Telemetry UseCases      │
└──────────────┬──────────────────────────┬─────────────────────────┬──────────┘
               │                          │                         │
               ▼                          ▼                         ▼
┌─────────────────────────┐  ┌─────────────────────────┐  ┌────────────────────┐
│  Firebase Auth +        │  │  Cloud Firestore Repo   │  │  Firebase Remote   │
│  Jetpack Credential Mgr │  │  (Named Database ID)    │  │  Config Repository │
│  • GetGoogleIdOption    │  │  • Two-tier Flow errors │  │  • In-app defaults │
│  • GetSignInWithGoogle  │  │  • ServerTimestamp +    │  │  • fetchAndActivate│
│  • NonCancellable sign- │  │    ESTIMATE behavior    │  │  • Realtime update │
│    out & state clear    │  │  • Result<T> mutations  │  │    listener        │
└─────────────────────────┘  └───────────┬─────────────┘  └────────────────────┘
                                         │ Bidirectional Sync
                                         ▼
                             ┌─────────────────────────┐
                             │  Local Offline Engine   │
                             │  Room DB + DataStore +  │
                             │  PackageManager / proc  │
                             └─────────────────────────┘
```

### Tools, Skills & Provisioning Pipeline Required

| Stage | Tool / Skill / Dependency | Purpose |
| :--- | :--- | :--- |
| **1. Backend Provisioning** | `keytool` + AI Studio Firebase Setup UI + `ProvisionFirebase` RPC | Extract debug SHA-1/SHA-256, confirm Firebase terms, provision Cloud Firestore Enterprise & Google Sign-In, verify `certificate_hash` in `google-services.json`. |
| **2. Gradle & SDK Dependencies** | Firebase BoM `34.17.0` (`firebase-auth`, `firebase-firestore`, `firebase-config`) + `androidx-credentials`, `androidx-credentials-play-services`, `googleid` | Enable BoM-aligned Kotlin-first Firebase SDKs (no `-ktx` artifacts) and Jetpack Credential Manager for Google Sign-In. |
| **3. Schema & Security Rules** | Blueprint IR + Hardened Rules + Local Firestore Emulator (`port 8085`) + Node Rules Tests + `DeployRules` RPC | Define strict per-user schemas and zero-trust validation rules, verify every positive & adversarial case locally against the emulator, then deploy verified rules. |
| **4. Verification** | `compileDebugKotlin` / `compile_applet` + JUnit & Robolectric Tests | Verify clean KSP/Hilt compilation, Remote Config risk-weight unit tests, and auth-gated UI behavior with zero prohibited auth fallbacks. |

### Data Model & Firestore Hierarchy

All cloud documents live strictly beneath the authenticated user's UID in the provisioned named Firestore database (`R.string.firestore_database_id`):

```text
/users/{userId}                                   ← UserProfile (displayName, email, photoUrl, createdAt, updatedAt)
 ├── /preferences/settings                        ← SyncedPreferences (darkTheme, dynamicColor, backgroundMonitor, dataSaver, updatedAt)
 ├── /devices/{deviceId}                          ← MonitoredDevice (model, manufacturer, androidVersion, sdkInt, totalRamMb, totalStorageGb, lastHealthStatus, lastCpuPercent, lastRamPercent, lastBatteryTempC, createdAt, updatedAt)
 ├── /permissionAudits/{auditId}                  ← CloudPermissionAudit (deviceId, deviceName, totalInstalledApps, appsWithDangerousCount, totalGrantedDangerous, criticalCount, highCount, moderateCount, lowCount, topFlaggedApps[<=10], createdAt)
 ├── /securityLogs/{logId}                        ← CloudSecurityLog (deviceId, deviceName, title, detail, statusBadge, severity, threatsFound, packagesScanned, createdAt)
 └── /telemetrySnapshots/{snapshotId}             ← CloudTelemetrySnapshot (deviceId, deviceName, cpuPercent, ramUsedPercent, storageUsedPercent, batteryLevel, batteryTempC, healthScore, createdAt)
```

> [!WARNING]
> **Security Rule Invariants Applied Across Every Collection**:
> - Default-deny catch-all at the top of `firestore.rules`.
> - Strict `request.auth != null && request.auth.uid == userId` isolation on all reads, lists, creates, updates, and deletes (zero blanket `isSignedIn()` reads).
> - Standalone `isValid[Entity](data)` validation helpers enforcing exact string sizes, numeric bounds, bounded arrays (`size() <= 10`), `isValidId()` regex guards, immutable `createdAt`/`userId`, server timestamps (`<= request.time`), and `affectedKeys().hasOnly(...)` on every update.
> - Every Kotlin Firestore data class uses default parameter values, `@Keep`, `@IgnoreExtraProperties`, `@DocumentId` (never written into payload maps), and `.filterValues { it != null }` map serialization.

### Remote Config Parameter Schema (Defaults + Live Overrides)

| Group | Remote Config Keys | Default Value | Live Effect in DroidPulse |
| :--- | :--- | :--- | :--- |
| **Risk Thresholds & Threat Rules** | `risk_threshold_critical`, `risk_threshold_high`, `risk_threshold_moderate`, `risk_sideload_bonus`, `extra_threat_packages_csv` | `70`, `42`, `20`, `14`, `""` | Tunes `ClassifyPermissionRiskUseCase` tier cutoffs, sideload penalty, and merges remote threat package signatures into `SecurityRepository`. |
| **Permission Category Weights** | `weight_sms_call_log`, `weight_background_location`, `weight_camera_mic`, `weight_contacts_calendar`, `weight_phone_identity`, `weight_storage_media` | `30`, `28`, `22`, `18`, `15`, `14` | Dynamically weights dangerous permission groups during Permission Audits without an app release. |
| **Polling & Retention** | `telemetry_poll_interval_ms`, `data_saver_poll_interval_ms`, `history_retention_days`, `auto_sync_telemetry_enabled` | `2000`, `5000`, `7`, `true` | Controls live snapshot polling cadence, data-saver throttling, local/cloud snapshot retention pruning, and background sync behavior. |
| **Feature Flags & Banners** | `maintenance_banner_enabled`, `maintenance_banner_title`, `maintenance_banner_message`, `maintenance_banner_severity`, `feature_apk_scanner_enabled`, `feature_speed_test_enabled` | `false`, `""`, `""`, `"info"`, `true`, `true` | Controls dismissible Home announcement banners and toggles optional diagnostic modules cleanly. |

### Interactive Component & State Mapping

- **Auth Screen & Session Gate**:
  - `LaunchedEffect` triggers one-shot silent auto sign-in (`GetGoogleIdOption`).
  - Clicking **"Sign in with Google"** invokes `GetSignInWithGoogleOption`, shows an inline spinner (`isLoading = true`), handles `GetCredentialCancellationException` cleanly by resetting `isLoading = false` and logging a diagnostic warning, and surfaces actionable error messages on failure.
  - Signing out from **Settings Sheet** or **Cloud Sync Hub** cancels active sync jobs, runs `credentialManager.clearCredentialState(...)` inside `withContext(NonCancellable)`, calls `Firebase.auth.signOut()`, and resets the root `key(uid)` tree immediately.
- **Cloud Sync & Live Config Hub**:
  - Real-time `StateFlow` combines Firestore `snapshots()` flows (with two-tier `CancellationException` / `FirebaseFirestoreException` unwrapping before `.stateIn`) and `RemoteConfigRepository.configFlow`.
  - **"Sync Now"** pushes current device profile, preferences, latest telemetry snapshot, recent security logs, and latest permission audit summary with `Result<Unit>` error handling and snackbar feedback.
  - **"Refresh Remote Config"** calls `fetchAndActivate()`, updates the live parameter table, and displays fetch source (`Remote` vs. `Default`) and timestamp.
- **Permission Audit, Security & Settings Integration**:
  - Every Permission Audit scan automatically uses the active Remote Config weights/thresholds and persists a cloud summary document when signed in.
  - Toggling Dark Mode, Dynamic Color, Background Monitor, or Data Saver updates local DataStore immediately and mirrors the update to `/users/{uid}/preferences/settings`, while remote updates from another device merge cleanly back into local preferences.
