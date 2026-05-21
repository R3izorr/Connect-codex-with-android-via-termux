# Android App Development Plan

This plan breaks the Codex Remote Controller Android app into buildable parts. The rule is strict: prove the Android-to-Ubuntu tmux workflow first, then add convenience features.

## Product Goal

Build an Android app that controls Codex CLI running on Ubuntu over SSH and Tailscale. Android is only the remote controller. Ubuntu owns code execution, project files, tmux, and Codex authentication.

For the post-MVP production path, see [Production Roadmap](./PRODUCTION.md).

## MVP Build Order

1. [Project Scaffold](./parts/01_PROJECT_SCAFFOLD.md)
2. [Static UI And Navigation](./parts/02_UI_NAVIGATION.md)
3. [Profile Storage](./parts/03_PROFILE_STORAGE.md)
4. [SSH Connection](./parts/04_SSH_CONNECTION.md)
5. [Terminal And tmux](./parts/05_TERMINAL_TMUX.md)
6. [Codex Workflow](./parts/06_CODEX_WORKFLOW.md)
7. [Security Hardening](./parts/07_SECURITY_HARDENING.md)
8. [Testing And Release](./parts/08_TESTING_RELEASE.md)
9. [Post-MVP Features](./parts/09_POST_MVP.md)

## MVP Definition

MVP includes:

- One user-created SSH profile.
- SSH key authentication.
- Host fingerprint trust and changed-fingerprint blocking.
- Interactive PTY terminal.
- tmux attach, force attach, create session, and detach guidance.
- Reattach to the same live tmux session when it still exists on Ubuntu.
- Codex launch inside Ubuntu tmux.
- Basic secure private-key handling.
- Real-device test over Tailscale.

MVP excludes:

- SFTP upload.
- Password authentication.
- Multiple hosts.
- Cloud sync.
- OpenAI API integration.
- Running Codex locally on Android.
- Tailscale SDK integration.
- Restoring a previous Codex chat after Codex exits or the tmux session is killed.

## Current Status

Status: local debug MVP foundation is implemented, but MVP acceptance is not complete until the real-device Tailscale flow passes.

Done in the app:

- Single Android `app` module, package `com.example.crc`, min SDK 24.
- Compose screens: Profile, Connect, Terminal, Help, Settings.
- One saved SSH profile in app preferences.
- SSH private-key import through Android file picker.
- Private-key text stored in encrypted app storage, not profile JSON.
- Profile validation for required visible fields, port range, default tmux session name, and imported key.
- SSH key authentication through JSch with password auth disabled.
- First-connect host fingerprint trust flow.
- Changed host fingerprint blocking.
- Interactive SSH PTY shell using `xterm-256color`.
- Terminal columns/rows are calculated from measured terminal text area and monospace cell size.
- SSH PTY connect/resize uses measured terminal dimensions instead of fixed defaults.
- Scrollable ANSI-aware terminal buffer with basic color/highlight support.
- Terminal buffer handles tmux-style scroll regions and split ANSI control sequences across SSH read chunks.
- SSH terminal output decoding preserves split UTF-8 multibyte terminal glyphs across read chunks.
- Hidden soft-keyboard input for normal typing.
- External terminal key row: `ESC`, `TAB`, `CTRL`, `UP`, `LEFT`, `RIGHT`, `DOWN`.
- External terminal key row follows the soft keyboard through IME insets.
- `CTRL` latch for soft-keyboard Ctrl-C/Ctrl-B and hardware-key C/B events.
- tmux command helpers for list, attach, force attach, and create session remain in core code, but Terminal UI no longer exposes quick buttons.
- tmux rejoin behavior at the command level: `attach` can return to the same live tmux pane, but previous chat content depends on Codex/Claude still running inside that pane.
- Terminal UI keeps only the external key row; connect/disconnect/reconnect stay outside the Terminal surface.
- Android back from Terminal returns to Connect.
- Clean SSH shell exit is treated as a normal disconnect and returns to Connect.
- Tailscale opener: official package `com.tailscale.ipn`, then Play Store, then `https://tailscale.com/download/android`.
- CRC design tokens in Compose theme colors and typography.
- Dynamic color disabled by default.
- Terminal surface kept visually distinct from normal form/settings UI.
- Local `AGENTS.md` documents CRC-specific agent workflow and product boundaries.
- `docs/AGENT_SCRIPTS.md` documents safe use of `steipete/agent-scripts` as a reference only.
- Backups and device-transfer extraction disabled for app data.
- Debug build and unit-test coverage for profile validation, tmux helpers, redaction, terminal text, and terminal buffer behavior.
- Focused unit-test coverage for latched hardware Ctrl-C/Ctrl-B mapping.

