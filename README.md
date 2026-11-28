# Disguise

A player disguise plugin for Spigot 1.8.8. It uses ProtocolLib to change the names and skins other players see, with support for global disguises and per-viewer overrides.

## Requirements

- Java 8
- Spigot 1.8.8
- ProtocolLib 4.8.0
- Maven (for building)

## Build

```sh
mvn clean verify
```

Copy the JAR from `target/` into your server's `plugins` folder. Install ProtocolLib alongside it.

## Commands

Commands require `disguise.admin` (OP by default).

```text
/disguise set <player> <alias>
/disguise clear <player>
/disguise status <player>
/disguise view <viewer> <player> <alias>
/disguise unview <viewer> <player>
/disguise viewstatus <viewer> <player>
/disguise skin <player> <player-or-uuid>
/disguise viewskin <viewer> <player> <player-or-uuid>
/disguise reset
```

Run `/disguise` for the other admin commands.

## Configuration

The optional tab-list and entity refresh features are disabled by default in `config.yml`. Entity refresh needs tab refresh enabled. Both are experimental, so test them on a separate server before using them with other plugins.
