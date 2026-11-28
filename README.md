# Disguise

A simple name and skin disguise plugin for Spigot 1.8.8 using ProtocolLib. Disguises can apply to everyone or just a specific viewer.

## Requirements

- Java 8
- Spigot 1.8.8
- ProtocolLib 4.8.0

## Building

Run `mvn clean verify` and copy the built JAR from `target/` to your server's `plugins/` folder. You'll also need ProtocolLib installed.

## Usage

Use `/disguise` to see the commands. Some examples:

```
/disguise set Steve AnotherName
/disguise clear Steve
/disguise view Alex Steve AnotherName
/disguise skin Steve Notch
```

Commands require `disguise.admin`, which defaults to OPs.

## Config

Settings are in `plugins/Disguise/config.yml`. Tab-list and entity refresh options are off by default. They're experimental, so try them on a test server before enabling them.
