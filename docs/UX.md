# Aster 1.15 · What a default assistant should do

A keyboard user needs to see what will happen before pressing Enter, especially when an action leaves the current app. Aster already launched apps, searched files, showed an agenda and forecast, and created tasks. The missing pieces were a way to speak, common device actions and a way to capture a window without losing the keyboard.

## What changes when you choose Aster

| Need | How to use Aster | What remains outside Aster |
| --- | --- | --- |
| Start from another app | Choose Aster as the default Android assistant, or use its Quick Settings tile. Once the palette is focused, Ctrl+M starts speech input. | Samsung controls side-button behaviour. No passive listening or wake word. The speech service can use the network. |
| Set a timer while typing | Type `timer 12m pasta` or speak “set a timer for 12 minutes”. Check the result and press Enter. | Clock handles the timer. To edit or cancel an alarm, open `alarms` and use Clock. |
| Remember something later | Type `remind me in 30 minutes to check the oven`. Inspect the reminder in the task editor and save with Ctrl+S. | The duration must be between one second and 24 hours. Use the date and reminder fields for a later task. Android controls notification delivery. |
| Call or send a message | Type `call` and a number, `sms` and a number and text, or `email` and an address and text. | No contact-name lookup. Review the recipient in the receiving app. Aster neither places the call nor sends the message itself. |
| Get somewhere | Type `directions to` and a destination. Choose the directions result or open a map search. | The selected maps service receives the destination. |
| Check a setting | Type `battery` to see charge, or `wifi` for connectivity controls. | Android manages changes. There is no smart-home integration, notification reader or general control over other apps. |
| Share one window | Type `shot window`. In Android select a single app if available. Crop with Alt+C, cover private details with Alt+R and share with Alt+S. | Android asks before capture. Protected content can be blank. Aster adds a shadow to the selected image or crop. It cannot infer individual floating window borders from a full-screen capture. |

