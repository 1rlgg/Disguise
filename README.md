# Disguise

A disguise plugin for Spigot 1.8.8 that lets you change the name and skin other players see. It uses ProtocolLib to handle player info packets.

## Requirements

- Java 8
- Spigot 1.8.8
- ProtocolLib 4.8.0

## Building

Build with Maven:

```bash
mvn clean verify
```

The plugin JAR will be in `target/`. Put it in your server's `plugins` folder alongside ProtocolLib.

## Usage

Use `/disguise` in-game to see the available commands. The `disguise.admin` permission is required and is given to operators by default.

Disguises can be set globally or for individual viewers. Skin data is fetched from Mojang.

## Configuration

```yaml
experimental-tab-refresh: false
experimental-entity-refresh: false
```

Both options are disabled by default. Entity refresh also requires tab refresh to be enabled.

## Notes

This is still a work in progress. Packet rewriting and disguise state are implemented, but updating player appearances in-game and restoring them correctly still need more testing, especially with scoreboards and other plugins that change player visibility.

Test it on a separate server before using the experimental refresh options on a live network.
