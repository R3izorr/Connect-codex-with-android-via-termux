# everything-claude-code for CRC

Purpose: capture the useful workflow patterns from `affaan-m/everything-claude-code` without importing the whole system into this Android project.

Source:
- https://github.com/affaan-m/everything-claude-code

Related agent-tooling reference:
- https://github.com/steipete/agent-scripts
- See `docs/AGENT_SCRIPTS.md` for CRC's import policy.

## Usefulness

This repo is useful for process, not as the visual design source for the APK.

Good parts to copy into CRC:
- persistent project instructions
- reusable workflow rules
- source-of-truth files for design and implementation
- cross-session consistency habits
- preference for shared components over one-off edits
- small audited helper scripts when they clearly fit CRC

Do not treat it as an Android UI kit or Compose design system.

## Recommended CRC adaptation

For this repo, keep the adaptation small:

1. Use `docs/DESIGN.md` as the visual source of truth.
2. Keep project instructions in `AGENTS.md` telling future agents to read source-of-truth docs before work.
3. Refactor app theme and shared components so the design survives across sessions.
4. Keep per-project notes in version-controlled markdown instead of relying on session memory.

## Working rules to carry forward

- Read `docs/DESIGN.md` before editing UI.
- Prefer token and theme changes over inline styling.
- Prefer shared components over repeated screen-local Compose code.
- When changing visual design, update the design contract first or at the same time.
- Keep implementation notes in-repo so the next session starts with context.

## What not to import blindly

- large plugin bundles
- broad harness rules unrelated to Kotlin/Android
- hooks and automation not needed by this repo
- instructions that conflict with this project's local `AGENTS.md`
- personal pointer rules, machine-local paths, or tool lists from `steipete/agent-scripts`

## Suggested AGENTS.md addition

Add a short section like this to the project instructions:

```md
For UI work in this repo:
- Read `docs/DESIGN.md` first.
- Treat its tokens and component rules as canonical.
- Update shared theme/components before adding one-off styles.
- Keep terminal UI visually distinct from standard settings/forms UI.
```

## Implementation Status

Completed foundation work:

- add local `AGENTS.md` with CRC-specific agent rules
- add `docs/AGENT_SCRIPTS.md` documenting safe use of `steipete/agent-scripts`
- replace default theme colors in `app/src/main/java/com/example/crc/ui/theme/Color.kt`
- replace starter typography in `app/src/main/java/com/example/crc/ui/theme/Type.kt`
- disable or gate dynamic color in `app/src/main/java/com/example/crc/ui/theme/Theme.kt`
- split `app/src/main/java/com/example/crc/app/CodexRemoteApp.kt` into focused screen files
- extract initial reusable CRC card, field, banner, and terminal key components

Remaining next implementation targets:

- keep growing reusable CRC components where new workflows justify it
- keep docs updated when implementation status changes
