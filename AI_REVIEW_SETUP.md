# Weekly AI review setup

The review is an optional Firebase callable function (`us-central1`) using the Gemini API. It is **not deployed or configured** by this repository. Google Cloud/Firebase billing, model access, Firebase Authentication and Firestore are required and may incur charges. The Android app needs its own configured `app/google-services.json`; signed-out/local journals cannot call the service. No API key should ever be committed, placed in the Android app, or shared in chat.

## Deploy in your own project

1. Install Firebase CLI locally, sign in through its normal browser flow, and select your Firebase project. Configure authentication and Firestore and deploy the app's existing `firestore.rules` as appropriate.
2. Enable the Gemini API for that project and review pricing and provider data-handling terms. Confirm the `gemini-2.5-flash` model is available in your project/region. The function currently uses this model.
3. In a trusted local terminal, run `firebase functions:secrets:set GEMINI_API_KEY` and follow the interactive prompt. This stores the provider key as a Firebase/Google Cloud secret rather than in source code. Do not paste it into chat or documentation.
4. Run `npm install` in `functions`, then `firebase deploy --only functions:weeklyReview` from the repository root. Deploy against the **same Firebase project** as the Android app. Confirm Node 20 is supported by your Firebase project/runtime; update the runtime if required.
5. Build and run the app on a signed-in Android device. In Insights, preview a week with closed trades, check the exact fields, then explicitly select **Send data and generate**. Test cancellation, no trades, missing permission, network errors and rate limits.

## Privacy and operating limits

The preview sends the seven-day local-date range, account currency, closed/win/loss/flat counts, net realized P&L rounded to two decimals, and count of trades marked as following plan. It does **not** send trade IDs, symbols, individual trades, notes, screenshots, strategies, or personal identity to the model provider. Firebase Authentication identifies the caller to the function. The function stores only the Firebase UID, UTC date and request count in the server-only `_aiReviewLimits` Firestore collection to enforce a limit of three requests per authenticated user per UTC day; failed provider calls also count. The app keeps the AI output only in the current screen's memory. Platform logs and Google's data-retention policies may apply independently; check the provider terms and configure retention to suit your jurisdiction.

The per-user counter and instance cap are **not complete abuse or billing protection**: an attacker can create multiple accounts. Before a public launch, configure Firebase App Check with an appropriate Android provider, enforce it on this callable function, set API quotas and billing alerts, and test abuse scenarios. Authentication, preview, consent and security rules are not substitutes for provider-side rate limits. AI can be wrong and is not financial advice; never use the response as an execution signal.

Run backend validation tests with `node --test functions/validation.test.js`. Android/device, deployment, auth and live-provider tests have not been run in the sandbox.
