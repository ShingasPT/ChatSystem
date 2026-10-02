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

ChatSystem ships a custom PlaceholderAPI expansion (`ChatSystemExpansion`), exposing nickname and chat-related information to other plugins that support PlaceholderAPI.

PlaceholderAPI is declared as a **soft** dependency (`softdepend`), not a hard one. The plugin loads without it; the expansion and the placeholder helpers simply resolve to nothing until PlaceholderAPI is installed.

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

## Dependencies

ChatSystem is the only project in this set that ships a shaded (fat) JAR, so the MySQL driver and the connection pool are bundled into the plugin itself rather than downloaded at runtime.

### Bundled in the JAR (Shadow)

These are declared as `implementation` and shaded by the `com.gradleup.shadow` plugin, with `archiveClassifier` cleared so `shadowJar` is the final artifact:

| Dependency | Version | Purpose |
|---|---|---|
| `com.mysql:mysql-connector-j` | 9.2.0 | MySQL driver for the database layer |
| `com.zaxxer:HikariCP` | 6.3.0 | Connection pooling for the database layer |

Because these are bundled, `plugin.yml` has **no** `libraries:` block — nothing is downloaded at server startup.

### Compile-only (provided by the server)

| Dependency | Version | Notes |
|---|---|---|
| `io.papermc.paper:paper-api` | `26.2.build.+` | Paper API, provided at runtime by the server |
| `me.clip:placeholderapi` | 2.12.2 | Requires `https://repo.extendedclip.com/releases/` |

### Runtime plugin dependencies

Declared in `plugin.yml`:

| Plugin | Declaration | Effect |
|---|---|---|
| PlaceholderAPI | `softdepend` | Enables the bundled expansion and placeholder resolution |
| LuckPerms | `softdepend` | Permission provider; the plugin itself only calls Bukkit's `hasPermission`, so any permission plugin works |

Gson is used by `JsonNickDataStore` but is **not** declared as a direct dependency — it resolves transitively through `paper-api` and is supplied by the server at runtime.

## Requirements

- Minecraft/Paper 26.2
- Java 25

PlaceholderAPI is optional but recommended. LuckPerms is supported as a soft dependency and is not required, since permissions are read through Bukkit's permission system.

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

1. Optionally install PlaceholderAPI to enable the bundled expansion.
2. Place `ChatSystem.jar` into the server's `plugins` directory.
3. Start the server.
4. Configure `config.yml` and `gradients.yml`.
5. Restart or reload the plugin according to your server's deployment process.

## License

Check the repository for the applicable license.
