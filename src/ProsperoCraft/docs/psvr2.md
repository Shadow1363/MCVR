# PS VR2 prototype for ProsperoCraft

This is an experimental set of local forks for Minecraft Java 26.3, Fabric and Java 25. The Fabric JAR alone cannot drive a headset on stock ProsperoCraft. A local Test 06 package has been built from the matching 316 relink kit. Test 02 launched on console but reported -3 during VR activation. Test 06 awaits hardware verification. Apply the ps5-java25-homebrew patch to d4da365 and the accompanying Ghost-VR patch to the base revision below before building.

The launcher polls Sense ports independently of headset startup. Release buttons and center the sticks to arm input. Cross selects, Circle goes back, grips switch tabs and triggers change pages. The launcher releases its own handles before gameplay.

Ghost-VR now requests a clean initialization thread and clears failed startup state during shutdown. Vivecraft reports the failing stage, native return code and firmware when available. On -3 or -5 the first four floats of the open result carry the stage, high and low halves of the code and upper firmware word. ## Test 06 display and input

Test 05 registered both Sense controllers after the L3 + R3 preload. The headset stayed in cinema mode because video.enable returned 0x80290019. Test 06 uses Ghost-VR's PS5XR VR-only title profile. The console may require the headset even to open this build. Keep Test 05 for rollback. This change is unverified on hardware.

1. Back up the folder containing your worlds and instances (`/data/ProsperoCraft` or `/download0/ProsperoCraft`). Fully close the previous app and reinstall the complete PPSA99874 folder including sce_sys/param.json. Turn on the configured headset and both controllers before starting Test 06.
2. In the launcher press **L3 + R3** together, wait for the notification and release both. Play your existing Fabric 26.3 instance named **psvr2**. Use the bundled Vivecraft mod. A separate Vivecraft JAR takes precedence.
3. In Minecraft move either Sense stick to take over the cursor. Cross or R2 selects and Circle goes back. The bundled instance skips Controlify and its keyboard add-on for this run. Installed files stay in place. Mods requiring Controlify may prevent launch.
4. Select **PS VR2 (ProsperoCraft)** and **Standing**. Turn VR on manually. Release the trigger and center both sticks. The flat cursor should disappear. Point the main hand at the menu and click with R2 or Cross (default right hand). Check that the view surrounds you and moves with your head. Stop if the view freezes or feels wrong.
5. On a trusted network open `http://<PS5-IP>:8765/psvr2.log` while the app is running. Share only the latest T06 lines. Keep the port private. After a crash reopen just the launcher.

Look for early.result 0, video.enable 0, video.configure 0, video.scanout 0 and frame.submit 0. S19 identifies a rejected VR mode switch, S20 a configuration failure and S21 a display clock timeout or error. S21 success confirms advancing vblanks. Only a headset test can confirm the stereo view. flat.sense indicates connected hands in the flat menu. frame.sense reports tracked hands in VR. Values 0, 1, 2 and 3 mean neither, left, right and both. A value of 4 means hand sampling is disabled (check Standing and view-only settings).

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

## Source map

