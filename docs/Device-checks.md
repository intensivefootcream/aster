# Aster 1.20 on a phone, tablet or external display

These checks use the official signed Aster and Stay Awake releases. Use a disposable calendar or an account you control. Do not clear the data of an everyday installation or share signing backups.

## Window sizing

1. On a phone with three-button navigation, open Appearance and scroll to Compact results. Check that the switch and its label stay clear of all three buttons. Rotate the phone and check the theme samples again.
2. Open a task, focus Details and bring up the on-screen keyboard. Resize the window vertically. Check that the fields scroll above the action bar and that Cancel and Save remain visible.
3. On a busy Home screen, move from the last open task to the first quick action. Check that Enter to complete disappears. Move back and verify the task hint returns.

## Keyboard and spacing

1. Open Aster and type `t Buy apples`. Press Enter once. The new task should be highlighted without a dialog. Enter completes it, Ctrl+Z reverses the local change, and F2 edits it. Hold Enter briefly and check that it acts only once.
2. In the task editor, use Ctrl+D to type a due date, Ctrl+R to choose a reminder, Tab and Shift+Tab to move, Ctrl+S to save. Check that the selected task is still visible. Esc should back out one layer at a time.
3. From the first result press ↑ for weather. With no results use ↓ for the first event, ← for the date, → to return and → again for a new event. Test F1 and change sections using the arrows. F6 still cycles through all controls. Check that each focused item has a visible outline. Check sunrise, sunset and feels-like values. Open weather, use ← and → to move the shared chart cursor, and check Home and End. Disable weather animation to verify that the cycling cat and sky remain still. Press Ctrl+, then Ctrl+Tab through all 12 settings sections. Use F6 to change panes.
4. In Minimal mode, compare the spacing around the last card with no tasks, one task and three tasks. Resize the window, try portrait and landscape, and check light and AMOLED themes. A short window can hide cards to keep search results usable.
5. In a direct chat, press Ctrl+K to add context. Use Tab to reach the starter actions, Ctrl+L to return to the message, Shift+Enter for a line break and Ctrl+S for the latest finished reply. Check that Esc returns to the previous query.
6. In a file preview, test Tab, Shift+Tab, PgUp and PgDn. Check that Esc restores search. Verify the Android file chooser separately on the device.

## Install and verify

- [Aster release](https://github.com/intensivefootcream/aster/releases/tag/v1.20) · [Stay Awake 1.3 pre-release](https://github.com/intensivefootcream/stay-awake/releases/tag/v1.3) · [Stay Awake 1.2](https://github.com/intensivefootcream/stay-awake/releases/tag/v1.2)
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
| Aster | `io.github.intensivefootcream.aster`, 1.20 (21) | `bd109951a69bafdbd0519cc65bd67c799b021e79f4a006190193fabab8a1daf3` |
| Stay Awake | `app.stayawake`, 1.3 (4) and original 1.2 | `6cd93cf6a6c533b42735358ef0167084c2bd6fd15d0062056ad1e996124635be` |

## Home and weather

1. On a fresh install, launch Aster from its app icon. Check the three tour steps and Back. Skip and reopen to check that the tour stays dismissed. Replay from Settings → Discover. Existing installations with saved settings should start in search.
2. In Appearance, enable Minimal mode. Pin and unpin a tool with Ctrl+P. Clear the query, try a calculation, then open Tools. With no pins, cards or tasks the window should collapse to the search field and tabs.
3. Set a city in Weather. Try both forecast providers. Check that the icon settles after a few seconds. Disable animation, then reopen. Check both the light and AMOLED themes.
4. Type `wx`, press Enter and tap or drag over the 12-hour chart. Focus the chart and use the arrow keys. Compare the selected hour with the list, including a period that crosses midnight. Test in a narrow split-screen window.
5. Without Stay Awake installed, type `awake` and review the description. Check that Cancel leaves the app unchanged. On the download screen, verify the release before installing.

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

## Real-device checks for screenshots and assistant actions

1. Try Ctrl+Shift+S, cancel Android consent, and verify search is still usable. Repeat with the whole screen. Verify the projection indicator ends before editing.
2. On DeX try `shot window`, select one non-sensitive app if offered and check aspect ratio, shadow, return to Aster and the saved PNG. Check Alt+R, Space, arrows, Enter, Ctrl+S and inspect the saved pixels. Repeat with a cloud folder via Alt+U.
3. Choose `compress` and a test image. Check local JPEG size and original preservation. With your own TinyPNG key verify cancelling sends nothing. Confirm once with a disposable image and check the returned size and account usage.
4. Type `assist`, review the voice transcript, try a short timer, open directions and inspect a message draft without sending. Check missing app feedback on a Wi-Fi tablet.

5. With an image open, resize the DeX window, then switch to an external display. Check that the image editor is centered and Save, Upload and Share remain reachable above the taskbar.
6. Type `color`. Choose a test window. Move the sample with arrows and Shift+arrows, press Enter to copy the HEX value, then Ctrl+Enter to exit. Open a file through `compress`, start Alt+I, cancel with Esc and use Done to return to Aster.

## Subscription dashboards

1. Open Settings → AI & Translate → AI usage. Check Alt+1, Alt+2, Alt+3 on a tablet and use Ctrl+R. On a narrow display verify each page separately.
2. Sign in on the provider page. Select all usage window labels and percentages, then press Ctrl+Enter. Compare the saved remaining amounts with each provider. Test a failed sign-in, a blank selection and an expired timer. Check the last reading time stays unchanged on failure.
3. Press Alt+G for ChatGPT and Alt+D for Claude. Check the default browser opens the correct usage page even when both native apps are installed. Choose Google in the browser. If it lands on chat, use Settings → Usage. Return to Aster and verify that the embedded view stays separate. Check cancellation, switching back and Android split screen.
4. Select percentages with labels and share the text to Aster. Cancel once and check neither snapshot changed. Share again and choose the provider. Check a URL alone never updates Home. Check the default browser, Samsung Internet and Chrome where installed. Try Alt+B in both web chat panels.

5. Check the ChatGPT and Claude marks on Home and the two dashboard headers in light, dark and AMOLED modes. Try a narrow split-screen view.
6. Link a local usage file. Verify that Settings → Files still lists only folders. Update the same file and resume Aster. Verify the original timestamp, an unchanged file, revoked access, an invalid file and disconnecting. Follow the [optional Linux setup](Usage.md) only on a device you control.

## Assistant and wind

1. Enable AI usage and invoke the selected assistant over ChatGPT → Settings → Usage and then Claude → Settings → Usage. Compare every reported percentage and deadline with the source. Try switching providers, a protected screen and a different foreground app. Confirm that no unrelated screen updates either reading. Turn off and clear the readings.
2. Compare the weather card with the hourly graph. Try a wind threshold above and below current conditions. Check the warning, labelled sustained and gust speeds, the scarf and the static version with animation disabled.
