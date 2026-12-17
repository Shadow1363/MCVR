# MCVR v0.5 • Test 27

Back up worlds, close MCVR and install the full extracted PPSA73642 folder, content version 00.005.027. This is a local PS5 test candidate.

## When it checks

- A new **Fabric PSVR2** instance checks Modrinth when it installs the five preset mods.
- Downloading one of those mods through the launcher checks it together with the enabled, launcher-managed preset mods already present. Removed optional mods stay removed unless selected or required.
- **Mods → Approved → Apply VR preset → Confirm VR preset** checks and restores the complete set in an existing instance. Confirmation allows the managed Sodium pair to move back if required. Previous managed files go into the instance's content-updates folder.
- Simply playing, browsing, uploading a JAR manually or downloading a shader pack does not trigger a preset update. Existing settings and worlds remain in place.

## Selection policy

The launcher requests listed Fabric 26.3 releases in descending publication order. It accepts stable builds plus Vitrail betas. It considers up to four recent releases per project plus the installed and [Test 26 baseline](../PSVR2-test-26/README.md) when still listed at or above that baseline. It tries combinations in order of Vitrail, Sodium, Sodium Extra, Fabric API and ImmediatelyFast, then retries the reviewed combination if the bounded search runs out.

The Vitrail 0.13.0-beta exception remains specific to that release. Newer releases can use newer Sodium pairs. The launcher checks downloaded hashes, Fabric requirements, top-level breaks, project pins, enabled local mods and the existing graphics restrictions. It stages files before publishing. A failed network request or checksum check stops installation. A complete incompatible set leaves the existing files in place.

The live host installation selected Fabric API 0.169.4, Sodium 0.9.2, Sodium Extra 0.9.5, ImmediatelyFast 1.17.2 and Vitrail 0.13.0-beta. A simulated future catalog selected Sodium 0.9.4 and Extra 0.9.7 when permitted, and reverted to the baseline under a declared conflict.

## Hardware check

Confirm the versions in Installed and launch with shaders off. Test each eye, controller input and world loading before following the [shader plan](../docs/V0.5-PLAN.md). Mod declarations cannot prove runtime or headset compatibility. Record the exact versions and report regressions.

[Host validation](validation.json) · [Checksum](SHA256SUMS)
