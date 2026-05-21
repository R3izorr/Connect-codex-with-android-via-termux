#!/usr/bin/env python3
import json
import os
import re
import sys
from dataclasses import asdict, dataclass
from pathlib import Path
from typing import Any


ROOT = Path(__file__).resolve().parents[2]
CACHE_DIR = ROOT / ".codegraph"
CACHE_FILE = CACHE_DIR / "index.json"
SOURCE_SUFFIXES = {".kt", ".kts", ".java"}
SKIP_DIRS = {
    ".git",
    ".gradle",
    ".idea",
    ".kotlin",
    ".codegraph",
    "build",
    "captures",
    ".externalNativeBuild",
    ".cxx",
}
KEYWORDS = {
    "if",
    "for",
    "while",
    "when",
    "return",
    "throw",
    "catch",
    "super",
    "this",
    "else",
    "try",
    "fun",
    "class",
    "interface",
    "object",
    "enum",
    "annotation",
}
DECLARATION_PATTERNS = [
    ("class", re.compile(r"\b(?:data\s+|sealed\s+|enum\s+|annotation\s+)?class\s+([A-Za-z_][A-Za-z0-9_]*)")),
    ("interface", re.compile(r"\binterface\s+([A-Za-z_][A-Za-z0-9_]*)")),
    ("object", re.compile(r"\bobject\s+([A-Za-z_][A-Za-z0-9_]*)")),
    ("function", re.compile(r"\bfun\s+(?:<[^>]+>\s*)?([A-Za-z_][A-Za-z0-9_]*)\s*\(")),
    ("property", re.compile(r"\b(?:val|var)\s+([A-Za-z_][A-Za-z0-9_]*)\b")),
    ("typealias", re.compile(r"\btypealias\s+([A-Za-z_][A-Za-z0-9_]*)\b")),
]
CALL_PATTERN = re.compile(r"\b([A-Za-z_][A-Za-z0-9_]*)\s*\(")
PACKAGE_PATTERN = re.compile(r"^\s*package\s+([A-Za-z0-9_\.]+)", re.MULTILINE)
IMPORT_PATTERN = re.compile(r"^\s*import\s+([A-Za-z0-9_\.\*]+)", re.MULTILINE)


@dataclass
class Symbol:
    name: str
    kind: str
    path: str
    line: int
    package: str
    signature: str


def list_source_files() -> list[Path]:
    files: list[Path] = []
    for dirpath, dirnames, filenames in os.walk(ROOT, topdown=True):
        dirnames[:] = [dirname for dirname in dirnames if dirname not in SKIP_DIRS]
        base = Path(dirpath)
        for filename in filenames:
            path = base / filename
            if path.suffix not in SOURCE_SUFFIXES:
                continue
            files.append(path)
    return sorted(files)


def safe_read_text(path: Path) -> str:
    try:
        return path.read_text(encoding="utf-8")
    except UnicodeDecodeError:
        return path.read_text(encoding="utf-8", errors="replace")


def line_signature(line: str) -> str:
    return re.sub(r"\s+", " ", line.strip())


def collect_symbols(rel_path: str, package_name: str, lines: list[str]) -> list[Symbol]:
    symbols: list[Symbol] = []
    for line_no, line in enumerate(lines, start=1):
        for kind, pattern in DECLARATION_PATTERNS:
            for match in pattern.finditer(line):
                symbols.append(
                    Symbol(
                        name=match.group(1),
                        kind=kind,
                        path=rel_path,
                        line=line_no,
                        package=package_name,
                        signature=line_signature(line),
                    )
                )
    return symbols


def collect_calls(lines: list[str]) -> list[dict[str, Any]]:
    calls: list[dict[str, Any]] = []
    for line_no, line in enumerate(lines, start=1):
        stripped = line.strip()
        if stripped.startswith("//"):
            continue
        names = []
        for match in CALL_PATTERN.finditer(line):
            name = match.group(1)
            if name in KEYWORDS:
                continue
            names.append(name)
        if names:
            calls.append({"line": line_no, "text": line_signature(line), "names": sorted(set(names))})
    return calls


