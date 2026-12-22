# MCVR launcher redesign

**Proposed after v0.8.2** · [Roadmap](ROADMAP.md) · [Open the interactive concept locally](launcher-preview.html)

Start with the launcher on TV. Keep Play as the primary action for each instance. Let players manage content directly without opening instance settings. The preview explores Mods, Worlds and Settings using sample data. It never touches console files.

## v0.8.3 • Mods and navigation

**First test build — Test 59.** Keep existing download and dependency behavior. Change navigation first so it can be tested independently.

- Put **Browse · Approved · Installed** in one permanent tab row. Start on Browse for a new instance. Remember the last tab, search, scroll position and focused project per instance. Restore focus by project ID after a download.
- Keep Search and Downloads in fixed locations. Give presets a separate labeled action. Show a reason if an instance has no approved list. Keep Installed available offline.
- Use the D-pad to reach every control, X to open the highlighted item and Circle to return. Preserve L1/R1 for launcher sections and L2/R2 for paging. Triangle remains a shortcut to Versions. Show the same actions in the details view for mouse users.
- Show the selected instance, Minecraft version and loader above the list. Give each mod one details screen with installed version, approval scope, dependencies, compatible versions and available actions. An installed search result opens details. Put Uninstall behind confirmation.
- Keep **Approved** separate from installation state. A mod can be approved, installed and disabled at once. Label beta support and explain conflicts with the actual version numbers and a way back.
- Pair a gear with Settings, magnifier with Search, download arrow with Downloads, check with Approved, box with Installed and globe with Worlds. Use one family of local vector shapes. Preserve text labels and distinguish the selected tab underline from the focus outline.

**Implementation order.** Update the page 12 state and controller behavior in ProsperoLauncher.java, then the matching native_menu.hpp layout and desktop_input.hpp hit targets together. Reuse ProsperoModrinth for the queue, version checks and receipts. Extend ApprovedMenuTest, PresetTest and approved.cpp for all transitions, including empty results, failed downloads and returning from details. Verify the old VR and co-op presets remain accessible.

### Test 59 • Awaiting PS5 validation

Open **Instance settings → Mods**. Use Left and Right to focus a tab and X to open it. Down moves to the toolbar and then to the results. Up from the first row returns to the toolbar. Search, Download all and view mode keep their positions. Installed adds a filter. Supported VR and co-op instances have a dedicated preset action.

1. Open Approved, highlight Sodium and press X. Check the actions, return with Circle, then press Triangle to open versions directly.
2. Switch to Installed. Check the installed version and requirements on an existing mod. Use a disposable mod to test disable, enable and cancelling Uninstall.
3. Search each tab, change list/grid mode and switch tabs. Return to the same instance during the same launcher session and verify the last tab and filter return. Confirm another instance keeps its own state.
4. Repeat with a mouse. Check pointer alignment at both ends of each tab and toolbar button. Check Settings for the gear icon and verify long names still fit.
5. Try Installed offline. Cancel any pending Browse request with Circle first. Confirm preset selection requires a second press and that Shader and Resource Pack browsing still works.

## v0.8.4 • Worlds

Choose **Instance → Worlds → World name**. Show the last played date, version, game mode, size and most recent backup. Use the saved icon when available. Keep the list usable while sizes are calculated.

| Action | Proposed behavior | Safety check |
| --- | --- | --- |
| Rename | Edit the display name with the existing controller keyboard. Keep the save folder stable. | Preserve unknown metadata and verify the new name after reopening. |
| Duplicate | Suggest a unique name, estimate required space and copy into a new save folder. | Confirm the copy opens independently and does not change the original. |
| Back up | Save a dated snapshot outside the playable saves list, including data packs and player data. | Verify the contents before reporting success. Show the date, size and source world. |
| Restore | Choose a dated snapshot and restore as a new playable copy by default. | Keep the original and backup. Defer overwrite until recovery is proven. |

Only modify closed local worlds. Check for active sessions, locks and insufficient space first. Reject paths outside the selected instance, including links. Stage writes, validate the result and commit only on success. Cancel or recover an interrupted copy without exposing a partial save. A damaged or newer save gets a readable explanation and a backup option when safe.

**Hardware gate.** On a disposable world, build a landmark, back up, change the landmark and restore. Confirm the two worlds show the expected different states. Repeat with a duplicate name, cancelled copy, full storage and a relaunch. Game rules, difficulty, inventory editing and terrain editing stay outside this first milestone.

## v0.8.5 • Data packs

1. Open **Worlds → Selected world → Data packs**. Keep the destination world name visible throughout. Use Browse and Installed, adding Approved only when there are verified packs.
2. Search Modrinth for data packs by the world's Minecraft version. Keep this separate from Fabric mod filtering. Check the pack format and any required dependencies before installing. Also accept ZIP uploads through the existing paired browser manager.
3. Show the pack name, version, destination, dependencies and warnings. Verify downloads and inspect the archive structure and pack metadata. Reject malformed paths, missing metadata, unsupported formats and oversized archives.
4. Back up the closed world before the first change. Stage the selected pack under that world's datapacks directory. Distinguish files present from packs enabled in the world. Preserve vanilla entries and load order. Show when a world reload is required.
5. Offer disable, re-enable, update and removal with a rollback path. Warn before removing world-generation content. Recommend a fresh copy for testing packs that affect existing saves.

**Hardware gate.** Use two local worlds in the same instance. Install a simple recipe pack in one, confirm its recipe works only there, disable it and restore the backup. Repeat with an incompatible ZIP, interrupted download and a world with existing packs.

## v0.8.6 • Consistency pass

Reuse the content layout for shaders and resource packs. Group settings under Display, Performance, Controllers, VR, Storage and Support. Keep restart requirements visible. Test long labels, offline mode, empty lists, large libraries, controller reconnection, reduced motion and pointer alignment at TV scale. Give shader packs a visible recovery path when the last selection prevents world entry.

**Release rule for this plan.** Keep each change in a local test build until the relevant console check passes. Existing installations, accounts, worlds and custom mod versions should carry forward.

### Test 60 • Local hardware check pending

Open an instance, choose Instance Settings, then Worlds. Use a disposable world. Press X or Right to reach actions and Circle to return. Check the Lucide icons in Settings, Mods and Worlds with a controller and a mouse.

1. Rename the world and check the new name in Minecraft. Duplicate twice and confirm unique names.
2. Back up a landmark, change it in the original, then choose Restore a copy and select the dated backup. Load both worlds and compare the landmark, inventory and data packs.
3. Cancel a large duplicate with Circle. Check that no partial save appears after restarting.

Backups are full copies in the instance's world-backups directory. Keep the instance and original save folder to retain access in the picker. Backups share the same storage as saves. Saved world thumbnails and automatic cleanup after a forced shutdown are pending.
