# CRC Local Code Graph MCP

Local MCP server for CRC code navigation.

Purpose:

- keep code-intelligence local to this repo
- avoid remote Sourcegraph setup for a small Android project
- give MCP-aware agents fast symbol, reference, caller, and impact lookups

Current scope:

- Kotlin, Gradle Kotlin DSL, and Java source files
- heuristic indexing from repo files
- no external dependencies beyond Python 3

Current limits:

- not compiler-accurate
- call graph is heuristic, based on `name(`
- overloaded symbols are only partially disambiguated
- XML resources and Compose preview wiring are not indexed yet

## Files

- `server.py`: stdio MCP server
- cache output: `.codegraph/index.json`

## Tools

- `index_repo`
- `repo_stats`
- `find_symbol`
- `symbol_details`
- `find_references`
- `find_callers`
- `find_importers`
- `impact_report`

## Run

```bash
python3 scripts/codegraph-mcp/server.py
```

The server speaks stdio MCP framing with `Content-Length` headers.

## Suggested client wiring

Use this command as the MCP server entrypoint:

```bash
python3 /mnt/c/Users/az100/AndroidStudioProjects/CRC/scripts/codegraph-mcp/server.py
```

If your MCP client supports project-local config, point it at that command with `cwd` set to the repo root.

### Codex

Codex uses `config.toml` for MCP servers.

Example:

```toml
[mcp_servers.crc-codegraph]
command = "/home/kuri/.venvs/remenissions/bin/python3"
args = ["/mnt/c/Users/az100/AndroidStudioProjects/CRC/scripts/codegraph-mcp/server.py"]
cwd = "/mnt/c/Users/az100/AndroidStudioProjects/CRC"
startup_timeout_sec = 15
tool_timeout_sec = 60
required = false
```

Common config locations:

- `~/.codex/config.toml`
- `.codex/config.toml` for trusted projects

On this machine, the live Codex CLI was the snap build and used:

- `/home/kuri/snap/codex/34/config.toml`

Verify:

```bash
codex mcp list
```

## When to use

Good fit:

- trace where a CRC symbol is declared and used
- estimate impact before refactor
- find likely callers for tmux, SSH, terminal, or Compose flows
- keep Codex file reads narrower

Bad fit:

- compiler-exact Android/Kotlin semantic analysis
- generated code relationships
- cross-repo navigation
- dependency source navigation inside external libraries
