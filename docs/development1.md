# Development 1

Purpose: local development notes for CRC after real-device terminal bug fixes.

CRC product boundary still applies:

- Android app is only the remote controller.
- Ubuntu laptop owns project files, tmux, CLI runtime, auth, and secrets.
- These helpers are optional Termux developer shortcuts, not app features.
- Do not copy `~/.codex/auth.json`, Claude auth files, API keys, SSH private keys, tokens, or password files.
- Use Tailscale or another private network path. Do not expose public SSH.

## Current Log

2026-05-21:

- Finish-and-publish helper pass:
  - read source-of-truth docs in the requested order and inspected git state
  - git metadata is unusable in this WSL checkout: `.git` exists as an empty directory, so branch/remotes/status/target remote cannot be recovered here
  - inspected terminal/key-row/profile simplification code and related tests
  - confirmed Terminal UI has no stale `connect`, `disconnect`, `reconnect`, `ls`, `attach`, `force`, or `new` action rows
  - confirmed only the useful external key row remains: `ESC`, `TAB`, `CTRL`, `UP`, `LEFT`, `RIGHT`, `DOWN`
  - confirmed profile UI keeps only host/IP, port, Ubuntu username, and SSH key import visible
  - confirmed hidden profile fields still normalize to fixed defaults: `Ubuntu SSH`, `.`, and `codex`
  - no code changes were needed in this pass
  - focused verification first hit the known WSL vsock sandbox failure, then passed outside sandbox:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest --tests com.example.crc.app.TerminalHardwareKeysTest --tests com.example.crc.app.TerminalKeyboardEditTest --tests com.example.crc.core.ProfileValidationTest --tests com.example.crc.core.TmuxCommandsTest
```

  - required full verification first hit the known WSL vsock sandbox failure, then passed outside sandbox:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug
```

```text
BUILD SUCCESSFUL in 1s
42 actionable tasks: 42 up-to-date
```

- Finish-and-publish coordinator pass:
  - re-read the requested source-of-truth docs and reviewed the helper checkpoint
  - confirmed real git metadata is absent even outside the sandbox: `.git` is an empty directory
  - confirmed GitHub CLI is installed, but `gh auth status` reports the saved `R3izorr` token is invalid
  - rechecked terminal/key-row/profile simplification code and related tests
  - no code changes were needed
  - focused verification first hit the known WSL vsock sandbox failure, then passed outside sandbox:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest --tests com.example.crc.app.TerminalHardwareKeysTest --tests com.example.crc.app.TerminalKeyboardEditTest --tests com.example.crc.core.ProfileValidationTest
```

  - required full verification first hit the known WSL vsock sandbox failure, then passed outside sandbox:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug
```

```text
BUILD SUCCESSFUL in 16s
42 actionable tasks: 4 executed, 38 up-to-date
```

  - documented ADB wrapper first hit the known WSL vsock sandbox failure, then passed outside sandbox:
    - ADB listed one attached device in `device` state
    - debug APK installed successfully
    - CRC launched successfully
    - CRC process was running
  - private live validation is still required for first Enter, key-row position/visibility, terminal key behavior, `/status`, normal prompt output, Ctrl-C, and tmux path checks

- Terminal/profile cleanup pass:
  - removed Terminal action rows for `connect`, `disconnect`, `reconnect`, `ls`, `attach`, `force`, and `new`
  - Terminal now keeps only the useful external key row: `ESC`, `TAB`, `CTRL`, `UP`, `LEFT`, `RIGHT`, `DOWN`
  - removed user-facing profile inputs for `Profile name`, `Project path`, and `tmux session`
  - profile workflow now uses fixed defaults: `Ubuntu SSH`, `.`, and `codex`
  - validation ignores hidden profile fields; `toProfile()` and repository load normalize them to defaults so stale hidden values cannot create invisible Save failures
  - focused verification passed after sandboxed Windows Gradle hit the known WSL vsock failure and approved outside-sandbox rerun succeeded:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest --tests com.example.crc.app.TerminalHardwareKeysTest --tests com.example.crc.app.TerminalKeyboardEditTest --tests com.example.crc.core.ProfileValidationTest
```

  - required full verification passed after the same sandbox WSL vsock failure and approved outside-sandbox rerun:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug
```

  - documented ADB wrapper hit the same sandbox WSL vsock failure; approved outside-sandbox rerun succeeded but reported no attached devices
  - APK install/relaunch was blocked because ADB listed no devices
  - current MCP/ADB note: no screenshots, hierarchy dumps, logcat dumps, or profile inspection should be used with private values

