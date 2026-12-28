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
check_welcome(){
    i=0
    while [ "$i" -lt 4 ];do
        sleep 1
        i=$((i+1))
        adb shell rm -f /sdcard/tour.xml
        adb shell uiautomator dump /sdcard/tour.xml >/dev/null || continue
        adb exec-out cat /sdcard/tour.xml > screens/tour.xml
        if grep -Fq "$1" screens/tour.xml;then return 0;fi
    done
    adb exec-out screencap -p > screens/failedTour.png
    grep -o 'text="[^"]*"' screens/tour.xml | head -32
    adb logcat -d -b crash | tail -32
    exit 1
}
check_welcome 'Start typing'
adb exec-out screencap -p > screens/welcome.png
adb shell input keyevent 4
check_welcome 'Calculator'
adb shell am force-stop "$pkg"
adb shell am start -W -n "$pkg/.Palette" -a android.intent.action.MAIN -c android.intent.category.LAUNCHER
check_welcome 'Calculator'
if grep -q 'Start typing' screens/tour.xml;then exit 1;fi
echo 'Verified first launch tour and dismissal across restart'
adb shell am force-stop "$pkg"
adb shell am instrument -w "$pkg.test/$pkg.ChatTest" | tee chat-test.log
for image in assistantTools captureOptions colorPicker imageEditor eventDetails keyboardGuide quietDay chatHome chat noteEdit today agendaHome usageHome minimalDay forecastDetails tourHome getAwake week eventForm;do
    adb exec-out run-as "$pkg" cat "files/$image.png" > "screens/$image.png"
    test -s "screens/$image.png"
done
grep -q ASTER_CHAT_OK chat-test.log
echo 'Verified native conversation, follow-up context, provider payloads, draft, retry, stop and isolation'
# Also exercise a phone and a shallow desktop window using the same emulator.
layout_check(){
    adb shell am force-stop "$pkg"
    adb shell wm size "$2"
    sleep 2
    adb shell am instrument -w -e layout "$1" "$pkg.test/$pkg.ChatTest" | tee "$1.log"
    grep -q ASTER_CHAT_OK "$1.log"
    for image in "$3" "$1Settings" "$1Editor" "$1Studio";do
        adb exec-out run-as "$pkg" cat "files/$image.png" > "screens/$image.png"
        test -s "screens/$image.png"
    done
}
layout_check phone 450x960 phoneHome
layout_check short 940x430 shortResult
adb shell wm size 1600x1050
sleep 2
sh tests/capture.sh
sh tests/assistant.sh
adb uninstall "$pkg.test"
adb uninstall "$pkg"

# Release checks run on a clean boot after the temporary display overrides.
if [ "${GITHUB_ACTIONS:-}" = true ] && [ "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1 ];then
    adb reboot
    timeout 120 adb wait-for-device
    timeout 120 sh -c 'until adb shell getprop sys.boot_completed 2>/dev/null | grep -q 1; do sleep 2;done'
    adb shell input keyevent KEYCODE_WAKEUP
    adb shell wm dismiss-keyguard
    timeout 90 sh -c 'until adb shell dumpsys user | grep -q RUNNING_UNLOCKED; do sleep 2;done'
    adb shell input keyevent KEYCODE_HOME
    sleep 12
    work=$(mktemp -d)
    . tests/system-ui.sh
    wait_for_system_ui
    rm -f "$work/boot-ui.xml"
    rmdir "$work"
fi
