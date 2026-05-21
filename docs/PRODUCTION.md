# Production Roadmap

This document describes how to take Codex Remote Controller from the current MVP into a user-ready Android product.

The product idea stays narrow:

```text
Android phone
-> official Tailscale app
-> SSH over private tailnet
-> Ubuntu laptop
-> tmux session
-> Codex, Claude, or another terminal coding CLI
```

Android is only the remote controller. Ubuntu owns code execution, project files, tmux sessions, CLI authentication, and secrets.

## Current MVP Status

The current app is code-complete for the local debug MVP foundation, but not MVP-accepted until the real-device Tailscale validation flow passes.

Implemented:

- Single Android `app` module.
- Jetpack Compose UI.
- Profile screen.
- Connect screen.
- Terminal screen.
- Help and Settings screens.
- SSH key import through Android file picker.
- Private key stored through encrypted Android storage.
- SSH key authentication.
- Host fingerprint trust on first connect.
- Changed host fingerprint blocking.
- Tailscale launch button.
- Official Tailscale package launch first: `com.tailscale.ipn`.
- Play Store fallback.
- Tailscale download URL fallback.
- Interactive terminal over SSH PTY.
- Terminal columns/rows calculated from measured terminal text area.
- SSH PTY resized when terminal dimensions change.
- Scrollable terminal output.
- Basic ANSI/control-sequence handling.
- tmux-style terminal scroll-region handling.
- Split ANSI/control-sequence buffering across SSH read chunks.
- Split UTF-8 terminal output decoding across SSH read chunks.
- Basic terminal color/highlight rendering.
- Small terminal font suitable for phone use.
- External key row:
  - `ESC`
  - `TAB`
  - `CTRL`
  - `UP`
  - `LEFT`
  - `RIGHT`
  - `DOWN`
- External key row follows the Android soft keyboard.
- `CTRL` latch:
  - tap `CTRL`, then Android keyboard `c` sends Ctrl-C.
  - tap `CTRL`, then Android keyboard `b` sends Ctrl-B.
  - tap `CTRL`, then attached hardware keyboard `c` or `b` also sends Ctrl-C/Ctrl-B.
- Core tmux command helpers exist for list sessions, attach, force attach, and create session, but Terminal UI no longer exposes quick action buttons.
- Terminal chrome keeps only the external key row.
- Android back from Terminal returns to Connect.
- Clean SSH shell exit returns to Connect as a normal disconnect.
- CRC design theme:
  - design-token colors from `docs/DESIGN.md`.
  - typography roles wired through Compose theme.
  - dynamic color disabled by default.
  - terminal UI kept visually distinct from form/settings UI.
- App data backup disabled.
- Data extraction rules exclude shared preferences, databases, and files.
- App label `CRC`.
- Version code `1`, version name `1.0`.
- Debug APK build.
- Unit tests for profile validation, tmux helpers, redaction, terminal text, terminal buffer behavior, SSH output decoding, and latched hardware Ctrl-C/Ctrl-B mapping.

Left before MVP acceptance:

- Real-device validation on an Android phone.
- Tailscale IP and MagicDNS tests.
- Wi-Fi and mobile-data tests.
- Lock/unlock, background/foreground, network-switch, and Tailscale reconnect tests.
- Verify reconnect to the same live Ubuntu tmux session.
- Verify previous chat continuity only when Codex/Claude remains the live process inside that tmux session.
- Do not count killed tmux sessions or exited Codex/Claude processes as resumable by CRC MVP.
- Verify Codex CLI in Ubuntu tmux from the phone.
- Verify Claude CLI path if used.
- Fix any terminal rendering/input bugs found on device.
- Complete current blocker validation:
  - `/status` appears in the active CRC viewport.
  - normal Codex output appears below the prompt.
  - typed text stays clean.
  - Ctrl-C interrupts Codex like Termux on the same session.
  - `tmux display-message -p '#S #{pane_current_path}'` and `pwd` match the configured project path for a clean session.
- Confirm no API keys, CLI auth files, SSH private keys, or real private host data appear in source, docs, logs, APK, or app-visible errors.

MVP boundaries:

