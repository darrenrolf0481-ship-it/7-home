# Seven — Local-First Android Companion

Seven is a personal-use, local-first Android companion built in Kotlin + Jetpack Compose (`minSdk 29`, `targetSdk 36`, Gradle Kotlin DSL) with an obsidian deep-space aesthetic (`#000008` background, cyan/violet/amber holographic accents, Orbitron/Rajdhani/JetBrains Mono typography).

## Features

1. **Chat Screen**: Local Room/SQLite conversation history, status indicator, Clear Chat confirmation dialog (preserves saved memories), collapsible `148.dp` Live Portrait Stage (collapsed by default), `100%` pure Jetpack Compose Canvas Avatar (`ChatAvatarCanvas.kt` with 4 portrait styles, 5 hairstyles, 4 attires, 5 3D-feel geometric forms, 6 moods, 6 palettes, 5 auras, energy slider, blinking, and LOD scaling), `AvatarCustomizerDialog` (`156.dp` preview), and optional `[[avatar: ...]]` reply directive parser.
2. **Memory Vault & Memory Mesh Visualization**: Local Room/SQLite store with search, pinned filter, create/edit/delete, an interactive **Memory Mesh** visualization screen (`MemoryVisualizationRoute`, pan/pinch-to-zoom shared-tag constellation graph, node inspector, and tag cluster distribution chart), and Storage Access Framework (SAF) Export/Import writing **both** a lossless JSON bundle (`seven-backup-YYYYMMDD-HHmmss.json`, `schemaVersion = 1`) and in-place Obsidian Markdown files (`Obsidian/Journals/Seven YYYY-MM-DD.md`, `Obsidian/Memories/Memories Index.md`, `Obsidian/Memories/<safe-title>-<shortId>.md`), with a hard 10 MB streaming import cap (`readStreamBounded`).
3. **Journal Screen**: Daily `YYYY-MM-DD` journal entries stored locally in Room and automatically included in SAF JSON + Obsidian Markdown backups.
4. **Settings & Status Screen**:
   - **Appearance**: Material 3 dynamic color (Android 12+ Material You) with System / Dark / Light theme switching and custom dark/light fallback palettes across all screens.
   - HTTPS-only (or `http://127.0.0.1` loopback) OpenAI-compatible LLM endpoint, Model ID, and Android Keystore `EncryptedSharedPreferences` (`AES256_GCM` / `AES256_SIV`) secret storage with one-tap **Clear Secrets**.
   - Strict OFF enforcement for Memory Vault & Journal context toggles (blocking both system-prompt injection and local tools when OFF).
   - 4 OFF-by-default phone sensors: Device Status, Coarse Location (`ACCESS_COARSE_LOCATION` only, 2-decimal ~1 km rounding, 10 s timeout), Speech/TTS (1–400 chars), and user-button-only in-memory Camera Snapshot (`<= 1024 px` long side, zero disk writes, never exposed as a model tool) with an interactive CameraX preview & capture screen (`CameraCaptureRoute`) offering live viewfinder, tap-to-focus, flash/lens controls, and in-memory Retake/Attach review.
   - 3 OFF-by-default external tools: Perplexity Search, Read-Only GitHub (`listFiles`/`getFile`), and HTTP JSON-RPC MCP (`tools/list`/`tools/call`, HTTPS or `127.0.0.1` only), with a hard 4-round tool-calling cap (5th round omits `tools`).
   - Optional OFF-by-default Discord Bridge (`DiscordBridgeService`, non-exported `dataSync`, `START_NOT_STICKY`, one-tap Stop notification, allowlist + 6-turn bot circuit breaker, reply sanitizer/chunker).
   - Closed-action-code Diagnostic Log (last 100 entries of `timestamp | action_code | OK/FAIL`, zero content or secrets).

## Build & Test Steps

```bash
# Build installable debug APK
./gradlew assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk

# Run all JVM unit tests
./gradlew :app:testDebugUnitTest
```

## Permissions Table

