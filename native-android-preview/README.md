# DeutschNivo native Android preview 0.4.1
Isolated Java Android application, platform Activity and native Android widgets. No WebView, TWA or browser wrapper.

- Application ID: com.bilgepanter.deutschnivo.nativepreview (separate from the Play app).
- Approved logo from the repository. Bundled 820 shared cards from Supabase as of 2026-12-08; no personal cards, accounts or credentials.
- First-launch native language, level, goal and guest/account-status onboarding; persistent settings, account screen and profile editing without erasing any existing device progress. 16 language choices (15 existing web languages plus German-only immersion), 14 existing offline translation packs, Turkish source, German explanations, complete 93-label native UI localization in all 16 languages, safe English fallback for any future unknown UI strings. No personal data collection, no false sign-in status.
- Five native learning screens, German TTS, searchable vocabulary, card reveal, four review ratings and durable device-local review schedule.
- Optional read-only HTTPS refresh of publicly shared vocabulary. Verified strict owner-null filter, publishable key only, paginated results, no redirects, validated atomic cache; failure preserves existing catalog.
- Local scheduler matches existing server FSRS-6 arithmetic (13 read-only reference comparisons). Personal card edits, account authentication, existing account progress sync, AI coach and full exam modules are not implemented here. No live account writes. No change to production web or Play package.
- Build: Gradle 8.13, Android SDK 36, Java 17. Local Python snapshot verification and isolated GitHub CI compile/lint and Android 13 smoke checks. Debug APK only; not suitable for Play publication.
