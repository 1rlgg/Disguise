# Disguise

Player name and skin disguises for Spigot 1.8.8. Uses ProtocolLib to change what other players see, either globally or for individual viewers.

## Requirements

- Java 8
- Spigot 1.8.8
- ProtocolLib 4.8.0
- Maven to build

## Build

```sh
mvn clean verify
```

Put the JAR from `target/` in your server's `plugins/` directory, alongside ProtocolLib.

## Usage

The main command is `/disguise`. For example:

```text
/disguise set Steve NewName
/disguise clear Steve
/disguise view Alex Steve NewName
/disguise unview Alex Steve
/disguise skin Steve Notch
```

Run `/disguise` for the full command list. Commands require `disguise.admin` (OP by default).

Settings are in `plugins/Disguise/config.yml`. Tab-list and entity refresh are optional and disabled by default.
