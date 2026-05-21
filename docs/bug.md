# Active Device Bugs

Focus: current real-device blockers only. Do not add new feature work until these are verified on device.

## Source Checks

Checked before code changes:

- Android Compose NavigationBar docs: `NavigationBarItem` label displays text inside each destination item.
  - https://developer.android.com/develop/ui/compose/components/navigation-bar
- Android Compose text layout docs: use `maxLines` and `overflow` when text must not spill/wrap.
  - https://developer.android.com/develop/ui/compose/text/configure-layout
- tmux working directory docs: `new-session -c` sets a session working directory; `attach-session -c` can change a session working directory.
  - https://github.com/tmux/tmux/wiki/Advanced-Use#working-directories
- xterm control-sequence docs: `CSI 3 J` erases saved lines, and `CSI ! p` is DEC soft terminal reset.
  - https://www.xfree86.org/current/ctlseqs.html
- Android Compose key input docs: `onPreviewKeyEvent` intercepts hardware key events before focused children handle them.
  - https://developer.android.com/reference/kotlin/androidx/compose/ui/input/key/onPreviewKeyEvent.modifier

## 0. External Terminal Key Row Invisible / Detached From Keyboard

Status: narrowed and fixed in code; latest code removes the stale terminal quick-action rows and keeps only the useful key row. Focused tests and full debug build passed in this pass; real-device private validation remains pending.

Observed:

- External terminal key row could be invisible or visually detached from Gboard.
- 2026-05-21 screenshot retest showed only the lower key row clearly visible; upper terminal quick-action rows rendered nearly transparent on the dark terminal chrome.
- The same screenshot showed key labels clipped to `CTR`, `LEF`, `RIG`, and `DOW`.
- The row must remain usable while connected and include at least:
  - `TAB`
  - `ESC`
  - `CTRL`
  - arrow keys

Likely cause:

- The key-row modifier applied fixed `height(38.dp)` before IME/navigation inset padding.
- When the IME was visible, inset padding could compete inside that fixed-height layout and squeeze or detach the actual key content.
- The seven-key row used default `TextButton` horizontal padding, which could clip wider labels such as `RIGHT` on narrow phone widths and make required controls appear missing.
- Terminal quick buttons were low-value and visually noisy on the active terminal screen.

Implemented direction:

- Keep the key content in an explicit fixed 38dp inner row after IME/navigation padding is applied.
- Continue skipping navigation-bar padding while IME is visible to avoid double bottom offset.
- Keep the external key row labels as `ESC`, `TAB`, `CTRL`, `UP`, `LEFT`, `RIGHT`, `DOWN`.
- Use custom terminal-key button layout instead of Material `TextButton` sizing so all seven controls fit without clipping.
- Remove terminal action buttons from Terminal UI: no `connect`, `disconnect`, `reconnect`, `ls`, `attach`, `force`, or `new` rows.
- Keep only the terminal key row: `ESC`, `TAB`, `CTRL`, `UP`, `LEFT`, `RIGHT`, `DOWN`.

Files:

- `app/src/main/java/com/example/crc/app/TerminalScreen.kt`
- `app/src/main/java/com/example/crc/app/CrcComponents.kt`
- `app/src/test/java/com/example/crc/app/TerminalHardwareKeysTest.kt`

Validation:

- 2026-05-21 coordinator retest:
  - `cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug` passed.
  - debug APK installed successfully with documented ADB wrapper.
  - CRC launched successfully; process was running.
  - ADB saw one attached device in `device` state.
  - First Enter and key-row visual checks still require private operator validation on the Terminal screen.
- 2026-05-21 key-row narrowing pass:
  - focused key/input tests passed.
  - `cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug` passed.
  - WSL sandbox still fails Windows Gradle with `UtilBindVsockAnyPort`; approved outside-sandbox run passes.
- 2026-05-21 screenshot-driven button visibility pass:
  - focused key/input tests passed.
  - `cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug` passed.
  - debug APK installed successfully.
  - CRC launched successfully; process was running.
  - pending private visual confirmation.
- 2026-05-21 terminal cleanup pass:
  - removed the dim/dead terminal action rows.
  - kept the fixed-height external key row and compact key labels.
  - normalized hidden profile fields so stale profile name/project path/tmux session values cannot block Save with invisible errors.
  - focused terminal/profile tests passed after a sandbox WSL vsock failure and approved outside-sandbox rerun.
  - `cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug` passed after the same sandbox WSL vsock failure and approved outside-sandbox rerun.
  - documented ADB wrapper was usable outside sandbox but listed no attached devices, so APK install/relaunch was blocked.
