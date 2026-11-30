# Configure Google sign-in and Firestore

1. Create a Firebase project at the Firebase console. Register an Android app with package name `com.ledgerline.journal`.
2. Add the SHA-1 fingerprint of the key used to sign your APK in the Firebase Android app settings. For a local debug key, run `./gradlew signingReport` and look for the debug SHA-1. Each build/signing key has a different fingerprint. Production releases need their release signing key (or Play App Signing key) registered as well.
3. In **Authentication > Sign-in method**, enable **Google** and choose a support email. Configure the OAuth consent screen if requested.
4. In **Firestore Database**, create a database and deploy the included `firestore.rules` in the Firebase console Rules tab. The rules restrict documents under `users/{uid}` to the matching signed-in user. Do not use open test-mode rules in production.
5. Download a fresh `google-services.json` after enabling Google sign-in and registering the fingerprint. Place it at `app/google-services.json` and sync/rebuild. The file must include the web OAuth client so the Google services plugin can generate `default_web_client_id`.
6. Install the new APK on a device with Google Play services. Choose a Google account. Firebase Authentication creates the user on first sign-in; journal documents are stored in your project's Cloud Firestore at `users/{uid}/trades/{id}` and profile at `users/{uid}/profile/main`.

`google-services.json` is intentionally ignored by Git. Firebase configuration identifies a project but isn't a substitute for authentication and rules. Firestore pricing, quotas and project management are your responsibility. Local device backups/caches may contain sensitive trade details; secure your device.
