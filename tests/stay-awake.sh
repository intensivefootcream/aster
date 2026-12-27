#!/bin/sh
# Only run on the disposable KVM emulator from the release job.
set -eu
[ "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1 ] || { echo "An emulator is required"; exit 1; }
tools="$ANDROID_HOME/build-tools/35.0.0"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
fingerprint=6cd93cf6a6c533b42735358ef0167084c2bd6fd15d0062056ad1e996124635be
pkg=io.github.intensivefootcream.aster
curl -fsSL --retry 2 --max-time 40 https://github.com/intensivefootcream/stay-awake/releases/download/v1.3/StayAwake.apk -o "$work/update.apk"
old=$(adb shell pm path app.stayawake | sed -n 's/^package://p' | tr -d '\r')
adb pull "$old" "$work/current.apk"
for i in current update;do
    "$tools/apksigner" verify --print-certs "$work/$i.apk" > "$work/$i.cert"
    grep -Fx "Signer #1 certificate SHA-256 digest: $fingerprint" "$work/$i.cert"
    "$tools/aapt2" dump badging "$work/$i.apk" > "$work/$i.metadata"
    head -1 "$work/$i.metadata"
done
grep -q "^package: name='app.stayawake' .*versionName='1.2'" "$work/current.metadata"
grep -q "^package: name='app.stayawake' versionCode='4' versionName='1.3'" "$work/update.metadata"
adb install -r "$work/update.apk"
adb shell dumpsys package app.stayawake | grep 'versionName=1.3'
echo "Verified signed Stay Awake in-place upgrade"
adb shell pm grant app.stayawake android.permission.POST_NOTIFICATIONS
adb shell appops set app.stayawake SYSTEM_ALERT_WINDOW allow
is_up(){
    adb shell dumpsys activity services app.stayawake | grep -q 'ServiceRecord{.*app.stayawake/.AwakeService'
}
expect(){
    n=0
    while [ "$n" -lt 12 ];do
        if is_up;then result=on;else result=off;fi
        if [ "$result" = "$1" ];then return 0;fi
        sleep 1;n=$((n+1))
    done
    adb shell dumpsys activity services app.stayawake | head -40
    adb logcat -d -b crash | tail -35
    echo "Expected $1 but got $result"
    exit 1
}
command_from_aster(){
    adb shell am start -W -n "$pkg/.Palette" -a android.intent.action.ASSIST >/dev/null
    sleep 1
    adb shell input text "awake%s$1"
    sleep 1
    adb shell input keyevent 66
    sleep 2
    expect "$2"
    adb shell dumpsys activity activities | grep -m1 'topResumedActivity' > "$work/focus" || true
    if grep -Fq "$pkg/.Palette" "$work/focus";then echo "Control did not return success"; exit 1;fi
    echo "Verified Aster command $1, service $2"
}
# Shell is intentionally not an approved caller.
adb shell am start -W -n app.stayawake/.AsterControl --es command on --ei minutes 30
sleep 2
expect off
echo 'Verified untrusted shell request leaves Stay Awake off'
command_from_aster on on
command_from_aster status on
command_from_aster off off
command_from_aster toggle on
command_from_aster toggle off
command_from_aster 30 on
command_from_aster 1 on
sleep 61
expect off
echo 'Verified timed replacement and expiry'
command_from_aster 30 on
adb reboot
timeout 200 adb wait-for-device
timeout 200 sh -c 'until adb shell getprop sys.boot_completed 2>/dev/null | grep -q 1; do sleep 2;done'
adb shell input keyevent 82
sleep 4
expect off
command_from_aster status off
echo 'Verified reboot leaves Stay Awake off'
