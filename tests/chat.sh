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
adb shell am instrument -w "$pkg.test/$pkg.ChatTest" | tee chat-test.log
for image in chatHome chat noteEdit today agendaHome minimalDay week eventForm;do
    adb exec-out run-as "$pkg" cat "files/$image.png" > "screens/$image.png"
    test -s "screens/$image.png"
done
grep -q ASTER_CHAT_OK chat-test.log
echo 'Verified native conversation, follow-up context, provider payloads, draft, retry, stop and isolation'
adb uninstall "$pkg.test"
adb uninstall "$pkg"
