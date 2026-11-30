# Testing
## Automated
Run `bunx vitest run src/lib/nova.test.ts src/test/app-routing.test.tsx --maxWorkers=2`.
Rules cover no arbitrary two-window restriction, imported APK not reported installed, workspace/minimized isolation, and root route matching.
## Browser verification
Verify root render, notes input and export, calculator concrete arithmetic, launcher search, close/minimize/restore, workspace switching and mobile layout at 390x844; desktop at 1440x1000. Review console errors and screenshots. Record executed checks below after validation.
## Native boundary
No Android device, guest or APK tests executed. Do not infer native compatibility from browser tests.

## Executed results
Five automated tests passed across three test files. Live Chromium at 1440x1000 and 390x844 passed calculator 7+5=12, note input and downloaded content verification, minimize/restore note preservation, close, workspace switching and launcher search. Mobile has no horizontal overflow. No browser page errors observed. Screenshots visually reviewed. Native tests not run.
