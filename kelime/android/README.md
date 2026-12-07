# DeutschNivo Android release readiness
The installable web app and Android wrapper use the same URL, Supabase Google OAuth and per-account progress. No separate database.
## Build and verification
1. Establish the final package ID and separately controlled origin (the GitHub Pages project path is not a root origin). The Android package ID is com.bilgepanter.deutschnivo; the web URL remains unchanged to preserve accounts. The origin must still be verified.
2. Install Android SDK 36, Java and Google's Bubblewrap CLI (official: https://github.com/GoogleChromeLabs/bubblewrap). Run bubblewrap init --manifest=https://mealigezik.github.io/deutschflow/kelime/manifest.webmanifest and confirm the package ID, icon, Android API level, and the final domain. Generate the keystore locally and protect credentials. Run bubblewrap build to generate the Android App Bundle. No keys belong in this repo.
3. Publish Digital Asset Links at https://FINAL_HOST/.well-known/assetlinks.json with the final package ID and Play App Signing SHA-256. A project URL alone cannot establish TWA origin verification. See https://developer.android.com/develop/ui/views/layout/webapps/trusted-web-activity
4. Verify Android OAuth redirect, offline/PWA cache, speech and mic permissions, recovery, isolation, translations, screen reader and device sizes.
5. Play Console account registration ($25 one-time as of 2026-12-05), identity verification, privacy policy and Data safety, account deletion and support contact. Secure in-app and web account deletion must be implemented and verified before store submission. New personal accounts generally require at least 12 continuous closed testers for 14 days. Confirm current rules in Play Console before submission.
6. Upload signed AAB to internal test, then closed test and production only after review. Do not claim Play publication until accepted.
This is a release configuration template, not a signed APK/AAB or published listing. No payments, credential generation or Play registration have been performed.

## Included Android project
The source Gradle project uses Google's official Android Browser Helper 2.8.0 and SDK 36. GitHub Actions builds a debug APK and unsigned release AAB for inspection. This is a browser-based shell using the existing web account, not a fully verified TWA until asset links are configured. Its package ID is com.bilgepanter.deutschnivo. The Android app must not be submitted without signing, origin verification, and the compliance steps above.
