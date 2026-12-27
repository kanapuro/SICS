# Stay In Character

A NeoForge mod for Minecraft 1.21.1 that adds `[IC]` and `[OOC]` markers to player nameplates, chat, and the player list. It works independently of other mods and vanilla teams.

## Features

- Press `R` to cycle between `[IC]` and `[OOC]`. Change the key in Minecraft's Controls menu.
- Use `/ic` or `/ooc` to set your status directly.
- Use `/rpstatus off` or `/rpstatus clear` to remove your status.
- Use `/rpvisibility on` or `/rpvisibility off` to show or hide markers on your client. `/rpvisibility` toggles visibility.

Statuses are available to all players and last until they leave the server. The mod preserves vanilla team name colors, prefixes, and suffixes. Nameplate markers appear above the name; chat and player-list markers appear before it. Marker visibility is a local setting and defaults to on.

Install the mod on the server and on each client that connects to it.

## Build from source

Install a Java 21 JDK, then run the Gradle wrapper:

```sh
./gradlew build
```

On Windows, run:

```powershell
.\gradlew.bat build
```

The mod JAR is written to `build/libs`.

## License

This project is licensed under the MIT License. See [LICENSE](LICENSE).
