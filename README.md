# luxjson Android

Native Android application for **luxjson**, implemented in Kotlin and Jetpack Compose.

## Build

Requirements: Android SDK Platform 37.1, JDK 17, and an internet connection for the first Gradle dependency download.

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

Debug builds expose a Debug mode item in Settings. It displays recent package/build/network events, keeps a bounded redacted history in the app-private files directory, and can export or clear it. The uncaught-exception handler is installed before the first Activity and records fatal startup stack traces before handing control to Android's default crash handler. Release builds do not persist this diagnostic history; crashes are never swallowed or hidden behind a splash timeout.

## Migration notes

The original Expo source is retained in this branch as a visual and behavior reference during parity verification. The Android app module is the native build target; no Expo or React Native runtime is required to compile or launch it.

## Contact form configuration

The native contact sheet uses the same EmailJS endpoint and template parameter names as the previous mobile app. Configure the public EmailJS values in the ignored root `local.properties` file (keep the existing `sdk.dir` entry):

```properties
EMAILJS_SERVICE_ID=your_service_id
EMAILJS_TEMPLATE_ID=your_template_id
EMAILJS_PUBLIC_KEY=your_public_key
PIX_KEY=your_optional_pix_key
```

Gradle also accepts `EXPO_PUBLIC_EMAILJS_SERVICE_ID`, `EXPO_PUBLIC_EMAILJS_TEMPLATE_ID`, and `EXPO_PUBLIC_EMAILJS_PUBLIC_KEY` as environment variables. The EmailJS values are compiled into Android `BuildConfig`; `PIX_KEY` is optional and enables the PIX copy action in Support. Do not commit `local.properties` or real configuration values. When EmailJS values are absent, the form displays a configuration error instead of pretending the message was sent.
