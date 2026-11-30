# NOVA OS
NOVA OS includes both a native Kotlin/Jetpack Compose Android desktop app (`android/`, built and verified into an installable APK by GitHub Actions) and a touch-friendly web desktop preview (`src/`).

## Native Android APK (Galaxy Tab A9+ / Android 8.0+)
Download the latest verified APK directly from GitHub Releases (`latest-apk` → `NOVA-OS-debug.apk`), or run the **Build NOVA OS Android APK** workflow in GitHub Actions.
- Runs as an ordinary unrooted Android app; your original Android installation is never modified.
- Includes floating draggable desktop windows, three workspaces, persistent app-private Files & Notes, embedded Android WebView Browser, Calculator, live Hardware & AVF Compatibility Probe, Installed Android App Launcher, and Workspace Console.
- Does **not** fake a second Android OS kernel or fake APK installation; hardware virtualization depends on device firmware and is probed live on the tablet.

## Run
Web preview: `bun install`, then `bun run dev`. Web tests: `bunx vitest run --maxWorkers=2`.
Android APK (with JDK 17 + Android SDK + Gradle 8.7): `cd android && gradle testDebugUnitTest assembleDebug`.

## Available
Desktop wallpaper, launcher search, three workspaces, movable/resizable desktop windows, touch-friendly maximize/minimize/close controls, independent note windows, notes export, browser File imports and exports, folder creation, file search and views, calculator, wallpaper gallery, external HTTPS browser links, limited session terminal, settings, notification dismissal and session-screen lock.

## Data
Files and notes exist only for this session. Refresh discards them. Export before closing. Lock is visual only, not a security boundary. No account or cloud provider is connected. Android APK imports are not installations.

See ARCHITECTURE.md, roadmap.md, KNOWN_ISSUES.md, TESTING.md and DEVELOPMENT_STATUS.md.
