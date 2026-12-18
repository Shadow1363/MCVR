# MCVR stereo frame generation

## MCVR v0.6 in Minecraft

1. Install PPSA73642 (00.006.036) and keep a backup of your worlds and previous build. Put your own trusted file at `PPSA73642/lossless/Lossless.dll`. The launcher stereo test below is optional and does not switch on gameplay interpolation.
2. Start with 1024 pixels per eye and no shader pack. Open **VR Settings → PS VR2 & Sense → Display & Frame Gen**. Enable **Reduce TV updates**, **Native 120 Hz** and **FPS overlay**. Restart VR and note your baseline during gameplay.
3. Enable **Lossless 2x** or **Lossless 4x** and restart VR. Enabling either turns off the other and selects 120 Hz. The choice persists after successful initialization. Selecting 90 Hz or disabling 120 Hz switches off interpolation on the next VR start.
4. Compare the same scene. The overlay and F3 count completed game frames, generated frames and total stereo submissions each second. The last number in Hz is the selected output rate. Look for a positive FG count during movement. The first two eligible inputs warm up the history. Menus, long gaps and large pose changes reset it.
5. If response feels delayed or the image is unstable, disable the selected Lossless mode and restart VR. A startup or compute error disables interpolation. Keep the app open for log collection.

The live path uses separate eye histories at 50% optical flow resolution. In 2x mode the headset receives one midpoint before the original image. In 4x mode it receives three intermediate images at 25%, 50% and 75% of the interval with matching interpolated head poses, followed by the original stereo image.

**Adaptive 4x** defaults to on and only applies when Lossless 4x is selected. MCVR switches to 2x if 12 consecutive game frames average over 40 ms, and restores 4x when 48 frames average under 21 ms. Switch off Adaptive 4x to keep the fixed multiplier. The application skips Minecraft’s FPS limiter during tracked gameplay. Ghost-VR still paces headset submissions.

For a 120 Hz target, 4x needs 30 rendered pairs and 90 generated pairs per second. This includes the time spent computing and submitting the extra frames. At higher resolutions 4x can lower render FPS or increase input latency. Check the overlay while playing and compare the same scene in both modes.

The native log records `lsfg.live.multiplier 4` and `lsfg.live.start 0` on successful 4x startup. Divide `submit.render.x10`, `submit.generated.x10` and `submit.fps.x10` by ten to get rates. Menu frames bypass interpolation. Headset submissions count accepted frames and do not measure what the panel ultimately displays.

## Launcher diagnostic

Test 31 exercises the player-supplied shader chain on a private Vulkan device in the launcher. This opt-in test leaves Minecraft, its Vulkan device and headset presentation unchanged.

Test 30 on PS5 Pro reached the native test at 100% flow, then returned -1 before module parsing. Test 31 retains the selected path and passes the exact contents through a direct buffer. A positive lsfg.bytes value confirms that handoff. An lsfg.read.error line means the launcher failed to read the file.

## Run on PS5

1. Close MCVR, back up worlds and install the full PPSA73642 folder (00.006.036). Keep the previous build available.
2. Put your own trusted Lossless Scaling **Lossless.dll** in **PPSA73642/lossless/** beside the assets directory. The filename is case-insensitive. The app sees /app0/lossless. Use one file only. A different lsfg-vk.dll is unsupported. There is no DLL in the installation ZIP.
3. Before starting Minecraft, select **Settings → Lossless Scaling → Stereo test** and choose **Test 50% flow**. The menu defaults to Cancel. A missing file gives a message instead of a test. The test reads GPU shaders from the file without running Windows code. Only use an original file from a trusted installation.
4. Wait for the result in Settings and keep the launcher open for log collection. A passing run reports four stereo pairs. Repeat at 75% and 100% if stable. If the launcher closes, reopen it and collect psvr2.log before retrying. Do not share the DLL.

## Reading the results

Two independent 640 × 360 inputs show bright squares moving 24 pixels per frame on separate tracks. Each eye gets two warm-up frames, then four generated images. A midpoint needs the expected position, overlap and area. A stale input, swapped eye or plain dissolve should fail. The test never sends these images to the headset.

Look for T36 lsfg entries in psvr2.log. The expected sequence includes a positive byte count, modules 25, missing 0, chains 2, four midpoint.eyes values of 3 (left 1, right 2), passed 4 and result 0. Pair times in microseconds include queue submission, transfers and completion waits. They cannot predict gameplay FPS.

| Result | Interpretation |
| --- | --- |
| -1 through -5 | Missing, unreadable, invalid PE, missing shaders or translation failure, respectively |
| -6 | Vulkan initialization or feature check failed. Missing bits 0–7 mean FP16, int8, int16, extended storage formats, unformatted reads, unformatted writes, Vulkan memory model and device scope respectively. |
| -7 | Pipeline or image initialization failed. See native-stderr.log. |
| -8 | Staging allocation failed |
| -9 | Recording, submission or warm-up failed |
| -10 | At least one midpoint failed the pixel test |
| -11 | Invalid request or active headset session |

## Source and host checks

The ps5sx2 directory derives from [Swordpdf/PS5SX2](https://github.com/Swordpdf/PS5SX2/tree/6ca7271e90ae0b7907d602fdd2543ba1796edfb6/ps5/coreorbis/orbis-shims/lsfg), based on Eden and lsfg-vk. Copyright 2026 swordpdf and Eden Emulator Project, 2025 lsfg-vk. GPL-3.0-or-later. MCVR replaces the Vulkan header selection in lsfg_vk.h with a private device dispatch and dedicated allocator. The probe and synthetic fixtures adapt the [upstream tests](https://github.com/Swordpdf/PS5SX2/tree/6ca7271e90ae0b7907d602fdd2543ba1796edfb6/ps5/coreorbis/tests/lsfg).

On the macOS build host set VK_INCLUDE to Vulkan headers and VK_LOADER to a Vulkan library exporting vkGetInstanceProcAddr. Run bash lsfg/tests/check.sh with JDK 25 and the launcher dependencies in place. The test creates temporary stand-in shader resources, rejects a simple blend and accepts a known half-step translation. Neither host check measures the proprietary optical flow implementation. The next gate is console validation with a supported player file.