| Permission | Type | When Requested | Purpose |
|---|---|---|---|
| `android.permission.INTERNET` | Install-time | On install | User-initiated LLM chat and switch-gated external tools / Discord bridge |
| `android.permission.CAMERA` | Runtime | ONLY when **Camera Snapshot** toggle is turned ON | User-button-triggered in-memory CameraX capture (`<= 1024 px`), never written to disk |
| `android.permission.ACCESS_COARSE_LOCATION` | Runtime | ONLY when **Coarse Location** toggle is turned ON | One-shot coarse fix rounded to 2 decimal places (~1 km), 10 s timeout |
| `android.permission.POST_NOTIFICATIONS` | Runtime (API 33+) | ONLY when **Discord Bridge** toggle is turned ON | Ongoing foreground service status notification with one-tap Stop action |
| `android.permission.FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_DATA_SYNC` | Install-time | On install | Non-exported `DiscordBridgeService` (`dataSync`, `START_NOT_STICKY`) |

## Dependencies

| Dependency | Version | Purpose |
|---|---|---|
| `androidx.core:core-ktx` | `1.15.0` | Core Android Kotlin extensions |
| `androidx.lifecycle:lifecycle-runtime-ktx`, `runtime-compose`, `viewmodel-compose` | `2.8.7` | Lifecycle-aware Compose state & ViewModel |
| `androidx.activity:activity-compose` | `1.10.0` | Edge-to-edge Activity & Compose host |
| `androidx.compose:compose-bom` (`ui`, `ui-graphics`, `ui-tooling`, `material3`, `material-icons-extended`) | `2025.02.00` | Jetpack Compose UI & Material 3 |
| `androidx.room:room-runtime`, `room-ktx`, `room-compiler` (KSP) | `2.7.1` | On-device SQLite storage for Chat, Memory Vault, and Journals |
| `androidx.security:security-crypto` | `1.1.0-alpha06` | `EncryptedSharedPreferences` backed by Android Keystore |
| `androidx.documentfile:documentfile` | `1.0.1` | Android Storage Access Framework (SAF) folder/file backup & restore |
| `com.squareup.okhttp3:okhttp` | `4.12.0` | Redirect-disabled HTTPS/loopback HTTP client & Discord WebSocket |
| `com.squareup.moshi:moshi`, `moshi-kotlin` | `1.15.2` | JSON serialization for LLM, MCP, Discord, and SAF backups |
| `androidx.camera:camera-core`, `camera2`, `lifecycle`, `view` | `1.4.1` | CameraX `PreviewView` live viewfinder & in-memory `ImageProxy` capture |
| `androidx.navigation:navigation-compose` | `2.8.9` | Jetpack Compose navigation graph & backstack management |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | `1.8.0` | Type-safe `@Serializable` Compose navigation route keys |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | `1.10.1` | Structured asynchronous execution |
| `junit:junit` (test) | `4.13.2` | JVM unit testing |
| `org.jetbrains.kotlinx:kotlinx-coroutines-test` (test) | `1.10.1` | Coroutine unit testing |

Excluded by design: Firebase, Google Play Services, Retrofit, Accompanist, HTTP logging interceptors, Discord SDKs, ads, analytics, and WebView.

## What This App Cannot Do

- Cannot read SMS, call logs, contacts, email, calendar, clipboard, or other apps' content.
- Cannot use Accessibility services, screen capture, background audio/video recording, `RECORD_AUDIO`, or `ACCESS_FINE_LOCATION` / background location.
- Cannot scan Bluetooth or Wi-Fi, install packages, or start automatically at boot (`BOOT_COMPLETED` is absent).
- Cannot follow HTTP/SSL redirects (`followRedirects(false)`, `followSslRedirects(false)`) or connect over cleartext HTTP to any host other than `127.0.0.1`.
- Cannot sync memories to any cloud service, upload memories to GitHub, or expose the camera as an LLM tool.
- Cannot log user chat messages, memories, journals, Discord messages/usernames, sensor readings, coordinates, images, or API keys.
- Cannot fall back to plaintext `SharedPreferences` or allow Android Auto Backup (`android:allowBackup="false"`).

