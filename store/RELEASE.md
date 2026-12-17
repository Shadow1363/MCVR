# MCVR v0.5 • Shader Support

Play Minecraft Java 26.3 in PS VR2 with optional Vitrail shaders. MCVR now draws the wrist hotbar and menus after the shader pass in each eye. This release uses the same Test 28 package tested on PS5 Pro, title **PPSA73642**, version **00.005.028**.

## Get started

1. Back up your worlds. Extract **PPSA73642.zip** and install the complete PPSA73642 folder over v0.45. Keep your existing instances. You need your own Minecraft Java Edition account.
2. New **Fabric PSVR2** instances download Fabric API, Sodium, Sodium Extra, ImmediatelyFast and Vitrail. For an existing instance use **Mods → Approved → Apply VR preset → Confirm VR preset**. Skip this step if your shader setup already works.
3. Add a shader pack ZIP through the launcher's browser upload page under **Shaders**. Join a world with shaders off. Once the world settles, use Vitrail's pack selector to enable the pack. The default keyboard shortcuts are **I** to select and **K** to toggle.

The launcher checks compatible versions when installing preset mods. Applying the full preset can downgrade managed mods to resolve conflicts. **Approved** lists player reports. New combinations still need testing on hardware.

## Known limits

Shader support is experimental. A fresh launch with Complementary Reimagined r5.10.1 froze during testing. Turn shaders off before quitting and re-enable them after joining. If you get stuck, disable Vitrail in **Mods → Installed** before restarting Minecraft. Complementary Unbound r5.10.1 recovered from a brief pause on rejoin. Photon v1.4 and the tested Super Duper Vanilla ZIP failed to compile. Performance depends on the pack and settings. Base PS5 shader performance is unverified.

[Shader results and versions](https://github.com/Shadow1363/MCVR/blob/v0.5/docs/COMPATIBILITY.md#test-28-shader-reports) · [Support](https://github.com/Shadow1363/MCVR/blob/v0.5/SUPPORT.md) · [Build instructions](https://github.com/Shadow1363/MCVR/blob/v0.5/docs/BUILD.md) · [Credits](https://github.com/Shadow1363/MCVR/blob/v0.5/CREDITS.md)

Developers can download **MCVR-v0.5-sources.tar.gz** for the complete source trees. The OpenAL source and relink kit, build validation JSON and SHA256SUMS are attached.
