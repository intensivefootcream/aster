# Connect notes and tasks

For the fastest setup, type `t Buy apples` and press Enter to save. For a note, type `n Shopping`, press Enter, write the body and press Ctrl+S. No online account is required. Type `organizer` to see the connection options. Settings → Notes & tasks also opens with Ctrl+0 inside Settings.

## Choose where the original lives

| Source | What you can do in Aster | What stays in the source app |
| --- | --- | --- |
| Aster | Search titles and bodies, create, edit, set dates and reminders, complete, reopen, share and delete | Local only. No automatic backup |
| Google Tasks | Choose a list, load, search, add, update, complete and reopen | Account permissions, recurrence, subtasks and notification settings |
| Microsoft To Do | Choose a list and work with task titles, plain text, dates and completion | Shared list permissions, rich formatting and notifications |
| Samsung Reminder | Use items available in a linked Microsoft To Do list, or share a copy when supported | Samsung-only reminders, locations and device features |
| Samsung Notes, Keep, OneNote | Import text, work on your own copy and send a copy back | Original notes, drawings, attachments, notebooks and private search |
| Other apps | Send a copy through Android sharing or open an installed app | Availability depends on each receiving app |

## Share an existing note

- [Samsung Notes](https://www.samsung.com/us/support/answer/ANS10001384/) → Share → Text file → Aster. If the file picker opens instead, save the text file then use **Import text file** in Aster. Use UTF-8 plain text under 60 KB.
- [Google Keep](https://support.google.com/keep/answer/6320648?co=GENIE.Platform%3DAndroid&hl=en) → Send → Send via other apps → Aster → Save as note. Google's [Keep API](https://developers.google.com/workspace/keep/api/guides) is designed for enterprise administration. Aster does not read a personal Keep library directly.
- From the Aster editor, choose **More → Share a copy**. Shortcuts include `snote`, `keep`, `gtask`, `remind`, `mstask`, `onenote` and `todoist`. With text, they offer sharing and show a search action if the app advertises one. A receiving app may still ask where to save.

## Google Tasks

1. Run `gtasks` and choose Connect. Try the Android account chooser with the key field blank first. Select your account and approve Tasks access. Pick one list.
2. If Google requires project credentials, use your own [Google Cloud project](https://console.cloud.google.com/). Enable **Google Tasks API**. Configure the OAuth consent screen and add your account as a test user if applicable. Under [Clients](https://console.cloud.google.com/auth/clients), create an Android client for the release package `io.github.intensivefootcream.aster` and its public signing SHA-1 fingerprint `D9:6F:A6:EE:66:51:20:E4:67:71:1F:80:B4:8E:95:AE:AF:52:C1:04`. Self-built APKs have their own certificate.
3. If needed, create a [Google Cloud API key](https://console.cloud.google.com/apis/credentials) restricted to the Tasks API and the signed Android app. Enter it in Aster's Google Tasks connection screen. Never share keys in chat or commit them. Aster does not need your Google password or a client secret.

This is an experimental connection using the [Android account manager flow](https://developers.google.com/workspace/tasks/oauth-and-tasks-on-android) and [Tasks API](https://developers.google.com/workspace/tasks/reference/rest). A device without a compatible Google account authenticator, an unregistered package, admin policy or consent restrictions can prevent connection. A key alone cannot authorise private data. A task’s date is the Google scheduled day, without a time.

## Microsoft To Do and Samsung Reminder

1. If your device offers it, enable [Sync with Microsoft To Do](https://www.samsung.com/us/support/answer/ANS10003651/) in Samsung Reminder. Check that the reminder is visible in Microsoft To Do before looking for it in Aster.
2. Create your own public app in [Microsoft Entra app registrations](https://entra.microsoft.com/). Include your account type, enable public client flows under Authentication and add the delegated Microsoft Graph permission **Tasks.ReadWrite**. Some tenants require administrator approval. No client secret is needed.
3. Copy the **Application (client) ID** into Aster under `msdo` → Connect. Follow the [Microsoft device sign-in](https://learn.microsoft.com/en-us/entra/identity-platform/v2-oauth2-device-code) instructions. Approve only the app you registered. Return to Aster and select the synced list.

Aster uses [Microsoft Graph](https://learn.microsoft.com/en-us/graph/api/todotasklist-list-tasks?view=graph-rest-1.0). If a Samsung option or a synced item is absent, use Reminder directly. Aster cannot force a Samsung sync.

## What gets shared

One list is loaded into memory at a time, up to ten pages. Only loaded tasks are searchable. Choose Refresh or change list after editing elsewhere. Saving a remote task writes directly to the displayed provider. If a save times out, refresh before retrying. Changing a description writes plain text. A connection is foreground-only. Reconnect after closing the activity or after the token expires. Disconnect removes local connection details. Revoke account consent through the provider separately.

Local notes and tasks are encrypted with Android Keystore and excluded from backup. The combined local limit is 1,500 entries or one million UTF-16 units of serialized text, whichever comes first. Share important items to a trusted destination before uninstalling or clearing app data.

In direct chat, use **+ → Find notes or tasks** or type `find notes budget` into the chat box. Search stays local. Select an item to insert its text. Review the draft, then press Send to share it with the provider. Replies have a Save menu. Select the destination and check the proposed changes, especially when replacing an existing body. No model can save an item silently.