- 2026-05-21 finish-and-publish helper pass:
  - inspected terminal/key-row/profile simplification code and related tests.
  - confirmed Terminal UI still exposes only `ESC`, `TAB`, `CTRL`, `UP`, `LEFT`, `RIGHT`, `DOWN`.
  - confirmed hidden profile fields still normalize to `Ubuntu SSH`, `.`, and `codex`.
  - no code changes were needed.
  - focused terminal/profile/tmux tests passed after the known WSL vsock sandbox failure and outside-sandbox rerun.
  - `cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug` passed after the same sandbox failure and outside-sandbox rerun.
- 2026-05-21 finish-and-publish coordinator pass:
  - rechecked terminal/key-row/profile simplification code and related tests.
  - no code changes were needed.
  - focused terminal/profile tests passed after the known WSL vsock sandbox failure and outside-sandbox rerun.
  - `cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug` passed after the same sandbox failure and outside-sandbox rerun.
  - documented ADB wrapper listed one attached device in `device` state.
  - debug APK installed successfully.
  - CRC launched successfully and process was running.
  - live terminal/key-row behavior still requires private operator validation.
- With Gboard open, key row should sit directly above/follow the keyboard.
- With keyboard closed, key row should remain visible above system navigation.
- Buttons must send `ESC`, `TAB`, `CTRL` latch, and arrow sequences.

## 1. Bottom Navigation Label Wrapping / Visual Misalignment

Status: fixed in code, pending real-device validation.

Observed:

- Bottom navigation labels wrap into multiple lines.
- Example screenshot:
  - `Profiles` renders as `Profile` + `s`.
  - `Terminal` renders as `Termina` + `l`.
  - `Settings` renders as `Setting` + `s`.
- This makes the nav bar look visually misaligned and broken.

Likely cause:

- `NavigationBarItem` labels used unconstrained `Text(item.label)`.
- On narrow phones, high font scale, or display-size changes, labels can wrap.
- Empty icon slots may make the label layout feel more exposed.

Implemented direction:

- Constrain bottom-nav label text to one line.
- Disable soft wrapping.
- Use ellipsis overflow instead of line-breaking.
- Use compact `labelSmall` typography for the nav label.
- Keep CRC theme colors and Material navigation component.

Files:

- `app/src/main/java/com/example/crc/app/CodexRemoteApp.kt`

Validation:

- Test portrait phone with default font/display size.
- Test large font size.
- Test largest display size.
- Test screenshot comparison: labels must stay one line and nav bar height must remain stable.

## 2. Hidden Project Path / tmux Session Defaults

Status: profile UI cleanup fixed in code. `Profile name`, `Project path`, and `tmux session` are no longer user-facing inputs; defaults keep validation and stored workflow values intact. tmux command-generation tests remain in place, but terminal quick tmux buttons are no longer exposed in Terminal UI.

Observed:

- Profile fields `Profile name`, `Project path`, and `tmux session` added setup burden and felt unclear in the current MVP.
- After creating or attaching a tmux session, terminal still lands in home directory.
- Creating a session does not reliably put Codex in the configured project path.

Likely cause:

- `attach` used only `tmux attach -t <session>`, so it ignored `projectPath`.
- `force` used only `tmux attach -d -t <session>`, so it ignored `projectPath`.
- `new` used `tmux new-session -d ... -c <path> codex; tmux attach ...`.
- If the session already existed, `tmux new-session` could fail with duplicate-session behavior, then attach the existing session whose pane may still be in home.

Implemented direction:

- Profile editor now asks only for host/IP, port, Ubuntu username, and SSH key.
- Hidden/default values:
  - profile name: `Ubuntu SSH`
  - project path: `.`
  - tmux session: `codex`
- Validation uses the same defaults instead of bypassing required checks in the UI.
- `attach` now sends `tmux attach -c <projectPath> -t <session>`.
- `force` now sends `tmux attach -d -c <projectPath> -t <session>`.
- `new` now sends `tmux new-session -A -s <session> -c <projectPath> codex`.
- This uses tmux's documented `-c` working-directory behavior.

Important limitation:

- If a tmux session already has a live shell pane in home, attaching cannot safely force that running shell to `cd` without injecting commands into the pane.
- Correct behavior for an existing bad session may require:
  - detach/close that session, then create again from CRC, or
  - manually run `cd <projectPath>` inside the tmux pane, or
  - future explicit "reset session in project" action with confirmation.
- CRC can only rejoin a live tmux session. It can show the previous Codex/Claude chat only when that chat is still the running process inside the tmux pane.
- CRC does not currently restore a previous Codex chat after Codex exits, after the tmux session is killed, or from Codex's own history/session store.
- No "resume previous Codex chat" command is implemented in MVP. Adding that later must be explicit, Ubuntu-side, and must not copy auth/session files to Android.

Files:

- `app/src/main/java/com/example/crc/app/ProfileEditorScreen.kt`
- `app/src/main/java/com/example/crc/core/model/ProfileValidation.kt`
- `app/src/main/java/com/example/crc/core/storage/ProfileRepository.kt`
- `app/src/test/java/com/example/crc/core/ProfileValidationTest.kt`
- `app/src/main/java/com/example/crc/core/tmux/TmuxCommands.kt`
- `app/src/test/java/com/example/crc/core/TmuxCommandsTest.kt`

