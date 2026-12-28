#!/bin/sh
# Exercise system assistant selection on an ephemeral CI tablet only.
set -eu
[ "${GITHUB_ACTIONS:-}" = true ] || exit 0
[ "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1 ] || exit 0
[ -f "${ANDROID_AVD_HOME:-}/AsterTablet.avd/config.ini" ] || exit 0
pkg=io.github.intensivefootcream.aster
adb shell input keyevent HOME
if adb shell cmd role add-role-holder --user 0 android.app.role.ASSISTANT "$pkg";then
    sleep 3
    adb shell settings get secure voice_interaction_service
    adb shell input keyevent KEYCODE_ASSIST
    sleep 3
    adb exec-out screencap -p > screens/assistantLaunch.png
    adb shell uiautomator dump /sdcard/assistant.xml >/dev/null || true
    if adb exec-out cat /sdcard/assistant.xml | grep -Fq "package=\"$pkg\"";then
        echo 'Verified system assistant launch'
    else
        adb logcat -d -b crash | tail -16
        echo '::warning::This system image did not route KEYCODE_ASSIST to the palette'
    fi
    adb shell cmd role remove-role-holder --user 0 android.app.role.ASSISTANT "$pkg" || true
fi