def build_index() -> dict[str, Any]:
    files = list_source_files()
    file_entries: dict[str, Any] = {}
    symbols: list[dict[str, Any]] = []
    file_stats: list[dict[str, Any]] = []
    for path in files:
        rel_path = path.relative_to(ROOT).as_posix()
        text = safe_read_text(path)
        lines = text.splitlines()
        package_match = PACKAGE_PATTERN.search(text)
        package_name = package_match.group(1) if package_match else ""
        imports = IMPORT_PATTERN.findall(text)
        file_symbols = [asdict(symbol) for symbol in collect_symbols(rel_path, package_name, lines)]
        calls = collect_calls(lines)
        file_entries[rel_path] = {
            "package": package_name,
            "imports": imports,
            "symbols": file_symbols,
            "calls": calls,
            "lines": len(lines),
            "mtime_ns": path.stat().st_mtime_ns,
        }
        symbols.extend(file_symbols)
        file_stats.append({"path": rel_path, "lines": len(lines), "symbols": len(file_symbols), "imports": len(imports)})
    index = {
        "root": str(ROOT),
        "version": 1,
        "files": file_entries,
        "symbols": symbols,
        "stats": {
            "file_count": len(file_entries),
            "symbol_count": len(symbols),
            "source_suffixes": sorted(SOURCE_SUFFIXES),
        },
        "file_stats": file_stats,
    }
    CACHE_DIR.mkdir(parents=True, exist_ok=True)
    CACHE_FILE.write_text(json.dumps(index, indent=2), encoding="utf-8")
    return index


def load_cached_index() -> dict[str, Any] | None:
    if not CACHE_FILE.exists():
        return None
    try:
        return json.loads(CACHE_FILE.read_text(encoding="utf-8"))
    except json.JSONDecodeError:
        return None


def index_is_stale(index: dict[str, Any]) -> bool:
    cached_files = index.get("files", {})
    current_files = list_source_files()
    current_paths = {path.relative_to(ROOT).as_posix(): path for path in current_files}
    if set(cached_files.keys()) != set(current_paths.keys()):
        return True
    for rel_path, path in current_paths.items():
        cached_mtime = cached_files[rel_path].get("mtime_ns")
        if cached_mtime != path.stat().st_mtime_ns:
            return True
    return False


def get_index(force: bool = False) -> dict[str, Any]:
    if force:
        return build_index()
    cached = load_cached_index()
    if cached is None or index_is_stale(cached):
        return build_index()
    return cached


def normalize_limit(value: Any, default: int = 20, hard_max: int = 200) -> int:
    if value is None:
        return default
    try:
        parsed = int(value)
    except (TypeError, ValueError):
        return default
    return max(1, min(parsed, hard_max))


def tool_index_repo(arguments: dict[str, Any]) -> dict[str, Any]:
    index = get_index(force=bool(arguments.get("force")))
    return {
        "root": index["root"],
        "stats": index["stats"],
        "cache_file": str(CACHE_FILE),
        "stale_rebuild": bool(arguments.get("force")),
    }


def tool_repo_stats(arguments: dict[str, Any]) -> dict[str, Any]:
    index = get_index()
    top_files = sorted(index["file_stats"], key=lambda item: item["lines"], reverse=True)
    limit = normalize_limit(arguments.get("limit"), default=10, hard_max=50)
    return {
        "stats": index["stats"],
        "largest_files": top_files[:limit],
    }


def tool_find_symbol(arguments: dict[str, Any]) -> dict[str, Any]:
    query = str(arguments.get("query", "")).strip()
    if not query:
        raise ValueError("query is required")
    kind = str(arguments.get("kind", "")).strip()
    limit = normalize_limit(arguments.get("limit"))
    index = get_index()
    lowered = query.lower()
    matches = []
    for symbol in index["symbols"]:
        if lowered not in symbol["name"].lower():
            continue
        if kind and symbol["kind"] != kind:
            continue
        matches.append(symbol)
    matches.sort(key=lambda item: (item["name"].lower() != lowered, item["name"].lower(), item["path"], item["line"]))
    return {"query": query, "count": len(matches), "matches": matches[:limit]}


def tool_symbol_details(arguments: dict[str, Any]) -> dict[str, Any]:
    symbol_name = str(arguments.get("symbol", "")).strip()
    if not symbol_name:
        raise ValueError("symbol is required")
    path_filter = str(arguments.get("path", "")).strip()
    index = get_index()
    declarations = [
        symbol
        for symbol in index["symbols"]
        if symbol["name"] == symbol_name and (not path_filter or symbol["path"] == path_filter)
    ]
    if not declarations:
        return {"symbol": symbol_name, "declarations": [], "imports": [], "call_sites": []}
    decl_paths = {entry["path"] for entry in declarations}
    imports = []
    call_sites = []
    for path, entry in index["files"].items():
        if any(imp.endswith("." + symbol_name) or imp == symbol_name for imp in entry["imports"]):
            imports.append({"path": path, "imports": [imp for imp in entry["imports"] if imp.endswith("." + symbol_name) or imp == symbol_name]})
        for call in entry["calls"]:
            if symbol_name in call["names"]:
                is_declaration_line = any(path == decl["path"] and call["line"] == decl["line"] for decl in declarations)
                if not is_declaration_line:
                    call_sites.append({"path": path, "line": call["line"], "text": call["text"]})
    return {
        "symbol": symbol_name,
        "declarations": declarations,
        "imports": imports,
        "call_sites": call_sites[:100],
        "declared_in_paths": sorted(decl_paths),
    }


