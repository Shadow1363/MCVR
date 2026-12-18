# Hybrid VR + TV · Test 49

This experimental loader runs two players in a shared local Minecraft 26.3 world. P1 uses PS VR2 and Sense controllers. P2 uses a DualSense and the whole TV. The players share a JVM and audio. The existing Fabric PSVR2 and Fabric Couch Co-op instances keep their own modes.

## Retesting guest login

Reuse a Test 48 hybrid instance. On the first join, check that selecting a profile takes P2 into the world and that P1 can still move. Then leave as P2 and rejoin with the same profile. Test 49 keeps the loading screen but defers its forced redraw until the next normal TV pass. Look for `hybrid deferred guest screen` in the startup log. If P2 disconnects, check `/exceptions.log` for the first login packet error.

## First run

1. Start the headset and both Sense controllers. Optionally preload PS VR2 with L3 + R3 in the launcher.
2. Make a fresh instance with **Fabric Hybrid VR + TV**. Use the bundled mods. Leave shaders, frame generation and extra mods off to establish a baseline. Start with the Balanced preset.
3. Turn VR on in Minecraft and enter a new single-player world. Check that P1 can look around, move and open inventory. The TV should mirror P1 until a guest joins.
4. Press **Options** on the DualSense. Select or create a guest profile on the TV. Before VR starts the primary DualSense can control the flat menus. Once VR is active it is available for P2.
5. Face different directions. Verify that P1 sees stereo in the headset and P2 sees one full-screen flat camera. Open each inventory separately and test movement while the other player is in a menu.
6. Have P2 hold **Touchpad + Options** to leave. Check that the TV returns to mirroring P1. Press Options to rejoin and check the saved guest inventory.

Only one local guest is enabled. Turning off VR removes the guest. Hybrid online sign-in, four-player hybrid and shader compatibility are outside this test. TV refresh can differ from headset refresh.

## Diagnostics

Keep the app open after a problem. Check port 8765 on the console for `/startup-tail.log` and `/psvr2.log`. Look for `hybrid ready`, `hybrid TV join` and `hybrid TV frame` with its dimensions. Note which display failed, what each player was doing, and whether tracking continued.

## Desktop checks

After building the matching Vivecraft Fabric jar, run `VivecraftMod/gradlew -p couchcraft build hybridChecks` with Java 25. These checks load both mods and exercise the guest switch with simulated VR flags. They do not start a headset, present GPU frames or establish console performance.
