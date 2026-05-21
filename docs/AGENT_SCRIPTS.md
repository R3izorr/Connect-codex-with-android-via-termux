# Agent Scripts Notes

Source:
- https://github.com/steipete/agent-scripts

## What It Is

`steipete/agent-scripts` is a personal shared toolkit for agent-assisted development. It contains:

- `AGENTS.MD`: shared Codex/Claude-style work rules.
- `skills/`: reusable agent workflows with `SKILL.md` front matter.
- `scripts/`: small helper scripts such as `committer`, `validate-skills`, `docs-list.ts`, and `browser-tools.ts`.
- `hooks/`: local guardrails, including skill validation hooks.
- `tools.md`: machine-specific tool notes for Peter Steinberger's workstations.

The repo is designed as a canonical mirror for reusable guardrails across that author's projects. It is not an Android library, Compose toolkit, CRC dependency, or product feature.

## What CRC Should Use

Useful patterns for this repo:

- Keep project-specific agent instructions in `AGENTS.md`.
- Keep source-of-truth docs in `docs/`.
- Prefer small portable helper scripts over broad frameworks.
- Validate reusable skill-like files if CRC adds them later.
- Use a docs-list style helper only if docs gain machine-readable front matter.

Useful optional helpers:

- `scripts/docs-list.ts`: only useful after CRC docs adopt `summary` and `read_when` front matter.
- `scripts/validate-skills`: only useful if CRC adds `.agents/skills/*/SKILL.md`.
- `scripts/committer`: optional commit helper, but unnecessary while this checkout has unusable `.git` metadata in WSL.
- `scripts/browser-tools.ts`: not useful for this Android-only repo unless future work needs Chrome automation.

## What CRC Should Not Import

- Do not copy `AGENTS.MD` from that repo wholesale.
- Do not point CRC to `~/Projects/agent-scripts/AGENTS.MD`; that path is user-machine-specific.
- Do not copy `tools.md`; it references personal tools and credentials.
- Do not add browser automation, social-media tools, or unrelated skills to CRC.
- Do not add hooks that block Android work unless they are audited and documented here.

## How To Use Safely

If a helper is needed later:

1. Read the helper source in `steipete/agent-scripts`.
2. Confirm it has no personal paths, credentials, network calls, or repo-specific assumptions.
3. Copy the single helper into a CRC-owned location such as `scripts/`.
4. Add a short README note explaining its purpose and command.
5. Wire it into Gradle, npm, or git hooks only after it works locally and does not conflict with Android builds.

Current CRC integration:

- Added local `AGENTS.md` with CRC-specific rules.
- Added this note as the import policy.
- Added a first-party local helper at `scripts/codegraph-mcp/server.py` for repo-scoped MCP code navigation.
- No third-party scripts have been copied into the repo.
