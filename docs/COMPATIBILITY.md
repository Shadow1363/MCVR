# Mod compatibility

MCVR targets Minecraft Java 26.3 with Fabric and bundled Vivecraft. The following combinations have been reported working by players. Test 25 ran on PS5 Pro at 1024 pixels per eye with a 6 GB Java heap and native 120 Hz selected. Exact mod versions were unavailable in the performance logs.

| Mod or feature | Reported support | Notes |
| --- | --- | --- |
| Vitrail | Experimental | Test 27 rendered the world with shaders but lost menus and the wrist hotbar. [Test 28](../PSVR2-test-28/README.md) awaits a headset retest. |
| Sodium | Working in VR | Tested again on Test 25 alongside Sodium Extra and ImmediatelyFast. |
| Sodium Extra | Working in VR | The FPS overlay can count multiple render passes per headset frame. |
| ImmediatelyFast | Working in VR | Tested in the same mod set. Individual performance gains were not measured. |
| Proximity voice chat | Reported working in multiplayer | Exact voice chat mod and version still need confirmation. |
| Fast Loader | Launched alongside Sodium in an earlier test | No isolated performance or stability test yet. |

### Reading FPS in VR

[Sodium Extra’s Minecraft 26.3 counter](https://github.com/FlashyReese/sodium-extra/blob/aba03dc8e8bf1d85f7c62b13e5450f5f06c54d9d/common/src/main/java/me/flashyreese/mods/sodiumextra/mixin/fps/MixinGameRenderer.java#L10-L15) samples every call to `GameRenderer.render()`. Vivecraft can render the interface and each eye separately. At 120 stereo frames per second, three calls per frame explain an overlay reading near 360. Other views may change the pass count, so avoid using a fixed divisor.

For headset delivery, divide `submit.fps.x10` by 10 in the PS VR2 log. For panel refresh, divide `video.vblank.hz.x10` by 10. The [Test 25](../PSVR2-test-25/README.md) capture averaged 113.9 stereo submissions/s across 26,700 intervals, rising to 119.7 over the final 11,700 intervals with 119.8 Hz measured refresh. This is one run with occasional dips. It does not isolate the effect of any mod.

### Test 27 preset

[New Fabric PSVR2 instances](../PSVR2-test-27/README.md) automatically install Fabric API, Sodium, Sodium Extra, ImmediatelyFast and experimental Vitrail. Open **Mods → Approved** from Browse or Installed to see player-tested performance mods. Choose **Apply VR preset** to switch an existing VR installation. Installing a preset mod rechecks current Modrinth releases against enabled preset mods. Apply the full preset again to check for updates without waiting for a new MCVR build. Approved describes prior player reports, not a hardware certification of these exact versions.

### Installation and reporting

The launcher skips Controlify and its keyboard add-on for the bundled VR instance. Avoid duplicate Vivecraft installations. **Keep shaders disabled for normal play.** A player reported crashes and a partially blocked VR view with shaders. The cause and affected packs are unconfirmed.

**Working mod reports** should include exact versions, dependencies and a project link. Try one change at a time in a backed-up world. Check both eyes, moving and turning, menus, world loading and a full relaunch. [Send a report](../SUPPORT.md).

**Known limitations** include inconsistent controller vibration, experimental adaptive trigger feedback and a standing-only control mode. Eye tracking and foveation are disabled.
