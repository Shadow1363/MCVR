# v0.2 Test 10 • Console test guide

This build uses PPSA99874. Back up your worlds and settings, keep Test 09 for rollback and replace the complete application folder. Turn on the headset and Sense controllers before launch. Reuse the existing Fabric 26.3 instance named psvr2 with the bundled Vivecraft. Keep the working Sodium version and leave shaders off for this comparison.

## Launcher guide check

Press Options in the launcher. The Sense guide should appear as page 1 of 6. Use R2 to visit the original controls pages and L2 to return. Circle closes the guide. Check that button labels and leader lines are readable. The same diagram appears before launching the psvr2 instance when basic controls are enabled. Check OK and Don't show again. Options should still open the diagram afterward. The drawing shows defaults, including Square for inventory and Triangle for swapping items.

![Desktop preview of the controller guide](Sense-guide.png)

## Headset check

1. Launch normally without L3 + R3. Tracker preload is automatic. The bundled mod resets Seated to Standing on load and disables the mode switch. Enable VR manually. Confirm that pointing the right hand moves the cursor, and check again after restarting. If preload failed or was interrupted, automatic retries are blocked by an empty .psvr2-preloading file inside the instance. Restart and press L3 + R3 in the launcher before Play to retry. A successful preload clears the marker. This guard covers native preload only.
2. In Vivecraft VR Settings open **HUD and GUI Settings → PS VR2 & Sense**. Start with 1440 and leave Vivecraft Resolution at 100%. Select 1024 for the old baseline, 1280 for an intermediate test or 1600 for higher detail. Restart the app after changing eye size to ensure fresh allocations. If the higher settings cause problems, select 1024 before turning on VR.
3. Check a sign, distant edges, foliage and menus in the same world. Turn and move through the same route at each setting. Stop if tracking, image stability or comfort deteriorates.
4. Square opens inventory and Triangle swaps the held item with the offhand. Swap these assignments on the new page. Look at the inside of the offhand wrist, move the main controller over a different slot and press its grip. Hotbar reach defaults to 8 cm. Test reach, aim pitch, vibration and deadzone individually. Check persistence after relaunch.
5. With the app open on a trusted network, read `http://<PS5-IP>:8765/psvr2.log`. Compare T10 lines. Do not expose the port publicly.

| Log field | Meaning |
|---|---|
| early.result | 0 means preload completed |
| output.eye | Actual requested square eye size in pixels |
| output.stereo.bytes | Three stereo buffers only, excluding other graphics allocations |
| video.scanout | 0 means the output clock advanced |
| frame.sense | 3 means both hands tracked, 4 means Seated and 5 means View Only |
| submit.fps.x10 | Successful submissions per second times ten, so 600 means 60 FPS |
| submit.worst.us | Longest gap between successful submissions, in microseconds |
| submit.over20ms | Count of gaps above 20 ms during the sample |

Samples are recorded about every five seconds during submission. Loading pauses can affect them. They measure application pacing, not GPU execution time. The headset still targets 120 Hz with reprojection. Follow the [comparison protocol](../../docs/ROADMAP.md) before choosing a default.
