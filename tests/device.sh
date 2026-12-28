#!/bin/sh
# Use only on a clean emulator. This installs the provided build and changes the clipboard.
set -eu
pkg=io.github.intensivefootcream.aster
mkdir -p screens
adb install -r "$1"
diagnostics(){
    echo "Checking emulator and Android crash log"
    adb devices
    timeout 8 adb logcat -d -b crash | tail -35
    if [ -f emulator.log ];then tail -15 emulator.log;fi
}
trap 'status=$?; if [ "$status" != 0 ];then diagnostics;fi' EXIT
start_palette() {
    adb shell am start -W -n "$pkg/.Palette" -a android.intent.action.ASSIST
    sleep 1
}
assert_screen() {
    # WebView transitions can temporarily have no accessibility root. Never reuse
    # the last screen's XML and never accept a screenshot without a matching node.
    attempt=0
    while [ "$attempt" -lt 4 ];do
        sleep 1
        attempt=$((attempt+1))
        : > screens/current.xml
        timeout 10 adb shell rm -f /sdcard/aster.xml || continue
        timeout 15 adb shell uiautomator dump /sdcard/aster.xml >/dev/null || continue
        timeout 10 adb exec-out cat /sdcard/aster.xml > screens/current.xml || continue
        if grep -Fq "$2" screens/current.xml;then break;fi
    done
    if ! grep -Fq "$2" screens/current.xml; then
        adb exec-out screencap -p > "screens/failed-$1.png"
        adb logcat -d -b crash | tail -50
        grep -o 'text="[^"]*"' screens/current.xml | head -40
        exit 1
    fi
    adb exec-out screencap -p > "screens/$1.png"
    echo "Verified $1"
}
start_palette
sleep 3
work=screens
. tests/system-ui.sh
wait_for_system_ui
assert_screen home 'Set up local weather'
grep -q 'Calculator' screens/current.xml
adb shell input text '100%sEUR%sto%sDKK'
assert_screen currency ' DKK'
grep -Eq 'text="[0-9,.]+ DKK"' screens/current.xml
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
echo 'Opening clipboard actions'
adb shell input keyevent 66
echo 'Waiting for clipboard menu'
sleep 1
adb exec-out screencap -p > screens/clipOpening.png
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
tap() {
    xy=$(python3 - "$1" <<'PY'
import re,sys,xml.etree.ElementTree as ET
items=list(ET.parse("screens/current.xml").iter("node"))
k=sys.argv[1]
node=next(n for attr in ["content-desc","text"] for n in items if n.get(attr)==k)
l,t,r,b=map(int,re.findall(r'\d+',node.attrib['bounds']))
print((l+r)//2,(t+b)//2)
PY
)
    adb shell input tap $xy
}
tap Permissions
assert_screen permissions 'Default digital assistant'
grep -q 'All files access' screens/current.xml
tap Appearance
assert_screen themes 'AMOLED'
tap Light
assert_screen light 'A bright surface'
tap Midnight
assert_screen midnight 'Soft violet'
tap 'Minimal mode'
sleep 1
tap Done
adb shell am force-stop "$pkg"
start_palette
assert_screen minimal 'Open calendar'
if grep -Eq 'Calculator|Convert currency|No matches|QUICK ACTIONS' screens/current.xml;then exit 1;fi
adb shell input text '12x4'
assert_screen minimalMath 'text="48"'
start_palette
adb shell input keycombination 113 55
assert_screen minimalSettings 'Minimal mode'
tap 'Minimal mode'
sleep 1
tap 'AI & Translate'
assert_screen writing 'Google Translate'
tap 'AI provider'
assert_screen providers 'Claude'
tap ChatGPT
assert_screen connection 'Continue with ChatGPT'
adb shell input keyevent 4
assert_screen returned 'WRITING ACTIONS'
tap Currency
assert_screen rates 'Automatic ECB updates'
tap 'File search'
assert_screen storage 'Device storage'
# All preview fixtures below are synthetic. Permit captures only on this clean emulator.
adb shell input swipe 1050 785 1050 290 400
assert_screen previewsettings 'Protect previews'
tap 'Protect previews'
sleep 1
tap Done
start_palette
adb shell input text 'tr%sda%sHello'
assert_screen translate 'Translate into Danish'
start_palette
adb shell input text 'case%sProject%sStatus'
assert_screen cases 'project_status'
adb shell 'echo test > /sdcard/Download/aster-fixture.txt'
adb shell 'echo "Design review" > /sdcard/Download/Meeting-notes.txt; echo >> /sdcard/Download/Meeting-notes.txt; echo "The prototype is ready for the team to try on a tablet. Next week we will test keyboard navigation and the file preview together." >> /sdcard/Download/Meeting-notes.txt'
adb shell 'echo "Agenda for Friday" > /sdcard/Download/Meeting-agenda.txt; echo >> /sdcard/Download/Meeting-agenda.txt; echo "1. Walk through the latest design" >> /sdcard/Download/Meeting-agenda.txt; echo "2. Review feedback from the team" >> /sdcard/Download/Meeting-agenda.txt; echo "3. Agree on the next release date" >> /sdcard/Download/Meeting-agenda.txt'
adb shell appops set "$pkg" MANAGE_EXTERNAL_STORAGE allow
adb shell am force-stop "$pkg"
start_palette
adb shell input text 'permissions'
adb shell input keyevent 66
assert_screen granted 'Granted'
tap Done
start_palette
adb shell input keyevent 61
adb shell input keyevent 61
adb shell input text 'aster-fixture'
assert_screen indexed 'aster-fixture.txt'
# Verify the Android settings round trip on the stock emulator.
start_palette
adb shell input text 'permissions'
adb shell input keyevent 66
assert_screen setup 'Default digital assistant'
tap 'Default digital assistant'
sleep 1
adb shell dumpsys activity activities | grep -m1 'mResumedActivity\|topResumedActivity' || true
adb shell input keyevent 4
assert_screen aftersettings 'Default digital assistant'
tap 'All files access'
sleep 1
adb shell dumpsys activity activities | grep -m1 'mResumedActivity\|topResumedActivity' || true
adb shell input keyevent 4
assert_screen afterstorage 'All files access'
# Emulated device only. Check both the platform role and the UI indicator.
if adb shell cmd role add-role-holder --user 0 android.app.role.ASSISTANT "$pkg"; then
    adb shell am force-stop "$pkg"
    start_palette
    adb shell input text 'permissions'
    adb shell input keyevent 66
    assert_screen assistant 'Aster is selected'
else
    echo "::warning::Stock emulator could not assign the assistant role."
fi
start_palette
adb shell input text 'f%saster-fixture'
assert_screen filealias 'aster-fixture.txt'
grep -q '5 bytes' screens/current.xml
start_palette
adb shell input text 'pv%saster-fixture'
assert_screen previewalias 'aster-fixture.txt'
adb shell input keyevent 66
assert_screen textpreview 'text="test'
adb shell input keyevent 4
assert_screen backpreview 'aster-fixture.txt'
start_palette
adb shell input text 'f%smeeting'
assert_screen namedfiles 'Meeting-notes.txt'
adb shell input keycombination 113 66
assert_screen splitpreview 'File preview'
preview_name() {
python3 - <<'CHECK'
import re,xml.etree.ElementTree as ET
nodes=list(ET.parse("screens/current.xml").iter("node"))
def bounds(n): return list(map(int,re.findall(r'\d+',n.get("bounds"))))
left=next(n for n in nodes if n.get("text")=="f meeting")
right=next(n for n in nodes if n.get("text")=="File preview")
assert bounds(right)[0]>bounds(left)[2] and left.get('package')==right.get('package')
print(next(n.get("text") for n in nodes if n.get('text','').startswith("Meeting-") and bounds(n)[0]>bounds(left)[2]))
CHECK
}
first=$(preview_name)
adb shell input keyevent 20
assert_screen nextpreview 'File preview'
second=$(preview_name)
test "$first" != "$second"
adb shell input keyevent 111
assert_screen closepreview 'f meeting'
if grep -q 'text="File preview"' screens/current.xml; then exit 1; fi
start_palette
adb shell input text 'aliases'
assert_screen commands 'Search files by name'
start_palette
adb shell input text 'vol%s40'
assert_screen media 'Set media volume'
adb shell input keyevent 66
start_palette
adb shell input text 'mute'
assert_screen mute 'Mute media'
start_palette
adb shell input text 'lock'
assert_screen lock 'Enable screen locking'
start_palette
adb shell input text 'awake'
if adb shell pm path app.stayawake | grep -q '^package:'; then
    assert_screen awake 'Open Stay Awake'
    tap 'Update Stay Awake'
    assert_screen upgradeGuide 'Download APK'
    adb shell input keyevent 4
else
    assert_screen awake 'Get Stay Awake'
fi
start_palette
adb shell input text 'song'
assert_screen song 'Send copied link to SongHop'
# Use a synthetic link to check sharing without any user data.
adb shell am start -W -n "$pkg/.Palette" -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT 'https://open.spotify.com/track/0000000000000000000000'
assert_screen music 'Send to SongHop'
adb shell input keyevent 20
adb shell input keyevent 66
start_palette
adb shell input text 'song'
adb shell input keyevent 66
sleep 1
adb shell dumpsys activity activities | grep -m1 'topResumedActivity' || true
if adb shell pm path app.songhop | grep -q '^package:'; then
    adb shell dumpsys activity activities | grep -m1 'app.songhop/.ShareActivity'
    echo 'Verified SongHop clipboard delivery'
    adb shell am force-stop app.songhop
    adb shell am force-stop "$pkg"
else
    assert_screen missing 'App unavailable'
fi
start_palette
adb shell input text 'awake'
adb shell input keyevent 66
sleep 1
if adb shell pm path app.stayawake | grep -q '^package:'; then
    adb shell dumpsys activity activities | grep -m1 'app.stayawake/.MainActivity'
    echo 'Verified Stay Awake launch'
else
    assert_screen missingawake 'Download APK'
fi
adb shell am force-stop app.stayawake
adb shell am force-stop "$pkg"
start_palette
adb shell input text 'tr%sda%sHello'
adb shell input keyevent 66
sleep 5
adb shell dumpsys activity activities | grep 'topResumedActivity=.*aster/.Palette'
assert_screen inlineTranslate 'Google Translate'
adb shell input keyevent 111
assert_screen backToSearch 'Translate into Danish'
start_palette
adb shell input text 'ai%s'
assert_screen chooser 'Claude'
tap Claude
assert_screen mode 'Use web panel in Aster'
tap 'Use web panel in Aster'
assert_screen webAction 'Open web chat'
adb shell input keyevent 66
sleep 5
adb shell dumpsys activity activities | grep 'topResumedActivity=.*aster/.Palette'
assert_screen inlineAI 'Retry'
adb shell input keyevent 111
assert_screen returnAI 'Open web chat'

# Seed clipboard through normal Copy actions. Aster never polls the clipboard.
start_palette
adb shell input text 'lower%shttps://example.org/invoice?utm_source=mail'
adb shell input keyevent 66
start_palette
adb shell input text 'clean'
adb shell input keyevent 66
assert_screen cleanclip 'Copy without trackers'
grep -q 'text="https://example.org/invoice"' screens/current.xml
start_palette
adb shell input text 'lower%sHELLO'
adb shell input keyevent 66
start_palette
adb shell input text 'tr%sda'
adb shell input keyevent 66
assert_screen trclip 'tr da hello'
grep -q 'Translate into Danish' screens/current.xml
start_palette
adb shell input text 'translate'
adb shell input keyevent 66
assert_screen translateclip 'translate hello'

start_palette
adb shell input text 'n%sDesign%sreview'
adb shell input keyevent 66
assert_screen newnote 'Design review'
adb shell input text 'Share%sthe%sprototype%swith%sthe%steam'
adb shell input keycombination 113 47
assert_screen notes 'Design review'
adb shell am force-stop "$pkg"
start_palette
adb shell input text 'prototype'
assert_screen searchbody 'Design review'
start_palette
adb shell input text 't%sPrepare%sthe%sworkshop'
adb shell input keyevent 66
assert_screen tasks 'Open task'
grep -q 'Prepare the workshop' screens/current.xml
if grep -q 'text="Completed"' screens/current.xml;then exit 1;fi
adb shell input keyevent 66
assert_screen taskdone 'Done  ·  Aster'
adb shell input keycombination 113 54
assert_screen undo 'Open task'
adb shell input keyevent 66
assert_screen doneagain 'Done  ·  Aster'
adb shell input keyevent 66
assert_screen reopened 'Open task'
adb shell input keycombination 113 66
assert_screen edittask 'Completed'
adb shell input keyevent 61
adb shell input keycombination 113 47
assert_screen savedEdit 'Prepare the workshop'
tap 'Prepare the workshop'
assert_screen touchEdit 'Completed'
adb shell input keyevent 111
assert_screen backFromEdit 'Open task'
start_palette
assert_screen homeTask 'Prepare the workshop'
grep -q 'android.widget.CheckBox' screens/current.xml
adb shell input keyevent 66
assert_screen homeClear 'Calculator'
if grep -q 'Prepare the workshop' screens/current.xml; then exit 1;fi
start_palette
adb shell input text 'wx'
adb shell input keyevent 66
assert_screen weatherSettings 'Forecast provider'
tap 'Forecast provider'
assert_screen weatherProviders 'Open-Meteo'
adb shell input keyevent 4
adb shell input keyevent 4
start_palette
adb shell pm grant "$pkg" android.permission.POST_NOTIFICATIONS
adb shell input text 't%sCall%sAlex'
adb shell input keycombination 113 66
assert_screen reminderEdit 'Remind me'
adb shell input keycombination 113 46
assert_screen timeChoices 'In 30 minutes'
adb shell input keyevent KEYCODE_MOVE_HOME
adb shell input keyevent KEYCODE_DPAD_DOWN
adb shell input keyevent KEYCODE_ENTER
assert_screen preset 'Completed'
adb shell input keycombination 113 47
assert_screen upcoming 'Call Alex'
start_palette
assert_screen planned 'Call Alex'
adb shell dumpsys alarm | grep 'aster/.Reminders' > screens/alarm.txt || true

# Only the signed production build is a trusted caller.
if [ "$1" = distribution/Aster.apk ];then sh tests/stay-awake.sh;fi
