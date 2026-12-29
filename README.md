<p align="center"><img width="100%" src="docs/images/banner.png" alt="Aster. One search bar for Android."></p>

<p align="center">
  <a href="https://github.com/intensivefootcream/aster/releases/latest"><img alt="Download APK" src="docs/images/badges/download.svg"></a>
  <a href="#compatibility"><img alt="Android 10+" src="docs/images/badges/android.svg"></a>
  <a href="https://github.com/intensivefootcream/aster/releases/latest"><img alt="About 315 KiB" src="docs/images/badges/size.svg"></a>
  <a href="#permissions-and-privacy"><img alt="Local tools work offline" src="docs/images/badges/offline.svg"></a>
  <a href="https://github.com/intensivefootcream/aster/actions/workflows/android.yml"><img alt="Android build" src="https://github.com/intensivefootcream/aster/actions/workflows/android.yml/badge.svg"></a>
</p>

**One Android search bar for your apps, files, calendar, notes, tasks and AI conversations.**

Use Aster on a phone, tablet or desktop display. Press **F1** for keyboard help or type `aliases` to browse commands. Use `f report` to find a document, `pv report` to preview it, or `tr da Good morning` to translate in the same window. Type `ai` and press **Space** for chat. **Esc** brings you back to search.

## The problem

You’re editing a spreadsheet on your tablet. A colleague sends a euro price and a link full of tracking parameters. You want the price in kroner, a short URL and the PDF you saved yesterday. Opening a calculator, a browser and a file manager breaks your train of thought.

## The fix

Open Aster, type `100 EUR to DKK` and press **Enter**. Aster copies the result and closes. Paste it into the spreadsheet. For the link, share it to Aster and review the cleaned address before you copy it.

```mermaid
flowchart TD
    A["Type or share text"] --> B{"What matches?"}
    B --> C["Apps, files, notes and tasks"]
    B --> D["Maths, conversion or text"]
    B --> E["AI or web keyword"]
    C --> F["Open or edit a result"]
    D --> G["Preview and copy"]
    E --> H["Send to chat or open a site"]
```

Aster uses a floating Android activity. Android handles focus, dismissal and input. There is no always-on background process, screen reader or draw-over-other-apps permission.

## What makes it different

| Task | Typical single-purpose workflow | Aster |
| --- | --- | --- |
| Calculate a price | Open a calculator, then copy | Type `12 x 49,95` and press Enter |
| Find a file | Browse to a folder | Find it by name on shared storage or in a selected folder |
| Clean a URL | Edit the query string manually | Preview which URL will be copied |
| Repeat a search | Open a site and find its search field | Type a saved keyword and query |
| Capture a task | Switch to a task list and find the add button | Type `t Order lunch` and press Enter |
| Ask a model | Open a chat client | Send a question, refine the answer and copy a reply in the same window |

## Shortcuts inside dialogs

Look for the key on the action. **Alt+1** through **Alt+0** choose numbered options. Tab and Shift+Tab move between controls, Enter activates the focused control, and Esc backs out. Android controls system pickers, permission prompts and other apps.

| Screen | Keys |
| --- | --- |
| Calendar event | Alt+T creates a task draft, Alt+A adds the event to chat, Esc closes |
| New event | Alt+C calendar, Alt+D date, Alt+S start, Alt+E end, Alt+A all day, Alt+R alert, Alt+I AI draft, Ctrl+D typed schedule |
| Task or note | Ctrl+S save, Ctrl+K more, Esc cancel. For tasks use Ctrl+D to type a due date, Alt+D to pick it, Ctrl+R for local reminders and Alt+X for completion |
| Forecast | Left and right change the hour, Alt+S opens Settings, Esc closes |
| File preview | Alt+S share, Alt+O open, Alt+E edit an image |

## Screenshots and image editing

