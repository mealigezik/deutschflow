# DeutschNivo release verification (2026-12-07)
- Actual isolated pre-confirmed Google Play reviewer login, profile, study flow and logout verified on the live PWA; no other users' private data visible. No private credentials committed.
- Database RLS role test: the reviewer saw 820 shared cards and zero other personal records.
- Legacy transfer deletion migration: two synthetic confirmed users and matching legacy rows tested in a transaction; only the deleted synthetic user's legacy record removed, other synthetic user unaffected; entire test transaction rolled back. Production migration then installed; trigger enabled; direct execute privilege denied to anon and authenticated. No existing records deleted.
- End-to-end app/Edge Function account deletion using a separate disposable account remains outstanding; never delete the reviewer or an actual study account.
- Source: no advertising or AD_ID SDK use; Android manifest explicitly removes any transitive Google Play advertising identifier permission. Final signed Android package still requires manifest/real-device validation.
- Privacy notice includes optional pre-provisioned review sign-in, Google profile name/image when supplied and potential optional browser speech recognition transmission. Browser remote retention not proven; do not claim ephemeral processing.
- Google Play closed test must use authentic opt-in testers. Signing credentials absent; Android signed bundle not produced.
