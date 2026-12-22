# Tumble • Test 94

Use the bundled Tumble - Default arena in Minecraft Java 26.3. Keep your original save separate. This is a dedicated minigame world. At round end the pack clears inventories, respawns everyone and clears the 75 × 40 × 75 play volume between (-37,26,-37) and (37,65,37). The spawn room at (0,106,0) and lava through Y=24 stay intact.

## First playtest

1. In Fabric MCVR choose **Minigames → Tumble → Minigame settings**. Use the Classic preset and keep Save worlds enabled while testing. On desktop extract the Tumble folder from the world ZIP into saves.
2. Join a second player. P1 holds D-pad Right to request a start. Circle cancels the controller countdown. Desktop players can use `/trigger setup set 102`.
3. Check that both players land on separate pads. The arena countdown runs after the floors are built. Break snow with the shovel. The first player in the lava should become a spectator. The last survivor should get a victory title.
4. Wait for both players to respawn in the glass room. Stay in the world. Open **Options → Minigame settings**, switch to TNT Run, apply and start again. Test walking, sprinting and jumping between layers. Check that holes from the first round disappear.
5. For round three try Island teams with four players. Check the team colors, snowball impacts, late joins and a disconnect. Try a one-minute time limit on Rings and check that sudden death eats through all three floors.
6. For an early reset the host can use `/function tumble:stop`. Save and Quit leaves the session.

## Rules

- Classic uses a single 75 × 75 floor. Three tiers uses successively wider platforms. Rings adds center gaps. Four islands starts on four disconnected platforms above a ring and a catch floor.
- Teams alternate randomly assigned players between red and blue. The last surviving side wins. A simultaneous wipe draws. Arrivals mid-round spectate.
- The bossbar counts seconds and survivors. When the timer expires the floor shrinks one block per side per second. Off means no sudden death.
- TNT Run uses real TNT, sand and stone pressure plates. The pack disables explosions and removes stepped-on columns after 3, 6 or 10 ticks to keep the arena reusable.
- Snowball Spleef samples the next tick of a snowball's path three times. Test close throws, high arcs and edge shots. The 3 × 3 option falls back to one block near the walls.

## Plain Java settings

Use these commands in the lobby with operator permissions. The next start uses the changed scores.

| Command | Values |
| --- | --- |
| `/scoreboard players set mode global 1` | 0 shovel, 1 snowball, 2 TNT |
| `/scoreboard players set layout global 1` | 0 square, 1 tiers, 2 rings, 3 islands |
| `/scoreboard players set teams global 1` | 0 solo, 1 balanced teams |
| `/scoreboard players set seconds global 120` | 0, 60, 120, 180, 300 |
| `/scoreboard players set radius global 1` | 0 single, 1 wide |
| `/scoreboard players set delay global 6` | 3, 6, 10 ticks |

## Candidates for later testing

[Hypixel’s TNT Games update](https://hypixel.net/threads/tnt-games-roundup-new-achievements-cosmetics-more.1788243/page-7) describes Bow Spleef, double jumps, repulsors and triple shots. Bow Spleef is the best next experiment because it can share the floor layouts and win rules. Test precise arrow impacts before adding multi-shot. A limited-use recovery jump could then help players escape on multi-layer maps. A knockback-only mode would need separate friendly-fire and hit rules. These are ideas for later builds.
