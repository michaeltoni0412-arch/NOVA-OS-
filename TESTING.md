# Testing
## Automated
Run `bunx vitest run src/lib/nova.test.ts src/test/app-routing.test.tsx --maxWorkers=2`.
Rules cover no arbitrary two-window restriction, imported APK not reported installed, workspace/minimized isolation, and root route matching.
## Browser verification
Verify root render, notes input and export, calculator concrete arithmetic, launcher search, close/minimize/restore, workspace switching and mobile layout at 390x844; desktop at 1440x1000. Review console errors and screenshots. Record executed checks below after validation.
## Native boundary
GitHub Actions (`Build NOVA OS Android APK`, run 46466191084) passed all 5 JUnit unit tests (`NovaCoreTest`), compiled `NOVA-OS-debug.apk` (15.7 MB), and verified it with `apksigner verify` and `aapt2 dump badging`. Physical Samsung Galaxy Tab A9+ device testing has not been executed yet.

## Executed results
Five automated tests passed across three test files. Live Chromium at 1440x1000 and 390x844 passed calculator 7+5=12, note input and downloaded content verification, minimize/restore note preservation, close, workspace switching and launcher search. Mobile has no horizontal overflow. No browser page errors observed. Screenshots visually reviewed. Native tests not run.
