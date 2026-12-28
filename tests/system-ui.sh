#!/bin/sh
# On heavily loaded emulators the Android system UI can block input during reboot.
# Only choose Wait for System UI. Never dismiss a failure in either tested app.
wait_for_system_ui(){
    adb shell dumpsys window | grep 'mCurrentFocus' | grep -Fq 'Application Not Responding: com.android.systemui' || return 0
    adb shell uiautomator dump /sdcard/boot-ui.xml >/dev/null || return 0
    adb exec-out cat /sdcard/boot-ui.xml > "$work/boot-ui.xml"
    xy=$(python3 - "$work/boot-ui.xml" <<'PYCODE'
import re,sys,xml.etree.ElementTree as ET
nodes=list(ET.parse(sys.argv[1]).iter("node"))
if any("System UI" in x.get("text","") for x in nodes):
    for x in nodes:
        if x.get("text")=="Wait" and x.get("package")=="android":
            l,t,r,b=map(int,re.findall(r"[0-9]+",x.get("bounds","")))
            print((l+r)//2,(t+b)//2)
            break
PYCODE
)
    if [ -n "$xy" ];then
        echo 'Waiting for Android System UI to finish rebooting'
        adb shell input tap $xy
        sleep 4
    fi
}
