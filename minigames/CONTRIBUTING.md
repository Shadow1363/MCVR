# How to add an MCVR minigame

Use [Manhunt](manhunt/) as a working example. For a new game called `sky_race`, add `sky_race` to the end of [catalog.json](catalog.json) and create this layout.

```text
sky_race/
  game.json
  pack.mcmeta
  pack.png                         optional square icon
  README.md
  LICENSE
  data/minecraft/tags/function/load.json
  data/minecraft/tags/function/tick.json
  data/sky_race/function/load.mcfunction
  data/sky_race/function/tick.mcfunction
  data/sky_race/function/start.mcfunction
```

Keep the folder, namespace and game ID unique. IDs use lowercase letters, digits and underscores. The pack root must contain pack.mcmeta and data directly. For Minecraft Java 26.3 use pack format 121. Each lifecycle tag uses the same structure as [Manhunt's load tag](manhunt/data/minecraft/tags/function/load.json).

## Describe the game

```json
{
  "schema": 1,
  "id": "sky_race",
  "title": "Sky Race",
  "version": "26.3",
  "hint": "Fly through every ring.",
  "detect": "sky_race:start",
  "trigger": 103,
  "settings": [
    {"key":"laps","objective":"global","label":"Laps","values":[1,3,5],"labels":["1","3","5"]}
  ],
  "presets": {"Short":[1],"Standard":[3],"Marathon":[5]},
  "worlds": [{"id":"generated","title":"Generated terrain","points":[]}]
}
```

The first preset supplies the menu default. Set matching defaults once in your pack for plain Java. Each preset lists one number per setting in display order. Use up to eight settings. A fixed game can use an empty settings array with `"presets":{"Standard":[]}`. The host can change only the declared scoreboard values and only before the match. Use `global` for rules and `internal` for lifecycle state. Keep key names stable for saved presets.

## Implement the controller contract

The controller checks for the function named in `detect` and sends the standard trigger command. It never runs a privileged command supplied by a manifest. If two games match, controller starting is disabled.

In load.mcfunction create the objectives and initialize the lobby only on a fresh world.

```mcfunction
scoreboard objectives add internal dummy
scoreboard objectives add global dummy
scoreboard objectives add setup trigger
execute unless score period internal matches -1..3 run scoreboard players set laps global 1
execute unless score period internal matches -1..3 run scoreboard players set period internal -1
gamerule immediate_respawn true
```

In tick.mcfunction accept the request while in the lobby. Check minimum players and teams again in your start function.

```mcfunction
execute if score period internal matches -1 run scoreboard players enable @a setup
execute if score period internal matches -1 if entity @a[scores={setup=103}] run function sky_race:start
scoreboard players reset @a setup
```

In start.mcfunction verify the lobby and player count, reset the finish flag and start a phase.

```mcfunction
execute unless score period internal matches -1 run return 0
execute unless entity @a[limit=1] run return 0
scoreboard players set #mcvr_return internal 0
scoreboard players set period internal 1
```

Use phase 0, 1 or 2 during play. At victory, show the result and run both commands below. MCVR waits five seconds before returning to the menu. A saved world stays in Singleplayer. Only temporary saves created with a matching launcher permit may be removed. Never ship a permit or a player account.

```mcfunction
scoreboard players set period internal 3
scoreboard players set #mcvr_return internal 1
```

If deaths are allowed, see [Manhunt's countdown](manhunt/data/manhunt/function/mcvr_wait.mcfunction). Capture the **living** player's actual respawn position on tick 60, then teleport them back before changing from spectator to survival. Never share a single respawn point between players.

## Pair maps with a pack

Add one object per world in `worlds`. A generated entry also permits copying an existing clean save through MCVR. For a map-only game, omit that entry. Copy [examples/arena.json](examples/arena.json) for each map and replace all placeholders. Use a direct HTTPS download at cdn.modrinth.com, the exact file size in bytes and a lowercase SHA-256 or SHA-512 digest. The maximum is 512 MiB per ZIP. Use `shasum -a 256 arena.zip` and `wc -c < arena.zip`. Include the creator, original URL, license and permission to use the map. Use a clean 26.3 save with level.dat and no player data, other games or nested archives.

Give each point a unique id, kind, dimension and integer x, y, z. MCVR shows counts in the game picker and the coordinates in the browser. It inserts the selected definition into the world's pack during installation. After the load functions finish, inspect it with `/data get storage mcvr:world config`. For example, this command reads the location of the central chest.

```mcfunction
data get storage mcvr:world config.points[{kind:"chest",id:"central"}]
```

A pack can iterate those points or pass a point to a function macro. A point describes a location. Your pack supplies the chest contents, spawner logic, team rules and placement. Reserve `mcvr:world` and `#mcvr_config internal` for the installer. Use a fresh world for every test.

## Submit and review

Run `python3 tools/validate.py dist`. Test the ZIP in Java 26.3 and include test results, credit links and known limitations in the PR. Test every offered map, at least two players, cancellation, death, victory and reconnects. Check for command errors and excessive per-tick scans. Do not submit compiled code, credentials, logs containing private data, or copyrighted maps without permission.

Pull requests run a read-only validation job. Maintainers review changes and test on console before promoting an approved catalog revision into MCVR. The console never installs unreviewed code from a pull request.


## Reusable maps

Tumble uses a reviewed local map declared as `bundled:tumble`. This resolves to a checksum-verified `tumble-map.zip` in the launcher. A local build needs that separate map in `build-display/`. The map is outside the data pack and its license. Use the CDN option for community maps with distribution permission. Do not include personal saves in a PR.

Tumble signals phase 3 and the finish flag for one tick, then clears the flag and restores the lobby. That keeps the five-second exit timer from closing the session. Run `python3 tools/test_tumble.py` to check the spawn pads, floors and cleanup limits.
