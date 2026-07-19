# SWXCoreProtect Mini

Minimal Forge mod for Minecraft 1.19.2 that logs block and container interactions on the server.

Inspired by [CoreProtect](https://github.com/PlayPro/CoreProtect) — the idea is fully taken from there, but the code is written from scratch.

This mod was literally written in 4 days a long time ago in 2025, out of desperation. The project I was working on needed CoreProtect, but there was no mod for Forge at the time, and I didn't know about any alternatives. So I made this.

## Features

- Block break/place logging with player names and timestamps
- Container interaction tracking (open/close, item take/put)
- Inspection mode — left-click a block to see its history
- SQLite (fast) or JSON (compatible) storage backends
- `/swx_co i [page]` — toggle inspection mode
- `/swx_co near [radius]` — show nearby activity
- Works on dedicated servers, client-side not required

## Commands

| Command | Description |
|---|---|
| `/swx_co i` | Toggle inspection mode |
| `/swx_co i <page>` | Show specific page of last inspection |
| `/swx_co near [radius]` | Show recent activity nearby (default radius: 10) |

Aliases: `/swx_coreprotect`, `/swx_core`

## Configuration

Edit `serverconfig/swxcoreprotect_mini-common.toml`:

- `storage_type` — `SQLITE` (default, fast) or `JSON`
- `max_days_history` — how long to keep logs (default: 30 days)
- `enable_block_tracking` — log block break/place (default: true)
- `enable_container_tracking` — log container interactions (default: true)
- `enable_debug_logging` — verbose logging for troubleshooting (default: false)

## Building

```
./gradlew build
```

Output jar will be in `build/libs/`.

## Requirements

- Minecraft 1.19.2
- Forge 43.4.5+

## Credits

- Idea completely from [CoreProtect](https://github.com/PlayPro/CoreProtect) — thanks!
- Code written by knifeswx
