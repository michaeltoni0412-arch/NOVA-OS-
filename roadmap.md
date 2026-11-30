# NOVA OS roadmap
- [x] Research target-device compatibility and document feasible architecture.
- [x] Build and verify the supported web desktop, window manager and session applications.
- [x] Document native Android, guest execution, persistence and delivery blockers.
- [x] Build and verify native Kotlin/Compose Android APK (`android/`) via GitHub Actions (`.github/workflows/build-android-apk.yml`), published to GitHub Release `latest-apk`.
- [ ] On-device verification on physical Samsung Galaxy Tab A9+ — requires user to install and test `NOVA-OS-debug.apk` on the tablet.
- [ ] Genuine isolated guest Android OS VM — blocked on unrooted devices without firmware-exposed AVF or a separately consented external remote Android host.
