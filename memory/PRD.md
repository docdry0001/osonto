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
   exercises the same backend in the Emergent preview — useful for QA and
   live demonstrations without booting an emulator.

## Features (Android)
- Home grid with modules: OSINT, Network, Local, Modules Manager, History, Settings
- OSINT screen: target input → 4-step stepper (Plan/Collect/Extract/Report) → structured report
  - Sections: Executive Summary, Possible Profiles, Public Mentions, Correlated Data, Confidence Level, Sources
  - Confidence chips: Verified / Likely / Unverified
  - Copy-as-Markdown export
  - Open profile/source URLs in the browser
- History screen: list of past scans from backend, tap to re-open, swipe delete
- Settings screen: runtime backend URL override (DataStore persisted)
- Offline fallback: `LocalOsintAgent` returns heuristic results if the backend is unreachable

## Backend APIs
- `POST /api/osint/scan` → runs Plan → Collect → Extract → Correlate → Report with Claude Sonnet 4.5 (emergentintegrations)
- `POST /api/osint/classify` → quickly classify a target (username/email/domain/name)
- `GET  /api/osint/history` → recent scans
- `GET  /api/osint/scan/{id}` → full scan
- `GET  /api/osint/export/{id}` → markdown report
- `DELETE /api/osint/scan/{id}` → remove from history

## Integration
- **Model**: `anthropic / claude-sonnet-4-5-20250929`
- **Key**: `EMERGENT_LLM_KEY` in `/app/backend/.env` (universal key, never shipped in the APK)

## Build instructions
See `/app/android-project/README.md` for full APK build steps (Android Studio or `./gradlew assembleDebug`).

## Smart business enhancement
- **History + shareable Markdown report** turns single scans into a repeatable intelligence workflow — each scan becomes a durable artefact the analyst can copy into Jira/Confluence/chat, boosting per-user engagement and retention.

## Known limitations
- `Network` and `Local` modules are architectural placeholders.
- `gradle/wrapper/gradle-wrapper.jar` is not committed; generated with `gradle wrapper` once (documented).
- Expo ESLint config doesn't parse TS syntax; Metro bundles TS correctly (non-blocking).
