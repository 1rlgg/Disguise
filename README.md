# Disguise

A Spigot 1.8.8 plugin for changing how other players see a player's name and skin. It uses ProtocolLib to modify player-info packets and supports both global and viewer-specific disguises.

## Requirements

- Java 8
- Spigot 1.8.8
- ProtocolLib 4.8.0

## Build

Run `mvn clean verify` and copy the JAR from `target/` into the server's `plugins` folder. ProtocolLib must also be installed.

## Usage

The `/disguise` command requires `disguise.admin` (OP by default). For example:

```text
/disguise set <player> <name>
/disguise clear <player>
/disguise status <player>
/disguise skin <player> <player-or-uuid>
/disguise view <viewer> <player> <name>
/disguise unview <viewer> <player>
/disguise reset
```

Run `/disguise` for other admin and debug commands.

## Config

```yaml
experimental-tab-refresh: false
experimental-entity-refresh: false
```

Both refresh options are disabled by default; entity refresh requires tab refresh. The packet-based appearance updates are still being tested, especially alongside scoreboards and vanish plugins. Use a test server before enabling them.
