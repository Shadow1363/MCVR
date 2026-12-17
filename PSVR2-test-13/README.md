# Test 13 • Direct Sense trigger and headset tests

Test 12 on firmware 0x13590001 started the feedback worker on both launches. The headset API returned zero for ten on/off pairs, including eight manual pulses, without perceptible vibration. Seven additional clicks were filtered by the cooldown. Both trigger binding attempts failed and eight logged rumble attempts returned −1. All 30 gaze windows detected movement. Neither tested Vulkan extension appeared among 221 reported device extensions.

Keep the previous package for rollback. This build imports scePadVrControllerSetTriggerEffects from the same SDK library as Sense input. This passed the SDK link test. Whether the console exposes that import is unverified. If startup fails, restore the previous package and report when launch stopped.

1. Follow the [installation steps](../PSVR2-test-11/README.md). Press L3 + R3 before Play if preferred. Both manual and automatic startup prepare VR after Play. Manual arming allows retry after interrupted initialization.
2. In VR, open **VR Settings → PS VR2 & Sense → Feedback & gaze** with both controllers tracked. Select **Test L2 resistance**, then gently squeeze and release the physical left trigger within two seconds. Compare with its normal feel after the timeout. The effect also clears on exit. Try the crossbow in game if this works.
3. Try **Test headset pulse** with Hit & fall at zero first. The explicit button uses a light 160 ms pulse at zero. Raise the slider to 50% for a second comparison if needed. Allow a second between tests. Return the slider to zero to disable gameplay hit feedback.
4. Check the T13 log for trigger.test.left, trigger.apply, headset.level, headset.on and headset.off. A zero return records API success only. Include what you felt. For ordinary controller rumble, also check sense.pad.loaded, sense.mode.lookup, sense.vibration.lookup and sense.vibration.available.

This build changes trigger binding and the headset test. Ordinary Sense rumble has additional diagnostics only. Rendering and gaze behavior are unchanged.
