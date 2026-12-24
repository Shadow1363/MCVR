# Hunger Games • Test 99

![Cavern Large preview rendered from the arena blocks](../minigames/hunger/previews/cavern.png)

## First round

1. Choose Fabric MCVR on Minecraft Java 26.3. Open **Minigames → Hunger Games**. The preview shows the selected map. Cavern Large is the first arena. The map button cycles once a second map is installed in the catalog.
2. Open **Minigame settings**. Pick Classic, Modern, Buffed, Team battle or Quick match, then apply. You can save custom presets with the existing save slots.
3. Choose **Create world and play**. Join local players with Options. For more players, use Open to LAN. A match takes 2–8 players, with up to four local seats.
4. P1 holds D-pad Right. Circle cancels the controller prompt. On plain Java, use `/trigger setup set 103`. Players face the center from separate lit bulbs for the arena countdown.
5. Play until one survivor or team remains. New arrivals during a match spectate. At victory the same world returns to the lobby. Change settings through **Options → Minigame settings** and start again. Use Save and Quit to leave.

## Default schedule

| Time after GO | Event |
| --- | --- |
| 0:00 | Opening chests available. PvP protection lasts 15 seconds. |
| 2:00 | First refill replaces remaining contents. |
| 4:00 | Second refill adds one gear roll and one supply roll per marked chest. |
| 5:00 | Survivors return to their own lamps. A 33-block square world border surrounds the ring. |
| Sudden death | The border stays at 33 × 33 until a player or team wins. The red bar tracks survivors. |

The clock follows server ticks. A server slowdown can delay events. To speed up testing, pick Quick match. Refills then occur at 1:00 and 2:00, with sudden death at 2:30.

| Marker beneath chest | Cavern Large | Normal rolls | Final rolls |
| --- | ---: | ---: | ---: |
| Lapis | 8 | 2 | 4 |
| Iron | 10 | 3 | 5 |
| Gold | 4 | 4 | 6 |

Legacy includes rare tridents in gold chests. In Modern and Buffed, look for a breeze rod in iron chests and a heavy core in gold chests. Craft the mace in your inventory with the core directly above the rod. Buffed also includes enchanted gear.

Fresh worlds use Normal difficulty with natural mob spawning disabled. The countdown holds players on their pads while they look around. In MCVR, a pearl hitting the border disappears without teleporting the thrower.

## Test checklist

- Confirm that one player appears in the upper room. Add another player and check opposite spawns. No damage should occur during the countdown.
- Check the four iron chests and gold chest at center. Visit an outer lapis chest. Leave an item inside to check replacement.
- Wait for both refills, then check that only survivors return to the lamps. Wait at least 90 seconds and verify the border stays at 33 blocks. End the round and check that the full 153-block border returns.
- After a win, switch pools without leaving. Check inventories and chest contents. Use `/function hunger:stop` as host to force an early reset.
- Start a **new** Tumble world to test fire spread. Existing worlds retain their installed packs. Spread prevention does not rebuild wood already burned.

## Preparing another arena

Use a dedicated Java 26.3 copy. Set world spawn in a safe lobby directly above the middle of the arena. Use eight lit waxed copper bulbs with two air blocks above each and single chests directly above lapis, iron or gold blocks. Include all three tiers. Keep the playing area inside the chosen horizontal radius. Make sure the center is playable for the final border. Review the template before distribution. The importer copies overworld region chunks and filters player saves, entity files and old container loot. Block entities can still carry custom text and textures.

From the MCVR root with Python, numpy and nbtlib installed, use a unique map ID, for example `citadel`. Supply a matching 16:9 PNG at `minigames/hunger/previews/citadel.png`.

```sh
python3 minigames/tools/hunger_map.py "/path/to/Citadel" citadel "Citadel" build-display --radius 76
python3 minigames/tools/hunger_functions.py
python3 minigames/tools/test_hunger.py
python3 minigames/tools/validate.py build-display/games
```

This adds the map definition, pins its SHA-256 and compiles per-map commands. Rebuild Couchcraft and package the launcher with each map ZIP in build-display. No runtime world scan is needed. For a standalone datapack without MCVR's map configuration the first catalog map is the default. Never use this pack on a regular survival world. It clears player inventories and removes dropped items during reset.
