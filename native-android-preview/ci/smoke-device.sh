#!/usr/bin/env bash
set -euo pipefail
export ANDROID_AVD_HOME="${RUNNER_TEMP}/native-avd"
export ANDROID_EMULATOR_HOME="${RUNNER_TEMP}/native-avd"
OUT="${RUNNER_TEMP}/native-smoke"
mkdir -p "$ANDROID_AVD_HOME" "$OUT"
sudo chmod a+rw /dev/kvm
avdmanager create avd --force --name DeutschNivoNativeApi33 --package 'system-images;android-33;google_apis;x86_64' --path "$ANDROID_AVD_HOME/DeutschNivoNativeApi33.avd" <<< no
"$ANDROID_HOME/emulator/emulator" -list-avds
"$ANDROID_HOME/emulator/emulator" -avd DeutschNivoNativeApi33 -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect > "$OUT/emulator.log" 2>&1 &
PID=$!
trap 'adb logcat -b crash -d > "$OUT/crashes.txt" || true; adb emu kill || true; kill "$PID" 2>/dev/null || true' EXIT
adb start-server
for i in $(seq 1 60); do
    if ! kill -0 "$PID" 2>/dev/null; then cat "$OUT/emulator.log"; exit 1; fi
    if adb devices | grep -Eq '^emulator-[0-9]+[[:space:]]+device$'; then break; fi
    sleep 5
done
adb devices | grep -Eq '^emulator-[0-9]+[[:space:]]+device$'
timeout 420 bash -c 'until [[ "$(adb shell getprop sys.boot_completed | tr -d "\r")" == 1 ]]; do sleep 5; done'
adb shell input keyevent 82
PKG=com.bilgepanter.deutschnivo.nativepreview
adb install native-android-preview/app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
adb shell am start -W -n "$PKG/com.bilgepanter.deutschnivo.preview.MainActivity" | tee "$OUT/start.txt"
grep -q 'Status: ok' "$OUT/start.txt"
sleep 4
dump(){
  adb shell uiautomator dump /sdcard/native-preview.xml >/dev/null
  adb pull /sdcard/native-preview.xml "$OUT/$1.xml" >/dev/null
  adb exec-out screencap -p > "$OUT/$1.png"
  grep -q "package=\"$PKG\"" "$OUT/$1.xml"
  ! grep -Eq 'package="com.android.chrome"|package="org.chromium' "$OUT/$1.xml"
}
tap(){
  local coords
  coords=$(python3 - "$OUT/$1.xml" "$2" <<'PY'
import sys,xml.etree.ElementTree as ET,re
for n in ET.parse(sys.argv[1]).iter('node'):
    if n.get('text')==sys.argv[2] and n.get('clickable')=='true':
        x,y,X,Y=map(int,re.findall(r'\d+',n.get('bounds')))
        print((x+X)//2,(y+Y)//2); break
else: raise SystemExit('Expected clickable native view not found: '+sys.argv[2])
PY
)
  adb shell input tap $coords
  sleep 2
}
dump 01-plan
grep -q 'Almanca yolculuğun' "$OUT/01-plan.xml"
grep -q '820 ortak kart' "$OUT/01-plan.xml"
tap 01-plan 'Kartlar'
dump 02-card
grep -q 'Cevabı göster' "$OUT/02-card.xml"
tap 02-card 'Cevabı göster'
dump 03-answer
grep -q 'Türkçe' "$OUT/03-answer.xml"
for attempt in $(seq 1 5); do
  if grep -q 'text="İyi"' "$OUT/03-answer.xml"; then break; fi
  adb shell input swipe 500 1450 500 550 400
  sleep 1
  dump 03-answer
done
tap 03-answer 'İyi'
dump 03-rated
tap 03-rated 'Kelimeler'
dump 04-vocabulary
grep -q 'Kelime bankası' "$OUT/04-vocabulary.xml"
tap 04-vocabulary 'İlerleme'
dump 05-progress
grep -q 'YEREL İLERLEME' "$OUT/05-progress.xml"
grep -q '1 / 820' "$OUT/05-progress.xml"
adb shell am force-stop "$PKG"
adb shell am start -W -n "$PKG/com.bilgepanter.deutschnivo.preview.MainActivity" | tee "$OUT/restart.txt"
grep -q 'Status: ok' "$OUT/restart.txt"
sleep 3
dump 06-restart
tap 06-restart 'İlerleme'
dump 07-persisted
grep -q '1 / 820' "$OUT/07-persisted.xml" 
adb logcat -b crash -d > "$OUT/crashes.txt"
! grep -Fq "$PKG" "$OUT/crashes.txt"
echo 'Native dashboard, card, answer, vocabulary, progress and two launches passed; no browser visible.'