- No SFTP upload.
- No password authentication.
- No cloud sync.
- No OpenAI API key collection.
- No Claude API key collection.
- No Codex auth file copy.
- No Claude auth file copy.
- No local AI runtime on Android.
- No public SSH setup.
- No multi-host automation.

## Fresh Setup Flow

Use generic example values only:

| Field | Example |
| --- | --- |
| Ubuntu user | `ubuntu` |
| Tailscale IP | `100.12.12.132` |
| MagicDNS name | `dev-laptop.tailnet-example.ts.net` |
| Default project path | `.` |
| Default tmux session | `codex` |
| Android SSH key path before import | `~/.ssh/android_codex_rsa` |

### 1. Install Tailscale On Ubuntu

Run on Ubuntu:

```bash
curl -fsSL https://tailscale.com/install.sh | sh
sudo tailscale up
tailscale status
tailscale ip -4
```

Expected result:

```text
100.12.12.132
```

Optional MagicDNS example:

```text
dev-laptop.tailnet-example.ts.net
```

Do not forward port `22` on the router. Do not expose SSH to the public internet.

### 2. Install Tailscale On Android

Install the official Tailscale Android app.

Then:

1. Sign in to the same tailnet.
2. Confirm the Ubuntu device is visible.
3. Leave Tailscale connected.

The Android app does not replace Tailscale. It only opens the official Tailscale app or install page.

### 3. Enable SSH On Ubuntu

Run on Ubuntu:

```bash
sudo apt update
sudo apt install -y openssh-server
sudo systemctl enable --now ssh
sudo systemctl status ssh
```

Recommended SSH direction:

- Use key auth.
- Do not enable password auth for this MVP.
- Use the Tailscale IP or MagicDNS name.
- Keep public router port forwarding disabled.

### 4. Create Android SSH Key

Create a phone-only key on a trusted computer:

```bash
ssh-keygen -t ed25519 -f ~/.ssh/android_codex_rsa -C android-codex
```

Copy public key to Ubuntu:

```bash
ssh-copy-id -i ~/.ssh/android_codex_rsa.pub ubuntu@100.12.12.132
```

Test from another SSH client:

```bash
ssh -i ~/.ssh/android_codex_rsa ubuntu@100.12.12.132
```

Import only the private key into the Android app:

```text
~/.ssh/android_codex_rsa
```

Do not import:

- `.pub` file.
- `OPENAI_API_KEY`.
- Claude API key.
- `~/.codex/auth.json`.
- Claude auth files.
- tokens.
- password files.

### 5. Install tmux On Ubuntu

tmux is not required for SSH itself, but it is required for the intended phone workflow.

Without tmux:

- Android disconnect can kill the live CLI session.
- app backgrounding can lose context.
- network changes can interrupt Codex or Claude.

With tmux:

- Codex or Claude keeps running on Ubuntu.
- Android can reconnect.
- user can attach to the same session.
- previous chat remains visible only if the original Codex/Claude process is still running in that tmux pane.
- tmux does not restore a killed process or a historical Codex chat by itself.

Install:

```bash
sudo apt install -y tmux
```

Create a project folder:

```bash
mkdir -p /home/ubuntu/projects/my-app
```

Create a session:

```bash
tmux new-session -s codex -c /home/ubuntu/projects/my-app
```

Detach without killing the session:

```text
Ctrl-b
d
```

Reattach:

```bash
tmux attach -t codex
```

This rejoins the live tmux process. It is not a Codex history restore. If Codex was exited or the tmux session was killed, CRC cannot bring back that previous chat in the current MVP.

Create detached session:

```bash
tmux new-session -d -s codex -c /home/ubuntu/projects/my-app
```

Force attach only when the user understands it will detach another client:

```bash
tmux attach -d -t codex
```

### 6. Install Codex On Ubuntu

Run on Ubuntu:

```bash
sudo apt install -y nodejs npm
npm i -g @openai/codex
unset OPENAI_API_KEY
unset OPENAI_BASE_URL
cd /home/ubuntu/projects/my-app
codex
```

Complete Codex sign-in on Ubuntu.

Do not copy Codex auth files to Android.

Never copy:

```text
~/.codex/auth.json
```

