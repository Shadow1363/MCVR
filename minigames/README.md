# MCVR Minigames

Community data packs and map definitions for [MCVR](https://github.com/Shadow1363/MCVR) on Minecraft Java 26.3. This catalog targets the v1.2 launcher and Couchcraft integration. Existing MCVR installs need an updated build to see new entries.

| Game | Goal | Terrain | Manual start |
| --- | --- | --- | --- |
| [Lava Rises](lava/) | Outlast the rising lava | Generated | `/trigger setup set 20` |
| [Infection](infection/) | Survive the infected or convert the survivors | Generated | `/trigger setup set 100` |
| [Manhunt](manhunt/) | Hunt the runners or beat the dragon | Generated | `/trigger setup set 101` |
| [Tumble](tumble/) | Last player or team on the floor | Tumble - Default | `/trigger setup set 102` |
| [Hunger Games](hunger/) | Loot marked chests and win the final battle | Cavern Large | `/trigger setup set 103` |
| [BedWars](bedwars/) | Defend your bed and eliminate the other teams | Airshow | `/trigger setup set 105` |
| [SkyWars Solo](skywars/) | Be the last player standing | Stonehenge or Vahido | `/trigger setup set 104` |

## Play together

1. Open **Minigames** from the Minecraft title screen in Fabric MCVR. Choose whether to keep finished worlds.
2. Pick a game, cycle through its maps if available, and open **Minigame settings**. Cycle the preset or individual values, then choose **Apply**. Each game has three local save slots. Select a slot and choose **Save preset** to keep a custom setup for later.
3. Create the world. Join other players with Options. The host can still change rules through **Options → Minigame settings** in the lobby.
4. In Manhunt, hold the rabbit foot to run or the sword to hunt. Put at least one player on each side.
5. P1 holds D-pad Right for 0.6 seconds to start a three-second countdown. Circle cancels before the round starts.

Tumble needs the supplied arena. Its rounds reset in place. Use Save and Quit when finished.

Use one game per fresh world. The MCVR host handles controller shortcuts, presets, map installation and return to the menu. Plain Java players can install a built pack in a new world's datapacks folder and use the manual start command.

## Build locally

From this repository's root, run `python3 tools/validate.py` to check the catalog, or `python3 tools/validate.py dist` to produce one ZIP per game and a combined JSON catalog. No Python dependencies are required. The validator checks metadata and file structure. Test command behavior in Minecraft before submitting.

## Contribute

Read [How to add a game](CONTRIBUTING.md), then open a pull request. One game can ship on its own or list several checksum-verified map ZIPs. [The arena example](examples/arena.json) shows spawn, chest and spawner positions. It is an illustrative template with no downloadable world. Each new game goes through review and inclusion in an MCVR build.

## Credits

[Lava Rises](https://github.com/Shadow1363/LavaRises/tree/0afcc5c2b207269afb97c428f44ec5877a029969) retains its original breathofshadows.com attribution. [Infection](https://github.com/Shadow1363/infection/tree/df7bb1a6b2066fff2634eb4fac375a3c5f9c9a06) credits [Plexion](https://l.plexion.dev/infection). Manhunt and catalog integration are MCVR contributions. Refer to each game's README and LICENSE for provenance and permissions. The catalog tooling is GPL v3.