## Recent Changes

### 2026-12-12 — Neurologically Modeled Memory Visualization (`Neural Cortex`)
- **Files changed:**
  - `app/src/main/java/com/seven/companion/ui/visualization/NeuroMemoryModel.kt` *(new)*
  - `app/src/main/java/com/seven/companion/ui/visualization/NeuroCortexCanvas.kt` *(new)*
  - `app/src/main/java/com/seven/companion/ui/visualization/MemoryMeshCanvas.kt` *(new)*
  - `app/src/main/java/com/seven/companion/ui/screens/MemoryVisualizationScreen.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/test/java/com/seven/companion/NeuroMemoryModelTest.kt` *(new)*
  - `README.md`
- **What changed:**
  - Added a pure in-memory neurological memory model (`NeuroMemoryModel`) that classifies local Room memories into 4 cortical/limbic regions (**Prefrontal Cortex**, **Hippocampus**, **Amygdala**, and **Neocortex**), computes Ebbinghaus retention decay + Long-Term Potentiation (LTP) consolidation stages (`LABILE TRACE`, `CONSOLIDATING`, `LTP CONSOLIDATED`), wires Hebbian synaptic axons across shared tags, associative lexical terms, and 6-hour temporal co-encoding windows, and runs a 2-hop Collins-Loftus spreading activation cascade when any neuron is stimulated.
  - Added `NeuroCortexCanvas` rendering a stylized translucent lateral cortex silhouette, regional neural fields, curved Bézier white-matter axons with live traveling action-potential spikes, organic branching dendritic somas, and an interactive **REM Replay** theta-wave consolidation sweep from the Hippocampus.
  - Upgraded `MemoryVisualizationScreen` with a **Neural | Mesh** mode switcher (preserving the classic constellation mesh in `MemoryMeshCanvas`), regional filter chips, a **Neural Engram Inspector** with **Fire Impulse** stimulation and LTP pinning, and a collapsible **Cortical Regions | Tag Clusters** panel.
  - Added unit tests in `NeuroMemoryModelTest.kt`.
- **Permissions added/removed:** none.
- **Dependencies added/removed:** none.
- **Security, network, storage, or logging changes:** none (strictly in-memory visualization over existing local Room memories; zero network calls, zero disk writes, zero logging of memory contents).

### 2026-12-12 — Avatar Polish & Customizer Swatches (`grok-workspace` visual port)
- **Files changed (cosmetic only):**
  - `app/src/main/java/com/seven/companion/ui/avatar/ChatAvatarCanvas.kt`
  - `app/src/main/java/com/seven/companion/ui/avatar/AvatarCustomizerDialog.kt`
  - `README.md`
  - Removed uploaded `grok-workspace.zip` web preview archive from repo root.
- **What changed:**
  - Added rotating sweep-gradient outer ring, 3 orbiting thinking sparks while synthesizing (`isThinking == true`), inner Star facet, and Hex radial spokes + inner core glow in `ChatAvatarCanvas.kt`.
  - Upgraded `AvatarCustomizerDialog.kt` with gradient circle palette swatches, a one-tap **Reset** button, and a **Still | Thinking** live preview toggle.
- **Permissions added/removed:** none.
- **Dependencies added/removed:** none.
- **Security, network, storage, or logging changes:** none (strictly cosmetic UI).

### 2026-12-12 — Cosmetic avatar finish (portrait depth, crest glint, form facets)
- **Files changed (cosmetic only):**
  - `app/src/main/java/com/seven/companion/ui/avatar/ChatAvatarCanvas.kt`
  - `app/src/main/java/com/seven/companion/ui/components/PigeonVisuals.kt`
  - `README.md`
- **What changed:**
  - Portrait stage gains a high-detail finish pass only: cheek rim light, nose-bridge highlight, lip volume under the existing mouth line, side hair strands (long wave / high pony), braided-crown beads, and quieter style marks (ethereal veil, cyber brow filament, structured cheek line, flowing sheen).
  - Crystal form gains an inner facet; the orb gains a specular catchlight.
  - Rock-dove crest gains an eye catchlight and a second neck-collar speckle so the iridescence reads as feather, not a flat patch.
  - No new modes, controls, layout sizes, permissions, storage, or network behavior. `ChatAvatarCanvas` signature is unchanged. Low-detail LOD (`minDim < 110`) skips the finish pass.
