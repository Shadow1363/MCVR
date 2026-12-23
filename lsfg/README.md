# MCVR stereo frame generation

## Test 107 on PS VR2

1. Back up your worlds and use your own compatible `PPSA73642/lossless/Lossless.dll`. The app does not include this file. Check **Settings → Lossless Scaling**. Press X to refresh. **Found** confirms file presence only.
2. In Minecraft, open **VR Settings → PS VR2 & Sense → Display & Frame Gen → Lossless**. Choose a mode, save and restart VR. Older 2x and 4x switches are retired. The new slider starts at Off.
3. Test one player, initially without shaders. Once stable, repeat the same scene with your shader pack. With VR and a TV guest, switch off Vitrail shaders before the guest joins and keep them off during play. The shared shader targets repeatedly resize during hybrid play, and a tester saw a crash in the Sodium and Vitrail chunk renderer.
4. Check the FPS overlay while moving around in a world. Look for a positive FG count. The last number in Hz is the output mode. The first two eligible inputs warm up the history. Menus, long gaps and large pose changes reset it.

| Slider | Behavior after restarting VR |
| --- | --- |
| Off | No generated frames. Full resolution uses the 60 fps baseline. |
| 2x | One intermediate frame per rendered stereo pair. |
| 4x | Three intermediate frames per pair. At 120 Hz, fixed 4x leaves room for at most 30 real frames per second during continuous interpolation. |
| Auto | Starts at 4x and falls back to 2x when 12 rendered intervals average over 36 ms. |

Enabling generation selects 120 Hz and turns on the FPS overlay. Switching to 90 Hz or disabling 120 Hz clears generation. If you experience artifacts or delay, set Lossless to Off and restart VR. A startup or compute error disables interpolation. Recheck both your file and the VR log.

The 2000 × 2040 profile uses separate eye histories with 50 percent optical flow resolution. Each stereo row has 4000 visible pixels and 96 padding pixels. Both eyes remain at the selected resolution. Generating extra frames takes time and does not guarantee 120 fps.

For a 120 Hz target, 4x needs 30 rendered pairs and 90 generated pairs per second. This includes the time spent computing and submitting the extra frames. At higher resolutions 4x can lower render FPS or increase input latency. Check the overlay while playing and compare the same scene in both modes.

The native log records `lsfg.live.multiplier 4` and `lsfg.live.start 0` on successful 4x startup. Divide `submit.render.x10`, `submit.generated.x10` and `submit.fps.x10` by ten to get rates. Menu frames bypass interpolation. Headset submissions count accepted frames and do not measure what the panel ultimately displays.

Test 107 uses the VR port refresh counter for active interpolation. A late frame can use the current refresh and reserve one more. Missed refreshes never accumulate. Startup, missing timing information and ordinary rendering use the original pacing. Check `lsfg.pace.vblank` for the first clock sample and `lsfg.pace.sleep.us` for average requested sleep per headset frame. `lsfg.pace.begin.us` measures acquisition after that sleep.

## Source and host checks

The ps5sx2 directory derives from [Swordpdf/PS5SX2](https://github.com/Swordpdf/PS5SX2/tree/6ca7271e90ae0b7907d602fdd2543ba1796edfb6/ps5/coreorbis/orbis-shims/lsfg), based on Eden and lsfg-vk. Copyright 2026 swordpdf and Eden Emulator Project, 2025 lsfg-vk. GPL-3.0-or-later. MCVR replaces the Vulkan header selection in lsfg_vk.h with a private device dispatch and dedicated allocator. The probe and synthetic fixtures adapt the [upstream tests](https://github.com/Swordpdf/PS5SX2/tree/6ca7271e90ae0b7907d602fdd2543ba1796edfb6/ps5/coreorbis/tests/lsfg).

On the macOS build host set VK_INCLUDE to Vulkan headers and VK_LOADER to a Vulkan library exporting vkGetInstanceProcAddr. Run bash lsfg/tests/check.sh with JDK 25 and the launcher dependencies in place. The test creates temporary stand-in shader resources, rejects a simple blend and accepts a known half-step translation. Neither host check measures the proprietary optical flow implementation. The next gate is console validation with a supported player file.