Validation:

- Terminal no longer exposes tmux quick buttons; run tmux commands inside the terminal prompt when needed.
- Default hidden session/path behavior can still be verified from Ubuntu/tmux:
  - session default is `codex`.
  - clean project path default is the SSH login shell's current directory via `.`.
- On Ubuntu, verify:

```bash
tmux display-message -p '#S #{pane_current_path}'
pwd
```

## 3. Terminal Interaction Blocker: Wrong Input / Missing Live Response / Prompt Churn

Status: active pending private real-device validation. Several real bugs were fixed in code. The latest code-level blocker found in this pass was Enter/newline submission: CRC sent LF (`\n`) from the soft-keyboard path, while raw/full-screen terminal apps normally receive Enter as CR (`\r`).

Observed history:

- Same Codex/tmux session behaves differently in Termux vs CRC app.
- In Termux:
  - Codex is running and responsive.
  - `/status` produces a visible status panel.
  - Input prompt appears at the bottom.
  - Pressing `Ctrl-C` terminates or interrupts Codex and returns to the shell / lower prompt area as expected.
- In CRC app:
  - Codex receives typed input.
  - New Codex response output is not visible, or it may be rendered above/behind the existing Codex header/art.
  - The visible screen stays stuck around the initial Codex splash/header:
    - warning about Linux sandbox / bubblewrap namespaces
    - OpenAI Codex `v0.130.0`
    - model `gpt-5.5 medium`
    - directory `~`
    - prompt/status line near the middle
  - `/status` appears as typed text, but the full status response shown in Termux is missing in the CRC terminal view.
  - Typed text appears visually corrupted in CRC, for example `/status` followed by partial text like `geerate pictures`.
  - Pressing `Ctrl-C` from CRC does not visibly terminate/interrupt Codex the way Termux does. Codex header/art remains.
- Terminal quick buttons have been removed; recovery commands must be typed in the terminal or handled from the Connect screen.
- Later real-device retests exposed shell-level input corruption even before Codex was involved:
  - typing `lol` could submit duplicate text
  - pressing Enter on a plain shell could create multiple blank prompts
  - typing `ls` could appear as `sl`
  - the session could then appear to “log off” after prompt churn, making Codex validation impossible
- 2026-05-20 real-device retest after Enter/CR fix:
  - normal prompt typing no longer duplicated every command
  - first Enter after keyboard/session focus could still create repeated blank shell prompts
  - external terminal key row appeared offset too far above the Gboard keyboard area

Related screenshots:

- CRC app screenshot:
  - dark CRC terminal surface
  - Codex header/art still visible
  - `/status` typed
  - no full `/status` response visible
- only the terminal key row remains visible
- Termux screenshot:
  - same Codex version/session style
  - `/status` response rendered correctly
  - status panel shows account/session/limits
  - prompt is usable at the bottom

Current blocker hypotheses:

- Terminal alternate-screen / cursor movement handling may be incomplete.
- Codex may redraw using ANSI control sequences that the CRC terminal buffer does not yet handle correctly.
- Output may be written but retained above the current viewport, hidden behind stale Codex header/art, or not scrolled to the active prompt.
- The CRC terminal renderer may not correctly handle screen clearing, cursor addressing, line insert/delete, carriage returns, or alternate screen state used by Codex.
- `Ctrl-C` path may be wrong for Codex/tmux:
  - external `CTRL` latch plus `c`
  - hardware/software key path
  - terminal control key conversion
  - SSH send path
  - tmux/Codex active process handling
- PTY geometry may still be different from Termux, affecting Codex's full-screen layout and redraw behavior.
- Existing tmux/session/path bug makes diagnosis harder because Codex still reports `directory: ~` instead of configured project path.
- CRC previously acted as a renderer only:
  - it did not send replies for terminal queries such as cursor-position report (`CSI 6 n`), device-status report (`CSI 5 n`), primary device attributes (`CSI c`), or secondary device attributes (`CSI > c`)
  - a full-screen TUI can block, partially redraw, or keep stale header art visible if it waits for these replies
- CRC previously rebuilt `TerminalScreenBuffer` from already-rendered text whenever the terminal geometry changed:
  - this dropped live cursor/scroll-region state
  - later Codex/tmux redraws could then target the wrong viewport and leave stale splash/header content visible
- CRC soft-keyboard input previously resent accumulated IME buffer text instead of only the new delta:
  - typing `lol` then pressing Enter could send `lol`, then `lol\n`
  - this can duplicate input, corrupt prompts, and make Codex appear unresponsive because the wrong text is submitted
  - the screenshot pattern `lol` followed by `lol` and a returned prompt is consistent with this bug
- CRC preview key handling previously sent Enter/backspace on top of IME text edits:
  - this could double-submit newline events
  - repeated blank shell prompts are consistent with this bug
