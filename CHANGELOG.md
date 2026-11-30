# Changelog
## 0.2 — Native Android APK & GitHub Actions CI
- Added native Kotlin + Jetpack Compose Android project (`android/`) targeting Android 8.0+ (API 26–34) for Samsung Galaxy Tab A9+.
- Added persistent app-private Files & Notes, embedded Android WebView Browser, Calculator, live Hardware & AVF Compatibility Probe, Installed Android App Launcher, Workspace Console, and Settings.
- Added `.github/workflows/build-android-apk.yml` to run JUnit tests, compile & verify `NOVA-OS-debug.apk`, upload the artifact, and publish it to GitHub Release `latest-apk`.

## 0.1 — Web foundation
- Initial compatibility research with source references and explicit native blockers.
- Aurora desktop, app launcher, three workspaces and touch-friendly window controls.
- Session files, notes export, calculator, gallery, external browser, session terminal, settings and truthful session monitor.
- Explicit unavailable states for APK installation, Android guests and AI provider.
