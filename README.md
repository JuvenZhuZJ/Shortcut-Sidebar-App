# Shortcut Sidebar

A lightweight, **privacy-first**, offline Android edge sidebar app built natively in Kotlin for Pixel (Pixel 10a / Android 14–16+) and Android 8.0+ devices.

## Privacy & Safety Guarantees
- **Zero `INTERNET` permission:** Android enforces at the OS level that this app cannot send or receive any network data.
- **Zero analytics, ads, or third-party SDKs.**
- **Local-only storage:** All settings live in on-device Jetpack DataStore with `android:allowBackup="false"`.
- **Hardened opt-in Accessibility:** Optional system actions (Back, Home, Recents, Lock Screen, Screenshot, Notifications) use an Accessibility Service with `android:canRetrieveWindowContent="false"`, so Android prevents it from ever inspecting screen text or passwords.

## Features
- **3 Sidebar Layouts** (configurable per edge):
  - **Grid Side Panel** (2–4 columns, optional Recent Apps header, inline folder expansion)
  - **Slim Floating Dock** (minimal single-column vertical strip)
  - **Radial / Pie Menu** (one-motion swipe → drag → release, or tap-to-select)
- **Single or Dual Edges:** Independently configure Left and/or Right edges (vertical position, height capped at 196dp for Pixel Back-gesture exclusion, touch width, opacity, and Swipe / Tap / Both triggers).
- **Shortcuts:** Favorite Apps, Folders (with 2×2 mini-preview icons), Quick Toggles (Flashlight, Wi-Fi Panel, Bluetooth, Volume, Ring/Vibrate — no Accessibility needed), opt-in Recent Apps, and opt-in System Actions.
- **Stability & Visuals:** `specialUse` Foreground Service for modern Android reliability, auto-start on reboot, auto-hide in landscape, haptic feedback, and Material You Dynamic Color / Dark Glass / Custom Color themes.

## Build
```bash
./gradlew testDebugUnitTest assembleDebug assembleRelease
```

APKs are generated at:
- `app/build/outputs/apk/release/app-release.apk` (minified & resource-shrunk)
- `app/build/outputs/apk/debug/app-debug.apk`