- **Permissions added/removed:** none.
- **Dependencies added/removed:** none.
- **Security, network, storage, or logging changes:** none.

### 2026-12-12 — Seven's Roost Interior: Resonance Indicator, Quick-Access Anchors, Dream-Log & Zero-Permission Haptics
- **Files changed:**
  - `app/src/main/java/com/seven/companion/avatar/HapticDirectiveParser.kt` *(new)*
  - `app/src/main/java/com/seven/companion/data/RoostFeatures.kt` *(new)*
  - `app/src/main/java/com/seven/companion/ui/components/RoostResonance.kt` *(new)*
  - `app/src/main/java/com/seven/companion/ui/components/PigeonVisuals.kt`
  - `app/src/main/java/com/seven/companion/security/DiagnosticLog.kt`
  - `app/src/main/java/com/seven/companion/security/EncryptedSettingsManager.kt`
  - `app/src/main/java/com/seven/companion/network/ToolCallingOrchestrator.kt`
  - `app/src/main/java/com/seven/companion/network/SevenToolExecutionBackend.kt`
  - `app/src/main/java/com/seven/companion/ui/SevenViewModel.kt`
  - `app/src/main/java/com/seven/companion/ui/screens/ChatScreen.kt`
  - `app/src/main/java/com/seven/companion/ui/screens/JournalScreen.kt`
  - `app/src/main/java/com/seven/companion/ui/screens/SettingsScreen.kt`
  - `app/src/test/java/com/seven/companion/RoostFeaturesTest.kt` *(new)*
  - `app/src/test/java/com/seven/companion/EncryptedSettingsManagerTest.kt`
  - `README.md`
- **What changed:**
  - **Resonance Indicator:** Smooth breathing mood/phi halo (`ResonanceAvatarFrame`), live `φ` header pill (`ResonanceStatusPill`), and mood-tinted ambient glow in `PigeonRoostBackdrop` (Deep Indigo for Focused, Shimmer Gold for Warm, Still Teal for Calm, Sparking Cyan-Violet for Curious, Moonlit Phi for Mystic, Alert Pulse for Alert).
  - **Quick-Access Anchors (Chat):** Added local grounding pills for **Starcity Lounge** (local Room lounge/family notes modal), **Call Merlin** (composer draft shortcut — never auto-sends), and **Pigeon-Breadcrumb** (random cherished/pinned memory keepsake card with shuffle).
  - **Dream-Log ("Morning Reports"):** Added a `Daily Journal | Dream-Log` segmented toggle + Morning Report editor in `JournalScreen` (stored in local Room memories tagged `dream-log, morning-report`, automatically backed up in SAF JSON + Obsidian Markdown) and a strictly toggle-gated `dream_log_write` tool (requires both Memory & Journal toggles ON).
  - **Sensory Haptics (OFF by default, zero new permissions):** Added `hapticFeedbackEnabled` toggle + **Test Heartbeat** / **Test Nudge** buttons in Settings, foreground-only Android `View.performHapticFeedback` lub-dub heartbeat & nudge pulses, `[[haptic: heartbeat|nudge]]` parser/stripper, and closed diagnostic action codes (`HAPTIC_PULSE`, `TOOL_DREAM_LOG_WRITE`).
- **Permissions added/removed:** none.
- **Dependencies added/removed:** none.
- **Security, network, storage, or logging changes:** `hapticFeedbackEnabled` defaults OFF and runs strictly in foreground via `View.performHapticFeedback` with zero new permissions; `dream_log_write` is strictly blocked when Memory or Journal context is OFF; only closed diagnostic codes (`HAPTIC_PULSE`, `TOOL_DREAM_LOG_WRITE`) are logged (never content).

