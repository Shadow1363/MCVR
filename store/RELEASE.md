# MCVR v0.8.2 · Multiplayer shaders (beta)

**Split-screen shaders are in beta.** Two players rendered shaders together in a local PS5 world. Shadows can still move incorrectly in one view, and some packs can freeze the game. Online servers, larger groups and hybrid VR + TV have limited shader testing.

## Try it in Couch Co-op

1. Back up your worlds and install **PPSA73642.zip** (00.008.058). If you already installed Test 58, you have this build.
2. In **Fabric Couch Co-op**, choose **Mods → Approved → Apply shader preset → Confirm preset**. For the tested setup, disable ImmediatelyFast under **Mods → Installed** before launching.
3. Start with shaders off, let both players join the same world, then enable a pack in Vitrail. Turn shaders off before quitting. If freezing persists, disable Vitrail under **Mods → Installed**.

The test setup used Vitrail 0.13.0-beta, Sodium 0.9.2 and Sodium Extra 0.9.5. Avoid Body Camera Shader v1.6.2 for now. It rendered and then froze during testing.

## What changed

- Couchcraft tracks each player's camera history and refreshes shadows per view. This may lower frame rates.
- The launcher checks for the Vitrail and Sodium mismatch that caused crashes on world entry.
- Highlight a mod and press **Triangle** to choose a version for your Minecraft and Fabric instance. Automatic selection remains the default.

[Mod setup](https://github.com/Shadow1363/MCVR/blob/v0.8.2/docs/MOD-PRESET.md) · [Compatibility](https://github.com/Shadow1363/MCVR/blob/v0.8.2/docs/COMPATIBILITY.md) · [Credits](https://github.com/Shadow1363/MCVR/blob/v0.8.2/CREDITS.md)
