# SkyWars Solo • 26.3

Open Fabric MCVR → Minigames → SkyWars Solo. Press the map button to switch between Stonehenge and Vahido before creating a world. Create a fresh world after updating to get the new kit and loot rules. Use the Kit Selector, select an icon and confirm with the lime dye. P1 holds D-pad Right to start with 2–12 players. On a standalone server, use /trigger sw_pick set 1 through 35 and /trigger setup set 104. Use the eye after elimination to spectate. Leave spectating by crouching, or wait for the next round. All kits are unlocked.

Run tools/skywars_map.py on a clean 26.3 map with a separate lobby above the build area, waxed copper grates and single waxed copper chests. Keep spawn and arena bounds in the map definition. Regenerate the pack with tools/skywars.py. Only use reviewed maps with permission to distribute. The map is a separate asset.

## MCVR v1.1

Vahido has 12 island spawns and 48 chests, with four anvils and a table at center. The imported copy includes a glass lobby at (0, 54, 1). Vahido resets in 124 ticks and Stonehenge in 190 ticks.

| Kit | Starting equipment and timing |
| --- | --- |
| Crossbow | Crossbow and five arrows |
| TNT Trapper | Eight TNT, four stone pressure plates, two levers and eight redstone dust |
| Wind Charge | Wooden sword and Feather Falling II leather boots. One charge arrives ten seconds after GO. |
| Shield | Wooden axe and shield in the offhand |
| Spearman | Stone spear and leather boots |
| Totem | Offhand totem with maximum health capped at five hearts for the first 30 seconds. Heal normally after the cap expires. |

Starter chests can include flint and steel or cobwebs. Weathered and exposed chests can roll tridents and breeze rods. Weathered chests can also yield TNT and wind charges. Find heavy cores at center, or in exposed chests in Insane. Craft a mace with a heavy core directly above a breeze rod in your inventory.

Look around during the countdown. In MCVR, ender pearls that hit the world border disappear without teleporting you.

## Playing a round

Choose Normal, Insane, Random kits or No kits. Up to four local players can share the same kit. Use three players to test watching after elimination. The last elimination ends the round. Sneak while watching to return to the hub. A refill restocks surviving marked chests only. At reveal time players glow and receive a compass. The host can change settings again after the reset. A full restore takes 190 ticks on Stonehenge.

## Map author workflow

Run from the MCVR checkout with Python, NumPy and nbtlib. Never install this pack into a survival save. The reset replaces the entire arena and clears non-player entities.

```sh
python3 minigames/tools/skywars_map.py "/path/to/stonehenge (nuevo)" minigames/tools/stonehenge.json build-display
python3 minigames/tools/skywars_map.py "/path/to/vahido" minigames/tools/vahido.json build-display
python3 minigames/tools/skywars.py
python3 minigames/tools/test_skywars.py
python3 minigames/tools/validate.py build-display/games
```

For another map, copy the JSON config with a unique lowercase ID, title, radius, grate Y and empty remove and balance arrays. The corrections in stonehenge.json apply only to the original save. For a map without a lobby, set glassHub to [x, y, z] in an empty section above the islands as in vahido.json. Otherwise use a void world with the spawn at the center of a protected glass lobby, an arena from Y=0 to at least ten blocks below spawn, identical grate heights and an unobstructed drop to each island. Use 2–12 island grates. Keep chests single and waxed. Use oxidized on starter islands, weathered on intermediate islands, exposed at mid and fresh copper for top loot. Supply a 512 × 288 PNG under previews named after the map ID. Rebuild Couchcraft and the launcher together. Inspect the generated map, reset and loot before approving a contribution.
