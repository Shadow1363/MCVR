# MCVR shader experiments

These are optional v0.5 development packs for the [isolated shader test](../docs/V0.5-PLAN.md). Both use only the current scene color in the final pass, with opaque output. Clear preserves RGB. Daylight lifts dark midtones, adds subtle warmth and increases color separation. Neither pack supplies terrain, shadow, depth, temporal or player shaders.

Run `python3 shaders/build.py` from the repository root. Each ZIP under `build-display/shaders/` can be uploaded individually to the launcher's Shaders category. They contain only the two GLSL stages. No mods or proprietary binaries are included.

## Host check

After the [launcher build](../docs/BUILD.md), supply the [Vitrail 26.3 JAR](https://modrinth.com/mod/vitrail-shaders/version/Q3nKuPKJ) as `build-display/vitrail-263.jar`. Run `bash shaders/check.sh` with JDK 25 on Apple Silicon using Gradle's cached JOML 1.10.9 and LWJGL 3.4.3 natives.

CheckPack runs the launcher upload validator, loads the final program through Vitrail, verifies the scene color input and compiles both translated stages with shaderc. Automatic resource bindings and locations simulate host compilation only. This cannot verify the game’s pipeline layout, image orientation, stereo alignment, pack activation or PS5 performance. Check both eyes on hardware before claiming support.
