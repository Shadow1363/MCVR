# MCVR v0.5 • Test 26

Local PS5 candidate **00.005.026**. Back up your worlds, close MCVR and install the complete extracted PPSA73642 folder over v0.45.

## Current instance

Open **Mods → Approved → Apply VR preset** and select **Confirm VR preset**. The launcher can move managed Sodium and Sodium Extra back to their Vitrail-compatible versions. Previous managed JARs are saved outside the mods directory under the instance’s `content-updates/<id>/` folder. Successful installation removes those five projects from the download queue, leaving unrelated selections queued.

The launcher keeps manually supplied, modified and disabled files. If a manually installed mod conflicts, keep the original instance and make a separate Fabric PSVR2 instance for testing. For a disabled dependency, enable it before applying the preset if you want it included. Check Installed before playing.

## New instance

Select **Fabric PSVR2** for Minecraft 26.3. The first installation needs internet access. It retrieves the five pinned releases from Modrinth, checks hashes and Fabric requirements, and installs them together. Vivecraft stays bundled. Controlify is skipped. Existing instances are never opted in silently. After a successful install the preset is marked complete so removal of an optional mod persists.

| Mod | Version | Modrinth version ID |
| --- | --- | --- |
| Fabric API | 0.169.4 | wlxCP3za |
| Sodium | 0.9.2 | bAZQdGpg |
| Sodium Extra | 0.9.5 | fs5l9Q1U |
| ImmediatelyFast | 1.17.2 | T5V2fmpY |
| Vitrail | 0.13.0-beta | Q3nKuPKJ |

This is a fixed combination reviewed for Fabric Loader 0.20.1. Sodium 0.9.4 and Sodium Extra 0.9.7 work together upstream, but this launcher pins Vitrail to Sodium 0.9.2. Sodium Extra 0.9.5 declares that exact dependency. Recheck the set together before changing any pins.

## Verify on PS5

- Confirm the versions above under Installed, then launch with no shader pack selected. Check both eyes, the pointer and world loading. Restart to check persistence.
- Browse and Installed both have an Approved button for Fabric 26.3. Approved lists the three performance mods players have used in VR. Vitrail remains experimental. Voice chat lacks a confirmed project ID.
- Follow the [shader checks](../docs/V0.5-PLAN.md). The preset installs the loader only. The player chooses any actual shader pack separately. If visual problems occur, disable shaders or disable Vitrail under Installed.

[Host validation](validation.json) · [SHA-256](SHA256SUMS)