### 7. Claude Support

The app can work with Claude if Claude runs as a terminal CLI on Ubuntu.

The app is not tied to Codex at the SSH layer. It controls a remote terminal.

Example:

```bash
cd /home/ubuntu/projects/my-app
tmux new-session -s claude
claude
```

Android can then attach:

```bash
tmux attach -t claude
```

Important distinction:

- Claude CLI running inside Ubuntu tmux is one live terminal session.
- Claude mobile app is a separate product surface.
- Same Claude account does not mean the Android mobile app and Ubuntu terminal CLI share the same live conversation.

This app does not sync Claude chats. It reconnects to the same Ubuntu terminal process through tmux.

Claude auth must stay on Ubuntu. Do not copy Claude auth files or API keys into Android.

### 8. Android App Setup

Build:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug
```

Install:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Create profile:

| App Field | Value |
| --- | --- |
| Name | `Ubuntu Codex` |
| Host | `100.12.12.132` |
| Port | `22` |
| Username | `ubuntu` |
| Default project path | `.` |
| Default tmux session | `codex` |

Then:

1. Import `~/.ssh/android_codex_rsa`.
2. Tap Open Tailscale.
3. Confirm Tailscale is connected.
4. Return to app.
5. Connect.
6. Verify and trust host fingerprint on first connect.
7. Attach or create tmux session.
8. Run Codex or Claude inside tmux.

## Same Network Requirement

Same Wi-Fi is not required.

Tailscale is used so Android and Ubuntu can connect across different networks:

```text
Android mobile data
-> Tailscale private network
-> Ubuntu Tailscale IP
-> SSH
-> tmux
-> Codex or Claude
```

Works when:

- Android has internet.
- Ubuntu has internet.
- Tailscale is connected on both.
- both devices are in the same tailnet.
- tailnet ACLs permit connection.
- Ubuntu SSH service is running.
- laptop is awake.

Does not work when:

- Ubuntu is off.
- Ubuntu is asleep.
- Tailscale is disconnected.
- captive/corporate network blocks VPN.
- tailnet ACL blocks SSH.
- SSH service is stopped.
- host fingerprint changed and app blocks the connection.

Future optional power features:

- Wake-on-LAN helper.
- Tailscale status checklist.
- LAN fallback when same network is available.
- clearer captive network guidance.

Do not add public SSH port forwarding as a product path.

## What The App Automates Today

Automated:

- Stores one SSH profile.
- Imports private SSH key.
- Saves private key in encrypted storage.
- Opens official Tailscale Android app.
- Falls back to Tailscale install pages.
- Connects SSH over Tailscale.
- Requests first-use host fingerprint trust.
- Blocks changed host fingerprints.
- Opens remote PTY terminal.
- Sizes terminal columns/rows from measured terminal text area.
- Resizes the SSH PTY when terminal dimensions change.
- Sends normal keyboard input.
- Provides external terminal keys.
- Moves the external terminal key row with the soft keyboard.
- Supports `CTRL` latch for Ctrl-C and Ctrl-B.
- Supports latched hardware keyboard C/B for Ctrl-C/Ctrl-B.
- Provides terminal extra keys only inside the Terminal UI.
- Returns from Terminal to Connect with Android back.
- Reports SSH stream closure or failed send and returns recovery to non-terminal flow.
- Treats clean SSH shell exit as a normal disconnect.
- Displays scrollback.
- Redacts common secret patterns from terminal output.
- Keeps OpenAI/Claude API keys out of app behavior.

Not automated yet:

- One-button connect and tmux attach.
- Installing Tailscale on Ubuntu.
- Logging into Tailscale.
- Enabling SSH.
- Creating and copying SSH public key.
- Installing tmux.
- Installing Codex.
- Installing Claude CLI.
- Logging into Codex or Claude on Ubuntu.
- Creating project folders.
- Waking sleeping laptop.
- Fixing VPN/captive network problems.
- Full terminal emulation.
- Font size control.
- Copy/paste terminal UX.
- Onboarding checklist.
- Android SSH key generation.
- Friend-usable troubleshooting flow.
- Multi-host management.
- Chat cloud sync.

## Product Boundary

Keep these fixed unless product direction changes deliberately:

- Android never runs Codex locally.
- Android never runs Claude locally.
- Android never collects OpenAI API keys.
- Android never collects Claude API keys.
- Android never reads Codex auth files.
- Android never reads Claude auth files.
- Android never copies auth files from Ubuntu.
- Android never uploads auth files.
- Android never stores plaintext private keys in profile data.
- Android never encourages public SSH.
- Android uses Tailscale or another private network path.
- Ubuntu owns code execution and project mutation.

## Production Milestones

### Milestone 1: Real-Device MVP Validation

Goal:

Prove the current debug APK works on a real phone with real Tailscale, SSH, tmux, and Codex/Claude.

Tasks:

- Test Android phone on Wi-Fi.
- Test Android phone on mobile data.
- Test Ubuntu reachable by Tailscale IP.
- Test Ubuntu reachable by MagicDNS.
- Test official Tailscale app launch.
- Test Play Store fallback when app not installed.
- Test SSH first connect and fingerprint trust.
- Test changed fingerprint block.
- Test `USERAUTH fail` message.
- Test terminal input:
  - normal letters
  - space
  - backspace
  - enter
  - tab
  - escape
  - arrows
  - Ctrl-C
  - Ctrl-B then `d`
- Test terminal output:
  - long output
  - color prompt
  - Codex output
  - Claude output
  - tmux status
  - scrollback
- Test reconnect after:
  - app background.
  - phone lock.
  - network switch.
  - Tailscale reconnect.

Acceptance:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug
test -f app/build/outputs/apk/debug/app-debug.apk
```

