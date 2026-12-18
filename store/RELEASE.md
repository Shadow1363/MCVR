# MCVR v0.6 · Stereo frame generation

MCVR now remembers native 120 Hz after a successful startup. The FPS overlay shows rendered, generated and submitted stereo frames separately. Minecraft’s FPS limiter is bypassed during tracked VR gameplay. Headset pacing remains active.

## Setup

1. Back up your worlds and install the complete **PPSA73642.zip** app folder (version **00.006.036**). Minecraft Java Edition ownership is required.
2. For optional frame generation, place your own compatible **Lossless.dll** in **PPSA73642/lossless/**. No DLL or proprietary shader pack is included. The launcher stereo test is optional.
3. Open **VR Settings → PS VR2 & Sense → Display & Frame Gen**. Select **Lossless 2x** or **Lossless 4x**, enable **FPS overlay** and restart VR. Start at 1024 pixels per eye with shaders off.
4. **Adaptive 4x** defaults to on. It steps down to 2x under sustained load and returns to 4x after recovery. Disable it to keep fixed 4x.

## Performance and limitations

Frame generation is experimental and off by default. PS5 Pro testing confirmed fixed 2x and 4x. One fixed 4x sample at 1600 pixels per eye reached 73.5 stereo submissions per second. The new adaptive mode and limiter bypass passed local checks and still need console validation. A 120 Hz target does not guarantee 120 FPS. If you notice input delay or visual artifacts, disable generation and restart VR.

The launcher also offers experimental 7 GB and 8 GB Java heap presets. The default remains 4 GB. Shader packs can still stall during world loading. Join with shaders off before enabling them.

[Setup and logs](https://github.com/Shadow1363/MCVR/blob/v0.6/lsfg/README.md) · [Compatibility](https://github.com/Shadow1363/MCVR/blob/v0.6/docs/COMPATIBILITY.md) · [Credits](https://github.com/Shadow1363/MCVR/blob/v0.6/CREDITS.md) · [Build instructions](https://github.com/Shadow1363/MCVR/blob/v0.6/docs/BUILD.md)
