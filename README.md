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


## Release signing and update compatibility

The Android application ID remains `com.luxjson`. Keeping the same application ID is not enough to update an existing installation: Android also requires the new APK to be signed by the same signing identity (or a valid signing-certificate lineage) as the installed app.

The previous Android app was built with EAS. Before publishing a native release, retrieve the existing **production Android keystore** from the same Expo project/profile and compare its certificate with the currently distributed APK:

1. From the project root, run `eas credentials --platform android`.
2. Select the Android platform and the `production` build profile.
3. Choose `credentials.json: Upload/Download credentials between EAS servers and your local json`, then `Download credentials from EAS to credentials.json`.
4. Keep the downloaded `credentials.json` and keystore outside Git. Never commit the keystore or its passwords.
5. Verify the certificate printed by `apksigner verify --print-certs path/to/current-release.apk` against the certificate from the downloaded keystore before using it to sign the native APK. After building, run `apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk` and compare again.

The native Gradle release build accepts these four values from environment variables, Gradle project properties, or the ignored root `local.properties` file:

```properties
LUXJSON_ANDROID_STORE_FILE=/absolute/path/to/the-production-keystore.jks
LUXJSON_ANDROID_STORE_PASSWORD=...
LUXJSON_ANDROID_KEY_ALIAS=...
LUXJSON_ANDROID_KEY_PASSWORD=...
```

All four values must be configured together. A partial configuration fails the Gradle configuration step. They can also be supplied as protected CI environment/secrets. The keystore file itself must be made available to the build runner through a secure mechanism; do not put it in the repository or in an ordinary build artifact.

When the signing values are absent, `assembleRelease` intentionally remains available for build verification, but Gradle warns that the resulting release APK is **unsigned and must not be distributed**. A green compilation check therefore does not prove that an installable, upgrade-compatible release has been produced.

## Contact form configuration

The native contact sheet uses the same EmailJS endpoint and template parameter names as the previous mobile app. Configure the public EmailJS values in the ignored root `local.properties` file (keep the existing `sdk.dir` entry):

```properties
EMAILJS_SERVICE_ID=your_service_id
EMAILJS_TEMPLATE_ID=your_template_id
EMAILJS_PUBLIC_KEY=your_public_key
PIX_KEY=your_optional_pix_key
```

Gradle also accepts `EXPO_PUBLIC_EMAILJS_SERVICE_ID`, `EXPO_PUBLIC_EMAILJS_TEMPLATE_ID`, and `EXPO_PUBLIC_EMAILJS_PUBLIC_KEY` as environment variables. The EmailJS values are compiled into Android `BuildConfig`; `PIX_KEY` is optional and enables the PIX copy action in Support. Do not commit `local.properties` or real configuration values. When EmailJS values are absent, the form displays a configuration error instead of pretending the message was sent.