Manual acceptance:

- Android can connect from mobile data.
- Android can attach to tmux.
- Codex remains alive after Android disconnect.
- Claude CLI works when installed on Ubuntu.
- `/status`, normal prompt output, Ctrl-C, and tmux project path match Termux behavior closely enough to be usable.
- no API/auth files appear in app data, logs, docs, or source.

### Milestone 2: Friend-Usable Onboarding

Goal:

A technical friend can set up the app without reading every internal doc.

Status:

Not started. Current Help screen has safety guidance, but no full onboarding checklist, copyable command blocks, or first-run setup flow.

Tasks:

- Add onboarding checklist screen:
  - install Tailscale on Ubuntu.
  - install Tailscale on Android.
  - enable SSH.
  - create/import key.
  - verify SSH.
  - install tmux.
  - install Codex or Claude.
  - create profile.
- Add setup command copy blocks.
- Add clear "Ubuntu only" labels for Codex/Claude auth.
- Add "why tmux matters" explanation.
- Add "same Wi-Fi not required" explanation.
- Add troubleshooting screen with exact checks.
- Add first-run empty state that points user to setup.

Acceptance:

- New user can identify what must happen on Ubuntu vs Android.
- user never sees instruction to expose public SSH.
- user never sees instruction to copy auth files to Android.
- app still builds.

### Milestone 3: SSH Key UX

Goal:

Reduce failure around SSH key setup.

Status:

Partially done. Import-only private-key flow works. Android key generation and public-key copy flow are not implemented.

Options:

1. Keep import-only, improve docs.
2. Add Android key generation.

Recommended production path:

- Generate SSH key pair on Android.
- Store private key encrypted.
- Show public key only.
- Let user copy public key.
- Show Ubuntu command:

```bash
mkdir -p ~/.ssh
chmod 700 ~/.ssh
echo '<public-key>' >> ~/.ssh/authorized_keys
chmod 600 ~/.ssh/authorized_keys
```

Rules:

- Never show private key after generation.
- Never store private key in profile JSON.
- Never export private key without explicit future security review.
- Never sync key to cloud.

Acceptance:

- app can create a usable SSH key.
- app can show public key.
- app can connect with generated key.
- imported keys still work.
- rejected files include `.pub`, auth files, API keys, and non-key text.

### Milestone 4: One-Button Reconnect And tmux Attach

Goal:

Make daily usage simple.

Status:

Partially done. Manual SSH connect exists. Terminal tmux quick buttons were removed; automatic connect-and-attach/default action is not implemented.