- Screenshot-driven terminal button visibility fix:
  - user retest showed lower external key row visible, but upper terminal quick rows were nearly transparent on dark chrome
  - key labels were clipped as `CTR`, `LEF`, `RIG`, and `DOW`
  - superseded by the cleanup pass above: terminal quick rows are now removed
  - replaced key-row Material `TextButton` controls with a custom compact terminal key box to avoid Material minimum sizing and label clipping
  - focused tests passed:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest --tests com.example.crc.app.TerminalHardwareKeysTest --tests com.example.crc.app.TerminalKeyboardEditTest
```

  - full verification passed:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug
```

```text
BUILD SUCCESSFUL in 3s
42 actionable tasks: 4 executed, 38 up-to-date
```

  - installed rebuilt debug APK successfully
  - launched CRC and confirmed the process is running
  - private visual confirmation still required for full key labels, keyboard-follow behavior, and first Enter

- Key-row narrowing pass after coordinator retest:
  - inspected `TerminalScreen.kt`, `CrcComponents.kt`, `TerminalKeys.kt`, and terminal key/input tests before editing
  - confirmed required controls were already present: `ESC`, `TAB`, `CTRL`, `UP`, `LEFT`, `RIGHT`, `DOWN`
  - found remaining code-level risk: seven default-padded `TextButton`s can clip wider labels such as `RIGHT` on narrow phone widths, making required controls appear missing
  - made the IME/navigation inset wrapper explicit: outer key-row container applies IME/system padding, inner row owns the fixed 38dp key content
  - reduced external terminal key chrome to compact 2dp horizontal padding and 12sp labels
  - added focused unit coverage for fixed key-content height and compact seven-control button chrome
  - focused verification passed:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest --tests com.example.crc.app.TerminalHardwareKeysTest --tests com.example.crc.app.TerminalKeyboardEditTest
```

  - required full verification passed:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug
```

  - sandbox runs still fail with the known WSL vsock error; approved outside-sandbox reruns pass
  - no ADB/device visual validation was run in this pass
  - private live validation still required:
    - key row visible with keyboard open
    - key row follows Gboard without a gap/detachment
    - key row remains visible above system navigation when keyboard is closed
    - `TAB`, `ESC`, `CTRL`, and arrows send correctly in the terminal

- Coordinator continuation retest:
  - read current blocker docs and inspected terminal/key-row code before editing
  - confirmed code exposes `ESC`, `TAB`, `CTRL`, `UP`, `LEFT`, `RIGHT`, `DOWN`
  - confirmed key-row layout applies IME padding before the fixed 38dp key-content height
  - initial sandbox Gradle run failed with known WSL vsock error:

```text
WSL (2 - ) ERROR: UtilBindVsockAnyPort:307: socket failed 1
```

  - approved escalation run passed:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug
```

```text
BUILD SUCCESSFUL in 1s
42 actionable tasks: 42 up-to-date
```

  - documented ADB wrapper initially hit the same sandbox WSL vsock error
  - approved escalation ADB check found one attached device:

```text
adb-RF8RC077BDJ-sfowwi._adb-tls-connect._tcp	device
```

  - installed debug APK successfully:

```text
Performing Streamed Install
Success
```

  - launched CRC with `adb shell monkey -p com.example.crc 1`
  - confirmed CRC process is running with `adb shell pidof com.example.crc`
  - private visual validation is still required for:
    - first Enter after keyboard/session focus
    - key-row position with keyboard closed
    - key-row position with keyboard open
    - key-row visibility
    - `TAB`, `ESC`, `CTRL`, and arrow button behavior

- Confirmed active external terminal key-row bug by code inspection:
  - required keys were present: `ESC`, `TAB`, `CTRL`, `UP`, `LEFT`, `RIGHT`, `DOWN`
  - the key row applied fixed `height(38.dp)` before IME/navigation inset padding
  - when the keyboard was visible, inset padding could compete inside the fixed-height row and make the key content invisible or detached from Gboard
- Fixed key-row positioning:
  - IME padding and conditional navigation-bar padding now wrap the fixed-height key content
  - key content keeps its 38dp height while the whole row follows the keyboard
  - navigation-bar padding is still skipped while IME is visible to avoid double bottom offset
- Added focused unit coverage for:
  - required external terminal key labels
  - skipping navigation padding while IME is visible
- Verification:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug
```

  - initial sandbox run failed with:

