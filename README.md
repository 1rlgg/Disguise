# Disguise

Disguise is a Spigot 1.8.8 plugin I'm working on for changing how players appear to other players. It's written in Java 8 and uses ProtocolLib for the player-info packets.

It supports server-wide and per-player-view disguises, including custom names and skins pulled from Mojang. The packet refresh side of things is still experimental, so this isn't something I'd put straight onto a live PvP server yet.

## Requirements

- Java 8
- Spigot 1.8.8
- ProtocolLib 4.8.0

## Build

```bash
mvn clean verify
```

The compiled JAR is in `target/`. Put it in your test server's `plugins` directory with ProtocolLib.

## Commands

Use `/disguise` for the available commands. A few useful ones:

- `/disguise set <player> <name>` — set a disguise name
- `/disguise clear <player>` — remove a global disguise
- `/disguise status <player>` — check a player's global disguise
- `/disguise skin <player> <source>` — copy a skin from an online player or UUID
- `/disguise view <viewer> <player> <name>` — set an alias for one viewer
- `/disguise reset` — clear all disguises

Commands require `disguise.admin` (OP by default). There are also commands for checking viewer overrides and debugging packet refreshes.

## Config

```yaml
experimental-tab-refresh: false
experimental-entity-refresh: false
```

Both options are off by default. Entity refresh depends on tab refresh.

## Notes

The disguise data and packet rewriting are implemented, but I'm still testing tab updates, in-world appearance changes and restoring original skins/names. Scoreboard teams, vanish plugins and PvP interactions need checking on real 1.8.9 clients.

If you're trying it out, use a separate test server and leave the experimental refresh settings off until you've checked how they behave with your other plugins.
