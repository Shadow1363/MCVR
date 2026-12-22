# Data packs and minigames

MCVR v0.9.3 · Co-op Minigames for Minecraft Java 26.3.

### Match settings

New Lava Rises, Infection and Manhunt worlds use immediate respawn. Players who can rejoin spend 60 game ticks (normally three seconds) in spectator mode before returning to survival at their respawn point. Lava Rises eliminations during the main event stay in spectator mode. In Infection the pack assigns the new role before the countdown. The countdown may run longer if the server falls behind.

**Save Worlds** defaults to **On**. Change it below the Minecraft Minigames list or press Square in the launcher’s Couch Co-op Minigames panel. This setting persists across restarts and applies to all new Couch Co-op matches in the same library, including games created through the browser. Existing saves keep the choice made at creation. With **Off**, Minecraft still writes a temporary save during play. In Lava Rises, Infection and Manhunt, the pack announces the result and Couch Co-op returns to Minigames after five seconds. The launcher keeps the original map when you create a copy. Only the newly created temporary match is eligible for deletion. Early exits and crashes leave the save in Singleplayer. Finishing that match later can still remove it. Existing worlds keep their installed pack versions.

### Hunger Games

Choose **Hunger Games → Cavern Large** for 2–8 players. The default round refills chests at two and four minutes and returns survivors to the lamps at five minutes. The final border stays at 33 × 33. [Match settings and map guide](HUNGER-GAMES.md)

### Tumble

Choose **Tumble** to load the included arena offline. Use **Minigame settings** to pick a mode, layout, teams and timer. When the round ends, players return to the spawn room in the same world. Use Save and Quit to leave. Create a new world after upgrading from Test 94. [Tumble guide](TUMBLE.md)

### Manhunt

Choose a seed for generated terrain or leave it blank for a random world. The host can edit settings and presets before starting. In the 16 × 16 lobby, hold a rabbit foot to run or an iron sword to hunt. Join with Options. Local players queue until the previous player has loaded and ten seconds of active play have passed. Circle cancels a queued request.

P1 holds D-pad Right to remove the border and start the match. Hunters track the nearest active runner in their dimension with a compass. See the [game rules](../minigames/manhunt/README.md) for Classic, Teams and Infection.

### First install

New Fabric MCVR instances download Sodium, Sodium Extra, ImmediatelyFast, Fabric API, Vitrail, FerriteCore, Mod Menu, Placeholder API and required dependencies from Modrinth. First setup requires a connection. A shader pack remains optional. On an already configured instance, use **Mods → Approved** to select any missing projects. Previously configured instances keep their current mod choices.

### Play from Minecraft

1. Choose **Fabric MCVR** on Minecraft 26.3. On the instance screen, press **Square** to select TV or VR + TV for minigames. New instances start in TV mode. Existing Hybrid and Couch instances retain their last mode. Each instance keeps its own worlds, mods and profiles across switches. Separate existing instances stay separate. Use TV mode for online guest accounts.
2. Select **Minigames** beside **Singleplayer** on the Minecraft title screen. Pick **Lava Rises**, **Infection**, **Manhunt** or **Tumble** and select **Create world and play**. Each new world gets a new generated save. To resume a previous match choose Singleplayer.
3. Join with Options. Once everyone is ready, P1 holds D-pad Right. Press Circle during the countdown to cancel. Test the lobby and start shortcut on TV first. Check the headset and TV views separately in VR + TV.

### Launcher world tools

Open **Worlds** in the instance settings.

- **Square → Minigames** works even with no saves. Choose Lava Rises, Infection or Manhunt on Minecraft 26.3. Left and Right switch between new terrain and copying a save. Press Cross twice to create. Open the new save in Singleplayer and let the other players join.
- **Options → Modrinth** uses the highlighted save and filters by the instance version. Triangle opens search, L1/R1 change pages and Square switches between browsing and installed packs. Press Cross twice to install, enable or disable a pack. Circle cancels confirmation. Changes include a backup and apply on the next world load.
- **P1 holds D-pad Right** in the lobby for 0.6 seconds to start. Circle cancels during the countdown. Infection uses `/trigger setup set 100`. Gather supplies before one player becomes infected.
- **Spectators** can press L1 or R1 to reopen the closed spectator hotbar. Use the bumpers again to scroll. Check both players after elimination and again after the bar fades.

### Host Lava Rises on Minecraft Java 26.3

