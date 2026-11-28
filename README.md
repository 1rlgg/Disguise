# Disguise

A Spigot 1.8.8 plugin for changing the names and skins other players see. Supports global disguises and viewer-specific overrides.

## Requirements

- Java 8
- Spigot 1.8.8
- ProtocolLib 4.8.0
- Maven (to build)

## Build

```sh
mvn clean verify
```

Copy the JAR from `target/` into the server's `plugins/` folder. ProtocolLib must also be installed.

## Usage

```text
/disguise set <player> <name>
/disguise clear <player>
/disguise view <viewer> <player> <name>
/disguise unview <viewer> <player>
/disguise skin <player> <online-player-or-uuid>
```

Run `/disguise` for the remaining commands. Permission: `disguise.admin` (OP by default).

Options are in `plugins/Disguise/config.yml`. Tab and entity refresh are disabled by default.
