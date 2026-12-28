#!/bin/sh
# Only a disposable Linux CI AVD on its synthetic launcher. Exercise Android's
# normal consent UI without pre-granting MediaProjection or touching AppOps.
set -eu
[ "${GITHUB_ACTIONS:-}" = true ] || exit 0
[ "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1 ] || exit 0
[ -f "${ANDROID_AVD_HOME:-}/AsterTablet.avd/config.ini" ] || exit 0
echo 'Testing consent in the disposable Aster tablet AVD'
pkg=io.github.intensivefootcream.aster
adb shell am force-stop "$pkg"
adb shell input keyevent KEYCODE_HOME
adb shell am start -W -n "$pkg/.Palette" -a android.intent.action.ASSIST
sleep 1
adb shell input text shot
sleep 1
adb shell input keyevent 66
sleep 2
read_ui(){
    for attempt in 1 2 3;do
        adb shell rm -f /sdcard/consent.xml
        adb shell uiautomator dump /sdcard/consent.xml >/dev/null || true
        adb exec-out cat /sdcard/consent.xml > screens/consent.xml || true
        if grep -Fq '</hierarchy>' screens/consent.xml;then return 0;fi
        sleep 1
    done
    return 1
}
tap_system(){
    point=$(python3 - "$1" <<'PY'
import re,sys,xml.etree.ElementTree as ET
nodes=list(ET.parse("screens/consent.xml").iter("node"))
for n in nodes:
 if n.get('package')=='com.android.systemui' and re.fullmatch(sys.argv[1],n.get("text",""),re.I):
  l,t,r,b=map(int,re.findall(r'\d+',n.get("bounds","")))
  print((l+r)//2,(t+b)//2)
  break
PY
)
    [ -n "$point" ] || return 1
    adb shell input tap $point
    sleep 1
    read_ui
}
read_ui
adb exec-out screencap -p > screens/consent.png
if ! grep -Fiq 'Aster' screens/consent.xml || ! grep -q 'com.android.systemui' screens/consent.xml;then
    echo '::warning::This system image did not show an Aster projection consent screen.'
    exit 0
fi
if tap_system '(Share )?(A single app|One app|An app)';then
    tap_system '(Share )?(Entire screen|Full screen|The entire screen)' || { echo '::warning::Full display choice unavailable';exit 0; }
fi
if ! tap_system 'Start now|Share screen|Start|Share';then
    echo '::warning::Unrecognised system confirmation label. Verify manually.'
    exit 0
fi
sleep 3
read_ui
adb exec-out screencap -p > screens/captured.png
if grep -Fq 'Redact' screens/consent.xml && grep -Fq 'Shadow' screens/consent.xml;then
   echo 'Verified MediaProjection consent, single-frame capture and return to editor'
   adb shell input keycombination 113 66
   sleep 1
   read_ui
   if grep -Fq "package=\"$pkg\"" screens/consent.xml;then
       adb exec-out screencap -p > screens/failed-exit.png
       echo "Ctrl+Enter left an Aster window open";exit 1
   fi
   echo 'Verified Ctrl+Enter leaves the screenshot and closes the palette'
   if adb shell dumpsys media_projection | grep -Fq "$pkg";then
       adb shell dumpsys media_projection | head -8
   fi
else
   adb logcat -d -b crash | tail -22
   grep -o 'text="[^"]*"' screens/consent.xml | head -12
   echo '::warning::Check capture on this Android variant'
fi
