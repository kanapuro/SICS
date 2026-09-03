# Stay In Character (standalone)

A NeoForge 1.21.1 mod that adds `[IC]` and `[OOC]` markers above normal Minecraft player nameplates and before chat and tab-list names for members of one vanilla roleplay team. It has no Warrior Cats Events dependency.

## Use

- Members of the configured roleplay team can press `R` to switch between `[IC]` and `[OOC]`. The key can be changed in Minecraft's Controls menu.
- `/ic` sets `[IC]`.
- `/ooc` sets `[OOC]`.
- `/rpstatus off` or `/rpstatus clear` removes the marker.

Players outside the configured roleplay team cannot activate a status and never receive an IC/OOC marker. If an active player leaves that team, the server clears their status automatically. Existing vanilla team name colors, prefixes, and suffixes are preserved. The overhead marker is rendered on its own line above the unchanged nameplate; chat and tab-list markers are added before the already team-formatted display name.

The mod must be installed on both the server and every connecting client. Statuses last for the current login session and reset when a player leaves.

## Server setup

The default internal roleplay team name is `roleplay`. For example:

```text
/team add roleplay "Roleplay User"
/team join roleplay <player>
```

To use a different internal team name, start the server once and edit `world/serverconfig/stayincharacter-server.toml`:

```toml
roleplayTeam = "roleplay"
```

The value must match the internal name shown by `/team list`, not merely the team's colored display name.

## Build

Install a Java 21 JDK, then run:

```powershell
.\gradlew.bat build
```

The compiled JAR will be in `build/libs`.

## License

MIT. See [LICENSE](LICENSE).
