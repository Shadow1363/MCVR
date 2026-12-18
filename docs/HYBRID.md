# Hybrid VR + TV · Test 51

This experimental loader runs two players in a shared local Minecraft 26.3 world. P1 uses PS VR2 and Sense controllers. P2 uses a DualSense and the whole TV. The players share a JVM and audio. The existing Fabric PSVR2 and Fabric Couch Co-op instances keep their own modes.

## TV output with the headset worn

Test 50 skipped the hardware mirror during startup and the console rejected VR mode at S19 with `0x80290019`. Test 51 preserves the usual mirror setup until the first successful stereo submission. Hybrid then asks the headset runtime to release the TV. The regular PS VR2 loader keeps the mirror enabled.

Check `/psvr2.log` for `mirror.enable 0`, `video.enable 0`, `video.scanout 0`, `output.firstStereo 1` and `mirror.disable 0` in order. A nonzero disable result means the runtime refused the switch. The game leaves the mirror state intact for shutdown and avoids retrying on every frame.

Keep the headset on during the join. Verify that the TV shows the profile picker, then P2’s world. Have P1 turn their head while P2 stands still and check that only P1’s view moves. The entry `output.hybridTV 1` in `/psvr2.log` records the requested route. It cannot confirm the physical TV image.

## Retesting guest login

Reuse an existing hybrid instance. On the first join, check that selecting a profile takes P2 into the world and that P1 can still move. Then leave as P2 and rejoin with the same profile. Test 49 introduced a fix that keeps the loading screen but defers its forced redraw until the next normal TV pass. Look for `hybrid deferred guest screen` in the startup log. If P2 disconnects, check `/exceptions.log` for the first login packet error.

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
