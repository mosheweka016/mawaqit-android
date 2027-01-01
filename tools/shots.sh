#!/usr/bin/env bash
# Real device screenshots of the running app, taken on the emulator.
set -uo pipefail
PKG=com.mstudio.mawaqit
APK=app/build/outputs/apk/debug/app-debug.apk
mkdir -p shots

say() { echo "::group::$*"; }
dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml > /tmp/ui.xml 2>/dev/null; }

tap_text() {
  dump
  local xy
  xy=$(python3 - "$1" <<'PY'
import sys, re, xml.etree.ElementTree as ET
want = sys.argv[1]
try:
    tree = ET.parse('/tmp/ui.xml')
except Exception:
    sys.exit(1)
for n in tree.iter('node'):
    t = (n.get('text') or '') + ' ' + (n.get('content-desc') or '')
    if want in t:
        b = n.get('bounds') or ''
        d = list(map(int, re.findall(r'-?\d+', b)))
        if len(d) == 4:
            print((d[0] + d[2]) // 2, (d[1] + d[3]) // 2)
            break
PY
)
  if [ -z "$xy" ]; then echo "MISS text: $1"; return 1; fi
  echo "tap $1 -> $xy"
  adb shell input tap $xy
  sleep 2.5
}

shot() {
  sleep 2
  adb exec-out screencap -p > "shots/$1.png"
  echo "shot $1 $(wc -c < "shots/$1.png") bytes"
}

adb wait-for-device
adb shell settings put system screen_off_timeout 1800000
adb shell svc power stayon true
adb shell cmd uimode night yes
adb shell settings put system time_12_24 h23 || true
adb install -r -g "$APK" || exit 1

# First run so the app creates its preferences, then preset them: dark theme, no login screen.
adb shell am start -n $PKG/.MainActivity >/dev/null
sleep 15
adb shell am force-stop $PKG
cat > /tmp/mawaqit.xml <<'XML'
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <string name="theme">dark</string>
    <boolean name="entered" value="true" />
    <boolean name="guest" value="true" />
    <string name="name">زائر</string>
    <string name="consent_date">2026-12-31</string>
    <boolean name="notifications" value="true" />
</map>
XML
adb push /tmp/mawaqit.xml /data/local/tmp/mawaqit.xml >/dev/null
adb shell run-as $PKG cp /data/local/tmp/mawaqit.xml shared_prefs/mawaqit.xml
adb shell am start -n $PKG/.MainActivity >/dev/null
sleep 12
say "home"; shot 1-home

say "tools"; tap_text "الأدوات" && shot 2-tools

say "quran"; tap_text "القرآن" && sleep 3 && shot 3-quran

say "reader"; tap_text "الفاتحة" && sleep 6 && shot 4-reader
say "tafsir"; tap_text "تفسير الآية" && sleep 8 && shot 5-tafsir

say "adhkar"; tap_text "الأذكار" && sleep 3 && shot 6-adhkar
say "ramadan"; tap_text "رمضان" && sleep 3 && shot 7-ramadan

dump; cp /tmp/ui.xml shots/ui-last.xml 2>/dev/null
ls -l shots