| Checkout | Base | Role |
| --- | --- | --- |
| [ProsperoCraft](https://github.com/mateo-cogeanu/ProsperoCraft) | 4c65ac123fde8e09553fca636a0fa6258efbe191 | Starts the embedded JVM and registers native methods in ClientStartup25. The new optional callback owns one headset session. |
| [VivecraftMod](https://github.com/Vivecraft/VivecraftMod) | 64ab33eb730962d7764000c49250c174742ffed6 | Supplies the stereo game passes, UI and camera transforms. The new provider reuses NullVR's seated input plumbing and eye targets, replacing simulated head poses and SteamVR submission. |
| [Ghost-VR](https://theghostonline.dev/theghostonline/Ghost-VR) | 676174a94f62cd0e0cc505efd60c35e051ded1d6 | PS5XR's psvr2.c and core/gvr_stats.c provide the headset interface. Retain upstream GPL notices. No PC streaming or OpenXR server is used. |
| [VIVR](https://github.com/thenayr/vivr) | 8ae6a3d95cfe92c7b1ecc2da70ddd59f87a7d452 | Reference for headset timing and reprojection in native/m3b3/vr.inc. Its title-specific loader and game patches are excluded. |

## Frame path

With VR disabled, choose **PS VR2 (ProsperoCraft)** under **VR Plugin**, select Standing for Sense or Seated for DualSense and then enable VR. The mod resolves the system loader's ClientStartup25.psvr2 method. Operations 0, 1, 2 and 3 open, begin, submit and close. Open returns outward, inward, upper and lower FOV tangents and lens separation in metres. Begin returns a slot and seven floats (position in metres followed by quaternion XYZW). Slot 3 means tracking is unavailable. Negative results report failures.

The provider uses the tracked device pose plus symmetric half-IPD eye offsets. It mirrors the horizontal projection tangents for the right eye. It copies two 1024-square RGBA8 Vulkan textures into one 2048 by 1024 output buffer, using three dedicated coherent mappings (24 MiB total). A queue idle wait protects submission and will need profiling. The headset receives the original predicted display time and device pose for reprojection. The requested mode is 60 rendered frames per second with 120 Hz output. Actual performance is unknown.

Operation 4 begins a tracked frame with two additional 11-float records (physical left, then right). Each record contains validity, position XYZ, quaternion XYZW, button mask and stick XY. Only connected, tracked Ghost-VR source 1 is accepted. Pose samples use the same prediction time as the head. Ghost-VR handles trigger thresholds. Vivecraft applies the PS5XR default 32-degree local pitch, forwards hand transforms to updateAim, and drives movement, turning, grip, gameplay and GUI actions. Buttons held across tracking and menu changes require release. Sticks must return to center.

Operations 8 and 9 sample untracked Sense controls and present the flat menu cursor. Operation 7 consumes a one-shot launcher request for early preparation. Operations 5 and 6 submit left and right rumble, limited to 250 ms and coalesced per hand. Ghost-VR accepts amplitude and duration without a frequency parameter. Rumble is stopped on tracking loss or shutdown. Finger tracking, adaptive triggers, gaze and dynamic resolution are outside this build. Eye alignment, orientation, comfort, DualSense controls, queue synchronization, available direct memory and headset permissions all need console verification. Ghost-VR's full title environment is absent. A successful link does not establish that PS5 system services will accept the app.

## Reproduce

Use the four sibling checkouts above. For clean copies, apply the corresponding patch from the workspace with git apply inside each fork. Set JAVA_HOME to JDK 25 and put its bin directory on PATH. In VivecraftMod, these local.properties entries restrict Gradle to the Fabric target.

    project.build.excludeForge=true
    project.build.excludeNeoforge=true

    sh gradlew :fabric:build --no-daemon

The output is build/libs/vivecraft-26.3-1.3.19-fabric.jar. Test 06 bundles this mod at assets/java25/ports/vivecraft-psvr2.jar and loads it through fabric.addMods only for a Fabric 26.3 instance named PSVR2. It leaves any existing Vivecraft installation in control. Fresh test instances default to standing PS VR2 with VR off.

From ProsperoCraft, run the following checks. The second requires LLVM clang, clang++, ld.lld and PS5_SDK pointing to the payload SDK root.

    sh tests/psvr2/run.sh
    sh tests/psvr2/check-sdk.sh
    python3 tools/package_client_121.py --help

The mock test uses a real JVM with a simulated headset. It checks malformed buffers, failed output startup, asymmetric optics, timing, skipped passes, tracking loss, invalid poses, duplicate submission and teardown. The isolated SDK test uses host JDK header declarations for JNI and links against PS5 stubs. Both passed locally. The Fabric JAR passed an archive integrity and class presence check. No game was launched.

For the complete app, add the following options to the upstream client packaging command, keeping its required runtime and artifact arguments.

    --app-version 01.000.316 --psvr2 ../Ghost-VR --check-only

This historical build path requires the exact 204 package and kit and a separately built runtime. Test 06 instead reuses the 316 release module image and matching native relink inputs, replacing the main object and rebuilding the Java startup classes. Keep this build separate from the published 316 release. The new switch compiles the headset backend and registers the bridge. Omit it for a flat build. The local test executable passed integrity inspection. Its unmodified control reproduced the upstream eboot.bin exactly, though intermediate symbols differed. Installation remains untested.

## Console validation order

1. Use a fresh 26.3 Fabric instance named PSVR2 and a disposable world. Confirm ordinary flat startup first. Test 06 includes the modified mod. Do not add another copy.
2. With Vulkan active and Standing selected, verify missing-headset handling. Check the log for bridge lookup, tracker initialization, VR port and registration errors. An unsupported system configuration may prevent output.
3. With the headset ready, verify the menu in both eyes, correct eye order, vertical orientation, scale, yaw and positional tracking. Stop immediately if the picture freezes, diverges or moves incorrectly.
4. Verify Sense poses, handedness, controls and seated DualSense fallback, pause and resume, tracking loss, VR off/on and clean exit. Measure missed frames and memory before raising resolution.
