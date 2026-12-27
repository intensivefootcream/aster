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
