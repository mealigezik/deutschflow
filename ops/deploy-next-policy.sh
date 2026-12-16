#!/usr/bin/env bash
set -Eeuo pipefail
umask 077
ROOT="$HOME/deutschnivo.bilgepanter.com"
BASE='https://deutschnivo.bilgepanter.com'
RAW='https://raw.githubusercontent.com/mealigezik/deutschflow/3afae51f341476637c57732cfae8a59830654f63'
[[ -d "$ROOT/kelime" && -f "$ROOT/kelime/privacy.html" && -f "$ROOT/kelime/delete-account.html" ]] || { echo 'Wrong hosting root; no files changed.' >&2; exit 1; }
for x in curl sha1sum wc mktemp cmp cp mv mkdir; do command -v "$x" >/dev/null || { echo "Missing tool: $x" >&2; exit 1; }; done
WORK=$(mktemp -d "$HOME/.dn-next-policy.XXXXXXXX")
mkdir "$WORK/new" "$WORK/old"
paths=(privacy.html delete-account.html kelime/privacy.html kelime/delete-account.html android/oauth/callback/index.html)
changed=()
rollback() {
  rc=$?
  if (( rc != 0 )); then
    echo 'Verification failed. Restoring replaced website documents.' >&2
    for p in "${changed[@]}"; do
      if [[ -f "$WORK/old/$p" ]]; then cp -p -- "$WORK/old/$p" "$ROOT/$p"; else rm -f -- "$ROOT/$p"; fi
    done
  fi
  echo "Local deployment record: $WORK"
  exit "$rc"
}
trap rollback EXIT
fetch() {
  local src=$1 dest=$2 expected=$3 actual size
  curl -fSsL --proto '=https' --connect-timeout 12 --max-time 60 "$RAW/$src" -o "$dest"
  size=$(wc -c < "$dest" | tr -d '[:space:]')
  actual=$({ printf 'blob %s\0' "$size"; cat "$dest"; } | sha1sum | cut -d ' ' -f1)
  [[ "$actual" == "$expected" ]] || { echo "Git blob verification failed: $src" >&2; exit 1; }
  echo "VERIFIED: $src"
}
fetch kelime/privacy.html "$WORK/new/privacy.html" 984f16f4cebb7d1458d569e8033eaf1a0b634d67
fetch kelime/delete-account.html "$WORK/new/delete-account.html" c114a61d544668d55b3c5cd11e98e20add8da660
fetch ops/staging/android/oauth/callback/index.html "$WORK/new/callback.html" 3fa2341d9ea9cd4bf3ab6fcb3bd2aaadcf700734
for p in "${paths[@]}"; do
  [[ ! -L "$ROOT/$p" && ! -d "$ROOT/$p" ]] || { echo "Unexpected destination: $p" >&2; exit 1; }
  mkdir -p "$WORK/old/$(dirname "$p")"
  if [[ -f "$ROOT/$p" ]]; then cp -p -- "$ROOT/$p" "$WORK/old/$p"; fi
done
mkdir -p "$ROOT/android/oauth/callback"
for p in "${paths[@]}"; do
  case "$p" in
    *privacy.html) src="$WORK/new/privacy.html";;
    *delete-account.html) src="$WORK/new/delete-account.html";;
    *) src="$WORK/new/callback.html";;
  esac
  tmp=$(mktemp "$(dirname "$ROOT/$p")/.dn-document.XXXXXXXX")
  cat "$src" > "$tmp"
  chmod 644 "$tmp"
  changed+=("$p")
  mv -f -- "$tmp" "$ROOT/$p"
  cmp -s "$src" "$ROOT/$p"
done
for p in "${paths[@]}"; do
  case "$p" in
    *privacy.html) src="$WORK/new/privacy.html"; url="$BASE/$p";;
    *delete-account.html) src="$WORK/new/delete-account.html"; url="$BASE/$p";;
    *) src="$WORK/new/callback.html"; url="$BASE/android/oauth/callback";;
  esac
  curl -fSsL --proto '=https' --connect-timeout 12 --max-time 60 "$url" -o "$WORK/live"
  cmp -s "$src" "$WORK/live" || { echo "Live file mismatch: $p" >&2; exit 1; }
  echo "LIVE VERIFIED: $p"
done
echo 'DEUTSCHNIVO 0.0.0.0.2 WEBSITE DOCUMENTS: SUCCESS'
