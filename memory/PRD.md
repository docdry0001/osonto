# Stryker Modern — PRD

## Summary
A Stryker-inspired Android cybersecurity toolbox with a first-class **OSINT
agent** powered by **Claude Sonnet 4.5**. Delivered as:

1. A **native Android project** (Kotlin + Jetpack Compose + Gradle KTS) in
   `/app/android-project/`, openable in Android Studio and buildable into an
   APK via `./gradlew assembleDebug`.
2. A **FastAPI backend** (`/app/backend/`) exposing the OSINT agent pipeline,
   consumed by the Android app via Retrofit/OkHttp.
3. A lightweight **Expo demo client** (`/app/frontend/app/index.tsx`) that
   exercises the same backend in the Emergent preview.

## Features (Android)

### Home / navigation
- Module grid: OSINT, Network, Local, Modules Manager, History, Settings

### OSINT module
- Target input (username / email / domain / name), classified automatically
- Agent stepper (Plan → Collect → Extract → Report)
- Structured report with sections: Executive Summary, Possible Profiles,
  Public Mentions, Correlated Data, Confidence Level, Sources
- Confidence chips: Verified / Likely / Unverified
- Copy-as-Markdown export
- Tap profile/source to open in browser

### Network Tools (new)
- HTTP probe: status, final URL after redirects, Server / Content-Type /
  Content-Length headers, latency
- TCP parallel port scan over 24 common ports (21–27017)
- TCP ping (reachability + latency)

### Local Tools (new)
- Sandboxed shell inside the app's private data dir (no root)
- Whitelist of safe commands (pwd, ls, id, uname, env, ip addr, ping, etc.)
- Per-command exit code / stdout / stderr / duration displayed
- Documented Alpine chroot install procedure (PRoot + minirootfs) for a
  full Linux environment when the user wants it

### History
- Past scans from backend with confidence chips
- Tap to re-open detail, swipe-style delete
- **Biometric lock** (new): optional fingerprint / device-credential gate
  (`androidx.biometric`), toggled from Settings, graceful fallback when no
  biometric is enrolled

### Settings
- Backend URL override (DataStore persisted)
- Biometric-lock toggle with availability indicator

## Backend APIs
- `POST /api/osint/scan` — Plan → Collect → Extract → Correlate → Report
  via Claude Sonnet 4.5 (emergentintegrations)
- `POST /api/osint/classify` — quick kind detection
- `GET  /api/osint/history` — recent scans
- `GET  /api/osint/scan/{id}` — full scan
- `GET  /api/osint/export/{id}` — markdown report
- `DELETE /api/osint/scan/{id}` — remove from history

## Integration
- **Model**: `anthropic / claude-sonnet-4-5-20250929`
- **Key**: `EMERGENT_LLM_KEY` in `/app/backend/.env` (never shipped in APK)

## Build instructions
See `/app/android-project/README.md` for full APK build steps.

## Business enhancement
History + Markdown export + biometric lock turn single scans into a durable
intelligence workflow that users can safely share (or keep private) —
boosting retention and trust for security professionals.

## Dependencies added in this iteration
- `androidx.biometric:biometric:1.2.0-alpha05`
- `androidx.fragment:fragment-ktx:1.8.4` (required by BiometricPrompt)
- New permissions: `USE_BIOMETRIC`, `USE_FINGERPRINT`
- `MainActivity` now extends `FragmentActivity` (required for BiometricPrompt)
