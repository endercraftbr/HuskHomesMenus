# context-mode — MANDATORY routing rules

You have context-mode MCP tools available. These rules are NOT optional — they protect your context window from flooding. A single unrouted command can dump 56 KB into context and waste the entire session.

## BLOCKED commands — do NOT attempt these

### curl / wget — BLOCKED
Any Bash command containing `curl` or `wget` is intercepted and replaced with an error message. Do NOT retry.
Instead use:
- `ctx_fetch_and_index(url, source)` to fetch and index web pages
- `ctx_execute(language: "javascript", code: "const r = await fetch(...)")` to run HTTP calls in sandbox

### Inline HTTP — BLOCKED
Any Bash command containing `fetch('http`, `requests.get(`, `requests.post(`, `http.get(`, or `http.request(` is intercepted and replaced with an error message. Do NOT retry with Bash.
Instead use:
- `ctx_execute(language, code)` to run HTTP calls in sandbox — only stdout enters context

### WebFetch — BLOCKED
WebFetch calls are denied entirely. The URL is extracted and you are told to use `ctx_fetch_and_index` instead.
Instead use:
- `ctx_fetch_and_index(url, source)` then `ctx_search(queries)` to query the indexed content

## REDIRECTED tools — use sandbox equivalents

### Bash (>20 lines output)
Bash is ONLY for: `git`, `mkdir`, `rm`, `mv`, `cd`, `ls`, `npm install`, `pip install`, and other short-output commands.
For everything else, use:
- `ctx_batch_execute(commands, queries)` — run multiple commands + search in ONE call
- `ctx_execute(language: "shell", code: "...")` — run in sandbox, only stdout enters context

### Read (for analysis)
If you are reading a file to **Edit** it → Read is correct (Edit needs content in context).
If you are reading to **analyze, explore, or summarize** → use `ctx_execute_file(path, language, code)` instead. Only your printed summary enters context. The raw file content stays in the sandbox.

### Grep (large results)
Grep results can flood context. Use `ctx_execute(language: "shell", code: "grep ...")` to run searches in sandbox. Only your printed summary enters context.

## Tool selection hierarchy

1. **GATHER**: `ctx_batch_execute(commands, queries)` — Primary tool. Runs all commands, auto-indexes output, returns search results. ONE call replaces 30+ individual calls.
2. **FOLLOW-UP**: `ctx_search(queries: ["q1", "q2", ...])` — Query indexed content. Pass ALL questions as array in ONE call.
3. **PROCESSING**: `ctx_execute(language, code)` | `ctx_execute_file(path, language, code)` — Sandbox execution. Only stdout enters context.
4. **WEB**: `ctx_fetch_and_index(url, source)` then `ctx_search(queries)` — Fetch, chunk, index, query. Raw HTML never enters context.
5. **INDEX**: `ctx_index(content, source)` — Store content in FTS5 knowledge base for later search.

## Subagent routing

When spawning subagents (Agent/Task tool), the routing block is automatically injected into their prompt. Bash-type subagents are upgraded to general-purpose so they have access to MCP tools. You do NOT need to manually instruct subagents about context-mode.

## Output constraints

- Keep responses under 500 words.
- Write artifacts (code, configs, PRDs) to FILES — never return them as inline text. Return only: file path + 1-line description.
- When indexing content, use descriptive source labels so others can `ctx_search(source: "label")` later.

## ctx commands

| Command | Action |
|---------|--------|
| `ctx stats` | Call the `ctx_stats` MCP tool and display the full output verbatim |
| `ctx doctor` | Call the `ctx_doctor` MCP tool, run the returned shell command, display as checklist |
| `ctx upgrade` | Call the `ctx_upgrade` MCP tool, run the returned shell command, display as checklist |

---

# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build

```bash
mvn clean package   # produces JAR in target/
```

Java 21 required. No test suite exists — deploy to a local Paper/Folia server for manual testing.

## Architecture Overview

**HuskHomesMenus** is a Paper/Folia plugin that wraps [HuskHomes](https://github.com/WiIIiam278/HuskHomes) with:
1. **GUI menus** for homes, warps, and teleport request confirmation
2. **Command interception** — cancels HuskHomes' default `/home`, `/homes`, `/warp`, `/warps`, `/tpa`, `/tpahere` and replaces them with GUI flows
3. **Optional cross-server proxy support** via BungeeCord/Velocity plugin messaging

### Command Interception Flow

```
Player runs /tpa → TeleportCommandInterceptListener cancels event
  → checks ToggleManager (player preference)
  → checks PvPManagerHook (combat restriction)
  → checks disabled_worlds config
  → opens ConfirmRequestMenu GUI
```

`HomesCommandInterceptListener` and `WarpsCommandInterceptListener` follow the same pattern.

### Menu System

Menus (`ConfirmRequestMenu`, `HomesMenu`, `WarpsMenu`) are chest GUIs built with the Bukkit inventory API. All item materials, names, lore, and slot positions are driven by `config.yml` under the `menus:` key. Menus support pagination.

### Key Classes

| Class | Role |
|-------|------|
| `HuskHomesMenus` | Plugin entry point; initializes all managers and listeners |
| `HHMConfig` | Wraps `config.yml`; all feature flags and menu config live here |
| `ToggleManager` | Persists per-player TPA toggle state |
| `PendingRequests` | Tracks in-flight teleport requests between players |
| `OptionalProxyMessenger` | Plugin messaging for cross-server support (disabled if `proxy.enabled: false`) |
| `ProxyPlayerCache` | Cross-server player tab-completion cache |
| `Sched` | Folia/Paper scheduling shim — **always use this instead of `Bukkit.getScheduler()`** |
| `PvPManagerHook` | Optional PvPManager integration; blocks teleports during combat |

### Soft Dependencies

- **PlaceholderAPI** — `Placeholders.java` registers expansion
- **ProtocolLib** — packet-level features; optional
- **PvPManager** — guarded by null-check in `PvPManagerHook`

### Configuration

All user-facing strings, menu layouts, and feature flags are in `src/main/resources/config.yml`. The `messages:` section drives all chat output. Menu items under `menus:` control GUI appearance.