def tool_find_references(arguments: dict[str, Any]) -> dict[str, Any]:
    symbol_name = str(arguments.get("symbol", "")).strip()
    if not symbol_name:
        raise ValueError("symbol is required")
    include_declarations = bool(arguments.get("include_declarations", False))
    limit = normalize_limit(arguments.get("limit"), default=50, hard_max=500)
    index = get_index()
    pattern = re.compile(rf"\b{re.escape(symbol_name)}\b")
    declarations = {(symbol["path"], symbol["line"]) for symbol in index["symbols"] if symbol["name"] == symbol_name}
    matches = []
    for rel_path in index["files"]:
        full_path = ROOT / rel_path
        for line_no, line in enumerate(safe_read_text(full_path).splitlines(), start=1):
            if not pattern.search(line):
                continue
            if not include_declarations and (rel_path, line_no) in declarations:
                continue
            matches.append({"path": rel_path, "line": line_no, "text": line_signature(line)})
    return {"symbol": symbol_name, "count": len(matches), "matches": matches[:limit]}


def tool_find_callers(arguments: dict[str, Any]) -> dict[str, Any]:
    symbol_name = str(arguments.get("symbol", "")).strip()
    if not symbol_name:
        raise ValueError("symbol is required")
    limit = normalize_limit(arguments.get("limit"), default=50, hard_max=500)
    index = get_index()
    declarations = {(symbol["path"], symbol["line"]) for symbol in index["symbols"] if symbol["name"] == symbol_name}
    callers = []
    for path, entry in index["files"].items():
        for call in entry["calls"]:
            if symbol_name not in call["names"]:
                continue
            if (path, call["line"]) in declarations:
                continue
            callers.append({"path": path, "line": call["line"], "text": call["text"]})
    return {"symbol": symbol_name, "count": len(callers), "matches": callers[:limit]}


def tool_find_importers(arguments: dict[str, Any]) -> dict[str, Any]:
    import_path = str(arguments.get("import_path", "")).strip()
    if not import_path:
        raise ValueError("import_path is required")
    limit = normalize_limit(arguments.get("limit"), default=50, hard_max=500)
    index = get_index()
    matches = []
    suffix = "." + import_path
    for path, entry in index["files"].items():
        selected = [imp for imp in entry["imports"] if imp == import_path or imp.endswith(suffix)]
        if selected:
            matches.append({"path": path, "imports": selected})
    return {"import_path": import_path, "count": len(matches), "matches": matches[:limit]}


def tool_impact_report(arguments: dict[str, Any]) -> dict[str, Any]:
    symbol_name = str(arguments.get("symbol", "")).strip()
    if not symbol_name:
        raise ValueError("symbol is required")
    details = tool_symbol_details({"symbol": symbol_name})
    references = tool_find_references({"symbol": symbol_name, "limit": 200})
    impacted_paths = sorted(
        {
            *[item["path"] for item in details["declarations"]],
            *[item["path"] for item in details["call_sites"]],
            *[item["path"] for item in references["matches"]],
            *[item["path"] for item in details["imports"]],
        }
    )
    return {
        "symbol": symbol_name,
        "declarations": details["declarations"],
        "importers": details["imports"],
        "call_sites": details["call_sites"][:50],
        "references": references["matches"][:50],
        "impacted_paths": impacted_paths,
    }


