# Instructions

This guide uses placeholders so it can be published safely.

Replace these values with your own local setup:

| Placeholder | Meaning |
| --- | --- |
| `<ubuntu-user>` | Your Ubuntu username. |
| `<ubuntu-tailscale-ip>` | Your Ubuntu computer's Tailscale IPv4 address. |
| `<ssh-alias>` | A short SSH shortcut name, such as `ubuntu-ai`. |
| `<project-path>` | The project folder on Ubuntu. |
| `<tmux-session>` | The tmux session name you want to use. |

## 1. Prepare Ubuntu

Run on Ubuntu:

```bash
sudo apt update
sudo apt install -y openssh-server tmux git curl
```

Check the tools:

```bash
ssh -V
tmux -V
git --version
curl --version
```

## 2. Enable SSH On Ubuntu

```bash
sudo systemctl enable --now ssh
sudo systemctl status ssh
```

Look for `active (running)`.

Do not expose SSH to the public internet. Use Tailscale instead of router port forwarding.

## 3. Set Up Tailscale

Install Tailscale on Ubuntu and Android, sign in to the same tailnet, then run on Ubuntu:

```bash
sudo tailscale up
tailscale status
tailscale ip -4
```

Use the Tailscale IP as `<ubuntu-tailscale-ip>`.

## 4. Set Up Termux On Android

In Termux:

```bash
pkg update
pkg upgrade
pkg install openssh tmux nano git
```

## 5. Create An SSH Key In Termux

```bash
ssh-keygen -t ed25519 -C "android-termux"
```

Use a passphrase when prompted.

Copy the public key to Ubuntu:

```bash
ssh-copy-id <ubuntu-user>@<ubuntu-tailscale-ip>
```

If `ssh-copy-id` is unavailable, print the public key:

```bash
cat ~/.ssh/id_ed25519.pub
```

Then add that public key to this file on Ubuntu:

```text
~/.ssh/authorized_keys
```

Set safe permissions on Ubuntu:

```bash
mkdir -p ~/.ssh
chmod 700 ~/.ssh
chmod 600 ~/.ssh/authorized_keys
```

## 6. Create An SSH Shortcut

In Termux:

```bash
mkdir -p ~/.ssh
nano ~/.ssh/config
```

Add:

```sshconfig
Host <ssh-alias>
  HostName <ubuntu-tailscale-ip>
  User <ubuntu-user>
  Port 22
  IdentityFile ~/.ssh/id_ed25519
  ServerAliveInterval 30
  ServerAliveCountMax 3
```

Save the file, then run:

```bash
chmod 600 ~/.ssh/config
ssh <ssh-alias>
```

## 7. Install Codex CLI On Ubuntu

Run on Ubuntu:

```bash
npm install -g @openai/codex
codex --version
```

If global npm permissions fail, use a user-local npm prefix:

```bash
mkdir -p ~/.npm-global
npm config set prefix ~/.npm-global
echo 'export PATH="$HOME/.npm-global/bin:$PATH"' >> ~/.bashrc
source ~/.bashrc
npm install -g @openai/codex
codex --version
```

## 8. Log In With ChatGPT

Keep API billing variables unset for subscription mode:

```bash
unset OPENAI_API_KEY
printenv OPENAI_API_KEY
```

`printenv OPENAI_API_KEY` should print nothing.

Run this once directly on Ubuntu with a real desktop browser:

```bash
codex login
```

Choose the ChatGPT sign-in option and finish the browser login.

## 9. Daily Workflow

From Android Termux:

```bash
ssh <ssh-alias>
```

On Ubuntu, attach to your tmux session:

```bash
tmux attach -t <tmux-session>
```

If the session does not exist:

```bash
tmux new -s <tmux-session>
cd <project-path>
codex
```

If tmux says the session is already attached:

```bash
tmux attach -d -t <tmux-session>
```

## 10. Detach And Reattach

To detach while keeping Codex running:

```text
Ctrl-b
d
```

Later, reconnect:

```bash
ssh <ssh-alias>
tmux attach -t <tmux-session>
```

## 11. Quit Codex

Inside Codex:

```text
/quit
```

Or press:

```text
Ctrl-c
```

## 12. Security Checklist

- Keep SSH behind Tailscale.
- Use SSH keys with a passphrase.
- Keep Android locked and encrypted.
- Keep `~/.codex/auth.json` private.
- Never commit auth files, tokens, API keys, or SSH private keys.
- Keep `OPENAI_API_KEY` unset for ChatGPT subscription mode.
- Avoid Codex bypass or auto-approval modes unless you fully understand them.

## Troubleshooting

Check Tailscale:

```bash
tailscale status
tailscale ip -4
```

Check SSH on Ubuntu:

```bash
sudo systemctl status ssh
```

Debug SSH from Termux:

```bash
ssh -v <ssh-alias>
```

List tmux sessions:

```bash
tmux ls
```

Reattach and disconnect any other attached client:

```bash
tmux attach -d -t <tmux-session>
```

