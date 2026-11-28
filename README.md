# Disguise

A player disguise plugin for Spigot 1.8.8, written in Java 8. It uses ProtocolLib to change how player names and skins are shown to other clients.

This is still an experimental project. Packet-based changes to player appearance need testing with real Minecraft 1.8.9 clients before use on a live server.

## Features

- Global player aliases and per-viewer aliases
- Skin changes using Mojang profile data
- Player-list packet rewriting through ProtocolLib
- Admin commands to set, clear and inspect disguises
- Optional tab-list refresh and in-world entity refresh (both disabled by default)

## Requirements

- Java 8
- Spigot 1.8.8
- ProtocolLib 4.8.0
- Maven (to build from source)

## Building

Clone the repository and run:

```bash
mvn clean verify
```

The JAR will be in the `target/` folder. Install it alongside ProtocolLib on a Spigot 1.8.8 test server.

## Configuration

```yaml
experimental-tab-refresh: false
experimental-entity-refresh: false
```

Both options are off by default. The entity refresh option requires tab refresh to be enabled as well.

## Commands

The `/disguise` command is intended for testing and administration. Use `/disguise` in-game to view its available subcommands. It requires the `disguise.admin` permission, which defaults to operators.

## Current status

The disguise registry, skin lookups and packet rewriting are implemented, but visual updates and restoration are still experimental. In particular, changes to in-world entities can interfere with scoreboards, vanish plugins or client-side entity tracking.

I don't recommend enabling experimental refresh on a production PvP server yet. Testing on a separate 1.8.8 server with multiple 1.8.9 clients is still needed.
