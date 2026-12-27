#!/bin/sh
# Use only on a clean emulator. This installs the provided build and changes the clipboard.
set -eu
pkg=io.github.intensivefootcream.aster
mkdir -p screens
adb install -r "$1"
start_palette() {
    adb shell am start -W -n "$pkg/.Palette" -a android.intent.action.ASSIST
    sleep 1
}
assert_screen() {
    sleep 1
    adb shell uiautomator dump /sdcard/aster.xml >/dev/null
    adb exec-out cat /sdcard/aster.xml > screens/current.xml
    if ! grep -Fq "$2" screens/current.xml; then
        adb logcat -d -b crash | tail -50
        grep -o 'text="[^"]*"' screens/current.xml | head -40
        exit 1
    fi
    adb exec-out screencap -p > "screens/$1.png"
    echo "Verified $1"
}
start_palette
sleep 3
assert_screen home 'Convert currency'
adb shell input text '100%sEUR%sto%sDKK'
assert_screen currency '747.48 DKK'
start_palette
adb shell input text '12x4'
assert_screen calculator 'text="48"'
adb shell input keyevent 66
start_palette
adb shell input text 'count%sHello%sworld'
assert_screen count '2 words'
adb shell am start -W -n "$pkg/.Palette" -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT 'https://example.org/page?utm_source=mail'
assert_screen clean 'Copy without trackers'
adb shell input keyevent 20
adb shell input keyevent 66
assert_screen review 'https://example.org/page'
adb shell input keyevent 4
start_palette
adb shell input keyevent 61
assert_screen apps 'Application'
adb shell input keyevent 61
assert_screen files 'Add a folder'
start_palette
adb shell input text 'clip'
assert_screen clipboard 'Use current clipboard'
adb shell input keyevent 66
assert_screen clipmenu 'Save to encrypted clips'
coords=$(python3 - <<'PY'
import re, xml.etree.ElementTree as ET
item=ET.parse("screens/current.xml").find(".//node[@text='Save to encrypted clips']")
l,t,r,b=map(int,re.findall(r'\d+',item.attrib['bounds']))
print((l+r)//2,(t+b)//2)
PY
)
adb shell input tap $coords
assert_screen saved 'Saved clip'
adb shell am force-stop "$pkg"
start_palette
adb shell input text 'clip%s48'
assert_screen restored 'text="48"'
start_palette
adb shell input text 'updates'
adb shell input keyevent 66
assert_screen updates 'Check now'
