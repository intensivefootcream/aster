## Aster 2.0 on DeX

1. Install over 1.21 and check a saved note, a pin, your selected weather location and any custom alias.
2. Launch from the taskbar and from the assistant over another app. Capture the full display with a sample query. The logo, search and settings should share the top row. There should be no second Aster title, clock or toolbar above it.
3. At wide and half width, try a conversion, a task and two files. Change selection quickly with the arrows and check for stale content. Try protection on a trusted external display. Android may blank protected content on other displays.
4. Type in the middle of a query. Right should move the caret. At the end it should focus a side action. Escape returns to search. Press Ctrl+K to confirm Actions still works.
5. Turn on Minimal mode and restart. Turn it off again. Switch among all themes, enlarge text and move the window between the tablet and monitor. Confirm that weather and calendar restore, the footer stays reachable and the input keeps focus.
6. Disable motion and check the landscape. Compare the day or night sky with the configured location, including a dark theme at noon.

# Aster 1.21 on a phone, tablet or external display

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

- [Aster release](https://github.com/intensivefootcream/aster/releases/tag/v1.21) · [Stay Awake 1.3 pre-release](https://github.com/intensivefootcream/stay-awake/releases/tag/v1.3) · [Stay Awake 1.2](https://github.com/intensivefootcream/stay-awake/releases/tag/v1.2)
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
| Aster | `io.github.intensivefootcream.aster`, 1.21 (22) | `bd109951a69bafdbd0519cc65bd67c799b021e79f4a006190193fabab8a1daf3` |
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

## Upgrade from 1.20

1. Install 1.21 over 1.20. Check that the old subscription card, settings, aliases and dashboard commands are gone. Verify the assistant key still opens search.
2. Check saved chat settings, pins, notes and tasks. A linked usage file should remain on disk. Check that your ordinary search folders still work.
3. Share sample text containing a percentage to Aster. Verify the normal counter opens. Check that the Up arrow from the first task moves to the weather card when visible.

## Assistant and wind

1. Invoke the system assistant from another app. Check that Aster opens the search field without reading the screen.
2. Compare the weather card with the hourly graph. Try a wind threshold above and below current conditions. Check the warning, labelled sustained and gust speeds, the scarf and the static version with animation disabled.
