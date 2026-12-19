# MCVR graphics presets

## Choosing a mod version in Test 56

Open **Mods → Browse** or **Approved**, highlight a mod and press **Triangle**. The same shortcut works on launcher-managed entries in **Installed**. The dropdown uses the selected instance's Minecraft version and Fabric loader. Listed releases, betas and alphas with supported client files are eligible. Matching the instance alone cannot establish compatibility with your other mods.

- Press **X** on a version to queue it. Use **L2/R2** to jump eight rows or **Circle** to cancel.
- Choose **Automatic** to let the launcher resolve that project again. The normal Browse queue shortcut still uses automatic selection.
- Choose **Download all** in Browse or Approved. Queue related versions together so the launcher can check dependencies before changing files. Explicit choices apply to this download. Later preset updates can change managed versions.
- When a conflict blocks installation, change the selection or choose **Remove from queue**. Managed replacements are backed up. Manually uploaded JARs cannot be switched directly from Installed.

## Couch Co-op and Hybrid in Test 55

Shaders are optional. Open **Mods → Approved → Apply shader preset → Confirm preset** to install Fabric API, Sodium, Sodium Extra, ImmediatelyFast and Vitrail. The three approved TV mods are Sodium, FerriteCore and Mod Menu. The preset preserves existing FerriteCore and Mod Menu installations.

Confirmation permits the launcher to change managed versions. Vitrail 0.13.0-beta uses Sodium 0.9.2 and Sodium Extra 0.9.5. Previous managed files are backed up in content-updates. Resolve any manual or disabled file conflicts before retrying.

If Test 55 flags an incompatible Sodium version, apply the preset before pressing Play. To keep Sodium 0.9.4, disable the Vitrail mod under **Mods → Installed**. Turning off the shader pack alone still loads Vitrail's chunk renderer mixin.

Restart, enter a world with shaders off, join with player two and enable a lightweight pack in Vitrail. Check both views, inventories and menus. If a view fails, turn the pack off and restart. Desktop startup checks cannot establish pack compatibility on PS5.

Back up your worlds before applying the full preset to an existing instance. See the [installation guide](../README.md#first-launch) for new installations.

## When it checks

- A new **Fabric PSVR2** instance checks Modrinth when it installs the five preset mods.
- Downloading one of those mods through the launcher checks it together with the enabled, launcher-managed preset mods already present. Removed optional mods stay removed unless selected or required.
- **Mods → Approved → Apply VR preset → Confirm VR preset** checks and restores the complete set in an existing instance. Confirmation allows the managed Sodium pair to move back if required. Previous managed files go into the instance's content-updates folder.
- Simply playing, browsing, uploading a JAR manually or downloading a shader pack does not trigger a preset update. Existing settings and worlds remain in place.

## Selection policy

The launcher requests listed Fabric 26.3 releases in descending publication order. It accepts stable builds plus Vitrail betas. It considers up to four recent releases per project plus the installed and reviewed baseline when still listed at or above that baseline. It tries combinations in order of Vitrail, Sodium, Sodium Extra, Fabric API and ImmediatelyFast, then retries the reviewed combination if the bounded search runs out.

The Vitrail 0.13.0-beta exception remains specific to that release. Newer releases can use newer Sodium pairs. The launcher checks downloaded hashes, Fabric requirements, top-level breaks, project pins, enabled local mods and the existing graphics restrictions. It stages files before publishing. A failed network request or checksum check stops installation. A complete incompatible set leaves the existing files in place.

The live host installation selected Fabric API 0.169.4, Sodium 0.9.2, Sodium Extra 0.9.5, ImmediatelyFast 1.17.2 and Vitrail 0.13.0-beta. A simulated future catalog selected Sodium 0.9.4 and Extra 0.9.7 when permitted, and reverted to the baseline under a declared conflict.

## Hardware check

Confirm the versions in Installed and launch with shaders off. Test each eye, controller input and world loading before following the [shader plan](V0.5-PLAN.md). Mod declarations cannot prove runtime or headset compatibility. Record the exact versions and report regressions.