1. Open **Instance Settings → Browser uploads / Reports**, pair and choose **Worlds**. You can also press **Triangle** in the launcher’s Worlds screen. The shortcut goes directly to the highlighted save’s data packs. Press **Done** to see minigames.
2. Under **Lava Rises**, leave **New random world** selected or choose a map to copy. Use **Create world**. A new save named Lava Rises appears. Repeat for a fresh round.
3. Close management and open the new world in Singleplayer. Join with the usual couch controllers or open to LAN for other devices. Creating the world does not start an online server.
4. Wait for friends in the setup phase. Use `/trigger setup` for options. In Couch Co-op, **P1 holds D-pad Right for 0.6 seconds** while playing in the lobby. Release once the countdown appears. All local views show **3 → 2 → 1**. P1 can press **Circle** during the countdown to cancel without dropping an item. Options still pauses and D-pad Up still switches perspective. The command equivalent is `/trigger setup set 20`. The pack normally requires at least two players. Anyone in the lobby can use the trigger. Agree on a starter before playing.

For custom arenas, upload a Java world ZIP on the Worlds page first. Open and save it once in 26.3 if needed, then choose it in the map selector. MCVR copies the save, including inventory, scoreboard, player progress and existing packs. Start with a clean template. Avoid maps with conflicting functions or pre-existing game state.

### Manage one save

Open **Worlds → Data packs** next to the save. Modrinth results use the instance's Minecraft version. Install selects a matching release ZIP and verifies the publisher's download hash. Projects with required dependencies need manual review and installation. Some search results may have only beta releases or no standalone ZIP.

For custom packs, upload a trusted ZIP containing `pack.mcmeta` and `data/` at its root. The ZIP limit is 256 MiB. Minecraft 26.3 requires the declared range to include 121.0. A matching version cannot guarantee compatibility with other installed content.

MCVR backs up the closed world before installing, enabling or disabling. Leave space for a full copy per change. **Disable** keeps the file. Changes apply on next load. Disabling generation packs can prevent worlds from loading. Use **Restore copy** and select the pre-change backup if needed.

### Test 74 · Flooded arenas

Couch Co-op automatically limits water flow and lava solidification around the advancing layer in MCVR Lava Rises saves, including Test 73 saves. The 161 × 161 arena, world generation and rise interval stay the same. Water can briefly hang over the cleared area. Water buckets near the rising sheet may no longer turn lava into obsidian. Disable illegal block cleanup in the lobby to restore normal fluid behavior.

For a comparison, use two players with a flooded arena and a 20-tick rise interval. Look for `guard=true` and `waterTicksSkipped` in the local timing log as the front crosses Y=44–62. The counters show skipped operations per sample. The lava check count includes blocks that would have stayed liquid anyway.

### Test 71 · Lava performance

New Lava Rises saves use staggered layers. For an older save, duplicate it first and upload `MCVR-Lava-Smooth-26.3.zip` to the copy using **Worlds → Data packs**. Leave the original `lava.zip` enabled. Apply or remove the add-on between matches. Existing saves never change automatically.

At intervals of 16 ticks or longer, lava fills the center first, then the outer tiles. The 161 × 161 area and height interval stay the same. A layer now takes 16 ticks to complete. Water and plant cleanup checks one tile per tick, so water may persist for up to one sweep. Other hazards and faster intervals keep their old behavior.

During the rising phase, check the local exceptions log for **[Couchcraft] Lava**. It includes frame timing over five seconds and server timing from Minecraft's tick history. Compare similar match heights and player counts. After elimination, test L1/R1 with the spectator menu closed and open.

### Console checks

- Reopen an existing Lava Rises lobby. Join with P2 near the border, select a profile, cancel a countdown and then start another one. Check that the forcefield renders in both views and P1 keeps the selected item.
- Create a second match from a clean imported map and check that the original is unchanged.
- Install a recipe pack in one of two worlds. Check the recipe in both, disable and re-enable it, then restore a backup.
- Verify that unrelated packs remain enabled. Test offline custom upload and an incompatible archive.

### Game artwork

An optional square `pack.png` at the root of each bundled game supplies the launcher thumbnail and Minecraft list image. The folder name matches the game ID. Both lists show text alone if the image is absent.

### Adding more minigames

`ProsperoPacks.GAMES` holds the title, ID, version, bundled resource and lobby instructions, plus an optional map pin. Leave the pin null for generated terrain. To ship a map, set the final argument to a `ProsperoDownloads.Pin` with an allowed HTTPS URL, SHA-256 or SHA-512 algorithm, hexadecimal digest and exact byte length for a Java world ZIP up to 512 MiB. Check redistribution rights first. Creation verifies the download and matching world version in staging before adding the save. A local copy selection overrides the download. The build bundles separate ZIPs from `minigames/lava` and `minigames/infection`. Register each additional pack and include its ZIP as a classpath resource in both the classes directory and the launcher JAR. Verify distribution terms, map requirements, join rules and the start trigger before adding a preset. Hunger Games and Elytra courses are future candidates.