- CRC hidden text field previously did not pin selection at the end:
  - some IMEs can insert the next character at the front of the hidden buffer
  - typing `ls` then yielding `sl` is consistent with this bug
- CRC previously sent Enter as LF (`\n`):
  - normal shells may tolerate LF
  - raw/full-screen TUIs such as Codex normally expect CR (`\r`)
  - this matches the latest symptom where typed command text appears but pressing Enter does not visibly submit/respond
- CRC could still accept repeated IME newline events from one Enter press:
  - a burst of newline edits can create repeated shell prompts even after LF was changed to CR
  - the first Enter after focus/keyboard open is most exposed because IME state and PTY geometry are both changing
- CRC sent PTY resize updates immediately on every terminal geometry change:
  - keyboard open/close and IME animation can produce several quick row-count changes
  - shells and TUIs can redraw prompts on each resize, making one Enter look like prompt churn
- CRC applied IME padding to the whole terminal column:
  - this could leave the external key row visually detached from the Android keyboard area on Gboard
- MCP note:
  - the preferred Android UI MCP workflow from `docs/development1.md` was attempted
  - in this current Codex session, `codex mcp list` / `codex mcp get android-uiautomator` reported no configured MCP servers
  - standalone `u2mcp` and ADB wrapper checks succeeded, so ADB-based install/launch verification was still used

Implemented direction:

- `TerminalScreenBuffer` now handles DEC/CSI vertical scroll regions (`CSI <top>;<bottom> r`) used by tmux/full-screen terminal apps.
- Newline, insert/delete line, reverse-index, and scroll-up/down now respect the active scroll region so tmux/Codex redraws do not push fixed header/status areas into scrollback or leave stale viewport content.
- Insert-line and delete-line are guarded when the cursor is outside the active scroll region, preventing negative repeat counts/crashes while preserving fixed header/footer lines.
- Cursor row addressing honors origin mode (`CSI ?6 h/l`) inside the scroll region.
- Split ANSI escape/control sequences are buffered across SSH read chunks so CSI/OSC sequences are not dropped or rendered as stale text when a network read cuts through them.
- SSH output UTF-8 decoding now buffers incomplete multibyte sequences across reads so Codex/tmux box drawing and status panels are not corrupted when a chunk cuts through a glyph.
- Terminal scrollback now honors `CSI 3 J` by clearing saved lines only, preserving the visible screen and cursor.
- DEC soft reset (`CSI ! p`) now resets local terminal modes, scroll margins, origin mode, style, and wrap state without clearing current screen text.
- Terminal `CTRL` latch now sends Ctrl-C/Ctrl-B from hardware `C`/`B` key events as well as soft-keyboard typed text.
- `TerminalScreenBuffer` now replies to terminal queries used by interactive TUIs:
  - cursor-position report: `CSI 6 n`
  - device-status report: `CSI 5 n`
  - primary device attributes: `CSI c`
  - secondary device attributes: `CSI > c`
- Terminal geometry changes now resize the existing `TerminalScreenBuffer` instead of rebuilding it from rendered text, preserving live cursor and scroll-region state across IME/layout changes.
- Soft-keyboard input now computes IME edits as deltas against the previous hidden buffer:
  - append sends only appended text
  - Enter after existing text sends newline only, not the whole prompt again
  - backspace sends only the required delete count
- Preview key interception no longer sends duplicate Enter/backspace control sequences on top of IME text edits:
  - arrows/tab/escape still use preview key handling
  - Enter/backspace now flow through the IME-delta path only
  - this avoids repeated blank shell prompts from double-submitted newline events
- Hidden terminal text input now pins selection at the end of the buffer using `TextFieldValue`.
- IME delta handling now also recovers the common prepend case seen on device:
  - if the next IME state prepends the newly typed character before the old text, CRC sends only the newly prepended character instead of backspacing and resending the buffer
  - this specifically targets the observed `ls -> sl` symptom
- Terminal Enter now sends CR (`\r`) instead of LF (`\n`):
  - `TerminalControlKey.Enter` maps to CR
  - soft-keyboard IME newline input is normalized to terminal Enter/CR
  - this targets the latest symptom where typed command text appears but pressing Enter does not produce a visible Codex response
- Soft-keyboard newline bursts are now collapsed/debounced:
  - consecutive newline characters from a single IME edit produce one terminal Enter
  - repeated Enter-only events inside a short burst are ignored
- Terminal geometry updates are now debounced before resizing the SSH PTY:
  - this avoids prompt redraw churn during keyboard/IME animation
- IME padding is no longer applied to the whole terminal column:
  - only the bottom terminal key row consumes keyboard/navigation insets, reducing visual offset between the external keys and Gboard
