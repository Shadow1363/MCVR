# MCVR v0.3 • Test 15

![MCVR launch artwork](../../branding/preview.png)

Back up your worlds and instances. Replace the complete PPSA99874 directory, including sce_sys. This is an in-place update with the existing title ID. Keep the previous package for rollback. Start the headset and both controllers, press L3 + R3 before Play if desired, then launch the same Fabric 26.3 instance named psvr2. Choose **PS VR2 (MCVR)** and enable VR manually.

## Checks for this build

1. The PS5 tile reads MCVR. The launcher uses a blue cube and visor mark. The first theme is now MCVR. If you saved a different theme, select MCVR to see the new colors.
2. Open **VR Settings → PS VR2 & Sense → Feedback**. Confirm the sliders display names and numeric percentages. Set Fishing to 100%, go Back, reopen and confirm the value. Leave Vibration at 100% for this check.
3. Eye tracking should be greyed out even with a previously saved On value. There should be no T15 gaze samples. Normal head tracking and Sense input remain enabled.
4. Cast a fishing rod. A real bite should show “Fish on! Reel in” and request a double pulse. The prompt confirms the event reached the game even if the motor cannot be felt. A normal cast or a moving bobber should stay quiet. Fishing at zero suppresses the prompt and pulses.
5. Check both settings tests and a crossbow. Save T15 log entries and note which effects you actually feel. A successful API call alone cannot establish physical vibration.

## Known limits

The Test 14 log showed four controller rumble failures and an unavailable Sense vibration function. Trigger commands returned success. The bite cue now also requests brief resistance on the main trigger. Firmware support for rumble remains unresolved. Eye tracking and foveated rendering are disabled. The next research milestone is [v0.6](../../docs/V0.6-PLAN.md).

[Package checksum](SHA256SUMS) · [Automated validation](validation.json) · [Previous stable build](https://github.com/Shadow1363/ProsperoCraft-PSVR2/releases/tag/v0.2)
