# ProsperoCraft PS VR2 roadmap

## Baseline and release policy

Keep [v0.1beta](https://github.com/Shadow1363/ProsperoCraft-PSVR2/releases/tag/v0.1beta) as the known working rollback. Test 06 on Fabric 26.3 needed L3 + R3 before Play. The tester reported working VR and Sodium. Record firmware, exact mods and settings on future tests. A successful package build alone does not establish headset compatibility.

## v0.2 • Clarity and controls

Test 07 • Implemented locally, awaiting console testing

- [x] Choose 1024, 1280, 1440 or 1600 square pixels per eye per instance. Change Vulkan allocations, copy dimensions, JNI validation and headset registration together. Keep 60 rendered frames per second with 120 Hz reprojection.
- [x] Measure actual successful submission intervals and stereo buffer cost. Report failures without poses or personal data.
- [x] Preload only the bundled PSVR2 instance. If initialization is interrupted, skip automatic retry and allow a deliberate L3 + R3 retry. Keep the in-game VR toggle manual.
- [x] Give Sense users a settings page for inventory, wrist reach, stick deadzone, aim pitch and haptics. Preserve the default controls and offer reset.

Before v0.2 release

- [ ] Add per-action remapping with conflict warnings, separate menu bindings, reset and live input testing. Cover drop, pick block, radial menu, chat, keyboard, recenter and mod bindings.
- [ ] Prototype a wrist inventory button with hover feedback. Keep Square as a reliable alternative. Check handedness, arm offset, trigger release and tracking recovery.
- [ ] Test full startup, controller disconnects, mode changes, repeated exits and recovery on hardware. Verify presets survive relaunch. Choose a default using the measurements below.
- [ ] Investigate GPU timestamps and memory counters. Keep CPU submission timing distinct from display refresh and GPU time.

### Measurement protocol

Use a backed-up disposable world, one fixed route, the same time of day and weather, the same Sodium build and no shaders. Hold Vivecraft Resolution at 100%, render distance at 8 chunks and simulation at 4. Warm up for one minute. Compare three 60-second runs at each size. Include nearby text, foliage, rapid turns and chunk loading. Record submission rate, slow frames, worst interval, tracking drops and perceived sharpness. Target 16.67 ms per rendered frame. Stop on discomfort or persistent visual errors.

| Eye size | Relative pixels | Three RGBA stereo buffers | Purpose |
|---|---:|---:|---|
| 1024 | 1.00× | 24 MiB | Baseline |
| 1280 | 1.56× | 37.5 MiB | Performance |
| 1440 | 1.98× | 47.46 MiB | Balanced trial |
| 1600 | 2.44× | 58.59 MiB | Quality trial |

These exclude render targets, depth, tracker, reprojection and memory alignment. After isolating resolution, evaluate 6/4, 8/4 and 10/5 render/simulation distances. Never silently overwrite player video settings.

## v0.3 • Frame pacing

Profile the Vulkan queue idle wait, stereo copies and spectator mirror. Test per-slot fences with explicit image lifetime checks. Explore dynamic internal resolution with hysteresis, mild sharpening and native 90 Hz only after measuring headroom. Preserve a fixed-size fallback.

## v0.4 • Mods and shaders

Build a compatibility matrix by exact game, loader, mod and pack version. Start with Sodium alone. Test Vitrail on a separate profile using a compatible Sodium version. The launcher flags several Sodium 0.9.3/0.9.4 builds with Vitrail 0.13.0-beta. Test lighting first, then shadows, water and bloom. Check both eyes, depth, reflections, temporal history and menus. Leave motion blur and depth of field off. Compare Lithium, FerriteCore, resource packs and entity culling individually.

## v0.5 • PS VR2 research

Probe Vulkan shading-rate support before implementing fixed foveation. Evaluate opt-in native gaze validity and latency with no raw gaze logs. Only pursue dynamic foveation if it reduces measured GPU work and falls back cleanly on tracking loss. Test touch sensing, adaptive triggers and contextual haptics independently.

## v1.0 • Stability

Require reproducible builds, onboarding, per-instance defaults, rollback, crash recovery, sustained play tests and a tested compatibility list. Keep desktop-only runtimes, OpenGL-only shaders on this Vulkan path, DLSS, passthrough and full skeletal hand tracking outside the current scope.
