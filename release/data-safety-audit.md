# DeutschNivo release data safety worksheet
Status: source and read-only database audit, 7 December 2026. **Draft; not a submitted Play Console declaration.**

## Verified source behavior
- Guest learning functions do not require a Google account. Account functions use Supabase Auth and Google OAuth PKCE (openid, email, profile). Aggregate metadata-key audit confirms account IDs, email, full/display name and profile image URL where present; no individual values inspected.
- Supabase cloud: personal vocabulary, edits, reviews and practice outcomes; language, level, goal and optional university/program. Seven relevant tables have RLS enabled and account-bound policies. Do not equate this static audit with a real two-account isolation test.
- No ads, purchases, advertising ID integration, analytics SDK, location, contacts, calendar access or financial data in reviewed web source. Audit final Android dependencies/merged manifest before attesting.
- Local recording (MediaRecorder) creates a temporary blob URL for in-device playback. No upload of recording in the reviewed source. Separate optional Web Speech recognition may use browser/device provider remote processing; only success/evidence metadata is persisted in Supabase, not raw audio/transcript by this app. Prominent pre-microphone text explains this. Provider data retention and actual Android browser behavior must be checked before declaring ephemeral processing or exempt sharing.
- Study reports are locally exported/copied on user instruction; no automatic sending or chat data integration.
- HTTPS Supabase endpoint and configured HTTPS page origin. Actual live page access and Android TWA verification pending.
- Active deletion Edge Function requires JWT, confirmed own email, recent sign-in, session revocation and account deletion. Account FKs use ON DELETE CASCADE. Read-only audit found a legacy transferred-data copy retained in a private table. Prepared separate trigger migration; existing data remains unchanged. Test a new disposable account, including matching synthetic migration data and cross-account isolation, before applying or declaring complete.

## Proposed Data Safety categories (verify final app / provider data flow)
| Category | Collection | Purpose | Final declaration |
| --- | --- | --- | --- |
| Name, email, user IDs | Optional on sign-in; non-ephemeral | Account management, app functionality, security as applicable | Confirm exact Google/Supabase data categories |
| Personal learning profile | Optional for cloud account | Functionality and personalization | Other personal info if identifiable |
| App interactions and user-generated content | Optional cloud sync | Functionality and personalization | Declare reviews, scores, cards, edits and profile; local-only fields excluded |
| Voice or sound recordings | Local recorder not off-device; separate speech-recognition may transmit to browser provider | Optional speaking practice | Verify provider transmission, sharing, and retention; do not mark ephemeral without evidence |
| Performance/diagnostics and device identifiers | Hosting/auth connection logs may exist | Security and operation | Confirm final Android/browser/hosting behavior; no unsupported blanket statement |

Service-provider processing is not automatically equivalent to reportable sharing. Check applicable terms and Google Play definitions; do not mark "no data collected" or "no data shared" without verifying every data flow in the final build.

## Play Console release blockers
- Live public privacy and deletion URL checks.
- Working dedicated reviewer account (never real-user Gmail credentials).
- Review actual final TWA/Android permissions and data handling.
- Developer confirms official declarations; submit truthful selections only.
- Perform dedicated real account deletion and isolation test. Do not delete existing real account data during QA.

Official source: https://support.google.com/googleplay/android-developer/answer/10787469
