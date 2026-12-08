# DeutschNivo native Android preview

Isolated engineering preview. Java Android Activity and platform Views, not a TWA, browser, WebView, or remote web page. No Internet permission, no credentials, no production account or database writes. Original approved icon and existing six shared JSON vocabulary files are bundled at build time. The preview has native dashboard, card reveal, search, German device TTS, and local practice progress. The offline catalog is not the full live Supabase catalog. No production feature parity, no sync, no account deletion or AI coach yet.

The preview package `com.bilgepanter.deutschnivo.nativepreview` is deliberately separate from the Play package. Never submit its APK to Play. Existing closed-track release and user data remain unchanged. After parity and safety, the replacement must use the existing Play package and upload signing configuration, a new version code, and pass native tests, auth/sync/account-deletion/privacy and device checks. Do not copy web tokens or bypass the old origin's Safe Browsing warning. Official Google login must use native Credential Manager or validated system-browser PKCE flow. Keep the old site security review independent.

Build: `gradle -p native-android-preview :app:assembleDebug :app:lintDebug` with JDK 17, Gradle 8.13 and SDK 36. APK is a separate preview only. No signing secrets required.