```text
WSL (2 - ) ERROR: UtilBindVsockAnyPort:307: socket failed 1
```

  - reruns with approved escalation passed; final run:

```text
BUILD SUCCESSFUL in 3s
42 actionable tasks: 1 executed, 41 up-to-date
```

- Safe ADB/MCP checks:
  - `u2mcp --version` returned `u2mcp 0.3.3`
  - documented ADB wrapper hit the same WSL vsock failure in sandbox
  - rerun with approved escalation succeeded but reported no attached devices:

```text
List of devices attached
```

- Device install/launch checks now pass with the attached phone visible to ADB.
- Coordinator review:
  - re-ran `cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug`; sandbox hit the same WSL vsock error, approved escalation passed with `BUILD SUCCESSFUL in 7s`
  - re-ran the documented ADB wrapper; sandbox hit the same WSL vsock error, approved escalation reported no attached devices
- Private live validation still required:
  - key row visible with keyboard open
  - key row follows Gboard without gap/detachment
  - `TAB`, `ESC`, `CTRL`, and arrows work in the terminal
  - `/status`, normal prompt, Ctrl-C, and tmux path checks from the current blocker path still pass

2026-05-20:

- Confirmed another active input-path bug by code inspection:
  - CRC normalized IME text deltas but still sent soft-keyboard Enter as LF (`\n`)
  - normal shells may accept LF, but raw/full-screen TUIs such as Codex normally receive Enter as CR (`\r`)
  - this matches the live symptom where typed command text appears in Codex but pressing Enter does not visibly submit/respond
- Fixed terminal Enter handling:
  - `TerminalControlKey.Enter` now emits CR
  - soft-keyboard IME newline input is normalized to terminal Enter/CR
  - pasted text containing a newline is split so preceding text and Enter are sent as separate terminal sequences
- Real-device retest still showed two related bugs:
  - first Enter after focus/keyboard open could produce repeated blank shell prompts
  - external terminal key row sat too far above the Gboard keyboard area
- Fixed remaining first-Enter/prompt-churn path:
  - consecutive IME newline characters collapse to one terminal Enter
  - repeated Enter-only events inside a short burst are debounced
  - terminal geometry changes are debounced before sending SSH PTY resize, avoiding resize redraw churn during IME animation
- Reduced key-row/keyboard offset:
  - IME padding is no longer applied to the whole terminal column
  - keyboard/navigation insets are consumed by the bottom terminal key row instead
  - navigation-bar padding is skipped while the IME is visible so Gboard is not offset by double bottom insets
- Added focused unit coverage for newline normalization to terminal Enter/CR.
- Added focused unit coverage for repeated IME newline collapse and Enter-burst debounce.
- Verification in this session:
  - focused first-Enter input test passed:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest --tests com.example.crc.app.TerminalKeyboardEditTest
```

  - focused blocker tests passed:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest --tests com.example.crc.app.TerminalKeyboardEditTest --tests com.example.crc.app.TerminalHardwareKeysTest --tests com.example.crc.core.TerminalScreenBufferTest --tests com.example.crc.core.SshOutputDecoderTest --tests com.example.crc.core.TmuxCommandsTest
```

  - full required build passed:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug
```

  - rebuilt debug APK installed and launched with the documented ADB wrapper
  - CRC process is running
  - safe public device checks confirmed size `1080x2400` and density `480`
  - no screenshots, hierarchy dumps, logcat dumps, profile inspection, or private terminal capture were used
- Verification caveat:
  - after the final navigation/IME inset refinement, rerunning Gradle was blocked in this Codex environment by WSL vsock failure plus escalation usage limit
  - run `cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug` next
- Private live validation is still required to prove the current saved profile/session:
  - CRC can rejoin the same tmux session only while that tmux session still exists on Ubuntu
  - previous Codex chat continuity is expected only when the original Codex process is still running inside that tmux pane
  - CRC does not currently resume a killed/exited Codex chat from Codex history
  - `/status` visibly responds in CRC
  - normal prompt visibly responds
  - Ctrl-C interrupts Codex
  - `tmux display-message -p '#S #{pane_current_path}'` and `pwd` match the configured project path for a clean `new`

- Confirmed another active terminal blocker by code inspection:
  - CRC previously handled remote terminal output as render-only state.
  - It did not reply to terminal queries such as cursor-position report (`CSI 6 n`), device-status report (`CSI 5 n`), primary device attributes (`CSI c`), or secondary device attributes (`CSI > c`).
  - A full-screen Codex/tmux UI can stall or keep stale splash/header content visible if those replies never arrive.
- Fixed shared terminal logic:
  - `TerminalScreenBuffer` now emits replies for the query types above.
  - `CodexRemoteApp` now sends those replies back over the live SSH PTY.
  - terminal geometry changes now resize the existing `TerminalScreenBuffer` instead of rebuilding it from rendered text, preserving live cursor/scroll-region state across IME/layout changes.
- Confirmed another active input-path bug from live symptom review:
  - the hidden `BasicTextField` soft-keyboard path was resending the full accumulated IME buffer instead of only the new delta
  - example failure pattern: typing `lol` then pressing Enter could send `lol`, then `lol\n`
  - this matches duplicated echo and wrong prompt submission symptoms on device
- Fixed soft-keyboard delta handling:
  - hidden terminal IME state now diffs previous vs next buffer content
  - append sends only appended text
  - backspace sends only required deletes
  - Enter after typed text sends newline only, then resets the hidden buffer
- Confirmed another active input-path overlap from live symptom review:
  - preview key handling also intercepted Enter/backspace while IME text edits were already sending those changes
  - this could produce repeated blank prompts after login by double-submitting newline events
- Fixed preview-key overlap:
  - preview-key path now handles only arrows, tab, and escape
  - Enter/backspace are sent through the IME-delta path only
- Confirmed another active IME cursor/ordering bug from live symptom review:
  - some device input states could prepend the next typed character at the start of the hidden buffer
  - observed shell symptom: typing `ls` could appear as `sl`
- Fixed hidden-input ordering:
  - hidden terminal input now uses `TextFieldValue` with selection pinned at the end
  - IME delta logic also recovers the common prepend case by sending only the newly prepended character
- Focused unit coverage added for:
  - cursor-position reply
  - device-attribute/device-status replies
  - resize preserving redraw state after scroll-region setup
  - IME delta handling for append, Enter, and backspace
  - preview-key mapping without duplicate Enter/backspace handling
  - pinned-end hidden input state and prepend recovery
- Safe checks run in this session:
  - `u2mcp --version`
    - result: `u2mcp 0.3.3`
  - `u2mcp tools`
    - result: tool list loaded successfully
  - `PATH=/mnt/c/Users/az100/AndroidStudioProjects/CRC/scripts/android-mcp-bin:$PATH adb devices`
    - result: one connected device in `device` state
- `codex mcp list`
  - result in this Codex CLI environment: `No MCP servers configured yet`
- `codex mcp get android-uiautomator`
  - result: `No MCP server named 'android-uiautomator' found.`
- Verification status:
  - focused `TerminalScreenBufferTest` passed
  - user-reported local verification: `cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug` passed after daemon stop
  - live SSH/tmux/Codex interaction is still private-only validation

2026-05-18:

- Hardened terminal output handling for SSH read chunk boundaries.
- `TerminalScreenBuffer` now buffers split ESC/CSI/OSC terminal sequences across reads.
- `JschSessionManager` now decodes SSH output through a UTF-8 stream decoder so split box-drawing/status glyphs are preserved.
- Phase 4 blocker hardening added:
  - `CSI 3 J` clears local scrollback only, preserving visible screen contents and cursor.
  - DEC soft reset `CSI ! p` resets scroll margins, origin mode, style, and wrap state.
- Phase 5 blocker hardening added:
  - Terminal `CTRL` latch now covers hardware-key `C` and `B` events as well as soft-keyboard text input.
  - Focused unit coverage exists for latched hardware Ctrl-C/Ctrl-B mapping.
- Verified: `cmd.exe /c gradlew.bat testDebugUnitTest --tests com.example.crc.core.TerminalScreenBufferTest`.
- Verified: `cmd.exe /c gradlew.bat testDebugUnitTest --tests com.example.crc.core.SshOutputDecoderTest`.
- Verified: `cmd.exe /c gradlew.bat testDebugUnitTest --tests com.example.crc.app.TerminalHardwareKeysTest`.
- Verified: `cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug`.
- Installed and launched the rebuilt debug APK with the documented ADB wrapper.
- Live SSH/tmux/Codex verification still requires private operator input.

## Current Blocker Validation Path

Use this when finishing the active terminal/SSH/tmux gate.

AI/ADB can safely do:

- build APK.
- install APK.
- launch CRC.
- check process is running.
- check public device state such as screen size and density.
- verify ADB device connectivity through the documented wrapper.
- verify standalone `u2mcp` CLI availability.

Operator should do private steps:

1. Open Tailscale on Android and confirm Ubuntu is connected.
2. Open CRC and connect to the saved Ubuntu profile.
3. Trust host fingerprint only after verifying it out of band on Ubuntu.
4. In Terminal, type the tmux attach/create command directly if setup is needed; the Terminal screen no longer has `new` or `attach` buttons.
5. If testing rejoin, confirm typed attach returns to the same live pane. A previous chat should appear only if Codex was never exited and the tmux session was not killed.
6. In Codex, type `/status`, then Enter.
7. Type a normal prompt such as `generate pictures`, then Enter.
8. Tap `CTRL`, then type `c`.
9. If a hardware keyboard is attached, repeat `CTRL` plus hardware `c`.
10. If returned to shell, run:

```bash
tmux display-message -p '#S #{pane_current_path}'
pwd
```

Report only generic results:

- typed attach returned to same live pane, fresh shell, or fresh Codex.
- previous chat visible or not visible.
- `/status` visible or missing.
- normal prompt output visible or stuck behind stale header.
- typed text clean or corrupted.
- Ctrl-C interrupts or stays frozen.
- tmux path expected or wrong.
- Termux result on the same session.

Current safe-check status:

- Rebuilt debug APK with the terminal Enter/CR fix installed successfully.
- CRC launched successfully and process is running.
- Public device size/density checked: `1080x2400`, density `480`.
- `u2mcp --version`
  - `u2mcp 0.3.3`
- `u2mcp tools`
  - loaded successfully
- `PATH=/mnt/c/Users/az100/AndroidStudioProjects/CRC/scripts/android-mcp-bin:$PATH adb devices`
  - connected device visible in `device` state
- `codex mcp list`
  - current CLI session reported no configured MCP servers
- `codex mcp get android-uiautomator`
  - same current CLI limitation

Private-only proof still required:

- connect CRC to the saved/sanitized Ubuntu profile
- validate first Enter after keyboard/session focus does not create prompt churn
- validate external key row is visible and follows Gboard without gap/detachment
- validate `TAB`, `ESC`, `CTRL`, and arrow buttons work in the terminal
- validate typed attach returns to the same live tmux pane when the session still exists
- validate previous chat continuity only when Codex remains running in that pane
- validate `/status` visibly responds in CRC
- validate a normal prompt visibly responds in CRC
- validate `CTRL` + `c` visibly interrupts Codex
- validate `pwd` and `tmux display-message -p '#S #{pane_current_path}'` match the expected directory

Do not report real hostnames, usernames, private paths, key names, passphrases, tokens, auth file paths, or copied terminal dumps.

2026-05-17:

- Fixed terminal character offset risk by measuring terminal text area and resizing SSH PTY.
- Added Terminal `connect`, `disconnect`, and `reconnect` actions; these were later removed from Terminal UI in favor of the key row only.
- Android back from Terminal returns to Connect.
- Clean `exit` from SSH shell returns to Connect as normal disconnect.
- External terminal key row now follows the soft keyboard with IME insets.
- Verified: `cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug`.

## Termux Setup

Run once in Termux:

```sh
pkg install -y openssh
termux-setup-storage
mkdir -p "$HOME/storage/shared/CRC"
```

Use generic values only:

```sh
export CRC_LAPTOP_USER="ubuntu"
export CRC_LAPTOP_HOST="100.12.12.132"
export CRC_LAPTOP_PORT="22"
export CRC_LAPTOP_DIR="/home/ubuntu/projects/my-app"
```

Optional SSH key path, if Termux uses a dedicated non-secret-listed key:

```sh
export CRC_SSH_KEY="$HOME/.ssh/android_codex_rsa"
```

## Push Android Files To Laptop

Add this function to Termux shell config, such as `~/.profile`:

```sh
crc_push_to_laptop() {
  if [ "$#" -lt 1 ]; then
    echo "usage: crc_push_to_laptop <file-or-dir> [remote-dir]" >&2
    return 2
  fi

  src="$1"
  dest_dir="${2:-$CRC_LAPTOP_DIR}"

  if [ -z "$CRC_LAPTOP_USER" ] || [ -z "$CRC_LAPTOP_HOST" ] || [ -z "$dest_dir" ]; then
    echo "set CRC_LAPTOP_USER, CRC_LAPTOP_HOST, and CRC_LAPTOP_DIR first" >&2
    return 2
  fi

  if [ ! -e "$src" ]; then
    echo "not found: $src" >&2
    return 1
  fi

  if [ -n "$CRC_SSH_KEY" ]; then
    scp -i "$CRC_SSH_KEY" -P "${CRC_LAPTOP_PORT:-22}" -r "$src" \
      "$CRC_LAPTOP_USER@$CRC_LAPTOP_HOST:$dest_dir/"
  else
    scp -P "${CRC_LAPTOP_PORT:-22}" -r "$src" \
      "$CRC_LAPTOP_USER@$CRC_LAPTOP_HOST:$dest_dir/"
  fi
}
```

Examples:

```sh
crc_push_to_laptop "$HOME/storage/shared/Download/test.txt"
crc_push_to_laptop "$HOME/storage/shared/CRC/logs" "/home/ubuntu/projects/my-app/inbox"
```

## Put Termux Files In Local Android Storage

Add this function to Termux shell config:

```sh
crc_to_android() {
  if [ "$#" -lt 1 ]; then
    echo "usage: crc_to_android <file-or-dir> [android-dir]" >&2
    return 2
  fi

  src="$1"
  dest_dir="${2:-$HOME/storage/shared/CRC}"

  if [ ! -e "$src" ]; then
    echo "not found: $src" >&2
    return 1
  fi

  mkdir -p "$dest_dir"
  cp -R "$src" "$dest_dir/"
  echo "$dest_dir/$(basename "$src")"
}
```

Examples:

```sh
crc_to_android "./notes.txt"
crc_to_android "./build-output" "$HOME/storage/shared/Download"
```

## Safety Check Function

Add this function if you often transfer folders:

```sh
crc_check_transfer_safe() {
  if [ "$#" -lt 1 ]; then
    echo "usage: crc_check_transfer_safe <file-or-dir>" >&2
    return 2
  fi

  find "$1" -type f \( \
    -name 'auth.json' -o \
    -name '*.pem' -o \
    -name '*id_rsa*' -o \
    -name '*id_ed25519*' -o \
    -name '*android_codex*' -o \
    -path '*/.codex/*' -o \
    -path '*/.claude/*' -o \
    -name '*.key' \
  \) -print
}
```

If this prints anything sensitive, do not transfer that path.

## Android UI MCP Setup

Installed on this laptop:

- MCP package: `uiautomator2-mcp-server`
- CLI: `u2mcp`
- Codex MCP server name: `android-uiautomator`
- ADB bridge wrapper: `scripts/android-mcp-bin/adb`

Why the wrapper exists:

- WSL did not have Linux `adb` on `PATH`.
- Android Studio already installed Windows ADB at:

```text
C:\Users\az100\AppData\Local\Android\Sdk\platform-tools\adb.exe
```

- The wrapper lets Linux tools call that Windows ADB from WSL:

```sh
PATH=/mnt/c/Users/az100/AndroidStudioProjects/CRC/scripts/android-mcp-bin:$PATH adb devices
```

Codex MCP config was added globally:

```text
codex mcp add android-uiautomator \
  --env PATH=/mnt/c/Users/az100/AndroidStudioProjects/CRC/scripts/android-mcp-bin:/home/kuri/.local/bin:/usr/local/bin:/usr/bin:/bin \
  -- u2mcp stdio
```

Useful checks:

```sh
codex mcp list
codex mcp get android-uiautomator
u2mcp --version
u2mcp tools
PATH=/mnt/c/Users/az100/AndroidStudioProjects/CRC/scripts/android-mcp-bin:$PATH adb devices
```

Phone setup:

1. Enable Developer Options.
2. Enable USB debugging.
3. Connect by USB or Android Studio wireless debugging.
4. Accept the debugging prompt on the phone.
5. Confirm `adb devices` shows `device`, not `unauthorized`.

Current verified device state:

```text
adb-RF8RC077BDJ-sfowwi._adb-tls-connect._tcp    device
```

Available MCP capability classes include:

- screenshots
- UI hierarchy dumps
- XPath lookup/click/text
- tap/swipe/drag/key input
- app install/start/stop/clear
- shell commands
- screen size/orientation

Security note:

- UI hierarchy and screenshots can expose private app content.
- Use this MCP only for intentional CRC testing.
- Do not dump screens containing API keys, auth files, private hosts, tokens, or personal messages.