Current user flow:

```text
open Tailscale
connect SSH
type tmux attach if needed
run Codex/Claude
```

Target flow:

```text
open app
tap Reconnect
app connects SSH
app attaches tmux
terminal ready
```

Tasks:

- Add profile option: default action after SSH connect.
  - open shell.
  - attach tmux.
  - create tmux if missing.
- Add "Connect and attach" primary button.
- Detect tmux missing.
- Detect session missing.
- Detect session already attached.
- Confirm before force attach.
- Show command before running destructive-ish attach flags.

Acceptance:

- one tap restores the same live `codex` tmux session when it still exists.
- previous chat appears only if Codex/Claude stayed running inside tmux.
- killed tmux sessions or exited Codex/Claude processes are documented as not resumable by CRC MVP.
- no accidental force-detach without confirmation.
- app can recover after network drop.

### Milestone 5: Terminal Quality

Goal:

Make Codex and Claude terminal UI reliable enough for public testers.

Status:

Partially done. MVP terminal buffer, ANSI handling, scrollback, hidden keyboard input, IME-aware external key row, Ctrl latch, terminal geometry calculation, and SSH PTY resize exist. Font size control, copy/paste, deeper alternate-screen support, and real-device validation remain.

Current terminal engine is MVP-level.

Known risk:

- full xterm behavior is complex.
- Codex/Claude/tmux use cursor movement, clearing, alternate screen, color, and box drawing.

Improvement paths:

Option A: continue custom MVP terminal buffer.

- Add more CSI sequences.
- Continue improving resize handling after real-device validation.
- Add better alternate-screen support.
- Add cursor visibility.
- Add copy selection.
- Add paste.
- Add font size control.
- Add orientation handling.

Option B: integrate real terminal emulator component.

- Better xterm compatibility.
- Less custom parser risk.
- More work to bridge Compose and SSH PTY.

Recommended:

- Keep current buffer for MVP.
- For social/public use, evaluate a real terminal emulator library or Android terminal view.

Acceptance:

- Ctrl-C leaves prompt clean.
- Ctrl-B works reliably in tmux.
- Codex/Claude boxes do not leave stale junk in common flows.
- terminal remains usable with keyboard open.
- external key bar sits directly above keyboard.
- no raw ANSI junk in normal output.

### Milestone 6: Error Handling

Goal:

Turn common failure modes into clear repair actions.

Status:

Partially done. Host fingerprint errors, SSH connection failures, missing private key, send failures, and key-import rejection have basic messages. The full repair-action message matrix below is not implemented.

Required errors:

| Failure | App Message | Repair |
| --- | --- | --- |
| Tailscale app not installed | "Tailscale is not installed." | Open Play Store or download page |
| Tailscale disconnected | "Ubuntu is not reachable over Tailscale." | Open Tailscale and connect |
| SSH timeout | "Cannot reach host on port 22." | Check IP, MagicDNS, SSH service |
| `USERAUTH fail` | "SSH login failed." | Check username, key, passphrase, `authorized_keys` |
| host fingerprint changed | "Host identity changed. Connection blocked." | Verify Ubuntu host keys out of band |
| tmux missing | "`tmux` not found on Ubuntu." | `sudo apt install tmux` |
| session missing | "tmux session does not exist." | create session |
| Codex missing | "`codex` not found." | `npm i -g @openai/codex` |
| Claude missing | "`claude` not found." | install Claude CLI on Ubuntu |
| terminal garbled | "Terminal redraw issue." | `reset`, reconnect, reattach tmux |

Acceptance:

- user can fix common setup failures from app text.
- app does not leak secrets in errors.
- app does not suggest public SSH.

### Milestone 7: Release Packaging

Goal:

Produce a shareable release build.

Status:

Partially done. App label, version code/name, backup disabled, data extraction exclusions, and debug APK build exist. Release signing, release build validation, app icon polish, privacy policy, screenshots, security model docs, and known limitations remain.

Tasks:

- Add stable app name.
- Add app icon.
- Set version name.
- Set version code.
- Create release signing config outside source control.
- Build signed APK or AAB.
- Confirm backup disabled.
- Confirm data extraction rules exclude secrets.
- Confirm min SDK and target SDK.
- Add privacy policy.
- Add README screenshots.
- Add security model docs.
- Add known limitations.

