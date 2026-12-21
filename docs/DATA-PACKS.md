# Data packs and minigames · Test 71

This is a local v0.8.5 candidate. The public v0.8.4 package has world transfers only.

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

### Test 71 · Lava performance

New Lava Rises saves use staggered layers. For an older save, duplicate it first and upload `MCVR-Lava-Smooth-26.3.zip` to the copy using **Worlds → Data packs**. Leave the original `lava.zip` enabled. Apply or remove the add-on between matches. Existing saves never change automatically.

At intervals of 16 ticks or longer, lava fills the center first, then the outer tiles. The 161 × 161 area and height interval stay the same. A layer now takes 16 ticks to complete. Water and plant cleanup checks one tile per tick, so water may persist for up to one sweep. Other hazards and faster intervals keep their old behavior.

During the rising phase, check the local exceptions log for **[Couchcraft] Lava**. It includes frame timing over five seconds and server timing from Minecraft's tick history. Compare similar match heights and player counts. After elimination, test L1/R1 with the spectator menu closed and open.

### Console checks

- Reopen an existing Lava Rises lobby. Join with P2 near the border, select a profile, cancel a countdown and then start another one. Check that the forcefield renders in both views and P1 keeps the selected item.
- Create a second match from a clean imported map and check that the original is unchanged.
- Install a recipe pack in one of two worlds. Check the recipe in both, disable and re-enable it, then restore a backup.
- Verify that unrelated packs remain enabled. Test offline custom upload and an incompatible archive.

### Adding more minigames

`ProsperoPacks.GAMES` holds the title, ID, version, bundled resource and lobby instructions. The build bundles the source under `minigames/lava` as a ZIP. Register each additional pack and include its ZIP as a classpath resource in both the classes directory and the launcher JAR. Verify distribution terms, map requirements, join rules and the start trigger before adding a preset. Hunger Games and Elytra courses are future candidates.