- Focused unit tests cover scroll-region behavior with fixed header/footer/status lines, split escape sequences, split UTF-8 output, and latched hardware Ctrl-C/Ctrl-B mapping.
- Focused unit tests now also cover terminal query replies, resize-state preservation after scroll-region setup, IME delta submission behavior, non-duplicated preview-key control mapping, and pinned-end/prepend IME behavior.
- Focused unit tests now also cover newline normalization to terminal Enter/CR.
- Focused unit tests now also cover repeated IME newline collapse and Enter-burst debounce.

Product boundary:

- Do not run Codex locally on Android.
- Do not copy Codex auth files or secrets to Android.
- Fix must preserve SSH over Tailscale/private network, Ubuntu-owned tmux/Codex runtime, host trust flow, interactive PTY, and tmux attach/create/reconnect flow.

Files to inspect first:

- `app/src/main/java/com/example/crc/app/TerminalScreen.kt`
- `app/src/main/java/com/example/crc/core/terminal/TerminalScreenBuffer.kt`
- `app/src/main/java/com/example/crc/core/terminal/TerminalText.kt`
- `app/src/main/java/com/example/crc/core/terminal/TerminalKeys.kt`
- `app/src/main/java/com/example/crc/core/terminal/TerminalGeometry.kt`
- `app/src/main/java/com/example/crc/core/ssh/JschSessionManager.kt`
- `app/src/main/java/com/example/crc/core/tmux/TmuxCommands.kt`
- `app/src/test/java/com/example/crc/core/TerminalScreenBufferTest.kt`
- `app/src/test/java/com/example/crc/core/TerminalTextTest.kt`
- `app/src/test/java/com/example/crc/core/TerminalGeometryCalculatorTest.kt`
- `app/src/test/java/com/example/crc/core/TmuxCommandsTest.kt`

Validation:

- First clear shell-level corruption before retrying Codex:
  - fresh SSH shell only
  - press Enter once
  - expected: exactly one new prompt
  - type `ls`
  - expected: `ls`, not `sl`
  - type `pwd`
  - expected: one command, one response
- Only after shell-level input is correct, compare the same Ubuntu/tmux/Codex session in Termux and CRC.
- Preferred safe validation method:
  - Use a temporary or sanitized profile if possible.
  - Keep real hostnames, usernames, private paths, SSH key names, passphrases, and auth details off screenshots, logs, and chat.
  - Let ADB/MCP do only safe checks: install, launch, process-running, and public/non-secret screen interaction.
  - Do not use screenshots, hierarchy dumps, or logcat dumps on profile or live terminal screens with private values.
- In this session, Android UI MCP was not callable even though standalone `u2mcp` and ADB wrapper checks were available. Continue using the documented ADB-safe workflow unless the MCP server becomes callable in-session.
- Safe checks completed in this session:
  - `u2mcp --version`
    - result: `u2mcp 0.3.3`
  - `u2mcp tools`
    - result: Android UI tool list loaded successfully
  - `PATH=/mnt/c/Users/az100/AndroidStudioProjects/CRC/scripts/android-mcp-bin:$PATH adb devices`
    - result: connected device listed as `device`
  - `codex mcp list`
    - result in this Codex CLI environment: `No MCP servers configured yet`
  - `codex mcp get android-uiautomator`
    - same environment limitation as above
- Additional safe checks after the Enter/CR fix:
  - rebuilt debug APK installed successfully with `adb install -r`
  - CRC launched successfully with `adb shell monkey -p com.example.crc 1`
  - CRC process is running
  - public device size/density checked as `1080x2400` and `480`
- Private-only validation still required:
  - live CRC connection to the saved Ubuntu profile/session
  - typed tmux attach/create commands return to the expected live pane when needed
  - previous chat continuity only if Codex is still running inside that pane
  - `/status` visibility in the active Codex viewport
  - normal prompt response visibility
  - Ctrl-C interrupt behavior
  - `pwd` and `tmux display-message -p '#S #{pane_current_path}'` path checks inside the private tmux session
- Generic operator steps:
  1. On Android, open Tailscale and confirm the Ubuntu device is connected.
  2. Open CRC and go to Connect.
  3. Connect to the saved Ubuntu profile.
  4. Trust the host fingerprint only after verifying it on Ubuntu out of band.
  5. Go to Terminal.
  6. If tmux setup is needed, type the tmux command directly in the terminal; Terminal no longer exposes `new`/`attach` buttons.
  7. In Codex, type `/status`, then press Enter.
  8. Type a normal prompt such as `generate pictures`, then press Enter.
  9. Tap `CTRL`, then type `c` on the keyboard to send Ctrl-C. Repeat once with any attached hardware keyboard if available.
  10. If returned to a shell, run the generic checks below.
- Success signatures:
  - Typed tmux attach returns to the same live tmux pane when the session still exists.
  - A previous Codex/Claude chat is visible only when that process remained alive inside tmux.
  - `/status` response appears in the active viewport, below the command.
  - Normal Codex response appears below the prompt, not behind stale header/art.
  - Typed text is not interleaved with old prompt text or previous commands.
  - Ctrl-C visibly interrupts Codex like Termux for the same session state.
  - `pwd` and tmux pane path match the expected shell/project directory for a clean session.
