# MCVR v0.5.1 • Shader hands and menu fixes

This patch fixes two PS VR2 display issues reported in v0.5.

- **Hands and held items stay with the Sense controllers.** With Vitrail shaders enabled, an extra set of hands or items could appear in front of your face when using doors, trapdoors or held items. MCVR now skips that extra draw and keeps the tracked hands.
- **Menus hide Minecraft’s debug text and profiler chart.** Your selected overlays return when you close the menu. Inventory, the wrist hotbar and the pointer remain available.

A PS5 Pro player confirmed the fixes with the updated Vivecraft renderer. The shader test used BSL v10.1.9. Shader support remains experimental. See [pack compatibility and startup workarounds](https://github.com/Shadow1363/MCVR/blob/v0.5.1/docs/COMPATIBILITY.md#test-28-shader-reports).

## Update from v0.5

Back up your worlds and close MCVR. Extract **PPSA73642.zip** and install the complete **PPSA73642** folder over v0.5. Keep your existing Fabric PSVR2 instance, mods and shader packs. No preset refresh or separate Vivecraft download is needed.

Title **PPSA73642** · Content version **00.005.033** · Minecraft Java **26.3**

[Setup](https://github.com/Shadow1363/MCVR/blob/v0.5.1/README.md#first-launch) · [Support](https://github.com/Shadow1363/MCVR/blob/v0.5.1/SUPPORT.md) · [Build instructions](https://github.com/Shadow1363/MCVR/blob/v0.5.1/docs/BUILD.md) · [Credits](https://github.com/Shadow1363/MCVR/blob/v0.5.1/CREDITS.md)

Developers can download **MCVR-v0.5.1-sources.tar.gz** for the complete source trees. The OpenAL source and relink kit, build validation JSON and SHA256SUMS are attached.
