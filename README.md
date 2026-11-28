# Disguise

Disguise is a player disguise plugin for Spigot 1.8.8. It uses ProtocolLib to change the names and skins that other players see.

It supports global disguises and viewer-specific disguises, with skins loaded from Mojang.

## Requirements

- Java 8
- Spigot 1.8.8
- ProtocolLib 4.8.0

## Build

Run `mvn clean verify` to build the plugin. The JAR will be in `target/`.

Put the JAR in your server's `plugins` folder alongside ProtocolLib.

## Commands

Use `/disguise` to see the available commands for setting, checking and removing disguises.

The `disguise.admin` permission is required (OP by default).

## Config

```yaml
experimental-tab-refresh: false
experimental-entity-refresh: false
```

Both settings are off by default. Entity refresh requires tab refresh.

## Notes

The packet refresh features are still experimental. Test them on a separate server before using them with other plugins, especially scoreboards or vanish plugins.
