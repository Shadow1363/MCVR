# MCVR v0.5 • Test 28

The v0.5 release targets the missing menus and wrist hotbar reported with shaders on Test 27. It moves Vivecraft’s GUI to a separate pass after Vitrail finishes the world image in each headset eye. The GUI ignores world depth during this pass, so check whether it shows through objects. A PS5 Pro player confirmed the GUI returned. See [known issues](../docs/COMPATIBILITY.md#test-28-shader-reports).

## Retest

1. Back up worlds, close MCVR and install the full extracted PPSA73642 folder (00.005.028). Keep the same instance, mods, shader pack and settings. Skip **Apply VR preset** for this comparison.
2. With the HUD enabled, compare shaders off and on in the same world. Check each eye for the wrist hotbar, inventory, pause menu and Sense pointer. Select an item and resume play. Watch for double images, flicker or a black background.
3. If the UI disappears, leave the app running and save [psvr2.log](http://192.168.1.91:8765/psvr2.log) from the same network. Substitute your console IP if needed. Note the pack and which eyes were affected.
4. With a keyboard, use Vitrail’s default **K** toggle to turn shaders off in game. Otherwise close Minecraft and disable Vitrail under **Mods → Installed** in the launcher before restarting the instance.

## Reading the log

With a pack active and inventory open, look for T28 samples with both frame.ui.lateEyes and frame.ui.guiEyes equal to 3 and frame.ui.width above zero. Left is 1 and right is 2. The first mask records completion of the overlay pass, the second records a GUI request there. Width is the GUI framebuffer width. These values cannot confirm visible pixels. Zero is expected outside the late shader path. Samples appear on mask changes and periodically.

The [Test 27 mod preset](../PSVR2-test-27/README.md) is unchanged.
