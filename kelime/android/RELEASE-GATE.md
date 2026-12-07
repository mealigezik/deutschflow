# DeutschFlow Google Play release gate | 2026-12-07

## Status
- Registration fee paid, trader status approved, identity verified (developer's Google email dated 7 December 2026).
- Phone verification deferred by developer. Check remaining console tasks once phone is verified.
- Package: com.bilgepanter.deutschflow; Android version 1.0.0, version code 1, target API 36. Prior test workflow passed: https://github.com/mealigezik/deutschflow/actions/runs/47509881372 .
- Public privacy notice source: https://mealigezik.github.io/deutschflow/kelime/privacy.html
- Account deletion page: https://mealigezik.github.io/deutschflow/kelime/delete-account.html
- Support contact: bilgepanter@gmail.com
- No production submission or monetization enabled as of this review.

## Data safety worksheet (verify final binary and providers before submission)
| Data | Current use | Required? | Handling |
| --- | --- | --- | --- |
| Email, Google account identifier/profile | Account management, optional login | Optional to install/use as guest | Google and Supabase; linked to account |
| Learning profile, personal cards/edits, review and practice results | App functionality, sync and personalization | Optional account sync | Supabase, EU West region; linked to account |
| Audio recordings | User-initiated practice | Optional | Local browser session; speech recognition separately may use external provider; verify actual transmitted data before declaring |
| IP, device/browser information, authentication/security logs | Hosting, security, diagnostics | Infrastructure-dependent | Confirm provider logs/retention/transfer details |
| Purchases/advertising ID | No app-level paid feature or advertising SDK in reviewed version | Not implemented | Reassess whenever ads/billing added |
- All seven public data tables have RLS enabled. Auth user FKs cascade. Legacy private migration transfer data has no FK; pending migration addresses removal at the time of explicit account deletion. Do not claim a real end-to-end account deletion test has passed until it has.
- External deletion request pathway: self-service account deletion or support email for users who cannot sign in.
- TLS URLs used for hosted app and auth/database. Confirm final traffic and provider data-sharing exemptions in Play Console. Do not blindly choose "no sharing" or "no collection."
- Verify operator details, lawful bases, backup/log retention, international transfers and appropriate privacy authority with developer; privacy notice must be reviewed before production.
- App access: check guest access for reviewer; provide safe test account/instructions if any feature needs login. Never provide developer account or real-user credentials.
- No ads declaration only if final version truly contains no ads. Content rating and target audience questionnaires must be completed from final content.

## Closed testing
For new personal developer accounts, Google requires at least 12 real testers continuously opted in for at least 14 days before applying for production access. Target 15-20 volunteers for resilience. Record actual feedback, not fabricated participation.
Test cases: Google sign-in/out, account isolation, offline and resync, 15 language options and translations, two example sentences, exercise modules, text-to-speech and microphone permissions, navigation on small screens, privacy and account deletion with a disposable test account. Log Android version, device, reproduction steps and result. Fix issues and retest.
Official: https://support.google.com/googleplay/android-developer/answer/14151465

## Monetization rollout (no ad activation yet)
1. First release: free; no ad interruptions. Confirm no Play Console paid-app price, preserving free install.
2. Create AdMob app record as unpublished if developer account access permits. Do not add a fabricated publisher ID.
3. Link a verified developer website and publish the exact app-ads.txt line provided by AdMob at its host root, then link the published store record. App readiness approval is required for full ad serving.
4. Integration choice: current Android wrapper uses Trusted Web Activity; a native mobile ads SDK is not automatically usable inside its web content. Evaluate native ad-host UI or a policy-compliant web monetization route. Use test ads only during development. Verify EU/UK/Swiss consent using applicable Google consent requirements before serving ads. Update privacy notice and Data safety first.
5. Premium: free install plus optional in-app subscription or one-time paid unlock through a compliant billing flow. Server-side purchase validation and entitlement tied to account; no client-only flags; verify TWA billing architecture. Do not collect student IDs until purpose, verification and minimal retention are defined.
6. No forced ad during every vocabulary review; prefer opt-in or natural breaks. Monitor retention before broad rollout.
Official: https://support.google.com/admob/answer/10564477 ; https://support.google.com/admob/answer/14538460

## Remaining gates
- Verify phone; create Play Console app.
- Secure upload key and four GitHub Actions secrets; never check key or passwords into Git. Build and verify signed AAB. Actual Play app signing certificate needed for origin-root Digital Asset Links; resolve Safe Browsing warning if still present.
- Inspect generated store graphics workflow results; only use genuine app screenshots without private data.
- Approve final privacy notice and perform dedicated-account deletion test, including legacy transfer.
- Complete store listing, content rating, app access, Data safety, test track, real tester feedback and production application.
