# Stay In Character

Press `R` to let other players know when you're speaking in character (`[IC]`) or out of character (`[OOC]`). Your marker appears above your nameplate and before your name in chat and the player list. Team colors, prefixes, and suffixes stay intact.

## Installation

Download the [Stay In Character build](https://modrinth.com/mod/sics/versions) for your Minecraft version. Install the same JAR on the server and each client, then restart both.

| Minecraft | Loader | Required mods | Java |
| --- | --- | --- | --- |
| 1.20.1 | Fabric Loader 0.19.5 or newer | Fabric API 0.92.0 or newer for 1.20.1 | 17 |
| 1.21.1 | NeoForge 21.1.248 or newer for 1.21.1 | None | 21 |

Neither version requires Warrior Cats Events or a scoreboard team.

## Playing

You start each session without a marker. Press `R` once for `[IC]` and again for `[OOC]`. You can rebind the key in Minecraft's Controls menu.

| Command | What it does |
| --- | --- |
| `/ic` or `/ooc` | Set your marker directly. |
| `/rpstatus off` or `/rpstatus clear` | Remove your marker for everyone. |
| `/rpvisibility` | Toggle the markers you see. |
| `/rpvisibility on` or `/rpvisibility off` | Show or hide all markers on your screen. |

**Hiding markers only changes your view.** To stop sharing your own status, use `/rpstatus clear`. The server accepts one change per player every five ticks.

The server shares your Minecraft UUID and status with connected players, including players who join later. It forgets your status when you disconnect. Your visibility preference is saved locally and defaults to on.

## Building from source

Use the JDK listed above. Both builds run the tests in `common/`, which also holds the server's status tracking code.

| Target | Working directory | Windows | macOS or Linux |
| --- | --- | --- | --- |
| NeoForge 1.21.1 | Repository root | `.\gradlew.bat build` | `./gradlew build` |
| Fabric 1.20.1 | `fabric/` | `.\gradlew.bat build` | `./gradlew build` |

Look in `build/libs/` under the working directory you used. For Fabric, install the remapped JAR without the `-sources` suffix.

## License

By kanapuro. Released under the [MIT License](LICENSE).
