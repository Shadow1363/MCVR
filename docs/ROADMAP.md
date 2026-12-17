# MCVR roadmap

**Current release · [v0.45](https://github.com/Shadow1363/MCVR/releases/tag/v0.45)** — [Test 25](../PSVR2-test-25/README.md) introduced a one-session native 120 Hz trial and an optional 6 GB heap. The PS5 Pro run at 1024 per eye averaged 113.9 stereo submissions/s and reached 119.7 over the final 98 seconds. No shader performance claim follows from this run.

| Version | Focus | What counts as success |
| --- | --- | --- |
| v0.5 | [Shaders](V0.5-PLAN.md) | A documented shader configuration runs in both eyes through reload, world changes and restart. |
| v0.6 | [Lossless Frame Gen](V0.6-PLAN.md) | A demanding scene sustains 120 Hz output with separate counts for rendered, generated and repeated frames. |
| v0.7 | [Quest support](V0.7-PLAN.md) | One named Quest model plays a world streamed from PS5 with tracked controllers and audio. |
| v0.8 | Controls and gameplay | Remapping and wrist inventory work for both handedness settings. |
| v0.9 | [Eye tracking and feedback](V0.9-PLAN.md) | Opt-in tracking and hardware-specific feedback pass repeatable tests. |
| v1.0 | Stability | Reliable upgrades, recovery and documented hardware coverage. |

## v0.5 • Shaders

Start with [Clear and Daylight](V0.5-PLAN.md) in an isolated Fabric PSVR2 instance. Then test a full shader pack with shadows and water. Publish exact loader, pack and mod versions with separate base PS5 and PS5 Pro results. Keep shaders opt-in.

## v0.6 • Lossless Frame Gen

[Target 60 rendered plus 60 generated stereo pairs per second](V0.6-PLAN.md) for heavier shaders and quality mods. Compare against existing reprojection and native modes. Resolve integration and distribution rights before shipping. Preserve native rendering if the experiment misses its latency or visual targets.

## v0.7 • Quest support

[Adapt Ghost-VR’s remote backend](V0.7-PLAN.md) for the native PS5 game. Prove streaming and tracking before combining it with shaders or frame generation. Keep local PS VR2 play independent of network availability.

## v0.8 • Controls and gameplay

- [ ] Add per-action remapping with conflict warnings, separate menu bindings, reset and live input testing. Cover drop, pick block, radial menu, chat, keyboard, recenter and mod bindings.
- [ ] Prototype a wrist inventory button with hover feedback. Keep Square as a reliable alternative. Check handedness, arm offset, trigger release and tracking recovery.

Explore touch sensing independently. Keep the existing Sense guide in sync with any changed bindings.

## v0.9 • Eye tracking and feedback adjustments

Follow the [v0.9 plan](V0.9-PLAN.md) for calibration, wrist HUD experiments, independent motor diagnostics and the conditions for revisiting foveation.

## Compatibility across releases

Record game, loader and mod versions. Use Sodium as the initial comparison. Compare Lithium, FerriteCore, resource packs and entity culling individually. Optional shader tests belong in a separate profile. Check stereo alignment, depth, reflections, temporal history and menus before reporting a pack as compatible.

### Optional mod preset after shader testing

- [ ] Test shader compatibility first using the [reported working mods](COMPATIBILITY.md) as a baseline. Record exact versions and dependencies, and compare both eyes with shaders off and on.
- [ ] Later, offer an opt-in Fabric PSVR2 preset with Sodium, Sodium Extra and ImmediatelyFast. Verify compatible versions, download permissions and clean installation before enabling it. Offer proximity chat separately once the mod and server requirements are confirmed. Preserve existing instances and keep shader packs player-selected.

## v1.0 • Stability

- [ ] Test full startup, controller disconnects, mode changes, repeated exits and recovery on hardware. Verify presets survive relaunch. Review the default using the measurement protocol above.

Require reproducible builds, onboarding, per-instance defaults, rollback, crash recovery, sustained play tests and a tested compatibility list. Keep desktop-only runtimes, OpenGL-only shaders on this Vulkan path, DLSS, passthrough and full skeletal hand tracking outside the current scope.

## Release history and measurement protocol


Keep [v0.1beta](https://github.com/Shadow1363/MCVR/releases/tag/v0.1beta) as the known working rollback. Test 06 on Fabric 26.3 needed L3 + R3 before Play. The tester reported working VR and Sodium. Record firmware, exact mods and settings on future tests. A successful package build alone does not establish headset compatibility.

### v0.2 • Clarity and controls

[Test 10 • Released and console-tested](../history/RELEASE.md)

- [x] Choose 1024, 1280, 1440 or 1600 square pixels per eye per instance. Change Vulkan allocations, copy dimensions, JNI validation and headset registration together. Keep 60 rendered frames per second with 120 Hz reprojection.
- [x] Measure actual successful submission intervals and stereo buffer cost. Report failures without poses or personal data.
- [x] Preload only the bundled PSVR2 instance. If initialization is interrupted, skip automatic retry and allow a deliberate L3 + R3 retry. Keep the in-game VR toggle manual.
- [x] Give Sense users a settings page for inventory, wrist reach, stick deadzone, aim pitch and haptics. Preserve the default controls and offer reset.

#### Measurement protocol

Use a backed-up disposable world, one fixed route, the same time of day and weather, the same Sodium build and no shaders. Hold Vivecraft Resolution at 100%, render distance at 8 chunks and simulation at 4. Warm up for one minute. Compare three 60-second runs at each size. Include nearby text, foliage, rapid turns and chunk loading. Record submission rate, slow frames, worst interval, tracking drops and perceived sharpness. Target 16.67 ms per rendered frame. Stop on discomfort or persistent visual errors.

| Eye size | Relative pixels | Three RGBA stereo buffers | Purpose |
|---|---:|---:|---|
| 1024 | 1.00× | 24 MiB | Baseline |
| 1280 | 1.56× | 37.5 MiB | Performance |
| 1440 | 1.98× | 47.46 MiB | Balanced trial |
| 1600 | 2.44× | 58.59 MiB | Quality trial |

These exclude render targets, depth, tracker, reprojection and memory alignment. After isolating resolution, evaluate 6/4, 8/4 and 10/5 render/simulation distances. Never silently overwrite player video settings.

### v0.3 • MCVR and PS VR2 feedback

The [Test 15 candidate](../history/PSVR2-test-15/README.md) introduces MCVR branding and fixes the slider formatting errors. The [original plan](V0.3-PLAN.md) records the experiments. Eye tracking is disabled. Controller motor vibration is unverified. Shader packs remain player-managed.

- [x] Add GPU timestamps and memory counters. Keep CPU submission timing distinct from display refresh and GPU time.

### v0.4 • Frame pacing and optimization

[Test 20](../PSVR2-test-20/README.md) adds launcher memory presets and heap samples. [Test 21](../PSVR2-test-21/README.md) defaults to 4 GB, keeps 3 GB for recovery and retains the experimental 5 GB option. Check the default on a base PS5.

[Test 19](../PSVR2-test-19/README.md) adds optional batched eye copies and CPU timing for queue idle, copy recording, submissions and TV mirror setup. Compare both modes on hardware before choosing a default.

[Test 22](../PSVR2-test-22/README.md) adds optional graphics queue timestamps and a one-session native 90 Hz experiment. Compare the measured VR port cadence, successful submissions and p95 frame intervals at 1280 before evaluating 1440. Keep 60 FPS with 120 Hz reprojection as the default.

[Test 23](../PSVR2-test-23/README.md) keeps native 90 Hz selected after a successful start and tests reduced TV updates. In Test 22 the PS5 Pro VR port ran at 89.9 Hz with a median 59.9 app submissions per second at 1024 per eye. Raising Minecraft’s FPS limit to Unlimited did not lift the cap. On PS5 Pro at 1024 pixels per eye with a 5 GB heap, the median submission rate was 59.9 FPS across 12 full TV update windows and 89.8 FPS across 30 reduced TV update windows. Occasional dips remained. Base PS5 results are pending.

Use measured headroom to decide whether to test per-slot fences with explicit image lifetime checks, dynamic internal resolution with hysteresis or mild sharpening. Preserve a fixed-size fallback.