- Failure signatures:
  - typed attach opens a shell or fresh Codex instead of the expected live pane.
  - user expected a killed/exited Codex chat to return; this is not supported by current MVP.
  - `/status` remains visible only as typed text and no status panel appears.
  - Codex output appears above/behind old splash/header/art.
  - Typed text is corrupted with previous prompt text.
  - Ctrl-C leaves the old Codex screen frozen with no visible interrupt.
  - Ctrl-C works from the soft keyboard but not from an attached hardware keyboard.
  - `pwd` or tmux pane path is unexpected for a clean session.
- Verify `pwd` and Codex header `directory:` show the expected directory after typed tmux setup from a clean session.
- Verify `tmux display-message -p '#S #{pane_current_path}'`.
- Test with no existing tmux session, an existing detached session, and an attached elsewhere session.
- Use the Android UI MCP/ADB workflow only on intentional CRC screens and avoid dumping profile screens with real host/user/path values.
- If validation fails, capture only these generic facts:
  - command tested: `/status`, normal prompt, Ctrl-C, `pwd`, or tmux pane path.
  - behavior class: visible output, hidden/stale output, corrupted input, frozen interrupt, wrong path.
  - whether Termux on the same session works.
  - whether CRC was attached to a clean new tmux session or an existing session.

## Verification Log

2026-05-20 Phase 1-5 terminal-interaction continuation:

- Re-read required source-of-truth docs in order, with `docs/bug.md` and `docs/development1.md` first.
- Inspected terminal UI/input, terminal buffer/render, terminal text/key/geometry, SSH session/output decode, tmux command generation, and focused tests.
- Current blocker hypothesis narrowed:
  - input reaches the SSH send path
  - previous IME duplication/prepend bugs are covered by focused tests
  - output query replies/redraw handling are covered by existing terminal-buffer tests
  - remaining likely code issue was Enter being sent as LF (`\n`) from the soft-keyboard path while Codex/raw TUI input expects CR (`\r`)
- Patched terminal Enter handling:
  - `TerminalControlKey.Enter` now emits CR
  - IME newline text is split/normalized so soft-keyboard Enter sends CR
- Added focused test coverage for `/status` plus newline normalization to terminal Enter/CR.
- Focused blocker tests passed:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest --tests com.example.crc.app.TerminalKeyboardEditTest --tests com.example.crc.app.TerminalHardwareKeysTest --tests com.example.crc.core.TerminalScreenBufferTest --tests com.example.crc.core.SshOutputDecoderTest --tests com.example.crc.core.TmuxCommandsTest
```

- Full required Gradle verification passed:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug
```

- Safe MCP/ADB checks:
  - `codex mcp list`: no MCP servers configured in this Codex CLI environment
  - `codex mcp get android-uiautomator`: not found in this Codex CLI environment
  - `u2mcp --version`: `u2mcp 0.3.3`
  - `u2mcp tools`: tool list loaded successfully
  - documented ADB wrapper listed one connected device in `device` state
  - rebuilt debug APK installed
  - CRC launched
  - CRC process running
  - public device metrics checked: `1080x2400`, density `480`
- Private live proof still required for saved profile/session:
  - `attach` returns to the same live tmux pane when the session still exists
  - previous chat continuity only when Codex remains running inside that pane
  - `/status` visibly responds in CRC
  - normal prompt visibly responds
  - Ctrl-C interrupts
  - `tmux display-message -p '#S #{pane_current_path}'` and `pwd` match expected project path for clean `new`

2026-05-20 session-continuity doc clarification:

- Confirmed current implementation can only rejoin live tmux sessions:
  - `attach` / `force` attach an existing tmux session by name.
  - `new` creates or attaches the named session with `tmux new-session -A`.
  - previous Codex/Claude chat is visible only if the original process is still alive in that tmux pane.
- Confirmed not implemented:
  - restoring a killed tmux session.
  - restoring a Codex chat after Codex exits.
  - browsing or resuming Codex history/session storage from Android.
- Updated docs to keep this boundary explicit.

2026-05-20 first-Enter/key-row continuation:

- User retested on device and confirmed:
  - normal prompt typing improved after the Enter/CR fix.
  - first Enter could still create repeated blank prompts.
  - external terminal key row appeared offset above the Android keyboard.
- Implemented directly related fixes:
  - collapse consecutive IME newline characters into one terminal Enter.
  - debounce repeated Enter-only IME events in a short burst.
  - debounce terminal geometry updates before resizing the SSH PTY, avoiding prompt redraw churn during keyboard animation.
  - move IME inset handling off the whole terminal column and onto the bottom terminal key row.
  - avoid adding navigation-bar padding while the IME is visible, reducing key-row offset from Gboard.
