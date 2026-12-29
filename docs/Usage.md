# Local usage readings on Android

**Experimental, opt-in.** Aster can read a small local file for each provider. It does not get account access from the regular Android apps. If you only use those apps and want unattended refresh for both subscriptions, skip this setup. Claude Code cannot supply it.

| Source | When it updates | What the reading means |
| --- | --- | --- |
| [Codex app server](https://developers.openai.com/codex/app-server/) | Every 15 minutes while the optional watcher runs, or once without `--watch` | Codex's five-hour or weekly window when present. Compare with [your plan](https://help.openai.com/en/articles/20001625-understanding-chatgpt-and-codex-shared-usage-limits) before treating it as ChatGPT usage. |
| [Claude Code status line](https://code.claude.com/docs/en/statusline) | After a response supplies limits in an active Claude Code session | Shared five-hour and weekly windows where available. No request is made by the helper to refresh Claude. Using Claude elsewhere may leave this reading stale. |

Aster checks linked files when it resumes and periodically while the Home card is visible. **Ctrl+R** on the dashboard checks both links as well. Aster keeps the original observation time and does not treat an unchanged file as a new reading. Missing or expired values are never counted as a refill.

## Before installing anything

The official ARM64 Linux CLIs started under QEMU with a Debian userspace. A clean Codex app server accepted the rate limits method and required sign-in. These checks did not include a live subscription or Samsung hardware. Android does not ship a conventional Linux userspace. The following [Termux](https://github.com/termux/termux-app#installation) and [PRoot Distro](https://github.com/termux/proot-distro) setup is an experimental route for a compatible tablet. It can take several GB, and Android can stop terminal processes. No part of it is required to use Aster.

Install Termux from its [F-Droid listing](https://f-droid.org/packages/com.termux/). Run these commands in Termux. Storage setup asks for access to shared storage. Only continue if you want Termux to have that access.

```sh
pkg install proot-distro
termux-setup-storage
mkdir -p "$HOME/storage/shared/Documents/AsterUsage"
proot-distro install debian:trixie --name aster-linux
proot-distro login aster-linux --bind "$HOME/storage/shared/Documents/AsterUsage:/mnt"
```

Inside Debian, install Python and fetch the [helper](../tools/aster_usage.py) from this release. Keep all tools, settings and logins inside the private Linux home. Only the two output files belong in the shared folder.

```sh
apt-get update
apt-get install -y python3 curl ca-certificates nodejs npm
curl -fLSs https://raw.githubusercontent.com/intensivefootcream/aster/v1.19/tools/aster_usage.py -o "$HOME/aster_usage.py"
```

On later launches repeat just the `proot-distro login` command in Termux. Check that `/mnt` points to your AsterUsage folder before proceeding. Choose only the providers you use.

## Codex

Install the [official CLI](https://github.com/openai/codex) and sign in to the correct ChatGPT workspace. [Device code login](https://developers.openai.com/codex/auth/) must be available for that account. Never send anyone your code.

```sh
npm install -g @openai/codex
codex login --device-auth
python3 "$HOME/aster_usage.py" codex /mnt/aster-codex.json --watch
```

Keep the terminal running. **Ctrl+C** stops the watcher. If the CLI can't start or the provider supplies no compatible window, no balance is written. The helper uses only the local stdio app server. It submits no prompt.

## Claude Code

This option is useful only if you already intend to work in Claude Code. In another Debian session, install the [official CLI](https://code.claude.com/docs/en/setup) and sign in with your Claude subscription. Start an interactive session with the temporary status line. The command below uses Debian's default root home inside PRoot. It does not require Android root access.

```sh
npm install -g @anthropic-ai/claude-code
claude auth login --claudeai
claude --settings '{"statusLine":{"type":"command","command":"python3 /root/aster_usage.py claude /mnt/aster-claude.json"}}'
```

The status line is empty because its only action is to update the file. The first reading needs a normal response from Claude Code. Do not send dummy prompts to refresh the meter. An initial empty status line or a redraw with the same limits leaves the previous reading intact.

## Connect once in Aster

1. After a successful reading, type **usage link** or use **Alt+L** on the dashboard.
2. Choose the provider and select the corresponding JSON document under **Documents → AsterUsage**. Repeat for the other provider if available.
3. Check Home against the provider dashboard. To disconnect, type **usage link** again. Disconnecting keeps the last snapshot. **Home options → Turn off and clear readings** removes saved figures and releases both links.

The files contain a provider identifier, observation time, window lengths, rounded percentages used and reset times. The helper omits Claude session metadata, conversation text, credentials and account IDs. Anything with access to those files could see or change the readings. Use a private device and a local folder you control. Aster requests read access to each selected file. Disconnecting does not delete the files or stop the helper. To remove the data completely, stop the helper, clear the readings and delete the two output files.
