#!/usr/bin/env bash
# Run only on the developer's trusted computer. Never run this in public CI.
set -euo pipefail
umask 077
REPO='mealigezik/deutschflow'
ALIAS='deutschnivo-upload'
if [[ "$#" -ne 1 ]]; then
  printf '%s\n' "Usage: bash prepare-upload-key.sh /path/to/private-backup-directory" >&2
  exit 2
fi
DIR="$1"
for cmd in keytool gh base64; do command -v "$cmd" >/dev/null || { echo "Missing required tool: $cmd" >&2; exit 1; }; done
gh auth status --hostname github.com >/dev/null
# Refuse to replace any configured signing credential.
existing="$(gh secret list --repo "$REPO")"
if grep -q '^DEUTSCHFLOW_UPLOAD_' <<<"$existing"; then
  echo 'Signing secrets already exist. Stop and verify the existing upload key; no values were changed.' >&2
  exit 1
fi
if [[ ! -d "$DIR" ]]; then mkdir -p -- "$DIR"; fi
if command -v git >/dev/null && git -C "$DIR" rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  echo "Use a private backup directory outside any Git repository." >&2; exit 1
fi
KEY="$DIR/deutschnivo-upload.jks"
CERT="$DIR/deutschnivo-upload-cert.pem"
if [[ -e "$KEY" || -e "$CERT" ]]; then echo 'Existing key or certificate found; refusing overwrite.' >&2; exit 1; fi
echo 'This creates a new encrypted upload keystore on your computer and stores its protected credentials in the GitHub Actions secrets of mealigezik/deutschflow.'
echo 'Keep another encrypted backup and keep the password in your own password manager. Neither is printed or committed.'
read -r -p 'Continue? Type CREATE: ' confirm
[[ "$confirm" == CREATE ]] || { echo 'Cancelled.'; exit 0; }
read -r -s -p 'Enter a strong keystore password (at least 20 characters): ' pw; echo
read -r -s -p 'Confirm the password: ' pw2; echo
if [[ "$pw" != "$pw2" || "${#pw}" -lt 20 ]]; then echo 'Passwords differ or are too short.' >&2; exit 1; fi
unset pw2
export DEUTSCHFLOW_UPLOAD_STORE_PASSWORD="$pw"
export DEUTSCHFLOW_UPLOAD_KEY_PASSWORD="$pw"
trap 'unset pw pw2 DEUTSCHFLOW_UPLOAD_STORE_PASSWORD DEUTSCHFLOW_UPLOAD_KEY_PASSWORD' EXIT
keytool -genkeypair -storetype JKS -keystore "$KEY" -alias "$ALIAS" -keyalg RSA -keysize 3072 -validity 10000 \
  -dname 'CN=DeutschNivo Upload, O=Bilge Panter, C=DE' \
  -storepass:env DEUTSCHFLOW_UPLOAD_STORE_PASSWORD -keypass:env DEUTSCHFLOW_UPLOAD_KEY_PASSWORD
keytool -exportcert -rfc -keystore "$KEY" -alias "$ALIAS" -file "$CERT" -storepass:env DEUTSCHFLOW_UPLOAD_STORE_PASSWORD
# Values travel through standard input, not command-line arguments or logs.
base64 <"$KEY" | tr -d '\r\n' | gh secret set DEUTSCHFLOW_UPLOAD_KEYSTORE_B64 --repo "$REPO"
printf '%s' "$pw" | gh secret set DEUTSCHFLOW_UPLOAD_STORE_PASSWORD --repo "$REPO"
printf '%s' "$ALIAS" | gh secret set DEUTSCHFLOW_UPLOAD_KEY_ALIAS --repo "$REPO"
printf '%s' "$pw" | gh secret set DEUTSCHFLOW_UPLOAD_KEY_PASSWORD --repo "$REPO"
echo 'Protected upload credentials configured. Keep the encrypted keystore and certificate in your private backup.'
keytool -list -v -keystore "$KEY" -alias "$ALIAS" -storepass:env DEUTSCHFLOW_UPLOAD_STORE_PASSWORD | grep -E 'SHA256:|SHA-256:' || true
# Build is a separate deliberate action; the certificate above is the upload cert, NOT the Google Play signing cert.
read -r -p 'Start the signed Android release build now? Type BUILD: ' build
if [[ "$build" == BUILD ]]; then gh workflow run android-release.yml --repo "$REPO" --ref main; fi
