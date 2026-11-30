# NOVA OS architecture
## Scope
This repository delivers a web desktop, not an Android OS or APK. Android remains untouched. No guest runtime, APK installation, cloud storage or AI provider is claimed.
## Compatibility research
Galaxy Tab A9+ has Snapdragon 695 and 4/8 GB RAM variants, with 64/128 GB storage. Android and firmware must be confirmed on the user's actual device. Source: https://www.androidcentral.com/tablets/samsung-galaxy-a9-plus-arrives-in-us
AVF availability is not guaranteed by CPU virtualization support. Official AVF getting-started devices do not include Tab A9+; enabling it by reflashing is outside the safety constraints. Source: https://android.googlesource.com/platform/packages/modules/Virtualization/+/HEAD/docs/getting_started.md
No claim about current Samsung firmware support is made without probing the actual tablet.
## Native feasibility
A later native implementation requires Android Studio/Gradle, Kotlin, an Android device test environment and a verified guest backend. AVF is primarily a secure execution framework, not a drop-in arbitrary Android application cloning engine. User-mode QEMU avoids root but full Android CPU emulation may be impractically slow. Android containers require privileged kernel capabilities not available to ordinary unrooted apps. A remote Android guest service is a viable alternative, but needs an external host, consent to costs, secure transport and a verified per-instance isolation model. Roblox compatibility is unverified and may be limited by graphics and integrity checks.
## Web implementation
TanStack Start + React + semantic CSS tokens. A browser-safe app registry and immutable window-state operations drive the desktop. Each app mounts in its own window. File imports use browser File objects only for the current session; exported notes use a real downloadable Blob. Window focus, minimization, maximization, workspace selection and touch/pointer movement do not require server code. No private credentials or fake hardware measurements.
## Delivery boundary
No native sources, APK, Android guest or installed APK is delivered. Backend persistence and AI remain unavailable until separately implemented with Lovable Cloud. Never label an imported APK as installed.