Acceptance:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest assembleRelease
```

Manual:

- install release APK.
- connect over Tailscale.
- attach tmux.
- run Codex.
- run Claude if available.
- verify no sensitive files in APK or source.

### Milestone 8: Social/Public Beta

Goal:

Let external users try safely.

Tasks:

- Make README beginner-safe.
- Add screenshots.
- Add "works with Codex and Claude CLI" section.
- Add "what this app does not do" section.
- Add issue template:
  - Android version.
  - keyboard app.
  - Tailscale status.
  - SSH error.
  - terminal screenshot with secrets removed.
- Add crash logging only if privacy model is clear.
- Avoid analytics until privacy decision is explicit.

Acceptance:

- at least 2 external testers complete setup.
- no tester exposes public SSH because of docs.
- no tester copies auth files into Android because of docs.
- known setup failures are documented.

## Feature Backlog

### High Priority

- Real-device validation.
- Onboarding wizard.
- Android SSH key generation.
- One-button reconnect and tmux attach.
- Real-device terminal resize validation.
- Font size setting.
- Copy/paste support.
- Better setup troubleshooting.
- Clear Claude support docs.

### Medium Priority

- MagicDNS validation.
- Connection health indicator.
- Wake/sleep guidance.
- Export public key.
- Session picker from `tmux ls`.
- Safer force-attach confirmation.
- Built-in command snippets.
- Terminal theme settings.
- Real terminal emulator evaluation.

### Low Priority / Post-MVP

- SFTP upload.
- Multiple profiles.
- Profile export/import.
- Encrypted backup.
- LAN discovery.
- Wake-on-LAN.
- Custom Tailscale integration.
- In-app docs browser.

## Explicit Non-Goals

Do not implement these for MVP/public beta:

- Public SSH setup.
- Password authentication.
- OpenAI API integration.
- Claude API integration.
- Cloud sync.
- Reading Codex auth files.
- Reading Claude auth files.
- Copying CLI auth files to Android.
- Local Codex runtime on Android.
- Local Claude runtime on Android.
- Background code execution on Android.
- Multi-host sync.

## Testing Matrix

### Android Devices

Test:

- small phone.
- large phone.
- tablet if available.
- Android 8 or min supported device.
- current Android version.
- gesture navigation.
- three-button navigation.

### Keyboards

Test:

- Gboard.
- Samsung Keyboard.
- AOSP keyboard.
- physical Bluetooth keyboard.

Terminal checks:

- no inserted spaces between typed characters.
- backspace works.
- enter works.
- Ctrl-C works.
- Ctrl-B then `d` detaches tmux.
- arrow keys work from extra row.
- Tab works from extra row.
- Esc works from extra row.

### Networks

Test:

- same Wi-Fi.
- Android mobile data.
- different Wi-Fi.
- network switch during session.
- Tailscale reconnect.
- laptop sleep/wake.

### CLIs

Test:

- shell only.
- tmux only.
- Codex CLI.
- Claude CLI.
- git commands.
- editor basics if needed.

## Release Checklist

Before sharing APK:

- `cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug` passes.
- APK exists at `app/build/outputs/apk/debug/app-debug.apk`.
- no real usernames in docs.
- no real hosts/IPs in docs.
- no private paths in docs.
- no SSH private keys in source.
- no API keys in source.
- no Codex auth files in source.
- no Claude auth files in source.
- backup disabled.
- changed host fingerprints blocked.
- Tailscale is the documented network path.
- public SSH is not recommended.
- README links to this production roadmap.

## Suggested Next Development Order

1. Real-device MVP validation.
2. Fix terminal bugs found on phone.
3. Split `CodexRemoteApp.kt` into reusable screens/components without changing behavior.
4. Add font size setting.
5. Add one-button connect and tmux attach.
6. Add onboarding checklist.
7. Add Android SSH key generation.
8. Improve error messages.
9. Add README screenshots.
10. Test Claude CLI path.
11. Prepare beta APK.

This order keeps the product useful before making it broad.
