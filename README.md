# ChatSystem

**ChatSystem** is a modern Minecraft chat customization plugin focused on nicknames, chat formatting, and configurable name gradients.

It combines MiniMessage-style formatting with persistent player data and configurable gradients.

## Features

- Custom player nicknames
- MiniMessage formatting support
- Configurable name gradients
- `/nick`
- `/gradients`
- `/chat`
- `/realname`
- Persistent nickname data
- Persistent gradient data
- PlaceholderAPI integration
- LuckPerms compatibility
- Automatic gradient configuration synchronization
- Folia support

## Commands

| Command | Description |
|---|---|
| `/nick` | Set or manage your custom nickname |
| `/gradients` | Select from available gradients |
| `/chat` | Chat-related functionality |
| `/realname` | Find a player's real username |

Exact arguments and permissions are handled by the command implementations.

## Gradients

Gradients are stored in `gradients.yml`, allowing server owners to define their own collection of available name gradients.

The plugin also contains a synchronization system that can consume or publish gradient configuration through the database, making it possible to keep gradient data synchronized between server instances.

## Storage

ChatSystem includes a database layer for persistent player data.

The main systems include:

- `DatabaseManager`
- `NickDataManager`
- `GradientsManager`
- `GradientConfigSync`

This keeps player-specific settings separate from the chat presentation layer.

## PlaceholderAPI

ChatSystem declares PlaceholderAPI as a required dependency and includes a custom PlaceholderAPI expansion.

This allows nickname and chat-related information to be exposed to other plugins that support PlaceholderAPI.

## Architecture

```text
me.shingas.chatSystem
├── commands
├── data
├── managers
├── utils
└── ChatSystem.java
```

The main class initializes storage, gradient synchronization, managers, listeners, commands, and periodic configuration updates.

## Requirements

- Minecraft/Paper 26.2
- PlaceholderAPI
- Java

LuckPerms is supported as a soft dependency.

The plugin declares Folia support.

## Building

```bash
./gradlew build
```

On Windows:

```bat
gradlew.bat build
```

The resulting plugin JAR will be placed in:

```text
build/libs/
```

## Installation

1. Install PlaceholderAPI.
2. Place `ChatSystem.jar` into the server's `plugins` directory.
3. Start the server.
4. Configure `config.yml` and `gradients.yml`.
5. Restart or reload the plugin according to your server's deployment process.

## License

Check the repository for the applicable license.
