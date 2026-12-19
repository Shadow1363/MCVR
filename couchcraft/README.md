# MCVR TV co-op · v0.8.1

These instructions cover TV-only play. To use a headset and a DualSense together, follow the [hybrid setup](../docs/HYBRID.md).

This local fork of [Zortos’s Couchcraft 0.2.0](https://github.com/zortos293/Couchcraft/tree/4daf9d24d172f4c3e7e0223c2812672a1dbabff2) uses one Minecraft 26.3 process for local worlds and compatible Java servers. See the [MIT license](LICENSE), [upstream PC notes](UPSTREAM.md) and [MCVR build instructions](../docs/BUILD.md).

## Local play on PS5

1. Assign two to four DualSense controllers to different PS5 users. Launch MCVR with the host controller. Leave the headset off.
2. Create a new **Fabric Couch Co-op** instance. Keep the default 4 GB heap. Start with no other mods or shaders.
3. Load a disposable singleplayer world. Once the host can move, press **Options** on the second controller. Select Player2 or create a profile. Check that P1 is on the left and P2 is on the right.
4. Join one at a time with Options on P3 and P4. Pick different profiles. Older instances may need **New profile** for additional players. Three players share a wide view and two smaller views. Four players get a 2×2 grid.
5. Move and aim in opposite directions. Press Triangle to open one inventory while the other player moves. Try L1/R1 to change hotbar slots. Disconnect and reconnect P2 under the same console user and check that P1 retains control.
6. Give each guest an identifiable item. Save and quit, close MCVR, reopen the same instance and world, and join with the same guests. Check inventory and location.

The PS5 user selects a controller slot. A separate local guest profile selects the Minecraft identity. Profiles live in the instance’s `config/couchcraft-profiles.json`. The world saves player data by UUID. Local guests can play without a separate Microsoft sign-in. For online play, [link a separate Java account for each guest](../docs/COUCH-ONLINE.md).

Fabric Couch Co-op uses the same Sodium-compatible Couchcraft build as Hybrid. Install **Sodium** for Minecraft 26.3 under **Mods → Browse** and restart. Existing instances can use it. The launcher keeps Vivecraft, Controlify, Sodium Extra, Iris, Vitrail and ImmediatelyFast disabled in TV-only mode. For simultaneous headset and TV play, use the separate [hybrid loader](../docs/HYBRID.md).

For problems, capture the live Minecraft log at `http://<PS5-IP>:8765/exceptions.log` and note the last successful step. Look for `[Couchcraft]` lines for controller detection, profile selection and joining.

## Profile skins

Use a guest name matching a Minecraft Java username. On joining a local world, MCVR looks up the name in this order.

1. An exact or lowercase PNG in `instances/<instance-id>/game/cachedImages/skins/`, such as `Player2.png`. Both host and guests can use these files. Use a 64×64 or legacy 64×32 Minecraft skin.
2. A previously downloaded skin in the `.mcvr` subfolder.
3. For guests, a public Java profile with that name, if **Couch Co-op → Mojang skin lookup** is enabled. This setting defaults to on and sends guest names to Mojang when no local override exists and the cache is missing or older than a day. Turn it off before joining guests to use only local and cached skins. The signed-in host keeps Minecraft’s normal skin unless overridden.

The skin affects appearance on this console only. Guest UUIDs and inventories stay with their local profiles. Rename a profile while it is inactive and rejoin to change the name used for lookup. If nothing matches, Minecraft supplies the fallback.

To test, join with a guest matching a known custom skin. Check the other player's view and the log for `Applied public skin`. Leave and rejoin with lookup disabled and check for `Applied cached skin`. Then add an override, rejoin and check for `Applied local skin`. Reopen the world for host changes.

## Creative inventory search · Test 42

Open the magnifying-glass tab in Creative. P2–P4 get a keyboard inside their own view. P1 can keep using the physical mouse and keyboard. Any controller can open or reopen the overlay with L3 or by clicking the search field.

| Control | Action |
| --- | --- |
| Left stick or D-pad | Point at a key |
| Cross | Press the highlighted key |
| Square / Triangle | Delete / space |
| R2, Options or Search | Apply the draft and return to items |
| Circle or L3 | Discard the draft |

To check isolation, leave P1 searching for `stone` and search for `oak`, `glass` and `wool` on P2–P4. Take an item on each screen, switch tabs on one controller and check that the others keep their results. The log records search refresh duration in microseconds without query text.

The headless Fabric check uses Minecraft 26.3 with empty test tags and omits the optional instrument registry. It exercises per-player grids and catalogue invalidation. Physical input, frame pacing and graphics still require console testing.