TOOLS = {
    "index_repo": {
        "description": "Build or refresh the local CRC code graph index.",
        "inputSchema": {
            "type": "object",
            "properties": {
                "force": {"type": "boolean", "description": "Force a full rebuild even if the cache looks fresh."}
            },
        },
        "handler": tool_index_repo,
    },
    "repo_stats": {
        "description": "Show indexed repo statistics and largest source files.",
        "inputSchema": {
            "type": "object",
            "properties": {
                "limit": {"type": "integer", "description": "How many largest files to return."}
            },
        },
        "handler": tool_repo_stats,
    },
    "find_symbol": {
        "description": "Find symbol declarations by name substring.",
        "inputSchema": {
            "type": "object",
            "properties": {
                "query": {"type": "string", "description": "Symbol name or substring to search for."},
                "kind": {"type": "string", "description": "Optional kind filter: class, function, property, interface, object, typealias."},
                "limit": {"type": "integer", "description": "Maximum matches to return."},
            },
            "required": ["query"],
        },
        "handler": tool_find_symbol,
    },
    "symbol_details": {
        "description": "Show declaration, imports, and call sites for a symbol.",
        "inputSchema": {
            "type": "object",
            "properties": {
                "symbol": {"type": "string", "description": "Exact symbol name."},
                "path": {"type": "string", "description": "Optional declaration path to disambiguate duplicate symbols."},
            },
            "required": ["symbol"],
        },
        "handler": tool_symbol_details,
    },
    "find_references": {
        "description": "Find textual references for a symbol across indexed source files.",
        "inputSchema": {
            "type": "object",
            "properties": {
                "symbol": {"type": "string", "description": "Exact symbol name."},
                "include_declarations": {"type": "boolean", "description": "Include declaration lines in the results."},
                "limit": {"type": "integer", "description": "Maximum matches to return."},
            },
            "required": ["symbol"],
        },
        "handler": tool_find_references,
    },
    "find_callers": {
        "description": "Find likely call sites for a function or callable symbol.",
        "inputSchema": {
            "type": "object",
            "properties": {
                "symbol": {"type": "string", "description": "Exact symbol name."},
                "limit": {"type": "integer", "description": "Maximum matches to return."},
            },
            "required": ["symbol"],
        },
        "handler": tool_find_callers,
    },
    "find_importers": {
        "description": "Find files importing a package or symbol path.",
        "inputSchema": {
            "type": "object",
            "properties": {
                "import_path": {"type": "string", "description": "Full import path or final symbol segment."},
                "limit": {"type": "integer", "description": "Maximum matches to return."},
            },
            "required": ["import_path"],
        },
        "handler": tool_find_importers,
    },
    "impact_report": {
        "description": "Summarize declarations, imports, callers, references, and impacted files for a symbol.",
        "inputSchema": {
            "type": "object",
            "properties": {
                "symbol": {"type": "string", "description": "Exact symbol name."}
            },
            "required": ["symbol"],
        },
        "handler": tool_impact_report,
    },
}


def make_tool_result(payload: Any) -> dict[str, Any]:
    return {
        "content": [
            {
                "type": "text",
                "text": json.dumps(payload, indent=2),
            }
        ],
        "structuredContent": payload,
    }


def make_error(code: int, message: str) -> dict[str, Any]:
    return {"code": code, "message": message}


def read_message() -> dict[str, Any] | None:
    headers = {}
    while True:
        line = sys.stdin.buffer.readline()
        if not line:
            return None
        if line in (b"\r\n", b"\n"):
            break
        key, _, value = line.decode("utf-8").partition(":")
        headers[key.strip().lower()] = value.strip()
    length = int(headers.get("content-length", "0"))
    if length <= 0:
        return None
    body = sys.stdin.buffer.read(length)
    return json.loads(body.decode("utf-8"))


def write_message(message: dict[str, Any]) -> None:
    encoded = json.dumps(message).encode("utf-8")
    sys.stdout.buffer.write(f"Content-Length: {len(encoded)}\r\n\r\n".encode("utf-8"))
    sys.stdout.buffer.write(encoded)
    sys.stdout.buffer.flush()


def handle_request(request: dict[str, Any]) -> dict[str, Any] | None:
    method = request.get("method")
    request_id = request.get("id")
    params = request.get("params", {})

    if method == "notifications/initialized":
        return None

    if method == "initialize":
        return {
            "jsonrpc": "2.0",
            "id": request_id,
            "result": {
                "protocolVersion": "2024-11-05",
                "serverInfo": {"name": "crc-codegraph", "version": "0.1.0"},
                "capabilities": {"tools": {}},
            },
        }

    if method == "ping":
        return {"jsonrpc": "2.0", "id": request_id, "result": {}}

    if method == "tools/list":
        tools = [
            {"name": name, "description": entry["description"], "inputSchema": entry["inputSchema"]}
            for name, entry in TOOLS.items()
        ]
        return {"jsonrpc": "2.0", "id": request_id, "result": {"tools": tools}}

    if method == "resources/list":
        return {"jsonrpc": "2.0", "id": request_id, "result": {"resources": []}}

    if method == "prompts/list":
        return {"jsonrpc": "2.0", "id": request_id, "result": {"prompts": []}}

    if method == "tools/call":
        name = params.get("name")
        arguments = params.get("arguments", {})
        if name not in TOOLS:
            return {"jsonrpc": "2.0", "id": request_id, "error": make_error(-32601, f"unknown tool: {name}")}
        try:
            payload = TOOLS[name]["handler"](arguments)
        except ValueError as exc:
            return {"jsonrpc": "2.0", "id": request_id, "error": make_error(-32602, str(exc))}
        except Exception as exc:  # noqa: BLE001
            return {"jsonrpc": "2.0", "id": request_id, "error": make_error(-32000, f"tool failed: {exc}")}
        return {"jsonrpc": "2.0", "id": request_id, "result": make_tool_result(payload)}

    return {"jsonrpc": "2.0", "id": request_id, "error": make_error(-32601, f"method not found: {method}")}


def main() -> int:
    while True:
        request = read_message()
        if request is None:
            return 0
        response = handle_request(request)
        if response is not None:
            write_message(response)


if __name__ == "__main__":
    raise SystemExit(main())
