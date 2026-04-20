# Stryker Modern — Android OSINT Toolbox

A Stryker-inspired, modernized Android cybersecurity toolbox with a first-class
**OSINT agent** powered by **Claude Sonnet 4.5** (via the companion FastAPI
backend in this repo).

## Highlights

- **Kotlin + Jetpack Compose** — modern, reactive UI
- **MVVM + clean-layered architecture** (`ui / data / domain / osint / tools /
  utils`)
- **Repository abstraction**: plug a local dev server (127.0.0.1 / emulator
  10.0.2.2) **or** a remote backend URL — swap at runtime in the Settings
  screen
- **OSINT Agent pipeline**: Plan → Collect → Extract → Correlate → Report
  - Real backend probes public profile URLs
  - Structured report with Verified / Likely / Unverified confidence tags
  - Markdown export (tap "Copy MD" on the report header)
- **Network Tools**: HTTP probe (status / Server / Content-Type / latency),
  parallel TCP port scan over 24 common ports, TCP ping
- **Local Tools**: sandboxed shell that executes a whitelist of safe
  commands inside the app's private data directory, plus documented
  Alpine-on-PRoot install procedure for a full chroot (no root required)
- **Biometric lock** on the History screen (`androidx.biometric`) — can be
  toggled from Settings; falls open gracefully when no biometric is
  enrolled
- **History** of past scans with confidence chips
- **Offline fallback**: a local deterministic agent kicks in if the backend is
  unreachable so the UI never hangs
- **Dark, minimal theme** — no animation overhead

## Project layout

```
app/src/main/java/com/emergent/stryker/
├── MainActivity.kt
├── StrykerApp.kt               # Application subclass + ServiceLocator init
├── ui/
│   ├── theme/Theme.kt
│   ├── nav/StrykerNavHost.kt
│   ├── components/             # ConfidenceChip, AgentStepper
│   └── screens/                # HomeScreen, OsintScreen, HistoryScreen,
│                               # SettingsScreen, PlaceholderScreens
├── data/
│   ├── api/OsintApi.kt         # Retrofit interface
│   ├── api/ApiClientFactory.kt # OkHttp + kotlinx-serialization
│   ├── repository/OsintRepository.kt
│   ├── repository/ServiceLocator.kt
│   └── local/SettingsStore.kt  # DataStore preferences
├── domain/Models.kt            # DTOs + Confidence enum
├── osint/LocalOsintAgent.kt    # Offline fallback agent
└── tools/                      # Reserved for Network / Local modules
```

## Build the APK

### Prerequisites

- **Android Studio Ladybug (2024.2)** or newer
- **JDK 17** (bundled with Android Studio)
- **Android SDK** with platform-34 (compileSdk = 34)
- Gradle 8.9 (auto-downloaded by the wrapper — you need to generate the
  wrapper jar once, see below)

### 1. Open in Android Studio

1. `File → Open…` and select the `android-project` directory.
2. Let Gradle sync. First sync downloads Compose BOM 2024.09, Retrofit 2.11,
   OkHttp 4.12, Navigation-Compose 2.8, kotlinx-serialization 1.7.

### 2. One-time: generate the Gradle wrapper jar

This repo ships the wrapper *properties* but not the platform-specific
`gradle-wrapper.jar` (binary). Generate it once:

```bash
cd android-project
gradle wrapper --gradle-version 8.9   # uses your local gradle
```

If you don't have a system `gradle`, install it (`brew install gradle`,
`sdk install gradle 8.9`, or via Android Studio's terminal which has it on
the PATH).

### 3. Build a debug APK

Via CLI:

```bash
cd android-project
./gradlew assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk
```

Via Android Studio: `Build → Build App Bundle(s) / APK(s) → Build APK(s)`.

### 4. Install on a device / emulator

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### 5. Release APK (signed)

1. `Build → Generate Signed Bundle / APK…`, choose **APK**.
2. Pick or create a keystore.
3. Choose `release`, enable `V1 + V2 + V3` signing.

## Point the app at your backend

The app ships with `BACKEND_URL = http://10.0.2.2:8001/` (Android emulator
loopback to host machine). You can override it three ways:

1. **Settings screen** (runtime, persisted via DataStore) — recommended.
2. **Gradle property** at build time:
   ```bash
   ./gradlew assembleDebug -PbackendUrl=https://api.example.com/
   ```
3. **Edit `app/build.gradle.kts`** → `buildConfigField("BACKEND_URL", …)`.

The backend (this repo's `/backend`) must be reachable at that URL and
expose the endpoints documented in `backend/server.py`:

- `POST /api/osint/scan`
- `GET  /api/osint/history`
- `GET  /api/osint/scan/{id}`
- `GET  /api/osint/export/{id}`
- `DELETE /api/osint/scan/{id}`

## Security notes

- **No API keys in the APK.** Claude keys live only in the backend's
  `.env` (`EMERGENT_LLM_KEY`). The Android app talks to your backend —
  never directly to a model vendor.
- `android:networkSecurityConfig` allows cleartext only for
  `127.0.0.1`, `localhost`, and `10.0.2.2`. Production traffic must be
  HTTPS.
- Logs go through `HttpLoggingInterceptor.Level.BASIC` in debug and are
  disabled in release.

## Known gaps (deliberately scoped as placeholders)

- Full **Alpine chroot** via PRoot requires shipping a rootfs (~30 MB); the
  Local Tools screen shows the documented install procedure that the user
  follows once on device. The sandboxed shell (inside the app's private
  data dir) is fully functional out of the box.
- No cloud sync of history — data stays local (MongoDB on the backend you
  control).

## License

Educational / research. Don't use against targets you don't own or have
explicit permission to test.
