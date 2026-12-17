# MCVR v0.3.1

Use **PPSA73642.zip** to install or update MCVR. This patch keeps title ID **PPSA73642** and advances the PS5 content version to **00.003.018**.

## Changes

- Removed the Windows treadmill SDKs, Microsoft debug runtimes and desktop OpenVR native packages from Vivecraft for PS5.
- Added checks for desktop binaries in the Vivecraft JAR and excluded Windows DLLs and executables from the source archive.
- All 833 compiled Vivecraft classes match v0.3 byte for byte.

## Installation

Back up your worlds. Extract the complete PPSA73642 folder and install it over v0.3. Your existing MCVR library uses the same storage location. Older PPSA99874 installations have a separate library.

For a new instance, select **Fabric PSVR2**, choose any name and enable VR in Minecraft. The launcher supplies Vivecraft for Minecraft 26.3. You need your own Minecraft Java Edition account.

## Verification and limitations

Host tests and package checks passed. This patch still needs a PS5 hardware check. Haptic feedback varies by firmware. Eye tracking and foveated rendering remain disabled.

Developers can download the source archive, OpenAL source and relink kit, and build validation JSON. See [build instructions](https://github.com/Shadow1363/ProsperoCraft-PSVR2/blob/v0.3.1/docs/BUILD.md) and [credits](https://github.com/Shadow1363/ProsperoCraft-PSVR2/blob/v0.3.1/CREDITS.md).
