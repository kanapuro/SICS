# Stay In Character (standalone)

A NeoForge 1.21.1 mod that adds optional `[IC]` and `[OOC]` markers above normal Minecraft player nameplates and before chat and tab-list names. It has no Warrior Cats Events dependency and does not restrict statuses by vanilla team.

## Use

- Members of the configured roleplay team can press `R` to switch between `[IC]` and `[OOC]`. The key can be changed in Minecraft's Controls menu.
- `/ic` sets `[IC]`.
- `/ooc` sets `[OOC]`.
- `/rpstatus off` or `/rpstatus clear` removes the marker.
- `/rpvisibility off` hides all IC/OOC markers for you without affecting anyone else.
- `/rpvisibility on` shows the markers again. Running `/rpvisibility` alone toggles visibility.

Every player can set an IC/OOC status, regardless of vanilla team. Existing vanilla team name colors, prefixes, and suffixes are preserved. The overhead marker is rendered on its own line above the unchanged nameplate; chat and tab-list markers are added before the already team-formatted display name. Marker visibility is a persistent client-side preference and defaults to visible.

The mod must be installed on both the server and every connecting client. Statuses last for the current login session and reset when a player leaves.

## Build

Install a Java 21 JDK, then run:

```powershell
.\gradlew.bat build
```

The compiled JAR will be in `build/libs`.

## License

MIT. See [LICENSE](LICENSE).
