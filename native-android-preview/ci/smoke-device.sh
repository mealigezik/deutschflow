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
adb shell wm size 780x1688
adb shell wm density 320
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
    if (n.get('text')==sys.argv[2] or n.get('content-desc')==sys.argv[2]) and n.get('clickable')=='true':
        x,y,X,Y=map(int,re.findall(r'\d+',n.get('bounds')))
        print((x+X)//2,(y+Y)//2); break
else: raise SystemExit('Expected clickable native view not found: '+sys.argv[2])
PY
)
  adb shell input tap $coords
  sleep 2
}
scroll_to(){
  local filename="$1" target="$2" coords
  for attempt in $(seq 1 10); do
    if python3 - "$OUT/$filename.xml" "$target" <<'PY_CHECK'
import sys,xml.etree.ElementTree as ET
raise SystemExit(0 if any(n.get('text')==sys.argv[2] and n.get('clickable')=='true' for n in ET.parse(sys.argv[1]).iter('node')) else 1)
PY_CHECK
    then return 0; fi
    coords=$(python3 - "$OUT/$filename.xml" <<'PY_SCROLL'
import sys,xml.etree.ElementTree as ET,re
for n in ET.parse(sys.argv[1]).iter('node'):
    if n.get('class')=='android.widget.ScrollView':
        x,y,X,Y=map(int,re.findall(r'\d+',n.get('bounds')))
        print((x+X)//2,y+int((Y-y)*.82),(x+X)//2,y+int((Y-y)*.25));break
else: raise SystemExit('Native scroll view not found')
PY_SCROLL
)
    adb shell input swipe $coords 400
    sleep 1
    dump "$filename"
  done
  echo "Native view not found after scrolling: $target" >&2
  return 1
}
tap_text(){
  local coords
  coords=$(python3 - "$OUT/$1.xml" "$2" <<'PY_TAP'
import sys,xml.etree.ElementTree as ET,re
for n in ET.parse(sys.argv[1]).iter('node'):
    if n.get('text')==sys.argv[2]:
        x,y,X,Y=map(int,re.findall(r'\d+',n.get('bounds')))
        if X>x and Y>y: print((x+X)//2,(y+Y)//2); break
else: raise SystemExit('Text not found: '+sys.argv[2])
PY_TAP
)
  adb shell input tap $coords
  sleep 2
}
# Reference geometry, real native rendering using an isolated emulator preference fixture.
adb shell am force-stop "$PKG"
cat > "$OUT/reference-fixture.xml" <<'XML'
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map><boolean name="onboarding_v1_done" value="true"/><string name="app_language">tr</string><string name="profile_level">B2</string><string name="profile_goal">TestDaF</string><string name="cursor_id">109</string></map>
XML
adb shell run-as "$PKG" mkdir -p shared_prefs
adb shell -T "run-as $PKG sh -c 'cat > shared_prefs/native_preview_progress.xml'" < "$OUT/reference-fixture.xml"
adb shell am start -W -n "$PKG/com.bilgepanter.deutschnivo.preview.MainActivity" > "$OUT/reference-start.txt"
sleep 2
dump ref-plan
tap ref-plan 'Kartlar'
dump ref-front
# Swipe up on actual card bounds.
coords=$(python3 - "$OUT/ref-front.xml" <<'PY_REF'
import sys,xml.etree.ElementTree as ET,re
for n in ET.parse(sys.argv[1]).iter('node'):
 if n.get('resource-id','').endswith(':id/swipe_card_surface'):
  x,y,X,Y=map(int,re.findall(r'\d+',n.get('bounds'))); print((x+X)//2,y+int((Y-y)*.8),(x+X)//2,y+int((Y-y)*.2));break
else: raise SystemExit('Missing native card')
PY_REF
)
adb shell input swipe $coords 400
sleep 2
dump ref-back
python3 - "$OUT/ref-front.xml" "$OUT/ref-back.xml" <<'PY_LAYOUT'
import sys,xml.etree.ElementTree as ET,re
def nodes(path): return list(ET.parse(path).iter('node'))
def bounds(n): return tuple(map(int,re.findall(r'\d+',n.get('bounds'))))
a,b=map(nodes,sys.argv[1:])
def card(ns):return next(n for n in ns if n.get('resource-id','').endswith(':id/swipe_card_surface'))
assert bounds(card(a))==bounds(card(b)), 'Face geometry changed'
x,y,X,Y=bounds(card(b));assert .60< (Y-y)/(X-x)<.77
ratings=[next(n for n in b if n.get('content-desc')==t and n.get('clickable')=='true') for t in ['Tekrar','Zor','İyi','Kolay']]
boxes=list(map(bounds,ratings));assert len({r[1] for r in boxes})==1
assert all(Y<=r[1]<Y+100 for r in boxes)
nav=next(n for n in b if n.get('content-desc')=='Kartlar' and n.get('clickable')=='true')
assert all(r[3]<bounds(nav)[1] for r in boxes)
assert abs((bounds(nav)[0]+bounds(nav)[2])/2-(x+X)/2)<20
front_ratings=[next(n for n in a if n.get('content-desc')==t and n.get('clickable')=='true') for t in ['Tekrar','Zor','İyi','Kolay']]
assert len(front_ratings)==4
assert any(n.get('text')=='DeutschNivo' for n in a)
assert any('außerdem'==n.get('text') for n in a)
assert any('ayrıca' in n.get('text','') for n in b)
print('Reference geometry: fixed front/back, 4 rating buttons directly below card, brand and localized answer visible.')
PY_LAYOUT
# Details are already present below the answer, no disclosure click.
adb shell input swipe 720 1350 720 600 550
sleep 1
dump ref-expanded
grep -q 'Eş / yakın anlamlılar' "$OUT/ref-expanded.xml"
# Verify compact layout also fits a 320dp-wide device.
adb shell wm size 640x1280
sleep 2
# Reopen the card page to reset scroll, test compact header and rating visibility.
dump ref-small-expanded
tap ref-small-expanded 'Plan'
dump ref-small-plan
tap ref-small-plan 'Kartlar'
dump ref-small-front
card_small=$(python3 - "$OUT/ref-small-front.xml" <<'PY_SMALL'
import sys,xml.etree.ElementTree as ET,re
for n in ET.parse(sys.argv[1]).iter('node'):
 if n.get('resource-id','').endswith(':id/swipe_card_surface'):
  x,y,X,Y=map(int,re.findall(r'\d+',n.get('bounds'))); print((x+X)//2,y+int((Y-y)*.8),(x+X)//2,y+int((Y-y)*.2));break
else: raise SystemExit('Missing compact native card')
PY_SMALL
)
adb shell input swipe $card_small 400
sleep 2
dump ref-small-back
python3 - "$OUT/ref-small-back.xml" <<'PY_COMPACT'
import sys,xml.etree.ElementTree as ET,re
ns=list(ET.parse(sys.argv[1]).iter('node'))
def b(n):return tuple(map(int,re.findall(r'\d+',n.get('bounds'))))
card=next(n for n in ns if n.get('resource-id','').endswith(':id/swipe_card_surface'))
grades=[next(n for n in ns if n.get('content-desc')==t and n.get('clickable')=='true') for t in ['Tekrar','Zor','İyi','Kolay']]
assert len({b(n)[1] for n in grades})==1
assert all(b(card)[3]<=b(n)[1]<b(card)[3]+100 for n in grades)
print('Compact 320dp card and ratings visible.')
PY_COMPACT
adb shell wm size 780x1688
adb shell pm clear "$PKG" >/dev/null
adb shell am start -W -n "$PKG/com.bilgepanter.deutschnivo.preview.MainActivity" > "$OUT/clean-start.txt"
sleep 3
dump 00-language
grep -q 'Language · Sprache' "$OUT/00-language.xml"
# English is the first-launch default; language selector is visible from the header.
grep -q 'content-desc="Language · English"' "$OUT/00-language.xml"
! grep -qi 'Bilge Panter' "$OUT/00-language.xml"
tap 00-language 'EN'
dump 00-language-list
tap_text 00-language-list '🇹🇷  Türkçe'
dump 00-turkish-language
grep -q 'content-desc="Language · Türkçe"' "$OUT/00-turkish-language.xml"
tap 00-turkish-language 'TR'
dump 00-language-switch-back
# The native single-choice dialog scrolls to the selected item. Scroll
# towards the beginning of the list before choosing English again.
coords=$(python3 - "$OUT/00-language-switch-back.xml" <<'PY_LIST'
import sys,xml.etree.ElementTree as ET,re
for n in ET.parse(sys.argv[1]).iter('node'):
    if n.get('class')=='android.widget.ListView':
        x,y,X,Y=map(int,re.findall(r'\d+',n.get('bounds')))
        print((x+X)//2,y+int((Y-y)*.25),(x+X)//2,y+int((Y-y)*.78));break
else: raise SystemExit('Native language list not found')
PY_LIST
)
adb shell input swipe $coords 400
sleep 1
dump 00-language-switch-back
tap_text 00-language-switch-back '🇬🇧  English'
dump 00-language-confirm
tap 00-language-confirm 'Continue'
dump 00-profile
grep -q 'Learning profile' "$OUT/00-profile.xml"
tap 00-profile 'Not sure yet'
dump 00-level
tap_text 00-level 'B2'
dump 00-profile-b2
grep -q 'text="TestDaF"' "$OUT/00-profile-b2.xml"
dump 00-profile-goal
scroll_to 00-profile-goal 'Continue'
tap 00-profile-goal 'Continue'
dump 00-account-onboarding
grep -q 'Google account not connected' "$OUT/00-account-onboarding.xml"
scroll_to 00-account-onboarding 'Continue on this device'
tap 00-account-onboarding 'Continue on this device'
dump 01-plan
grep -q 'Your German journey' "$OUT/01-plan.xml"
grep -q '820 shared cards' "$OUT/01-plan.xml" || { scroll_to 01-plan 'Update shared catalog'; grep -q '820 shared cards' "$OUT/01-plan.xml"; }
! grep -qi 'Bilge Panter' "$OUT/01-plan.xml"
grep -q 'content-desc="Language · English"' "$OUT/01-plan.xml"

grep -q 'TestDaF · B2 / C1' "$OUT/01-plan.xml"
tap 01-plan 'Light theme'
dump 01-light
grep -q 'Dark theme' "$OUT/01-light.xml"
tap 01-light 'Dark theme'
dump 01-plan
tap 01-plan 'Cards'
dump 02-card
grep -q 'Show answer' "$OUT/02-card.xml"
grep -q 'Academic words &amp; phrases' "$OUT/02-card.xml"
card_swipe(){
  local coords
  coords=$(python3 - "$OUT/$1.xml" "$2" <<'PY_GESTURE'
import sys,xml.etree.ElementTree as ET,re
for n in ET.parse(sys.argv[1]).iter('node'):
    if n.get('resource-id','').endswith(':id/swipe_card_surface'):
        x,y,X,Y=map(int,re.findall(r'\d+',n.get('bounds')))
        cx,cy=(x+X)//2,(y+Y)//2
        l,r=x+int((X-x)*.15),x+int((X-x)*.85)
        t,b=y+int((Y-y)*.15),y+int((Y-y)*.85)
        points={'left':(r,cy,l,cy),'right':(l,cy,r,cy),'up':(cx,b,cx,t),'down':(cx,t,cx,b)}
        print(*points[sys.argv[2]]);break
else: raise SystemExit('Native card swipe area not found')
PY_GESTURE
)
  adb shell input swipe $coords 400
  sleep 2
}
card_swipe 02-card up
dump 02-swipe-up
grep -q 'Hide answer' "$OUT/02-swipe-up.xml"
card_swipe 02-swipe-up down
dump 02-swipe-down
grep -q 'Show answer' "$OUT/02-swipe-down.xml"
! grep -q 'Meaning · English' "$OUT/02-swipe-down.xml"
card_swipe 02-swipe-down left
dump 02-swipe-left
grep -q 'Card 2 / 820' "$OUT/02-swipe-left.xml"
card_swipe 02-swipe-left right
dump 02-swipe-right
grep -q 'Card 1 / 820' "$OUT/02-swipe-right.xml"
# Neither revealing nor navigating grades a card.
adb shell run-as "$PKG" cat shared_prefs/native_preview_progress.xml > "$OUT/pre-rating-prefs.xml"
python3 - "$OUT/pre-rating-prefs.xml" <<'PY_NO_RATING'
import sys,xml.etree.ElementTree as ET,json
r=ET.parse(sys.argv[1]).getroot()
state=next((x.text for x in r if x.get('name')=='review_state'),'{}')
assert not json.loads(state), 'Gesture accidentally saved a review'
PY_NO_RATING
card_swipe 02-swipe-right up
dump 03-answer
grep -q 'EN · ENGLISH' "$OUT/03-answer.xml"
! grep -q 'bir şeyi ertelemek' "$OUT/03-answer.xml"
card_swipe 03-answer down
dump 03-front-rating
grep -q 'Show answer' "$OUT/03-front-rating.xml"
tap 03-front-rating 'Good'
dump 03-rated
# Feedback follows a self-rating, not an objective test score.
grep -q 'Well remembered!' "$OUT/03-rated.xml"
# Mini quiz opens without revealing a card or changing FSRS.
tap 03-rated 'Coach'
dump quiz-center
grep -q 'Quiz center' "$OUT/quiz-center.xml"
tap quiz-center 'Mixed quiz · 820'
dump quiz-question
grep -q 'Mini quiz' "$OUT/quiz-question.xml"
quiz_choice=$(python3 - "$OUT/quiz-question.xml" <<'PY_QUIZ'
import xml.etree.ElementTree as ET,sys,re
nodes=list(ET.parse(sys.argv[1]).iter('node'))
# The answer options are clickable native TextViews, below the question.
for n in nodes:
 if n.get('class')=='android.widget.TextView' and n.get('clickable')=='true' and n.get('text') and n.get('text') not in ('Listen in German',):
  x,y,X,Y=map(int,re.findall(r'\d+',n.get('bounds')))
  if X>x and Y>y: print((x+X)//2,(y+Y)//2);break
else:raise SystemExit('Missing native quiz answer')
PY_QUIZ
)
adb shell input tap $quiz_choice
sleep 1
dump quiz-feedback
grep -Eq 'Correct!|Correct answer' "$OUT/quiz-feedback.xml"
adb shell run-as "$PKG" cat shared_prefs/native_preview_progress.xml > "$OUT/quiz-prefs.xml"
grep -q 'name="quiz_answered" value="1"' "$OUT/quiz-prefs.xml"
adb shell input keyevent 4
sleep 1
dump quiz-center
tap quiz-center 'Cards'
dump quiz-card
card_swipe quiz-card up
dump quiz-card-back
grep -q 'Listen in German ·' "$OUT/quiz-card-back.xml"
# Return to the regular progress regression without changing its recorded score.
tap quiz-card-back 'Words'
dump 04-vocabulary
grep -q 'Vocabulary bank' "$OUT/04-vocabulary.xml"
tap 04-vocabulary 'Progress'
dump 05-progress
grep -q 'Local progress' "$OUT/05-progress.xml"
grep -q '1 / 820' "$OUT/05-progress.xml"
grep -q 'Good   ·   1' "$OUT/05-progress.xml" || { adb shell input swipe 720 1350 720 650 450; sleep 1; dump 05-progress; grep -q 'Good   ·   1' "$OUT/05-progress.xml"; }
tap 05-progress 'Good'
dump 05-filtered
grep -q '1 results' "$OUT/05-filtered.xml"
adb shell run-as "$PKG" cat shared_prefs/native_preview_progress.xml > "$OUT/ratings-prefs.xml"
python3 - "$OUT/ratings-prefs.xml" <<'PY_GRADE'
import sys,xml.etree.ElementTree as ET,json
r=ET.parse(sys.argv[1]).getroot()
s=json.loads(next(x.text for x in r if x.get('name')=='review_state'))
assert len(s)==1 and next(iter(s.values()))['lastRating']=='GOOD'
assert 'first' in [x.text for x in r.find("set[@name='learning_achievements']")]
PY_GRADE
adb shell am force-stop "$PKG"
adb shell am start -W -n "$PKG/com.bilgepanter.deutschnivo.preview.MainActivity" | tee "$OUT/restart.txt"
grep -q 'Status: ok' "$OUT/restart.txt"
sleep 3
dump 06-restart
tap 06-restart 'Progress'
dump 07-persisted
grep -q '1 / 820' "$OUT/07-persisted.xml"
grep -q '1 / 20' "$OUT/07-persisted.xml"
tap 07-persisted 'Plan'
dump 08-refresh
scroll_to 08-refresh 'Update shared catalog'
tap 08-refresh 'Update shared catalog'
for attempt in $(seq 1 25); do
  dump 09-refresh-result
  if grep -q 'Shared catalog updated' "$OUT/09-refresh-result.xml"; then break; fi
  if grep -q 'Could not connect' "$OUT/09-refresh-result.xml"; then echo 'Live public catalog refresh failed; offline fallback retained'; exit 1; fi
  sleep 2
done
grep -q 'Shared catalog updated' "$OUT/09-refresh-result.xml"
python3 - "$OUT/09-refresh-result.xml" <<'PY_LIVE'
import sys,xml.etree.ElementTree as ET,re
counts=[int(m.group(1)) for n in ET.parse(sys.argv[1]).iter('node') if (m:=re.search(r'([0-9]+) shared cards',n.get('text','')))]
assert counts and counts[0]>=820, counts
print(f'Live catalog refresh succeeded: {counts[0]} shared cards.')
PY_LIVE

tap 09-refresh-result 'Account'
dump 10-account
tap 10-account 'EN'
dump 11-languages
tap_text 11-languages '🇩🇪  Deutsch'
dump 12-german-account
grep -q 'Konto' "$OUT/12-german-account.xml"
grep -q 'content-desc="Language · Deutsch"' "$OUT/12-german-account.xml"
tap 12-german-account 'Karten'
dump 13-german-card
card_swipe 13-german-card up
dump 14-german-answer
grep -q 'DE · DEUTSCH' "$OUT/14-german-answer.xml"
! grep -q 'bir şeyi ertelemek' "$OUT/14-german-answer.xml"
adb shell am force-stop "$PKG"
adb shell am start -W -n "$PKG/com.bilgepanter.deutschnivo.preview.MainActivity" > "$OUT/language-restart.txt"
sleep 3
dump 15-german-restart
grep -q 'Dein Deutsch-Lernweg' "$OUT/15-german-restart.xml"
grep -q 'B2' "$OUT/15-german-restart.xml"
adb logcat -b crash -d > "$OUT/crashes.txt"
! grep -Fq "$PKG" "$OUT/crashes.txt"
echo 'Native dashboard, card, rating, vocabulary, persisted progress, two launches and public catalog refresh passed; no browser visible.'
