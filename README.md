# Ledgerline

A Kotlin / Jetpack Compose Android trading journal with Google sign-in and Cloud Firestore storage. Track entry, exit, position size, fees, risk, strategies, emotions, mistakes and execution, then review P&L and discipline insights.

## Open in Android Studio

1. Install a recent Android Studio, JDK 17 and the Android SDK 35. Open this repository as a project and sync Gradle.
2. Configure your own Firebase project as described in [firebase-setup.md](firebase-setup.md). This is required for Google sign-in and cloud storage.
3. Run the `app` configuration on an Android 8.0+ device, or choose **Build > Build APK(s)**. The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.
4. Alternatively run `./gradlew testDebugUnitTest assembleDebug` with JDK 17 and Android SDK installed.

An unconfigured build launches a setup screen and offers a local guest journal. Guest data stays on that device and is separate from Google accounts; it does not automatically sync or migrate. Guest data is excluded from Android backup and will be lost on uninstall or device loss, so export regularly. Firebase is not included and must be configured before sign-in works. Firestore offline persistence caches signed-in data, but synchronization and successful cloud writes require connectivity.

## GitHub Actions

The workflow builds and tests a debug APK and uploads it as `ledgerline-debug-apk`. Without configuration it builds the setup-screen version. To enable Firebase in CI, set repository secret `GOOGLE_SERVICES_JSON_BASE64` to the base64-encoded contents of your `app/google-services.json`. The APK is signed with the runner's debug key, so Google sign-in additionally requires the SHA-1 of that key registered in Firebase; for a stable distributable build, use your own persistent signing key and register its SHA-1. Never commit a private signing key.

## Notes

This app calculates simple P&L as price movement times quantity minus fees. Contract multipliers, currency conversion, taxes, leverage and partial fills are not accounted for. It is a journal, not financial advice. Review your Firebase security rules and billing before use.
