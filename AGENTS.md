# CRC Agent Instructions

Read first, in order:

1. `docs/DEVELOPMENT_PLAN.md`
2. `docs/PRODUCTION.md`
3. `docs/DESIGN.md`
4. `docs/EVERYTHING_CLAUDE_CODE.md`

## Product Boundary

- Android is only the remote controller.
- Ubuntu owns project files, tmux, CLI runtime, auth, and secrets.
- Preserve Tailscale app, SSH over tailnet, host trust flow, interactive PTY terminal, and tmux attach/create/reattach flow.
- Reattach means rejoin an existing live tmux process. Do not claim CRC can restore killed tmux sessions or exited Codex/Claude chats unless that feature is explicitly implemented.
- Do not add local AI runtime, cloud sync, public SSH setup, multi-host automation, auth-file copying, or secret collection.

## Work Style

- Keep changes inside the current MVP and production roadmap.
- Prefer finishing incomplete MVP / production-ready foundation work before adding features.
- Update tests when behavior changes.
- Verify with `cmd.exe /c gradlew.bat testDebugUnitTest assembleDebug` when code changes affect build/runtime behavior.
- If only docs change, no Gradle run is required.

## UI Rules

- Read `docs/DESIGN.md` before UI work.
- Treat its tokens and component rules as canonical.
- Prefer shared theme/components over one-off styling.
- Keep terminal UI visually distinct from standard form/settings UI.
- Do not introduce starter purple, random accent colors, or uncontrolled dynamic color.

## External Agent Tooling

- `steipete/agent-scripts` is useful as a reference for portable agent workflows, skills, hooks, and docs-list helpers.
- Do not import its personal `AGENTS.MD`, `tools.md`, or machine-specific rules into CRC.
- If adopting any helper script, copy only the minimal audited file, document it in `docs/AGENT_SCRIPTS.md`, and keep CRC product boundaries above it.