Left before MVP can be called accepted:

- Real Android phone validation over Tailscale.
- Test Wi-Fi, mobile data, MagicDNS, and direct Tailscale IP.
- Test lock/unlock, background/foreground, network switch, and reconnect to the same tmux session.
- Verify previous chat continuity only for a still-running Codex/Claude process inside tmux.
- Treat killed tmux sessions or exited Codex/Claude processes as not resumable by CRC MVP.
- Verify Codex CLI inside Ubuntu tmux on device.
- Verify Claude CLI path if used.
- Validate fixed terminal bugs on real hardware, including geometry, navigation, SSH `exit`, IME key-row behavior, `/status` rendering, normal prompt output, Ctrl-C, and tmux project path.
- Confirm no API keys, CLI auth files, SSH private keys, or real private host data appear in source, docs, logs, or app-visible errors.

Current Android app implementation notes:

- Single `app` module, package `com.example.crc`, min SDK 24.
- Compose screens: Profile, Connect, Terminal, Help, Settings.
- Terminal screen uses a hidden soft-keyboard input, a scrollable ANSI-aware terminal buffer with scroll-region and split-sequence handling, and a Termux-like extra key bar.
- Terminal screen measures text area and resizes the SSH PTY when terminal dimensions change.
- Terminal screen omits connect/disconnect/reconnect and tmux action rows; terminal recovery commands are typed directly or handled outside Terminal.
- Reattach is tmux process continuity, not Codex history restore.
- Extra key bar is limited to `ESC`, `TAB`, `CTRL`, `UP`, `LEFT`, `RIGHT`, `DOWN`; `CTRL` is a latch for soft-keyboard Ctrl-C and Ctrl-B.
- The same `CTRL` latch maps attached hardware keyboard `C` and `B` key events to Ctrl-C and Ctrl-B.
- Extra key bar follows the Android soft keyboard and remains usable when the keyboard is closed.
- Tailscale button opens official package `com.tailscale.ipn` first, then falls back to the Play Store listing, then `https://tailscale.com/download/android`.
- CRC theme colors follow `docs/DESIGN.md`; starter purple and uncontrolled dynamic color are not used.

## Development Gate

Do not move to the next part until the acceptance checks in the current part pass. The risky parts are SSH library compatibility, PTY terminal behavior, terminal rendering, and Android lifecycle reconnect.

## Manual Validation Target

The app is MVP-ready only when this flow works on a real Android phone:

```text
Open Tailscale
-> open app
-> connect to <ubuntu-user>@<ubuntu-tailscale-host>
-> trust host fingerprint
-> attach or create <tmux-session>
-> run codex in <project-path>
-> lock Android
-> unlock Android
-> reconnect
-> same tmux session is still alive
-> previous chat is visible only if Codex stayed running inside tmux
```

Current minimum blocker check:

```text
Open Tailscale
-> connect CRC to saved Ubuntu profile
-> create/attach tmux session
-> run /status in Codex
-> send a normal prompt
-> send Ctrl-C
-> verify tmux pane path and pwd
```

Do this without screenshots, UI hierarchy dumps, logcat dumps, profile inspection, or sharing private host/user/path/key/passphrase values.

## Generic MVP Setup Example

Use generic values in docs, screenshots, and test notes:

| Field | Example |
| --- | --- |
| Ubuntu user | `ubuntu` |
| Tailscale IP | `100.12.12.132` |
| MagicDNS name | `dev-laptop.tailnet-example.ts.net` |
| Default project path | `.` |
| Default tmux session | `codex` |
| Android SSH key path before import | `~/.ssh/android_codex_rsa` |

Android app setup:

1. Install the official Tailscale Android app.
2. Sign in and confirm the Ubuntu device is visible.
3. Build and install the debug APK:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