Type `shot` to choose a capture, `shot window` for a shadow or press **Ctrl+Shift+S**. Approve a single session in [Android’s screen sharing dialog](https://developer.android.com/media/grow/media-projection). Choose an app if offered on Android 14+ or crop a full display capture. Protected surfaces can be blank. If a temporary Android notice appears in a screenshot, try **Capture after 3 seconds**. Aster hides its palette during capture. If Android brings the selected app forward, return to Aster within five minutes. Pending frames live in memory and disappear if Android closes the process.

**Done** or **Ctrl+Enter** closes the editor immediately. After a capture, this also closes the Aster palette. When editing an existing image, you return to Aster. Press **Ctrl+S** first if you want to keep a copy. Esc cancels an active tool, then exits. The editor centers itself above system bars and scrolls when a window is too short to fit all controls.

**Pick a color.** Type `color` or `colour` to capture a screen, or press **Alt+I** inside an image. Drag to sample a pixel. Arrows move one pixel and Shift+arrows move ten. The magnifier shows the edited pixels, including redactions. Press **Enter** or **Copy HEX** to copy `#RRGGBB` and return to editing. RGB values and any alpha are shown separately. For a resized image the sampler uses the working resolution.

Type `compress` to choose a picture or share one to Aster. Aster edits one still frame and scales very large inputs to a device-dependent memory budget, at most 12 megapixels and 6,000 pixels per edge. The original remains unchanged.

| Action | Shortcut |
| --- | --- |
| Crop, highlight or cover with opaque black | Alt+C, Alt+M or Alt+R. Drag a rectangle or use arrows, Shift for bigger steps, Space for the other corner. Enter applies it. |
| Toggle transparent margin and shadow, undo last rectangle | Alt+W, Ctrl+Z |
| Compress, copy, share | Alt+T, Alt+Y, Alt+S |
| Save to Pictures/Aster, choose a local or cloud destination | Ctrl+S, Alt+U |

**Shrink** offers local JPEG at quality 82 with a white background or optional [TinyPNG](https://tinypng.com/developers). Supply your own developer key in **Settings → Discover → TinyPNG**. Android Keystore protects the saved key. Aster asks before sending the edited PNG to [Tinify](https://tinypng.com/developers/reference). The first 500 compressions per month are free. Paid accounts may incur charges. The service makes compressed output available for eight hours. Save or share the compressed copy before making another edit. Editing again returns to the source pixels and applied rectangles.

Temporary exports live in private cache. Aster expires access after 24 hours and cleans up old exports during subsequent exports. The Android picker controls available storage providers, including cloud drives. The selected provider handles syncing. Aster does not host public links.

## Assistant actions

Type `assist` or press **Ctrl+M** to speak through the installed Android recognizer. Aster requests offline recognition, which [the recognizer can ignore](https://developer.android.com/reference/android/speech/RecognizerIntent#EXTRA_PREFER_OFFLINE). Review the transcript and select a result before activation. Aster has no always-on microphone or wake word.

| Try | What happens |
| --- | --- |
| `timer 15 minutes tea`, `alarm 07:30`, `wake me up at 6:45 pm`, `alarms` | Hand off to a compatible clock app |
| `remind me in 20 minutes to call Alex` | Open a local task draft with the reminder ready to review |
| `directions to Studio 4`, `map Copenhagen` | Start a Google Maps directions request or open a map app |
| `call 12345678`, `sms 12345678 On my way`, `email alex@example.org Hello` | Open a dialler or draft. The receiving app controls final sending and may ignore supplied text |
| `battery`, `wifi`, `open calendar` | Check charge, open network controls or search installed apps |

These are English command patterns. They work without an AI account. Speech support and available apps vary by device. Aster does not read other apps’ notifications or control smart homes.

[What changes when you choose Aster as your default assistant](docs/UX.md)

## AI usage on Home

**Optional local sync.** Type **usage link** to connect [readings from Codex or Claude Code](docs/Usage.md). This requires a separate Linux environment. Codex can refresh every 15 minutes while the helper runs. Claude Code updates after responses in an active session. The regular Android apps alone cannot provide automatic updates. Aster displays a Codex reading as Codex because some plans have different limits.

Type **usage** or open **Settings → AI & Translate → AI usage**. On a tablet, ChatGPT and Claude can appear side by side. Use **usage chatgpt** or **usage claude** for one provider.

| Action | Key |
| --- | --- |
| Focus ChatGPT, Claude or both on wide screens | Alt+1, Alt+2, Alt+3 |
| Open ChatGPT or Claude in a full browser | Alt+G or Alt+D |
| Reload embedded dashboards and check linked files | Ctrl+R |
| Switch between ChatGPT and Codex dashboards | Alt+C |
| Open the current provider in a browser | Alt+B |
| Save selected labels in an embedded page, or switch back from browser mode | Ctrl+Enter |
| Sign-in help | Alt+I |
| Link or disconnect local readings | Alt+L |
| Manage saved readings and the assistant reader | Alt+H |
| Close | Esc |

**Continue with Google.** Choose **Browser sign-in ↗** above the provider page before starting sign-in. In your regular browser choose **Continue with Google** and finish sign-in there. If a provider requests a popup inside Aster, a user gesture can open the provider’s starting page in the browser. Choose Google again there. Aster never forwards a popup URL or transfers cookies. [Google requires an external user agent](https://developers.google.com/identity/protocols/oauth2/policies). Aster remembers browser mode separately for each provider. Choose **Use in Aster** to return to a separate embedded session.

**Live pages.** The [ChatGPT](https://chatgpt.com/settings/usage) and [Claude](https://claude.ai/settings/usage) pages show provider information. If sign-in lands on the chat screen, open Settings → Usage or use the same browser shortcut again. Aster cannot reuse a native app login. Some accounts have a [separate Codex dashboard](https://chatgpt.com/codex/settings/usage). Only use that reading for the allowance it represents.

**Home snapshots.** Select the English window labels, percentages used or left, and any reset times together on one dashboard. In a browser, choose **Share → Aster** on the selected text, or the **Aster** text action if available. Check the numbers and select the provider to save. A URL alone contains no usage data. If a site makes its figures unselectable, this option cannot read them. In an embedded page, press **Ctrl+Enter** or **Save to Home**. Repeat for the other provider. This replaces the previous snapshot for that provider, including any omitted windows. The card shows the remaining allowance, age of each reading and countdowns. Expired readings ask for a refresh. Opening a page alone never updates the saved snapshot. Aster does not poll provider websites in the background.

**Optional assistant shortcut on Android 12+.** Choose **Home options → Enable assistant reader**. Select Aster as the digital assistant and allow screen text. Invoke the assistant key or gesture with the usage screen open in the ChatGPT or Claude app. In Chrome and Samsung Internet this also requires Android to supply a recognised usage URL and readable labels. Existing assistant users can enable browser support separately in Home options. Protected pages, missing labels and unsupported screens can prevent updates. This is experimental.

**Privacy.** The panel uses Aster’s WebView cookies and site storage. Clear these in **AI & Translate → Clear web sessions**. The Home action reads your selection on a recognised usage page without using the clipboard. With [Android Assist](https://developer.android.com/training/articles/assistant) enabled, Android can supply the foreground app’s view hierarchy at invocation. Aster checks the package and, for supported browsers, the page address before looking for usage labels. It stores percentages, reset deadlines, source labels, reading times and any linked document references for this card. **Home options → Turn off and clear readings** removes them. No accessibility service, API key, desktop helper or screenshot is required.

![Aster Home with two example subscriptions, allowance bars and separate reset times](docs/images/usageHome.jpg)

*Android 15 emulator with example readings. The displayed percentages are sample data.*

## Screens

| Type `assist` for commands | Type `shot` for capture options |
| --- | --- |
| ![Assistant commands including speech, timers, alarms and navigation](docs/images/assistantTools.jpg) | ![Capture the screen, add a shadow, wait three seconds or open an image](docs/images/captureOptions.jpg) |

**Make a copy safe to share.** Press **Alt+R** and adjust each corner with the arrow keys. **Space** switches corners. **Enter** covers the selection in black. Check the result before pressing **Alt+S** to share.

![Aster image editor with a highlighted time, covered guest code, window shadow and shortcut labels on each tool](docs/images/imageEditor.jpg)

**Sample a pixel.** Press **Alt+I**, use the arrow keys to position the magnifier, then press **Enter** to copy HEX. [Phone layout](docs/images/phoneStudio.jpg) · [Short window](docs/images/shortStudio.jpg)

![The magnifier, color swatch and RGB values in the Aster editor](docs/images/colorPicker.jpg)

**Turn an event into a task.** Press **Alt+T** in the [event details](docs/images/eventDetails.jpg), **Ctrl+R** for a reminder and **Ctrl+S** to save.

**Start on Home.** Press ↑ from the first task to reach AI usage when enabled, weather, the brief and upcoming events. With no results, ↓ enters the first card. Use ← and → from an event to reach the calendar and the new event button. Press F1 for the full guide.

| Minimal mode with two open tasks | Hourly temperature, rain and wind |
| --- | --- |
| ![Aster with two upcoming events, the weather and two tasks](docs/images/minimalDay.jpg) | ![The same hour highlighted on three linked forecast charts](docs/images/forecastDetails.jpg) |

Turn on **Settings → Appearance → Minimal mode** for just your cards, tasks and pins. [See how Home shrinks when there are no tasks](docs/images/quietDay.jpg). Type to search, or open **Tools** for the full list.

| Appearance | Keyboard shortcuts |
| --- | --- |
| ![Four theme previews and switches for Home and result spacing](docs/images/themes.jpg) | ![Shortcut guide with topic tabs and keycaps](docs/images/keyboardGuide.jpg) |

[Phone settings](docs/images/phoneSettings.jpg) · [Light theme](docs/images/light.jpg) · [First launch](docs/images/welcome.jpg) · [Cycling cat animation preview](docs/images/cycling.gif)

**Capture and finish work.** Type `t Prepare the workshop`, press **Enter** to save, then **Enter** on the selected task to complete it. **F2** opens the editor. **Ctrl+Z** undoes a local completion.

| Edit a task | Review an event and a scheduling conflict |
| --- | --- |
| ![Task title, notes, due date, reminder and actions](docs/images/newtask.jpg) | ![Calendar editor with an overlapping event warning](docs/images/eventForm.jpg) |

[See the action bar in a short window](docs/images/shortEditor.jpg) · [Connect other apps or import a note](docs/Connections.md)

**Preview files in place.** Select a document and press **Ctrl+Enter**. Keep the pane open and use **↑ ↓** to compare files. Press **Esc** to return to the search.

![A file preview beside matching search results](docs/images/preview.jpg)

| Start with a question or draft | Follow up in the same conversation |
| --- | --- |
| ![Aster chat composer](docs/images/chatHome.jpg) | ![Aster chat with a follow-up](docs/images/chat.jpg) |

These are Android 15 emulator screenshots of Aster 1.14 through 1.19. The calendars, documents, weather and chat replies are test examples. The animation link is a preview. Actual keyboard and system bar layouts vary by device.

## Installation

1. Download **Aster.apk** from the [latest release](https://github.com/intensivefootcream/aster/releases/latest) on your Android device. The APK is signed for updates. Check its SHA-256 against the release notes.
2. Open it in My Files. If prompted, allow that installer to install unknown apps only for this installation, then revoke the permission. [Samsung Auto Blocker](https://www.samsung.com/us/support/answer/ANS10003636/) and managed-device policies can restrict sideloading.
3. Launch Aster from its app icon for a short, skippable tour. Replay it in **Settings → Discover → Quick tour**. Press **Ctrl+,** or use the sliders. Open **Permissions** to see current access. You can also type `permissions` in the palette and press Enter. There is no required first-run grant.
4. To search shared internal storage and mounted SD cards on Android 11+, select **All files access → Enable**, turn the Android switch on for Aster, then return. Choose **Selected folders** instead if you prefer limited access. On Android 10 use the folder option.
5. For [Samsung’s default assistant](https://www.samsung.com/us/support/answer/ANS10001575/), choose **Default digital assistant**. In Android, tap **Digital assistant app** twice and select **Aster**. Return to check for **Active**. This changes your existing assistant. If needed, try **Launch & keys → Request assistant role**. For a separate shortcut add the Quick Settings tile or pin Aster to the DeX taskbar.
6. In **Appearance**, try a theme. Settings stays open. Use **Ctrl+1–9** to change sections. **Discover** loads examples directly into the palette.

Read the [usability review and design references](docs/UX.md) for the reasoning behind the changes.

## Automatic updates

Open **Settings → Updates → Automatic updates** or type `updates` and press Enter. Choose **Check now** for a one-time check. Versions before 1.1 need one manual upgrade to gain this feature.

| Mode | Behaviour |
| --- | --- |
| Off (default) | No scheduled checks. Manual checks are available. |
| Check daily | On launch, check GitHub for a newer stable version once every 24 hours. Choose whether to install it. |
| Auto-install | On the same schedule, download, verify and request installation of newer signed versions. Aster can close during installation. |

For in-app installation, you must allow Aster as an installation source in Android. [Android decides whether further confirmation is required](https://developer.android.com/reference/android/content/pm/PackageInstaller.SessionParams). On Android 10 and 11 expect a confirmation. If you prefer to keep installation access off, use the GitHub download link. Changing the mode to Off stops future automatic checks. You can revoke installation access separately in Android settings.

Checks use the [GitHub Releases API](https://docs.github.com/en/rest/releases/releases) without credentials, while Aster is open. The updater checks the asset name, file size, SHA-256 digest, application ID, higher version code and matching signing certificate. It only accepts this repository's release URL and HTTPS redirects to GitHub's release storage. Short sessions or no connection can delay an update. Use Check now to retry.

## Permissions and privacy

| Access | What it does | Required? |
| --- | --- | --- |
| Foreground service and media projection | Capture a single frame, without audio, then stop | Declared at install. Android asks before each session |
| [Set alarms](https://developer.android.com/guide/components/intents-common#Clock) | Ask Clock to handle a timer or alarm | Declared at install |
| Images and uploads | Pick or receive individual images. TinyPNG receives the edited PNG only after confirmation | Optional. No broad photo access needed |
| Internet and network state | Fetches [ECB rates](https://www.ecb.europa.eu/stats/eurofxref/eurofxref-daily.xml), checks GitHub for app updates or sends chat messages and recent context to the selected provider | Built in. Currency refresh defaults to on. App updates default to off |
| [Calendar read access](https://developer.android.com/identity/providers/calendar-provider) | Loads visible calendar names and selected occurrences in this Android profile. Android grants access at the calendar provider level. Aster filters what it shows | Optional. Requested when you connect |
| Calendar write access | Insert the reviewed event and optional alert in the selected calendar. Android’s permission is broader than Aster’s add-only interface | Optional. Requested on the first save if needed |
| Approximate location | Determines the forecast area while Aster is open. No precise or background location permission | Optional. Use a fixed city instead |
| [Notifications](https://developer.android.com/develop/ui/views/notifications/notification-permission) | Local task alerts can show the title and time. The notification is marked private on the lock screen | Optional. Android 13+ asks before allowing delivery |
| [Alarms & reminders](https://developer.android.com/develop/background-work/services/alarms) | Schedules the next reminder. Android can delay approximate alarms | Optional special access on Android 12+ for exact timing |
| Boot completed | Restores pending local reminders after restart | Built in |
| [All files access](https://developer.android.com/training/data-storage/manage-all-files) | Android grants broad read and write access to shared storage. Aster only scans names and metadata and opens or shares files you select | Optional on Android 11+ |
| [Launcher visibility](https://developer.android.com/guide/topics/manifest/queries-element) | Matches launchable apps in the current profile | Built in, no all-packages permission |
| [Folder picker](https://developer.android.com/training/data-storage/shared/documents-files) | Retains read access to selected folder trees until you forget them | Optional |
| Request install packages | Pass a verified Aster update to Android’s package installer | Optional special access |
| Update packages without user action | Ask Android 12+ to update Aster automatically when Auto-install is enabled | Declared at install. Android may require confirmation |
| [Media volume](https://developer.android.com/reference/android/media/AudioManager) | Changes the media stream only on request | Modify audio settings is granted at installation |
| [Device administrator](https://developer.android.com/reference/android/app/admin/DevicePolicyManager#lockNow()) | Requests only the force-lock policy. May require a PIN, pattern or password to unlock | Optional. Disable in Settings → Permissions before uninstalling |
| [SongHop](https://github.com/intensivefootcream/songhop) and [Stay Awake](https://github.com/intensivefootcream/stay-awake) | Recognises both named packages. Send a selected music link or control a Stay Awake session | Optional. Install separately |
| Digital assistant, Quick Settings | Launch Aster. Optional assistant shortcut uses screen text at invocation | Optional |
| Text sharing and task accounts | Finds installed text-sharing destinations. The optional Google account picker requests Tasks access for the selected account. Microsoft uses delegated Tasks.ReadWrite | No broad contacts or account-list permission |
| Clipboard | Reads text on Use current clipboard or when you run Clean link, Translate or SongHop without an argument. Writes or clears it only on command | Optional. No background reads |

The filename index stays in memory. Aster reuses it for up to five minutes between visits and checks for access changes on return. Use **File search → Rescan files** for immediate changes. Aster skips Android/data and Android/obb on shared volumes. A cloud document provider may contact its own servers. Aster does not upload documents, contacts, clipboard history or app lists. It has no analytics, shared developer credentials or developer server. AI and task accounts are optional. Saved snippets, pinned IDs, quicklinks and rates live in private app preferences with backup disabled. Snippets are plain text. Keep passwords elsewhere.

**Clipboard** opens with Ctrl+Shift+V or `clip`. Select **Use current clipboard** to paste, count, clean a URL, prepare an AI prompt or save text. Aster refuses clips marked sensitive by the source app. Apps can omit that flag, so keep secrets out of saved clips. Only text you explicitly save goes into the searchable list. Aster encrypts that list with Android Keystore and retains the most recent 20 distinct clips, up to 8,000 UTF-16 code units each. Use `clip invoice` to search, Enter to copy, or Ctrl+K to inspect and delete a saved clip. Clearing the Android clipboard and clearing saved clips are separate actions.

**Use a fresh copy.** Copy a message that contains a URL, open Aster and type `clean`. Press Enter to review the first web link without trackers, then Enter to copy it. For translation, copy a passage of up to 5,000 characters and run `translate` for the default language or `tr da` for Danish. The first Enter reads the text. Review or edit it before pressing Enter again to send it to Google. You can also tap **Clean link** or **Google Translate** to load the clipboard.

There is no background clipboard monitor. Aster cannot import Samsung Keyboard’s previous entries. [Android restricts clipboard access](https://developer.android.com/privacy-and-security/risks/secure-clipboard-handling) outside the foreground.

## Calendar and daily brief

1. Press **Ctrl+G**, tap **Calendar** or go to **Settings → Calendar → Device calendars**. Choose **Connect**. Aster initially uses the readable calendars visible in this Android profile. Use **Choose** to check only those you want. If a calendar is missing, verify Android calendar sync, account visibility and work-profile policy.
2. On wide screens the card shows up to two upcoming occurrences. Tap the date for the seven-day agenda or an event for details. Type `agenda review` to filter by title, location or calendar. Normal search includes upcoming events. The calendar provider expands recurring entries. Declined and cancelled events are excluded.
3. Type `event Design review` or tap **+**. Pick a writable calendar, a date and a start time. Tap the end time for durations or a custom end. Set the location, description and optional calendar alert. All-day entries span one calendar date. Save with **Ctrl+S** or **Save event**. Aster flags overlaps with busy timed events in the loaded seven days. Your calendar app handles alerts. Use that app for recurrence, attendee invitations, changes or deletion.
4. For a draft, try `event Design review tomorrow at 14:00 for 45 minutes` → **Fill with AI**. Review the text and send it to the direct AI provider you configured. Check suggested dates, title, times, location, agenda and alert. The model cannot select a calendar or save an event. In chat, **Save → New calendar event** starts from a reply. To prepare for an event use **+ → Add calendar event to chat** and review the draft before sending it.

**Daily brief.** With calendars connected, two sentences count the remaining busy timed events and highlight an overlap, a due task or a gap. All-day events appear in the agenda and are excluded from this count. This runs on the device. Tap the brief or type `brief` to personalise it with AI. The editor previews the outgoing text. Choose whether to include today’s event titles and times (up to 24), open task titles and dates (up to 12) and up to three notes (700 characters each). No AI request runs when you merely open Aster. A direct AI connection is required. The request is separate from your chat history.

The generated brief is encrypted on the device. Aster falls back to local text when its inputs change, including the day, task edits or an event crossing its start or end time. Use **Remove AI brief** to clear it. **Settings → Calendar** lets you hide the agenda or brief, or disconnect. Aster does not upload the event index. The calendar account you choose may sync saved events to a server and other calendar users may be able to read them.

## Home and weather

**Prefer a quieter start?** Turn on **Settings → Appearance → Minimal mode**. This hides automatic tool suggestions on the **All** tab while search is empty. Your agenda, brief, configured weather and open tasks stay in place. If there are no cards, tasks or pins, the window shrinks to the search field and category tabs.

- Type a calculation, conversion or command as usual. Clear the query to return to the smaller window.
- Open **Tools** to browse the full list. Select a tool or app and press **Ctrl+P** to pin it to Home. Use the same shortcut to unpin it.
- Type `wx` to set up weather. Minimal mode hides the initial weather setup prompt.
- Turn Minimal mode off to restore suggestions. **Compact results** only changes row spacing.

### Weather setup

The card shows the forecast, feels-like temperature, sunrise and sunset with a 12-hour rain chart when space allows. Sunrise and sunset are calculated on the device from the same rounded coordinates. These are estimates for a flat horizon, shown in your device time zone. Open-Meteo provides apparent temperature. For MET Norway, Aster estimates how it feels in the shade from temperature, humidity and sustained wind. Previously cached data may lack this reading until the next refresh.

The expanded forecast aligns three plots to the same hour. Dashed lines show apparent temperature and gusts. The table below lists the rest of the day. Tap the card or type `wx` and press Enter. Tap or drag across the larger chart to see the temperature, precipitation and wind for that hour. With the chart focused, use ← or →. The chart continues past midnight even though the summary covers the rest of today.

- Bar height represents forecast precipitation in millimetres for each hour. The tallest bar sets the scale, with a minimum scale of 1 mm.
- A dot means at least a 50% chance of precipitation. Some providers omit probabilities. A faint dash means zero forecast precipitation. × marks missing hours.
- The sky and the small cycling cat animate briefly. Stronger wind speeds up the pedals and scarf. Turn off **Settings → Weather → Animate weather** to keep them still.

1. Tap **Set up local weather** or type `wx` and press Enter. Choose **Forecast provider** in Weather settings.
2. Choose **Current location → Use** to allow approximate location while Aster is open. Alternatively, choose **Fixed city**, enter a city and country or a latitude and longitude, and select the match. Android’s geocoder may use the network to look up a city.
3. Set **Cycling wind limit** to your preference. The default flags wind of at least 25 km/h or gusts of at least 37.5 km/h where available. This is a personal threshold. It cannot account for route direction, shelter or local riding conditions.
4. The home card shows the current forecast hour and groups the rest of the day into likely wet or windy periods. Aster highlights hours with at least 0.1 mm precipitation or a probability of at least 50% when supplied. Tap the card for hourly temperatures, precipitation and wind. Times follow the device time zone. "Now" covers the current forecast hour. These are forecasts, not observations.

Aster adapts [MET Norway Locationforecast](https://api.met.no/weatherapi/locationforecast/2.0/documentation), the forecast source used by Yr, or [Open-Meteo](https://open-meteo.com/en/docs) data under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). The [Open-Meteo free endpoint](https://open-meteo.com/en/terms) is for non-commercial use. Aster is independent of the providers.

The selected provider receives your IP address and coordinates rounded to two decimal places. Aster stores the last area and forecast encrypted on the device. It checks for weather only while open, reusing cached data for at least 30 minutes at the same location and respecting later expiry times. **Weather → Hide** clears the saved area and forecast. On very short windows the card yields space to search. Type `wx` to open it.

## Notes and tasks

**Quick capture.** Type `t Send the proposal` and press Enter once to save on this device. To add details first, press Ctrl+Enter or F2 instead. Empty titles, multiline text and titles over 140 characters open the editor. For notes, use `n Design review`, press Enter to write the body and Ctrl+S to save.

**Complete a task.** Use ↑ and ↓ to select a task on Home or in search, then press Enter to complete or reopen it. The checkbox does the same. Press Ctrl+Z immediately after a local toggle to undo it, including its previous reminder. Typing a new query or making another local change clears this undo. A normal reopen leaves the reminder off. Remote changes go to the connected list.

**Edit a task.** Press Ctrl+Enter or F2, or tap the title. Ctrl+D focuses the due date. Ctrl+R opens local reminders. Ctrl+K opens more actions. Save with Ctrl+S or Ctrl+Enter. Type `notes` or `tasks` to browse. Home shows up to three open tasks, ordered by reminder or due date. Change this in **Notes & tasks → Tasks on home**.

**Set a reminder.** Edit a local task, select **Remind me** and choose 10 minutes, 30 minutes, one hour, a morning or evening time, or a custom date and time. A due date alone sends no notification. The alert is a one-time event stored as a fixed instant. Complete or delete the task to cancel it. Aster opens the task when you tap its notification. Remote reminders stay with the original provider.

**Delivery.** Check **Settings → Permissions → Weather and reminders**. Allow notifications and, if precise timing matters, **Alarms & reminders**. Approximate alarms may arrive late. After force-stopping Aster or changing alarm access, reopen Aster so it can schedule the next pending reminder. Android and device power management still affect delivery.

| Command | What it does |
| --- | --- |
| `notes budget`, `tasks budget` | Find matching notes or tasks |
| `organizer` | Open Notes & tasks in Settings |
| `gtasks`, `msdo` | Connect or search the selected Google Tasks or Microsoft To Do list |
| `keep`, `snote`, `remind` | Open Google Keep, Samsung Notes or Samsung Reminder. Add text to share a copy when supported |
| `extract` followed by notes | Request a task list from your selected AI provider |

**Turn a note into tasks.** In chat, tap **+ → Turn a note into tasks**. Choose a note and review the draft. Press Send. Under the reply, choose **Save → Choose tasks from reply**. Deselect any lines you do not want before adding the tasks. Use **Update a note or task** to replace the body of a specific item after review. Inside chat, `find notes budget` and `find tasks budget` run local searches without sending the search phrase to a model.

**What syncs.** Aster encrypts local notes and tasks with Android Keystore. They stay on the device and are removed if you clear app data or uninstall. Share important items to a trusted destination. Google Tasks and Microsoft To Do can connect to one list at a time with user-owned setup. Remote edits go to the provider when you save. Samsung Reminder can surface through a synced Microsoft list. Samsung Notes and personal Keep notes use shared copies. Aster cannot edit their private originals.

Read the [connection guide](docs/Connections.md) for permissions, account setup, limits and sharing options.

## AI and translation

Open **Settings → AI & Translate → AI provider** and choose **ChatGPT, Claude, Gemini, DeepSeek or Mistral**.

- **Continue with ChatGPT** uses [OpenAI’s open-source plan flow](https://developers.openai.com/siwc/token-sharing-open-source). Eligible users can approve plan access in the system browser without pasting an API key. Return to Aster and choose a model. Account access, availability and plan limits apply. ChatGPT plan replies appear as they arrive. Your separate ChatGPT history is unavailable to Aster.
- **Use an API key** gives direct replies for the named providers. The app supplies the provider address and a suggested model. A personal key can incur separate charges. An ordinary Claude subscription does not provide API credentials.
- **Use web panel in Aster** can copy your entered text and display the provider’s website inside the palette. Paste and send it there. In a ChatGPT or Claude web panel, press **Alt+B** to sign in and continue in the browser. Aster does not read website replies or inherit your browser cookies.
- **Custom connection** accepts an HTTPS Chat Completions endpoint. Changing providers replaces the active API key. Use **ChatGPT accounts** to sign out of a saved plan separately.

### Your first conversation

1. **Ask.** Type `ai` and press Space. The chat box opens immediately. Type `How do I find my budget PDF?` and press Enter. You can also use **Ctrl+J**. On first use, select a provider.
2. **Follow up.** Type `Can I preview it here?` in the input below the reply. Press Enter to send. Shift+Enter inserts a line break. The + button lets you paste text or select a note or task. Aster only reads the clipboard on request.
3. **Use the answer.** Copy a reply without closing the chat. Esc returns to search. Press Ctrl+J to resume the conversation and draft while the palette is open. A pending reply can continue in the meantime.
4. **Change topics.** Choose **New chat** or press Ctrl+N in chat and confirm. Use Stop to interrupt a reply. Stopping cannot recall a message already sent to a provider. Retry resends the failed question, and Edit puts it back into the composer.

**What the model sees.** Each direct request includes the [Aster guide](app/src/main/java/io/github/intensivefootcream/aster/Conversation.java), your message and up to 12 recent completed exchanges. The new message and prior turns share a 60,000 UTF-16 code unit budget. The oldest complete pairs are omitted first. Longer chats can increase usage. Failed and stopped turns are excluded. The transcript stays in memory during this palette session. Closing the activity, starting a new chat or switching providers, accounts or models clears that local context. Providers have their own data policies.

Open **Settings → AI & Translate → How Aster helps** to read the instructions. They explain Aster commands, ask for concise replies in your language and describe the limits of the assistant. The model cannot operate your device or inspect your screen, clipboard, notebook or files on its own. It can suggest what to type next. Only send text you can share.

Web mode runs the provider’s own website. Its session, input and history are separate from native chat. Aster does not inject instructions into that site.

### Translation and connections

**Google Translate** displays the official website inside Aster. Try `tr da Good morning` for Danish or `translate` followed by text for the default target. Google receives the selected text in a URL after confirmation. No key is required. Google may ask for cookie consent. When connected to a direct AI provider, a second result lets you ask that provider for plain text translation instead.

**Privacy.** The app stores API keys and ChatGPT tokens encrypted with Android Keystore. ChatGPT uses a temporary listener on the local device, OAuth with PKCE and a per-installation identifier. Sign out under ChatGPT accounts to clear renewable credentials. Account labels and registration identifiers remain for future sign-in. [Manage ChatGPT usage](https://chatgpt.com/settings/usage) to review limits. Website cookies and local storage are separate. Clear them in **AI & Translate → Clear web sessions**. Only share text you can disclose to your provider.

## Usage

| Command | Result |
| --- | --- |
| `aliases` | Explore built-in command shortcuts |
| `f budget`, `files ext:pdf plan` | Search files directly from All. Try `find` or `file` too |
| `pv invoice`, Ctrl+Enter | Press Enter on a preview result or Ctrl+Enter on any selected file |
| `clean`, `clean link` | Read a copied URL and review the cleaned address |
| `translate`, `tr da` | Review clipboard text for translation into the default language or Danish |
| `a maps`, `app settings` | Search installed apps only |
| `vol 40`, `v +10`, `volume down` | Adjust media to the nearest supported level |
| `mute`, `unmute` | Mute or restore media without changing ringer volume |
| `lock` | Enable lock-only access once, then run again to lock |
| `song`, `sh` | Read a copied music link on Enter and pass only the recognised URL to SongHop |
| `song` followed by a URL | Send a pasted link without reading the clipboard |
| `awake`, `sa` | Keep the screen on with Stay Awake 1.3, open 1.2 for its manual switch or see the optional download |

**Your own aliases.** Select an app or tool in All, press Ctrl+K and choose Set alias. Assign `docs` to Search files and type `docs contract` directly. Prefix commands such as Count text also accept a custom alias with arguments. A custom alias for Ask AI also opens chat with Space. Review saved keywords under Settings → Shortcuts.

**File previews.** Click **Preview** or press **Ctrl+Enter**. In windows at least 770 dp wide, Aster expands to the right and shifts left only as needed to fit. In narrower windows, the preview takes the place of the results. Use **Page Up** and **Page Down** to scroll, **↑ ↓** to move between files and **Esc** to close the pane. **Open file** launches the system viewer.

Results show an extension or MIME type and size, when supplied. Text previews show up to 12 KiB, images and videos use thumbnails, PDFs use an isolated first-page renderer. Other formats can be opened in an external viewer. Some providers cannot supply a thumbnail or seekable file.

**Stay Awake** is an optional Android app that keeps your screen on while you follow a recipe, read a document or give a presentation. Type `awake` or open **Settings → Launch & keys → Stay Awake** for the download or update option. [Download the compatible APK](https://github.com/intensivefootcream/stay-awake/releases/download/v1.3/StayAwake.apk) · [Read the 1.3 pre-release notes](https://github.com/intensivefootcream/stay-awake/releases/tag/v1.3). Install it separately, or over 1.2, and check its permissions. Try `awake 30`, `awake 2h`, `awake toggle`, `awake off` or `awake status`. Stay Awake checks the caller and signing certificate. Aster displays a returned failure reason when available. With 1.2 installed, `awake` still opens the manual switch. [See the device test plan](docs/Device-checks.md).

### More commands

| Type or press | Result |
| --- | --- |
| `12x4`, `12 × 4`, `(12 + 4) x 3` | Inline calculation |
| `15% of 240`, `200 + 25%` | 36 and 250 |
| `sqrt(81)`, `2^8`, `sin(pi/2)` | Scientific maths in radians. A comma or dot is a decimal separator |
| `€100 to DKK`, `100 USD to TRY` | Dated ECB reference conversion. Use ISO codes for clarity. $ means USD |
| `10km to miles`, `72 f to c`, `5 ft to cm` | Unit conversion. Gallons are US gallons and data units are decimal |
| `time Istanbul`, `time New York` | Current time in an IANA zone city |
| `count Hello world` | Words and Unicode code points with and without whitespace. Joined emoji may count as multiple characters |
| `upper text`, `lower TEXT` | Copy transformed text |
| Paste a web URL or use `clean` | Strip known tracking keys, including UTM and click IDs. Some Google redirect links unwrap to their destination |
| `g`, `gm`, `yt`, `wiki` followed by a space and a query | Google, Maps, YouTube or Wikipedia |
| Ctrl+G, `cal`, `agenda`, `events` | Browse the week or filter upcoming events |
| `event` followed by a description | Prepare an event, optionally using AI |
| `brief` | Review today and choose context to send |
| `wx`, `weather`, `forecast` | View the hourly forecast or set up weather |
| ↑ ↓ on Home | Move through cards and results. From the first task, ↑ selects weather when shown. With no results, ↓ enters the first card |
| ← → from an event | Focus the calendar or new event button. The opposite arrow returns to the event |
| F1 | Keyboard shortcuts. Switch topics with ← and →, scroll with ↑ and ↓ |
| F6 | Cycle through Home controls including the toolbar |
| Ctrl+T / Ctrl+N | Search tasks / notes |
| `t Buy milk` + Enter | Save a short local task immediately |
| Enter on a task / Ctrl+Enter or F2 | Complete or reopen / edit |
| Ctrl+Z after a local toggle | Undo the last completion or reopen |
| Ctrl+D / Ctrl+R in the task editor | Type the date / choose a reminder |
| Ctrl+E / Ctrl+B / Ctrl+W | New event / daily brief / weather |
| Ctrl+D in an event | Type the date, start and end times |
| Tab / Shift+Tab inside panels | Move forward / backward through controls |
| Ctrl+Tab / Ctrl+Shift+Tab in Settings | Next / previous section. ← and → switch panes on wide screens. F6 also switches panes |
| PgUp / PgDn | Move through results or scroll panel content |
| Ctrl+K / Ctrl+L in direct chat | Attach context / focus message |
| Ctrl+S / Ctrl+. in direct chat | Use the latest finished reply / stop generation |
| Ctrl+S or Ctrl+Enter in the editor | Save the current task or note |
| Ctrl+J or `ai` then Space | Open chat or resume your draft |
| Paste a complete `ai question` into search | Enter sends a direct request. Edit in chat opens a draft |
| In chat, Enter / Shift+Enter / Ctrl+N | Send / insert a line break / start a new conversation |
| `summary`, `reply`, `extract`, `rewrite`, `explain` plus text | Send a writing request into chat with a direct provider |
| `tr en Godmorgen`, `tr tr Good morning` | Open Google Translate for English or Turkish |
| `today + 2 weeks`, `2028-02-29 - 1 year` | Calculate a date and day of week |
| `case project status update` | Choose title, camel, snake, kebab, upper or lower case |
| `#65D7C6`, `encode café & tea`, `decode a%20b` | Convert a colour or a URL component |
| `ext:pdf budget` in Files | Restrict filename search by extension. Use Ctrl+K to share or copy the name or folder path |
| **New quicklink** | Create a keyword for a site, e.g. `gh` with `https://github.com/search?q={q}` |
| Ctrl+Shift+V or `clip` | Use current text or search manually saved clips |
| **New snippet** | Use a keyword with placeholders such as `{date}`, `{tomorrow}` and `{time}` |
| Tab / Shift+Tab or Ctrl+1–4 | Cycle through or jump to All, Apps, Files and Tools |
| ↑ / ↓, Enter, Esc | Select, run, go back one layer, clear search or dismiss an empty palette |
| Ctrl+K or long press | Actions including Set alias for apps and tools, pin, share and delete where applicable |
| Ctrl+P, Ctrl+L, Ctrl+, | Pin, select input or open settings |

Shortcuts work while Aster has focus. Android permission screens, other apps and websites in the web panel have their own keyboard behaviour.

The palette supports Midnight, AMOLED black, Light and system appearance. Search for an app by name or initials. The All tab includes filenames after two characters. The Files tab also lists them without a query.

## Troubleshooting

<details><summary>The keyboard shortcut opens Samsung Finder</summary>

Aster handles shortcuts while focused. If your keyboard or One UI offers an app shortcut, assign Aster there. The assistant key may work after you change the default assistant. Otherwise use the taskbar or tile. Restore your previous assistant under Android’s default apps.
</details>

<details><summary>The preview is black on my external display</summary>

Aster blocks screenshots and display on non-secure screens while a file preview is open. If you trust the display and are comfortable allowing captures, switch off **Settings → File search → Protect previews**. Turn it back on for sensitive documents.
</details>

<details><summary>My file is missing</summary>

Android blocks the [folder picker](https://developer.android.com/training/data-storage/shared/documents-files) from selecting the internal storage root, Downloads root and some SD card roots. If you see “Can’t use this folder”, return to **Permissions → All files access** for broad search, or choose a permitted subfolder. Check **File search** for mounted volumes and use **Rescan files**. Aster searches filenames. The Files list shows the first 200 matches. Narrow your query for more specific results. A partial index means a provider, directory or memory limit interrupted the scan.
</details>

<details><summary>The currency rate differs from my bank</summary>

The [ECB](https://www.ecb.europa.eu/stats/policy_and_exchange_rates/euro_reference_exchange_rates/html/index.en.html) provides dated reference rates for a limited set of currencies. The panel displays the date used. Automatic refresh is enabled in **Settings → Currency**. Aster checks when opened if due, including after 16:15 Central European time. It also requests a network-connected job every 12 hours. Android may defer it. Reopen Aster after a reboot to schedule it again. Use Refresh for an immediate check. Offline results use the last saved snapshot and may be stale. Bank fees and trading spreads are excluded.
</details>

<details><summary>Is every cleaned URL safe?</summary>

No. Check the hostname and path, especially when unwrapping a redirect. Known signature fields are preserved, but some sites depend on unusual parameters. Aster neither checks the destination for threats nor visits it when cleaning.
</details>

<details><summary>ChatGPT sign-in worked but the model picker failed</summary>

Version 1.3 omitted the authorisation header when fetching models. Install 1.4 or newer over the existing app. Open **Settings → AI & Translate → ChatGPT accounts**, select the saved account and tap **Choose model & use this account**. If the session is rejected (401), use **Sign in again**. A 403 indicates an access restriction. For 429, wait and check your usage limits.
</details>

<details><summary>AI returns an error</summary>

Check your key, model availability and quota. For a ChatGPT plan, select an available model in ChatGPT accounts and verify usage limits. Try the in-app web panel if supported. For a custom connection verify the full endpoint path and server certificate. The endpoint must accept a messages array and return choices[0].message.content as text. Custom connections do not accept redirects, plain HTTP, streaming or responses over 1 MiB.
</details>

## Release verification

The [signed APK](distribution/Aster.apk) and [checksum](distribution/SHA256SUMS) are also in the distribution directory. The publishing workflow checks the APK signature, package and version, creates the release, then downloads the attachment again and compares the bytes. The private key never goes to the runner.

## Build from source

Use JDK 17, Gradle 8.14.3, Android Gradle Plugin 8.7.3, Android SDK 35 and Build Tools 35.0.0. Android Studio can open this folder. With ANDROID_HOME set and Gradle on your path, run these from the root.

```sh
sh tests/run.sh
gradle :app:assembleDebug
```

The development APK is in `app/build/outputs/apk/debug/`. For a private release use your own keystore with alias `aster`, set `ASTER_STORE` to its absolute path and `ASTER_PASSWORD` to the store and key password, then run `gradle :app:assembleRelease`. Without both variables the release variant is unsigned. Keep keys out of Git. A separately signed build cannot update the official installation.

| Source | Responsibility |
| --- | --- |
| `Palette.java` | Window, matching, command routing and keyboard actions |
| `Ui.java`, `Panels.java` | Shared controls, keyboard hints, progress indicators and dialogs |
| `Keys.java`, `HomeKeys.java`, `ShortcutGuide.java`, `Panels.java`, `When.java` | Native focus and traversal, shortcuts in dialogs, typed calendar and reminder dates |
| `Engine.java` | Expression parser, units, text, clock, URL handling |
| `UsageDashboard.java`, `UsageFiles.java`, `UsageAssist.java`, `Usage.java`, `Allowance.java` | Provider panels, optional assistant context, Home card and usage windows |
| `Assistant.java`, `Keycaps.java` | Assistant command previews and keyboard hints |
| `Snapshot.java`, `Pictures.java`, `Studio.java`, `Tiny.java` | Single-frame capture, image editing, local export and optional compression |
| `Agenda.java`, `Day.java`, `EventForm.java`, `Brief.java` | Calendar provider, occurrence timing, event editor and daily brief |
| `Weather.java`, `Forecast.java`, `Sun.java`, `RainChart.java`, `Outlook.java`, `SkyIcon.java`, `Breeze.java` | Foreground location, forecast providers, hourly intervals and cycling wind |
| `Reminders.java` | Schedule local reminders, restore after restart and post notifications |
| `Book.java`, `Organizer.java`, `CloudTasks.java` | Encrypted local storage, editors, AI actions, sharing and task providers |
| `Connections.java` | ECB XML, HTTPS requests and Android Keystore |
| `Files.java`, `OpenFile.java` | Mounted volumes, selected folders, in-memory filename index and individual read grants |
| `Preferences.java`, `Tour.java` | First launch, settings, access checks, visual guides and theme previews |
| `RatesJob.java` | Scheduled and foreground ECB updates |
| `Command.java`, `Controls.java`, `ScreenLock.java` | Alias parsing, media controls, app integrations and lock-only policy |
| `Preview.java`, `PdfPage.java` | File metadata, bounded previews and isolated PDF rendering |
| `ChatPlan.java`, `Inline.java`, `Browser.java` | Plan authorisation, model choice, streamed replies and web panels |
| `Chat.java`, `Conversation.java`, `Dialogue.java` | Composer, history, Aster instructions, request formats and cancellation |
| `Providers.java`, `Extras.java`, `Utility.java` | Provider selection, AI actions, translation, text, dates and colours |
| `Updates.java`, `UpdateResult.java` | Release checks, signature verification and Android installer callbacks |
| `Tile.java` | Quick Settings launch |
| `tests/` | Standalone Java checks and emulator smoke tests |

## Reading the cycling cat

![Animation preview of the same riding cat in light wind, strong gusts and sustained strong wind](docs/images/cycling.gif)

*Illustrated preview from the animation code. The two numbers below each cat are wind and gusts in km/h, with a cycling threshold of 25 km/h.*

The rider leans forward as steady wind approaches your selected cycling threshold. The scarf and short bursts of wind lines show how much stronger gusts are than sustained wind. A warning dot with an exclamation mark remains visible when the current wind reaches your limit or gusts reach 1.5 times that limit, including with animation disabled. The text reports wind and gusts in km/h. The animation illustrates strength, not the wind direction along a route.

## Compatibility

Android 10+ (API 29). Compiled and targeted against Android 15 (API 35).

The dashboard and Home card use local PNGs rendered from the [OpenAI Blossom](https://openai.com/brand/) and the [Claude mark](https://platform.claude.com/docs/en/manage-claude/oauth-apps/buttons). The marks belong to their owners. Their use identifies the services and does not imply endorsement. The MIT licence covers Aster’s code.

The [1.19 Android run](https://github.com/intensivefootcream/aster/actions/runs/52416813379) verified the signed upgrade from 1.18, both logo resources, dashboard selection and refresh, original file times and handling of expired data. The screenshot above uses sample limits. Live account sign-in, persistent file access and on-device Linux remain unverified on Samsung hardware.

The [1.17 Android run](https://github.com/intensivefootcream/aster/actions/runs/52314008825) covered the signed upgrade from 1.16 and used synthetic subscription labels to check percentages, reset countdowns, the two-provider layout, arrow navigation and clearing stored readings. Actual ChatGPT and Claude screens, Samsung DeX behaviour and Play Protect installation on a physical device remain unverified.

The [1.16 Android run](https://github.com/intensivefootcream/aster/actions/runs/52285567061) checked the signed upgrade, full-display capture, immediate exit with Ctrl+Enter, the magnifier, redacted pixels, HEX copying and toolbar bounds.

The [1.15 Android run](https://github.com/intensivefootcream/aster/actions/runs/52279925861) verified the signed upgrade from 1.14, clipboard touch actions and task completion. Debug tests exercised keyboard shortcuts inside dialogs, a simulated speech transcript, Android consent and full-screen capture into the editor. They checked crop, opaque redaction, undo, shadow and local JPEG output. A temporary Android privacy notice was visible on the captured launcher. Single-app capture on Samsung DeX, live speech, cloud storage and authenticated TinyPNG requests still need device checks.

The [1.14 Android run](https://github.com/intensivefootcream/aster/actions/runs/52264877551) tested a signed upgrade from 1.13, following the [1.12 to 1.13 upgrade](https://github.com/intensivefootcream/aster/actions/runs/52203020791). A separate debug build on the emulator exercised a 360 × 768 dp phone layout and a 752 × 344 dp window. It checked the bottom clearance in Settings and verified that the completion hint changes when selection leaves a task. These checks do not cover Samsung DeX on physical hardware.

The [1.12 Android tablet run](https://github.com/intensivefootcream/aster/actions/runs/52199322761) passed 154 Java and five HTTPS request checks. It tested arrows between tasks, weather and events, focus after refresh, the F1 guide, forecast readings and the signed upgrade from 1.11. The emulator fetched current intervals from both providers for a fixed point in Oslo. The screenshots use simulated weather and device time.

The [earlier Android 15 tablet run](https://github.com/intensivefootcream/aster/actions/runs/52164714110) tested a signed upgrade from 1.8 to 1.10 and covered note creation, search after restart, task title focus, both save shortcuts, Enter to complete and reopen, reminder presets, weather settings, file previews, clipboard commands, Google Translate, web chat navigation, sending a sample link to SongHop and launching Stay Awake.

The emulator checked first launch, skipping and replaying the tour, the optional Stay Awake prompt, Minimal mode across a restart, tool access, manual pins and reading a selected precipitation bar. The debug test used two disposable Android calendars. It checked the agenda, filtering, search, a saved event with a 15-minute reminder, isolation of the daily brief and validation of AI draft dates. The AI transport was simulated.

The same run verified the package, version and signing certificates of Stay Awake 1.2 and 1.3, then installed 1.3 over 1.2. The signed Aster 1.10 APK exercised on, off, toggle, status, a 30-minute session shortened to one minute, expiry and a fresh status request after reboot. The service stayed off after an untrusted ADB request and after reboot. [Physical device checklist](docs/Device-checks.md).

The separate [native chat test](app/src/androidTest/java/io/github/intensivefootcream/aster/ChatTest.java) runs on the debug app with a simulated provider. It checks both request formats, the Aster instructions, message order, keyboard input, preserving a draft across Esc and Ctrl+J, retry after failure, a late reply after Stop and clearing context when the model changes. It also tests AI aliases, encrypted note storage, stale-write rejection and sample Google and Microsoft task payloads, forecast parsing for both providers and cancellation of a task reminder upon completion. No real AI provider or personal account is used by this test.

The workflow tests the signed APK over the latest public release when the distribution file changes. Other runs use the debug build. The signed release APK was compiled separately with Google Build Tools 35.0.0, checked with apksigner and inspected with aapt2.

A [separate Android 15 emulator test](https://github.com/intensivefootcream/aster/actions/runs/52120085004) verified that the debug app scheduled and posted a timed notification through Android’s AlarmManager, then cleared it on completion. It also checked both live providers using a fixed point in Oslo. MET Norway returned 52 hourly entries and Open-Meteo returned 71, including the current interval. The test emulator had notification and exact alarm access enabled.

Real calendar sync, live AI drafting and summaries, physical screen wake behaviour, live location fixes, notification delivery under battery restrictions, the Galaxy Tab S11 Ultra, One UI 8, physical SD cards, external monitors, Samsung keyboard mappings, live Google Tasks and Microsoft To Do connections, sharing with real notes apps, live AI requests, live ChatGPT authorisation, Google consent, PDF and video previews, device locking, unattended ECB scheduling, unattended installation and third-party document providers still need physical-device verification. Android controls window placement. Aster cannot globally replace Finder or search other apps’ private data.

## Licence

[MIT](LICENSE) © intensivefootcream

<img src="docs/images/aster-128.png" width="44" alt="Aster">