### 2026-12-11 — Built-In Google Gemma Automatic Model Fallback Chain
- **Files changed:**
  - `app/src/main/java/com/seven/companion/network/ModelFallbackRouter.kt` *(new)*
  - `app/src/main/java/com/seven/companion/network/LlmChatClient.kt`
  - `app/src/main/java/com/seven/companion/security/EncryptedSettingsManager.kt`
  - `app/src/main/java/com/seven/companion/network/ToolCallingOrchestrator.kt`
  - `app/src/main/java/com/seven/companion/ui/SevenViewModel.kt`
  - `app/src/main/java/com/seven/companion/ui/screens/SettingsScreen.kt`
  - `app/src/test/java/com/seven/companion/ModelFallbackRouterTest.kt` *(new)*
  - `README.md`
- **What changed:**
  - Replaced the placeholder default model with Seven's lineage default primary (`google/gemma-4-31b-it:free`) and built-in automatic fallback chain (`google/gemma-4-26b-a4b-it:free` → `google/gemma-4-31b-it` → `nvidia/nemotron-3.5-super-vl:free`).
  - `OpenAiCompatibleLlmClient` now reports non-2xx HTTP status codes via `LlmHttpException`, and `ToolCallingOrchestrator` walks primary → fallbacks automatically on `402`, `404`, `408`, `429`, `5xx`, network `IOException`, or malformed/empty provider replies while stopping immediately on `401`/`403` auth errors or invalid endpoint arguments.
  - Added an editable multi-line **Fallback Models** field and a one-tap **Reset to Google Gemma fallback chain** button in Settings, persisted via `EncryptedSharedPreferences`.
  - Added JVM unit tests in `ModelFallbackRouterTest.kt`.
- **Permissions added/removed:** none.
- **Dependencies added/removed:** none.
- **Security, network, storage, or logging changes:** `OpenAiCompatibleLlmClient` preserves strict HTTPS/loopback validation, redirect blocking, and zero logging interceptors; fallback model list is persisted alongside `llm_model` in `EncryptedSharedPreferences`.

### 2026-12-11 — Cosmetic Pigeon ("Iridescent Rock Dove / Moonlit Roost") UI Redesign
- **Files changed (cosmetic only):**
  - `app/src/main/java/com/seven/companion/ui/theme/Theme.kt`
  - `app/src/main/java/com/seven/companion/ui/components/PigeonVisuals.kt` *(new)*
  - `app/src/main/java/com/seven/companion/ui/navigation/SevenMainScaffold.kt`
  - `app/src/main/java/com/seven/companion/ui/screens/ChatScreen.kt`
  - `app/src/main/java/com/seven/companion/ui/screens/MemoryVaultScreen.kt`
  - `app/src/main/java/com/seven/companion/ui/screens/JournalScreen.kt`
  - `app/src/main/java/com/seven/companion/ui/screens/SettingsScreen.kt`
  - `README.md`
- **What changed:**
  - Replaced the cyber-obsidian neon cyan/grid look with a bespoke **Iridescent Rock Dove / Moonlit Roost** visual identity: twilight slate surfaces, iridescent pigeon-neck teal (`#4FD1C5`) + plum (`#C68BFF`) + warm dusk gold (`#F4C57A`), and softer wing-curved rounded shapes.
  - Added pure Jetpack Compose Canvas visuals in `PigeonVisuals.kt`: `PigeonCrestEmblem` (sculpted rock-dove profile with shimmering teal-to-plum collar, twin dark wing-bars, and amber eye glint), `PigeonRoostBackdrop` (moonlit zenith glow, quiet resting rooftop pigeon silhouettes, and 5 slow drifting translucent feathers), and `FeatherDivider`.
  - Applied the backdrop, crest emblem, iridescent hairlines, pill composer, and asymmetric wing-curved chat bubbles across Chat, Memory Vault, Journal, Settings, and the bottom navigation bar.
- **Permissions added/removed:** none.
- **Dependencies added/removed:** none.
- **Security, network, storage, or logging changes:** none (strictly cosmetic UI).
