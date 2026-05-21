# Local Code Graph MCP

CRC is small enough that a local helper beats a hosted code-intelligence stack.

This repo now includes a first-party MCP server at:

- `scripts/codegraph-mcp/server.py`

It is the recommended code-graph option for CRC today.

## Why this option won

- Works on the current local folder.
- No remote hosting, token, or indexing service required.
- Avoids the Android support gap in `scip-java` auto-indexing.
- Useful to Codex and other MCP-aware tools immediately.
- Cheap to maintain for a repo of this size.

This is intentionally not a full semantic compiler graph. It is a practical local navigation layer for:

- symbol lookup
- likely callers
- references
- importers
- change impact scans

## Repo fit

Current CRC source footprint is small enough for full local rescans:

- single `app` module
- Kotlin + Compose app
- around 2.4k lines under `app/src/main/java`

For that size, rebuild-on-demand is simpler than a complex persistent index service.

## Server behavior

The server indexes:

- `*.kt`
- `*.kts`
- `*.java`

It skips common generated or local-tool directories:

- `.git`
- `.gradle`
- `.idea`
- `.kotlin`
- `.codegraph`
- `build`
- `captures`
- `.externalNativeBuild`
- `.cxx`

It writes a cache file to:

- `.codegraph/index.json`

The cache is rebuilt when indexed files are added, removed, or changed.

## Exposed MCP tools

### `index_repo`

Refresh the local index.

Arguments:

- `force` optional boolean

### `repo_stats`

Show:

- indexed file count
- symbol count
- largest source files

Arguments:

- `limit` optional integer

### `find_symbol`

Find declarations by symbol substring.

Arguments:

- `query` required string
- `kind` optional string
- `limit` optional integer

### `symbol_details`

Show declaration, imports, and likely call sites for one symbol.

Arguments:

- `symbol` required string
- `path` optional string for disambiguation

### `find_references`

Find textual references for a symbol across indexed source files.

Arguments:

- `symbol` required string
- `include_declarations` optional boolean
- `limit` optional integer

### `find_callers`

Find likely call sites using `name(` heuristics.

Arguments:

- `symbol` required string
- `limit` optional integer

### `find_importers`

Find files importing a package or symbol path.

Arguments:

- `import_path` required string
- `limit` optional integer

### `impact_report`

Return a compact refactor-impact summary for a symbol.

Arguments:

- `symbol` required string

## What this gives Codex

Before:

- broad `rg`
- many file reads
- higher token waste

After:

- targeted symbol search
- direct caller/reference lookup
- faster impact scans before edits
- smaller context pulls

## Setup

Run directly:

```bash
python3 scripts/codegraph-mcp/server.py
```

Use that command as the stdio MCP server entrypoint in your MCP-aware client.

Recommended repo-root working directory:

```text
/mnt/c/Users/az100/AndroidStudioProjects/CRC
```

## Codex setup

Codex MCP config uses `config.toml`, not `.mcp.json`.

Official config locations:

- user-level: `~/.codex/config.toml`
- project-level: `.codex/config.toml` for trusted projects

On this machine, the installed Codex CLI is the snap build and the live config file used by `codex mcp list` is:

- `/home/kuri/snap/codex/34/config.toml`

The repo-local `.codex/` directory inside CRC is read-only in this environment, so project-local config could not be written here. The working server registration was added to the live snap config instead.

Example config block:

```toml
[mcp_servers.crc-codegraph]
command = "/home/kuri/.venvs/remenissions/bin/python3"
args = ["/mnt/c/Users/az100/AndroidStudioProjects/CRC/scripts/codegraph-mcp/server.py"]
cwd = "/mnt/c/Users/az100/AndroidStudioProjects/CRC"
startup_timeout_sec = 15
tool_timeout_sec = 60
required = false
```

Verify registration:

```bash
codex mcp list
```

Expected result includes a row like:

```text
crc-codegraph  ...  enabled
```

If `codex mcp list` says `No MCP servers configured yet`, the Codex CLI is reading a different config root than expected. On WSL or snap installs, check the active Codex home before editing docs or config by assumption.

## Suggested workflow

For code understanding:

1. `repo_stats`
2. `find_symbol`
3. `symbol_details`
4. `find_callers` or `find_references`
5. `impact_report` before refactor

For CRC specifically:

- UI flow tracing: `find_symbol` on screen composables, then `find_callers`
- SSH/tmux tracing: `impact_report` on `JschSessionManager`, `TmuxCommands`, terminal helpers
- profile/storage tracing: `find_importers` on model and storage packages

## Limits

This helper is heuristic.

Known weak spots:

- overloaded functions
- extension functions with same short name
- multiline declarations with unusual formatting
- semantic type resolution
- external library symbols

When precision matters most, use Android Studio indexing as the human-side source of truth.

## Future upgrades

Only add complexity if CRC grows materially.

Next useful upgrades:

1. XML/resource indexing
2. better Kotlin declaration parsing
3. package-level dependency graph
4. optional SQLite cache
5. optional Android Studio / LSP bridge if a stable local API becomes available