These choices cover common tasks in [Google’s Android assistant guide](https://support.google.com/gemini/answer/15235441?hl=en) and [Samsung’s Clock guide](https://www.samsung.com/us/support/answer/ANS10002623/). Aster uses [Android app intents](https://developer.android.com/guide/components/intents-common) for handoffs and [media projection](https://developer.android.com/media/grow/media-projection) for still images. Local command matching requires no AI key. It recognises English patterns, so you may need to edit a transcript before it matches.

## Keys stay on the action

Open a calendar event. Alt+T on **New task** opens the editor. Ctrl+R on **Remind me** opens the next menu. Choose a numbered action, then Ctrl+S on **Save** commits the task. Esc backs out one level. The same key can mean something else in a different window, so the current button shows the key that applies there.

Aster draws its hints on the controls and uses the same labels to resolve shortcuts. Number keys with Alt cover the first ten items in a menu. Arrows and Enter still reach longer lists. The Android file picker, screen sharing prompt and destination apps use their own keyboard behaviour.

See [device checks](Device-checks.md) for a repeatable test on a tablet and external display.

# Aster 1.14 · Keeping the next action visible

## Home

The main button follows the keyboard selection. The task hint disappears when you move to an event or quick action. On a busy day, Aster keeps the Quick actions heading with its first row. The next group is still available with the arrow keys or a scroll.

## Forms and Settings

A task has two common paths. Enter finishes it from Home. F2 opens an editor for details. Save and Cancel stay below the scrolling fields so that a long note, reminder or conflict message cannot push them out of reach.

The four appearance previews sit side by side when there is room. On a narrow phone they form two rows. A switch describes the current state, and tapping the entire row changes it. Ctrl+Tab moves through all settings sections, including those outside the visible strip.

## Window checks

The [device checklist](Device-checks.md) covers the keyboard path and a resize with the on-screen keyboard. The Android emulator is useful for catching overlaps. A physical tablet is still needed to check Samsung’s taskbar, input method and external display behaviour.

# Aster 1.8 · A glance at the day

A useful home screen answers two questions before you type. What starts next? Is there anything I need to act on before then?

[See the agenda](images/agendaHome.jpg) · [See the event editor](images/eventForm.jpg)

## How much belongs on home?

A full week would push tasks and search results below the keyboard. On a wide screen the first event gets its time, place and a countdown when it is close. A second row sets the pace for what follows. Calendar colours help distinguish schedules, while text carries the information without relying on colour. The day opens the week. The plus button starts a draft. In a narrow window, the second event drops away. A short window also drops the brief. The first typed character returns the space to search.

The two sentences earn their space when they reveal something that the first two appointments cannot. Aster counts the busy timed events still ahead or in progress, then looks for an overlap, an overdue task, a task due today or a useful gap. A calendar gap is only a gap in the selected schedules. It makes no promise that someone is free to meet.

## When AI helps

Calendar arithmetic runs locally. Asking a provider on every launch would add latency and send the same private material repeatedly. A selected note can add something the calendar lacks, such as a decision needed in a review. Tap **Brief**, include that note and check the text before generating. The result can stay on home for the day while the underlying information stays current. Aster falls back to the local summary when a meeting begins or ends.

The same principle applies to event creation. Aster can draft an agenda from a rough description. The person saving the event chooses the destination calendar and sees the fields before writing. A conflict is a warning because overlapping entries can be intentional. An end before the start blocks saving.

## What to check with real use

Try the [device checks](Device-checks.md) on a busy day and a quiet one. Can you spot the next appointment and complete the first task without opening a second window? Does the brief change a decision? If it repeats obvious information, hide **Two sentences on home** in Calendar settings. Before presenting, hide **Upcoming events on home** as well. Typing a search can still reveal selected event titles.

# Aster 1.5 · Working without losing your place

Aster should help someone finish a small task while their main work stays on screen. Most tasks end with one action. A calculation ends when you copy the answer. Finding a file often takes several comparisons. Writing can take many turns. Each needs a different ending.

This review draws on the reported DeX friction, the Android code and the [Raycast AI Chat](https://manual.raycast.com/ai/ai-chat) and [Quick AI](https://manual.raycast.com/ai/quick-ai) interaction patterns. The comparisons below describe interface steps. They are not timing measurements or a user study.

## Three ways to finish a task

| Goal | Default interaction | What should stay available |
| --- | --- | --- |
| Get a value | Type a calculation, conversion or URL and copy the result | The original app, ready for paste |
| Find the right thing | Search and use Ctrl+Enter to preview. Change selection with the arrows | Search text, selection and file metadata |
| Develop an answer | Ask, refine, copy and continue in one conversation | Prior turns, an editable draft and a way back to search |

A search should remain private while the user is still typing. Aster never asks a model to interpret a partial filename or a calculation. The action label must say what Enter will do. If a command reads the clipboard, first show what will leave the device. If the user has typed an explicit AI command, let Enter send it to the displayed provider.

## Where the old chat lost the user

In 1.4, asking a direct question required Enter on a prompt preview and a second action to submit the same text. The answer replaced the editor. A follow-up required a trip back to the palette and the user had to repeat the context. That final step was the largest defect. A better button label would still have left each answer isolated.

In 1.5, typing `ai How do I find my budget PDF?` and pressing Enter sends it once to the configured direct provider. The input stays under the reply. Asking “Can I preview it here?” sends the previous question and answer as context. Copying an answer keeps the conversation open. The user can also open an empty chat first, paste a passage and edit it before sending.

| Friction | Design choice in 1.5 | Validation |
| --- | --- | --- |
| Hard to discover chat without remembering a keyword | Show Chat in the wide footer. Support Ask AI, `ai` and Ctrl+J | Find chat with a mouse, then repeat with just the keyboard |
| Waiting blocks other work | Keep a draft field under the pending reply. Esc returns to search. Ctrl+J resumes | Type a draft, check search, then resume without losing the draft |
| A bad connection wastes the question | Keep the failed question inline with Retry, Edit and Settings | Fail a request, retry, and check that the failed exchange was excluded |
| It is unclear what the assistant knows | Show the provider in the header and publish the Aster guide inside Settings | Ask how to preview a PDF and check for a local command. The model cannot open the file |
| Changing accounts risks disclosing a previous conversation | Drop chat context when the provider, account, model or key changes | Change the model and verify that the next request has no earlier turns |

## Boundaries that matter

Only the current Aster session holds the conversation. Recent messages go to the active provider. New chat starts over after confirmation. A user can close the palette to end the session. Aster keeps no chat database. The provider may have its own retention policy. The direct ChatGPT path uses [streamed Responses](https://developers.openai.com/siwc/token-sharing-open-source/models-and-inference) with storage disabled. Conversation context follows the [manual history format](https://developers.openai.com/api/docs/guides/conversation-state). A website in the web panel handles its own session.

## What to improve next

1. **Finish a task from a result.** Let the user select text in a file preview, choose Ask about selection and see the exact excerpt in an editable draft. Keep the filename and full document private by default. Esc should return to that same file and position.
2. **Make frequent actions easier to learn.** Show the assigned alias beside a result. Let users choose the first few actions explicitly. Avoid building a background usage profile just to rank commands.
3. **Support longer conversations only if needed.** First test whether people lose work when they close the palette to use another app. If that happens, offer an explicit, time-limited encrypted resume option with a clear delete action.

## A five-minute DeX check

Open a document on the tablet with a physical keyboard attached. Try the PDF question and follow-up above, then draft a third question. Return to search with Esc, preview two files, close the preview and return to chat with Ctrl+J. Copy the answer into the original document. Finally, try the same chat with the on-screen keyboard in a narrow window. Record where focus moves, whether the composer stays above the keyboard and any time you have to repeat text. These are the physical-device checks that matter most.

---

# Aster 1.2 · DeX usability review

The largest obstacle in 1.1 was losing your place during setup. Picking a setting dismissed the list. An Android screen could open with no explanation of the next tap and no indication that anything had changed. The new panel keeps the category visible, describes the consequence and shows what Android reports when you return.

This is a heuristic review of the previous flow, the reported Samsung problems and the new Android implementation. It does not claim user-study results or verified Samsung hardware behaviour.

## What changed

| Priority | Observed friction | Change | How to check it |
| --- | --- | --- | --- |
| Critical | The folder picker rejects the storage root and Downloads | Put device storage first. Keep selected folders for narrower access or other providers | Enable All files access once, then search for a known PDF in Downloads |
| Critical | No clear result after pressing the assistant button | Show current status, open Default apps and explain the two taps on Samsung. Offer the role prompt as a second route | Return from Android and check for Active. Use the assistant key separately |
| High | Menus close after one change | Keep a settings window with a category rail, scroll position and a Done button. Use a horizontal category strip in narrow windows | Change theme twice, open the provider picker and cancel it |
| High | Choosing a colour scheme requires guessing | Render miniatures for system, dark, black and light. Mark the current theme with a tick and outline | Change a theme, then check contrast and selection |
| High | Configuration requires a URL and model identifier | Choose a named provider. Start with copy and open, or supply an API key to receive answers in Aster | Choose a provider and review a prompt without sending it |
| High | A stale conversion can look current | Refresh by default, show the publication date and retain the last valid snapshot | Compare the date in Currency with the ECB series. Try it offline |
| Medium | Useful commands are hard to learn | Add examples that run in the palette, aliases, and shortcuts for settings sections | Open Discover and try a date or colour |

## Which power-user features fit Android?

| Reference | What Aster takes from it |
| --- | --- |
| [Raycast Action Panel](https://manual.raycast.com/action-panel) and [File Search](https://manual.raycast.com/file-search) | Keep Enter predictable. Move secondary actions such as Share, Copy filename and Copy folder path to Ctrl+K or long press. Use `ext:pdf` to filter results |
| [Aliases and hotkeys](https://manual.raycast.com/command-aliases-and-hotkeys) | Give an app or command an exact keyword. Keep keyboard shortcuts local to the active window |
| [AI Commands](https://manual.raycast.com/ai/ai-commands) | Wrap repeatable writing tasks around selected or pasted text. Review the full outgoing prompt before sending |
| [Dynamic placeholders](https://manual.raycast.com/dynamic-placeholders) and [Calculator](https://manual.raycast.com/calculator) | Date-aware snippets and date arithmetic. No background clipboard access |
| [Change Case](https://www.raycast.com/erics118/change-case) | Show six formats in a list for one-step copying |
| [URL Tools](https://www.raycast.com/huzef44/url-tools) | Add component encoding and decoding alongside tracking removal |
| [Color Picker](https://www.raycast.com/thomas/color-picker) | Convert a typed hex value into a swatch, RGB and HSL. This needs no screen capture permission |

Aster implements these commands in Java. It does not run Raycast extensions. Executing downloaded plugins, intercepting global keyboard input and continuously recording the clipboard would increase access and complexity. In this build, text enters through typing, an explicit clipboard action or the Android share and text-selection menus.

## Android boundaries

- [Folder selection restrictions](https://developer.android.com/training/data-storage/shared/documents-files) explain the privacy message. A subfolder remains useful if you only want a small part of your storage searched.
- [All files access](https://developer.android.com/training/data-storage/manage-all-files) grants broad access to shared storage, including write capabilities. Aster uses it for local filename search and opens the file you choose with a read grant. App-private data stays protected.
- [Samsung’s assistant guide](https://www.samsung.com/us/support/answer/ANS10001575/) explains the second Digital assistant app entry. The [assistant role](https://developer.android.com/reference/android/app/role/RoleManager) and the keyboard mapping are separate. Aster cannot assign itself a system role.
- [ECB reference rates](https://www.ecb.europa.eu/stats/policy_and_exchange_rates/euro_reference_exchange_rates/html/index.en.html) are dated daily rates. Android may defer scheduled checks. The local timestamp of a successful check can be newer than the publication date.
- [OpenAI](https://platform.openai.com/docs/api-reference/chat), [Anthropic](https://platform.claude.com/docs/en/api/openai-sdk), [Gemini](https://ai.google.dev/gemini-api/docs/openai), [DeepSeek](https://api-docs.deepseek.com/) and [Mistral](https://docs.mistral.ai/api/) document the API formats behind the presets. Provider model names, access and billing can change. Web use and API access are separate choices.

## Checks left for a Galaxy tablet

1. Open a resizable DeX window. Change the theme, resize it, then use Ctrl+2 to check Permissions.
2. Choose Aster in Samsung Default apps, return and check the Active label. Invoke the assistant key, then try the Quick Settings tile.
3. Search a known filename on internal storage and one on the SD card. Eject the card safely and return to check that old results disappear.
4. Check the publication date after a working-day refresh. Compare it with the ECB and repeat offline.
5. Try a short, non-sensitive translation. If using a provider, review the entire prompt and confirm that the selected destination opens.
