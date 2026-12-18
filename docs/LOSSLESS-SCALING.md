# Stereo frame generation in v0.6

[Setup and troubleshooting](../lsfg/README.md) · [Credits and source revision](../CREDITS.md#stereo-frame-generation)

MCVR uses the GPL-licensed PS5SX2 backend with separate Vulkan histories for the two eyes. It reads shader resources from the player's own compatible Lossless.dll. No DLL or proprietary shader data ships with MCVR. The launcher test checks synthetic images. Enable live generation separately inside Minecraft.

## PS5 Pro observations

At 1600 pixels per eye, Test 34 recorded a sample of 31.2 rendered and 31.2 generated stereo frames per second in 2x mode. Test 35 recorded 18.3 rendered and 55.1 generated, with 73.5 submissions per second in fixed 4x mode. Counters are rounded separately. These are individual windows in different sessions. Neither establishes sustained performance or panel delivery.

Build 36 adds adaptive switching and skips Minecraft's limiter during tracked gameplay. The local tests cover the switching thresholds, stereo timestamps, pose interpolation and buffer rotation. Console performance with adaptive switching and heavy shader packs is unverified. A 120 Hz mode does not guarantee 120 submissions per second.