- Focused input test passed:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest --tests com.example.crc.app.TerminalKeyboardEditTest
```

- Full required Gradle verification passed:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug
```

- After the final navigation/IME inset refinement, rerunning Gradle was blocked in this Codex environment:
  - sandboxed `cmd.exe` failed with WSL vsock error
  - escalation was rejected by the usage limit
  - exact command to run next: `cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug`

- Safe ADB verification:
  - rebuilt APK installed successfully.
  - CRC launched.
  - CRC process running.
  - public device metrics checked: `1080x2400`, density `480`.
- Still requires private visual validation on the live terminal:
  - first Enter creates exactly one new prompt.
  - external terminal key row sits directly above the keyboard with no distracting gap.
  - `/status`, normal prompt output, Ctrl-C, and tmux path checks still pass.

2026-05-17 real-device coordinator check:

- Helper agent reviewed required docs and confirmed both active bug fixes are already present in code.
- Build verification passed again:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug
```

- Connected Android device detected through the documented ADB wrapper:

```text
adb-RF8RC077BDJ-sfowwi._adb-tls-connect._tcp    device
```

- Installed debug APK successfully with `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
- Launched `com.example.crc/.MainActivity` on device.
- Default device metrics checked: `1080x2400`, density `480`, font scale `1.0`.
- Bottom navigation hierarchy on device showed `Profiles`, `Connect`, `Terminal`, `Help`, and `Settings` as one-line text nodes with stable bottom-nav bounds.
- Repeated bottom navigation hierarchy check at font scale `1.30` and density `540`; labels remained one-line text nodes with stable bottom-nav bounds.
- Device font scale and density were restored to original values after stress-check.

2026-05-17 code/build check:

- Code updated for both active bugs.
- Unit tests updated for tmux command generation.
- Build verification passed:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug
```

2026-05-18 Phase 1/2 reviewed validation:

- Added terminal scroll-region handling in `TerminalScreenBuffer` for `CSI <top>;<bottom> r`, including scroll-up/down, insert/delete line, reverse-index, newline, and origin-mode row addressing.
- Hardened scroll-region edge cases:
  - `CSI L` / `CSI M` no-op safely when the cursor is outside active scroll margins.
  - `ESC M` reverse-index clamps above the active scroll region instead of allowing negative rows.
- Added focused unit coverage for tmux-style fixed header/footer/status lines and outside-region IL/DL/RI/newline cases.
- Focused terminal test passed:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest --tests com.example.crc.core.TerminalScreenBufferTest
```

- Full required Gradle verification passed:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug
```

- ADB/MCP availability checked:
  - `android-uiautomator` MCP is listed and enabled in `codex mcp list`.
  - `u2mcp --version` reports `u2mcp 0.3.3`.
  - Android UI MCP callable tools were not exposed in this Codex session, so validation used safe ADB-only checks.
- Connected Android device detected through documented ADB wrapper:

```text
adb-RF8RC077BDJ-sfowwi._adb-tls-connect._tcp    device
```

- Installed debug APK successfully:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

- Launched `com.example.crc/.MainActivity` on device.
- Safe device checks completed without screenshots or UI hierarchy dumps on private profile screens:
  - CRC process running.
  - Device metrics: `1080x2400`, density `480`.
- Live SSH/tmux/Codex validation remains blocked because it requires the user's private profile, host, SSH key/passphrase, Tailscale environment, and live tmux/Codex session.

2026-05-18 Phase 3A/3B continuation:

- Re-read required source-of-truth docs in order.
- Inspected terminal, SSH, tmux, reconnect, and control-key paths for the active blocker.
- Confirmed `git status --short` is still blocked by unusable `.git` metadata in WSL.
- MCP/ADB workflow checked:
  - `codex mcp list` shows `android-uiautomator` enabled.
  - `codex mcp get android-uiautomator` shows `u2mcp stdio` with configured PATH.
  - `u2mcp --version` reports `u2mcp 0.3.3`.
  - `u2mcp tools` lists Android UI MCP capabilities.
  - Android UI MCP tools are not callable from this Codex session, so validation used documented ADB wrapper commands only.
- Connected Android device detected through documented ADB wrapper:

```text
adb-RF8RC077BDJ-sfowwi._adb-tls-connect._tcp    device
```

- Rebuilt and installed the debug APK after blocker-path hardening.
- Launched `com.example.crc/.MainActivity` on device.
- Safe device checks completed without screenshots, hierarchy dumps, logcat dumps, or profile inspection:
  - CRC process running.
  - Device metrics: `1080x2400`, density `480`.
- Added direct blocker hardening:
  - `TerminalScreenBuffer` buffers split ESC/CSI/OSC sequences across `consume` calls.
  - `JschSessionManager` now decodes SSH output through `SshOutputDecoder`, preserving split UTF-8 multibyte output across reads.
  - Added focused tests for split terminal control sequences and split UTF-8 box drawing.
- Focused terminal buffer test passed:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest --tests com.example.crc.core.TerminalScreenBufferTest
```

