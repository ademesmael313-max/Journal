# Native market charts setup

Ledgerline renders its own close-price line chart; it no longer embeds TradingView. Charts use the authenticated `marketSeries` Firebase callable in `us-central1`. It requests Twelve Data time-series data on the server, using a secret stored in Firebase, not in the Android app. GBP/USD and USD/CAD use Twelve Data forex data; BTC/USDT requests Binance spot. This is not an MT5/FundingPips feed and prices, hours and instruments can differ. Data may be delayed, subject to plan restrictions, or unavailable. It is not suitable as an execution price.

## Required setup

1. Verify Twelve Data's symbols, exchange coverage, rate limits, data delay, terms and redistribution rights for your intended audience and plan. The three supported feeds have not been tested against a live account in this repository.
2. Configure Firebase Authentication, Firestore and `app/google-services.json`. A signed-in account and a Firebase project with Cloud Functions and billing enabled are required.
3. In a trusted local terminal, run `firebase functions:secrets:set TWELVEDATA_API_KEY` and follow the interactive prompt. Never put API keys in source code, the Android app, or chat.
4. Install dependencies in `functions` and deploy the function to the same project with `firebase deploy --only functions:marketSeries`. The function uses the existing Firebase configuration and Node runtime.
5. Test every configured symbol and interval on an Android device. The server checks the response symbol, requested interval, UTC timezone and (for BTC/USDT) exchange before displaying a price. Errors and unentitled feeds appear as unavailable rather than sample prices.

GER40 is deliberately disabled until the exact Twelve Data instrument (index versus CFD, exchange and entitlement) is confirmed and explicitly allowlisted on the server and client. Do not substitute a DAX ETF or a different instrument silently. Verify the selected feed against the user's broker. This change doesn't provide that fourth chart yet.

The app requests up to 80 closes and refreshes approximately once a minute **only while the charts screen is resumed**; it is not tick streaming. The screen shows the last candle and fetch times in UTC and clears a chart on an error. The server enforces a per-user hourly request limit, but it is not comprehensive abuse or billing protection. Before public deployment, enable and enforce Firebase App Check, configure provider-side quotas and billing alerts, and test abuse from multiple accounts. Provider data terms and Firebase operational logs apply. No journal data is sent to Twelve Data; Firebase identifies authenticated callers, and the server stores a per-user request counter for rate limiting.

Run `node --test functions/market.test.js` for request/response contract tests. Android builds, device rendering, Firebase deployment and live provider connectivity have not been verified in this sandbox.