4. Open the app and create one profile:
   - host: `100.12.12.132` or `dev-laptop.tailnet-example.ts.net`
   - port: `22`
   - username: `ubuntu`
   - hidden defaults: profile name `Ubuntu SSH`, project path `.`, tmux session `codex`
5. Import the SSH private key through the Android file picker. The app stores it only in encrypted app storage.
6. Tap Open Tailscale, verify the VPN is connected, return to the app, and connect.

Ubuntu SSH setup:

```bash
sudo apt update
sudo apt install -y openssh-server tmux nodejs npm
sudo systemctl enable --now ssh
mkdir -p ~/.ssh
chmod 700 ~/.ssh
touch ~/.ssh/authorized_keys
chmod 600 ~/.ssh/authorized_keys
```

Create a phone-only key on a trusted machine, then import the private key into Android and append the public key on Ubuntu:

```bash
ssh-keygen -t ed25519 -f ~/.ssh/android_codex_rsa -C android-codex
ssh-copy-id -i ~/.ssh/android_codex_rsa.pub ubuntu@100.12.12.132
ssh -i ~/.ssh/android_codex_rsa ubuntu@100.12.12.132
```

Tailscale setup:

```bash
curl -fsSL https://tailscale.com/install.sh | sh
sudo tailscale up
tailscale status
tailscale ip -4
```

Use the Tailscale IP `100.12.12.132` or MagicDNS `dev-laptop.tailnet-example.ts.net`. Do not forward public SSH ports for this MVP.

tmux setup:

```bash
mkdir -p /home/ubuntu/projects/my-app
tmux new-session -d -s codex -c /home/ubuntu/projects/my-app
tmux attach -t codex
```

Detach without killing Codex:

```text
Ctrl-b
d
```

Codex setup on Ubuntu:

```bash
npm i -g @openai/codex
unset OPENAI_API_KEY
unset OPENAI_BASE_URL
cd /home/ubuntu/projects/my-app
codex
codex login status
```

Complete first sign-in on Ubuntu. Do not copy `~/.codex/auth.json` or any Codex auth file to Android.

## MVP Troubleshooting

| Problem | Check | Fix |
| --- | --- | --- |
| SSH key import rejected | Imported file is not a private key or contains blocked secret text | Import `~/.ssh/android_codex_rsa`, not `.pub`, `auth.json`, or API key material |
| `USERAUTH fail` | Key not in `authorized_keys`, wrong username, bad passphrase | Run `ssh -i ~/.ssh/android_codex_rsa ubuntu@100.12.12.132` from another client and fix Ubuntu SSH first |
| Host fingerprint mismatch | Ubuntu host keys changed or wrong host selected | Stop. Verify with `ssh-keygen -lf /etc/ssh/ssh_host_ed25519_key.pub`; clear app trust only after confirming |
| Tailscale app not opening | Official app not installed or package unavailable | Install Tailscale from Play Store or <https://tailscale.com/download/android> |
| Tailscale connected but SSH fails | Wrong IP, MagicDNS disabled, `sshd` stopped | Run `tailscale status`, `tailscale ip -4`, and `sudo systemctl status ssh` on Ubuntu |
| tmux attach fails | Session does not exist or is attached elsewhere | Run `tmux ls`, then `tmux new-session -d -s codex -c /home/ubuntu/projects/my-app` or force attach |
| Codex not found | CLI not installed or npm global path missing | Run `npm i -g @openai/codex` and verify `command -v codex` |
| Terminal display is garbled | ANSI/tmux redraw exceeds MVP renderer | Try `reset`, reattach tmux, rotate back to portrait, or reconnect |
| Terminal input missing Ctrl/Tab/arrows | Android keyboard lacks terminal keys | Use the external key bar: `ESC`, `TAB`, `CTRL`, `UP`, `LEFT`, `RIGHT`, `DOWN` |

Security rules stay fixed:

- Never ask for, store, read, display, or upload `OPENAI_API_KEY`, `~/.codex/auth.json`, Codex auth files, SSH private keys in plaintext profile data, tokens, or secrets.
- Keep private keys in encrypted app storage only.
- Keep backups disabled.
- Block changed host fingerprints by default.
- Keep SFTP upload, password auth, multi-host sync, cloud backup, OpenAI API integration, local Android Codex runtime, and Codex auth copying out of MVP.
