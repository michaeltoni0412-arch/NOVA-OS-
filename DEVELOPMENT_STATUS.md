# Development status
Current milestone: verified native Android APK compiled and signed via GitHub Actions (`NOVA-OS-debug.apk`), alongside the web desktop preview.

Phase 1: Compatibility research and web/native architecture boundaries documented. Device-specific firmware verification blocked by lack of tablet access.
Phases 2–7 (Native Android): Implemented in `android/` (Kotlin + Jetpack Compose, minSdk 26 / targetSdk 34) with floating windows, workspaces, persistent app-private Files & Notes, embedded WebView browser, Calculator, live Hardware & AVF Compatibility Probe, real installed Android app launcher, and Console. Built and verified via `.github/workflows/build-android-apk.yml` (`gradle testDebugUnitTest`, `gradle assembleDebug`, `apksigner verify`, `aapt2 dump badging`).
Remaining open items: physical Samsung Galaxy Tab A9+ installation/UI validation, and genuine isolated guest OS execution (which requires firmware-exposed AVF or a separately consented remote Android host).

Next task: install `NOVA-OS-debug.apk` on the Galaxy Tab A9+ and check the live System & AVF Probe output on real hardware.
