#!/bin/sh
# Ephemeral emulator only. Test a clean debug install first, then remove both development packages.
set -eu
mkdir -p screens
pkg=io.github.intensivefootcream.aster
adb install app/build/outputs/apk/debug/app-debug.apk
adb install app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
# Disposable Android 15 emulator only. Both grants vanish on uninstall below.
adb shell pm grant "$pkg" android.permission.POST_NOTIFICATIONS
adb shell appops set "$pkg" SCHEDULE_EXACT_ALARM allow
adb shell pm grant "$pkg" android.permission.READ_CALENDAR
adb shell pm grant "$pkg" android.permission.WRITE_CALENDAR
# Onboarding is restricted to the first ordinary launcher start.
adb shell am start -W -n "$pkg/.Palette" -a android.intent.action.MAIN -c android.intent.category.LAUNCHER
sleep 2
adb shell uiautomator dump /sdcard/welcome.xml >/dev/null
adb exec-out cat /sdcard/welcome.xml | grep -q 'Welcome to Aster'
adb exec-out screencap -p > screens/welcome.png
adb shell input keyevent 4
adb shell am force-stop "$pkg"
adb shell am start -W -n "$pkg/.Palette" -a android.intent.action.MAIN -c android.intent.category.LAUNCHER
sleep 2
adb shell uiautomator dump /sdcard/again.xml >/dev/null
adb exec-out cat /sdcard/again.xml > screens/again.xml
grep -q 'Calculator' screens/again.xml
if grep -q 'Welcome to Aster' screens/again.xml;then exit 1;fi
echo 'Verified first launch tour and dismissal across restart'
adb shell am force-stop "$pkg"
adb shell am instrument -w "$pkg.test/$pkg.ChatTest" | tee chat-test.log
for image in chatHome chat noteEdit today agendaHome minimalDay forecastDetails tourHome getAwake week eventForm;do
    adb exec-out run-as "$pkg" cat "files/$image.png" > "screens/$image.png"
    test -s "screens/$image.png"
done
grep -q ASTER_CHAT_OK chat-test.log
echo 'Verified native conversation, follow-up context, provider payloads, draft, retry, stop and isolation'
adb uninstall "$pkg.test"
adb uninstall "$pkg"
