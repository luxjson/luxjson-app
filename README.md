# luxjson Android

Native Android application for **luxjson**, implemented in Kotlin and Jetpack Compose.

## Build

Requirements: Android SDK Platform 37, JDK 17, and an internet connection for the first Gradle dependency download.

Windows:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease
```

macOS / Linux:

```bash
./gradlew testDebugUnitTest assembleDebug assembleRelease
```

The Debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

The bootstrap launcher downloads the pinned Gradle 9.6.0 distribution from the official Gradle host and verifies its SHA-256 checksum before running it. A local Gradle 9.6.0 installation can also be used directly.

## Architecture

- Kotlin + Jetpack Compose UI, with screen-level state held in a ViewModel.
- Repository-based API and GitHub data access using OkHttp and bounded request timeouts.
- DataStore for theme, language, density, navigation, animation, and GitHub profile preferences.
- AES-GCM session encryption using a non-exportable Android Keystore key. Session backup is excluded.
- HTTPS-only API access to `https://api.luxjson.is-a.dev/api`.

## Visual design

The native implementation reuses the existing brand font, app icon, six language dictionaries, and the original light/dark color tokens. The UI keeps the same rounded cards, large headings, accent colors, and selectable classic/floating bottom navigation.

## Diagnostics

Debug builds expose a Debug mode item in Settings. It displays package/build/network diagnostics. Native crashes before Compose starts are captured by Android system logs; they are not hidden behind an in-app splash timeout.

## Migration notes

The original Expo source is retained in this branch as a visual and behavior reference during parity verification. The Android app module is the native build target; no Expo or React Native runtime is required to compile or launch it.
