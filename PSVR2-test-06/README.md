# ProsperoCraft PS VR2 Test 06 • Headset output and Sense menus

Experimental local PS5 homebrew build. Hardware testing is pending. This build uses the same PPSA99874 title ID and 01.000.316 compatibility version as Test 05 and the original app. Installing it can replace either one.

## Test 06 display and input

Test 05 registered both Sense controllers after the L3 + R3 preload. The headset stayed in cinema mode because video.enable returned 0x80290019. Test 06 uses Ghost-VR's PS5XR VR-only title profile. The console may require the headset even to open this build. Keep Test 05 for rollback. This change is unverified on hardware.

1. Back up the folder containing your worlds and instances (`/data/ProsperoCraft` or `/download0/ProsperoCraft`). Fully close the previous app and reinstall the complete PPSA99874 folder including sce_sys/param.json. Turn on the configured headset and both controllers before starting Test 06.
2. In the launcher press **L3 + R3** together, wait for the notification and release both. Play your existing Fabric 26.3 instance named **psvr2**. Use the bundled Vivecraft mod. A separate Vivecraft JAR takes precedence.
3. In Minecraft move either Sense stick to take over the cursor. Cross or R2 selects and Circle goes back. The bundled instance skips Controlify and its keyboard add-on for this run. Installed files stay in place. Mods requiring Controlify may prevent launch.
4. Select **PS VR2 (ProsperoCraft)** and **Standing**. Turn VR on manually. Release the trigger and center both sticks. The flat cursor should disappear. Point the main hand at the menu and click with R2 or Cross (default right hand). Check that the view surrounds you and moves with your head. Stop if the view freezes or feels wrong.
5. On a trusted network open `http://<PS5-IP>:8765/psvr2.log` while the app is running. Share only the latest T06 lines. Keep the port private. After a crash reopen just the launcher.

Look for early.result 0, video.enable 0, video.configure 0, video.scanout 0 and frame.submit 0. S19 identifies a rejected VR mode switch, S20 a configuration failure and S21 a display clock timeout or error. S21 success confirms advancing vblanks. Only a headset test can confirm the stereo view. flat.sense indicates connected hands in the flat menu. frame.sense reports tracked hands in VR. Values 0, 1, 2 and 3 mean neither, left, right and both. A value of 4 means hand sampling is disabled (check Standing and view-only settings).

## Default controls

| Input | Action |
|---|---|
| Left stick / L3 | Move / sprint |
| Right stick horizontal / vertical | Turn / cycle hotbar |
| R3 | Teleport when Vivecraft enables it |
| R2 / L2 | Attack or mine / use or place |
| R1 / L1 | Contextual interaction with that hand, or grab when climbing is enabled |
| Cross / Circle | Jump / crouch |
| Square / Triangle | Inventory / swap offhand |
| Tap Options | Menu or back |
| Menu | Point with the right hand. R2 or Cross clicks, L2 right-clicks, L1 acts as Shift, right stick scrolls and Circle goes back. |
| Virtual keyboard | Trigger selects and grip shifts for each hand |

Vivecraft's reverse-hands setting swaps the primary and secondary hands. Swap Controls also exchanges stick roles when hands are reversed. The face buttons retain their physical positions. Release held buttons and center sticks after tracking returns or menus change. Rumble uses amplitude and duration, without frequency control or adaptive trigger effects. Finger tracking is outside this build.

## Diagnostics

Look for PS5_PSVR2 BUNDLED in the launcher log. EXISTING_MOD means a separate installed Vivecraft copy took precedence. OFF means the instance name, loader or game version did not match. Check for left and right Sense tracking messages in Vivecraft and tracker registration results in the native log. A missing hand does not use an emulated DualSense pose. The last rendered pose can remain visible when tracking is lost.

If VR fails, photograph the full error including the stage, hexadecimal code and FW field. Alternatively, share the dedicated file `/data/ProsperoCraft/reports/psvr2.log` or the fallback `/download0/psvr2.log`. It rolls over at about 64 KiB. Firmware is queried automatically when you enable VR. A failed query can leave FW at zero. No manual lookup is needed.

For launcher issues, look for menu.left and menu.right entries. For startup, find the latest init.begin through init.result. The line before init.result usually identifies the underlying service error. The final -3 is the bridge's summary. The dedicated log excludes account details and pose samples. Keep full system logs private.

| Stage | Operation |
|---|---|
| S00 | General events, firmware and controller status |
| S01 | Initial user |
| S02–S05 | Hmd2 and VrTracker2 loading and function resolution |
| S06–S08 | Hmd2 initialization, field of view and headset open |
| S09–S12 | Tracker memory query, allocation, initialization and headset registration |
| S13–S15 | Reprojection work and display memory, then initialization |
| S16–S17 | VR output port and eye buffer registration |
| S18 | VR worker creation failed. Check init.thread.errno and init.thread.create. |

## Verification

Host tests use a simulated headset and Sense data. The SDK link, launcher tests, JNI frame and controller tests, hand state tests, Fabric build and executable integrity inspection passed. The untouched release relink reproduced the original eboot.bin exactly. The intermediate symbol-bearing ELF differed with local LLD 23.1.7 versus the kit's 22.1.7. The build used the same locally built PS5_Vulkan converter as Test 04. The ZIP is checked against the 316 release contents. No console performance, controller registration, aim calibration, haptics or game compatibility has been verified.

The local build-display directory contains the compile, link, test and package scripts and symbols. The sibling inputs directory holds the 316 release and relink kit. The patches here apply to ProsperoCraft 4c65ac1, VivecraftMod 64ab33e Ghost-VR 676174a and ps5-java25-homebrew d4da365. They include all six test iterations.