- Focused SSH output decoder test passed:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest --tests com.example.crc.core.SshOutputDecoderTest
```

- Full required Gradle verification passed:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug
```

- Live SSH/tmux/Codex validation remains blocked because it requires private operator input and environment:
  - saved private profile or safe test profile
  - private host/MagicDNS or Tailscale IP
  - SSH private key/passphrase
  - active Tailscale connection
  - Ubuntu tmux/Codex session

Manual resume steps:

1. On the phone, open Tailscale and confirm Ubuntu is connected.
2. Open CRC and connect to the saved Ubuntu profile.
3. Trust host fingerprint only after verifying on Ubuntu.
4. From a clean tmux state, type the tmux attach/create command directly in Terminal if needed.
5. In the CRC terminal, run `/status`.
6. In the CRC terminal, send a normal prompt such as `generate pictures`.
7. In the CRC terminal, tap `CTRL`, then type `c` to send Ctrl-C.
8. Verify project path from the attached session:

```bash
tmux display-message -p '#S #{pane_current_path}'
pwd
```

Expected result:

- `/status` response appears in the active viewport.
- Normal Codex response appears below the prompt instead of behind stale header/art.
- Ctrl-C visibly interrupts Codex like Termux for the same session.
- `tmux display-message` and `pwd` show the expected directory for a clean session.

Still pending:

- Live SSH/Tailscale/tmux validation that typed tmux commands land in the expected directory on Ubuntu.
- Avoid UI hierarchy dumps on the profile screen when real host/user/path values are saved.

2026-05-18 Phase 4A/4B/4C/4D blocker continuation:

- Inspected terminal buffer, SSH decoder/session manager, terminal input/control-key path, tmux command path, and focused tests.
- Added blocker-adjacent hardening:
  - `TerminalScreenBuffer` now clears local scrollback only for `CSI 3 J`; visible screen contents and cursor are preserved.
  - `TerminalScreenBuffer` now handles DEC soft reset `CSI ! p` to reset scroll margins/origin/style/wrap state.
- Added focused unit coverage for clear-scrollback and soft-reset scroll-region recovery.
- Focused terminal buffer test passed:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest --tests com.example.crc.core.TerminalScreenBufferTest
```

- Full required Gradle verification passed:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug
```

- Status: blocker reduced by local terminal hardening, still blocked on private live SSH/Tailscale/tmux/Codex operator validation.

2026-05-18 Phase 5A/5B/5C/5D blocker continuation:

- Re-read required source-of-truth docs and audited the terminal/SSH/tmux blocker path.
- Confirmed the coordinator's Ctrl-latch concern was real:
  - soft-keyboard typed text used the `CTRL` latch.
  - hardware `C`/`B` key events fell through `onPreviewKeyEvent` and could fail to send Ctrl-C/Ctrl-B.
- Patched `TerminalScreen` so latched `CTRL` plus hardware `C` sends Ctrl-C, and latched `CTRL` plus hardware `B` sends Ctrl-B.
- No renderer, SSH decoder, or tmux command changes were needed in this pass.
- Full required Gradle verification passed after rerunning through approved WSL interop escalation:

```bash
cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug
```

- Status: still blocked on private live SSH/Tailscale/tmux/Codex operator validation.
- Exact next manual comparison:
  1. In CRC, type any needed tmux attach/create command in the terminal.
  2. Run `/status` and compare active viewport behavior against Termux on the same session.
  3. Send a normal prompt and compare whether new output appears below the prompt instead of behind stale header/art.
  4. Tap `CTRL`, type `c`, and compare visible interrupt behavior against Termux.
  5. If hardware keyboard is available, repeat `CTRL` plus hardware `c`.
  6. From shell after interrupt, compare `tmux display-message -p '#S #{pane_current_path}'` and `pwd` with the expected directory.

Recommended next fix path:

1. Do the private operator validation above before more feature work.
2. If `/status` is still missing but Termux works, capture the generic failure class and continue terminal-emulator work only:
   - alternate-screen enter/exit behavior.
   - cursor save/restore variants.
   - erase/display and line-clear variants.
   - scroll-region and viewport follow behavior.
3. If Ctrl-C still fails, isolate whether the key sequence is sent:
   - soft keyboard `CTRL` then `c`.
   - hardware keyboard `CTRL` then `c`, if available.
   - Termux Ctrl-C on the same tmux/Codex session.
4. If project path is wrong only for existing sessions, treat it as expected tmux limitation unless a future confirmed reset-session action is added.
5. Do not implement onboarding, font size, copy/paste, or one-button attach until this gate is verified or explicitly blocked with evidence.

## Deferred / Not Current Bug Focus

- Full terminal emulator correctness.
- Copy/paste UX.
- Font size setting.
- One-button auto-connect-and-attach flow.
- Session reset/destructive tmux recovery action.
