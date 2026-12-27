# Aster 1.8 on a phone, tablet or external display

These checks use the official signed Aster and Stay Awake releases. Use a disposable calendar or an account you control. Do not clear the data of an everyday installation or share signing backups.

## Install and verify

- [Aster release](https://github.com/intensivefootcream/aster/releases/tag/v1.8) · [Stay Awake 1.3 pre-release](https://github.com/intensivefootcream/stay-awake/releases/tag/v1.3) · [Stay Awake 1.2](https://github.com/intensivefootcream/stay-awake/releases/tag/v1.2)
- Use the 1.3 tag directly while it is a pre-release. Record the current timeout, Stay Awake’s duration and the display being used.
- On a development computer with the Android SDK, run the following for each APK. Compare the package, version and signer before installing.

```sh
apksigner verify --print-certs Aster.apk
aapt2 dump badging Aster.apk
apksigner verify --print-certs StayAwake.apk
aapt2 dump badging StayAwake.apk
```

| Application | Package and version | SHA-256 signing certificate |
| --- | --- | --- |
| Aster | `io.github.intensivefootcream.aster`, 1.8 (9) | `bd109951a69bafdbd0519cc65bd67c799b021e79f4a006190193fabab8a1daf3` |
| Stay Awake | `app.stayawake`, 1.3 (4) and original 1.2 | `6cd93cf6a6c533b42735358ef0167084c2bd6fd15d0062056ad1e996124635be` |

## Stay Awake

1. While 1.2 is still installed, run `awake` from Aster. It should open Stay Awake’s manual controls. Choose a default duration and switch it off.
2. Install 1.3 over 1.2. Check that the existing tile and duration remain. Finish Stay Awake’s permission setup in its own app.
3. Run `awake status`, `awake on`, `awake status`, `awake off` and `awake toggle` twice. Compare Aster’s result with the Android notification and tile. A successful command should return to your work without opening the Stay Awake dashboard. Allow four seconds for a start to be confirmed.
4. Run `awake 30`, then `awake 1`. Inspect the countdown. Wait 65 seconds and run `awake status`. Expect Off. Check that the timeout and default duration match your original values.
5. On a test device with USB debugging enabled and Stay Awake off, use the untrusted shell check below. Stay Awake should remain off. Turn debugging off afterwards if you enabled it just for this check.
6. On a test device after saving your work, start a timed session and reboot. Check the original timeout, status and tile. The pre-reboot session should be off.
7. Repeat on the tablet display and an external display. Check actual screen sleep separately from the service state. Test with and without Samsung power saving.

```sh
adb shell am start -W -n app.stayawake/.AsterControl --es command on --ei minutes 30
```

The [automated test](../tests/stay-awake.sh) is only for a disposable emulator. It installs the signed pre-release and reboots the emulator. It checks service state and return to the previous screen. A physical panel staying lit and the exact wording of transient messages require visual checks.

## Calendar and brief

1. Press Ctrl+G, grant read access and select one visible calendar. Confirm that events from unchecked calendars do not appear in home, agenda, search or brief review.
2. Check a recurring occurrence, an all-day item and a meeting near midnight. Compare the display with Android Calendar. Verify the small-screen layout by opening and closing the keyboard.
3. Create a test event through `event Design review`. Choose a writable calendar, set a 15-minute alert and save. Check the time, location and reminder in the native calendar. Remove the test item there after testing. If the calendar syncs, its normal sharing rules apply.
4. Try `event Design review tomorrow at 14:00 for 45 minutes`. Choose **Fill with AI**. Read the outgoing text. Verify the suggested date, duration, destination and notes. Cancel. Nothing should have been written.
5. Type `brief`, switch off event sharing and remove notes. Check the preview. Add one harmless test note and check that only its excerpt is added. Generate if desired. Hide the home agenda before screen sharing or disconnect Calendar to clear selections and the saved brief.
