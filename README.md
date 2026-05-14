# Android Codex Remote Guide

This project documents a simple remote workflow for using Codex CLI from an Android device while keeping all code, tools, and command execution on an Ubuntu computer.

Android is only the remote controller. Ubuntu is the development machine.

```text
Android
  -> Termux
  -> Tailscale private network
  -> SSH into Ubuntu
  -> tmux persistent session
  -> Codex CLI
```

## What This Setup Does

This setup lets you:

- Open Termux on Android.
- Connect privately to your Ubuntu computer through Tailscale.
- Use SSH to control the Ubuntu terminal.
- Start or reattach to a tmux session.
- Run Codex CLI on Ubuntu.
- Disconnect Android without killing the Codex session.

## What Runs Where

| Device | Responsibility |
| --- | --- |
| Android | Runs Termux and Tailscale. Acts as the keyboard and screen. |
| Ubuntu | Stores the project, runs Codex CLI, executes commands, edits files, and handles Git. |
| Tailscale | Provides private network access between Android and Ubuntu. |
| SSH | Opens a secure shell from Android to Ubuntu. |
| tmux | Keeps the Codex session alive across disconnects. |

## Codex Login

Use ChatGPT subscription login for Codex CLI.

Do the first login once on Ubuntu with a real desktop browser:

```bash
codex login
```

After that, Android can control Codex over SSH because Codex is already authenticated on Ubuntu.

Keep `OPENAI_API_KEY` unset unless you explicitly want API billing:

```bash
unset OPENAI_API_KEY
```

Do not commit API keys, SSH private keys, Codex auth files, or tokens.

## Files

- `README.md`: project overview.
- `INSTRUCTIONS.md`: step-by-step setup and daily use.
- `android-codex-remote-guide.html`: browser-friendly version of the guide.

