# v0.3 release candidate • Test 14

Use the full [installation procedure](../PSVR2-test-11/README.md). Back up worlds and settings, keep v0.2 available for rollback and replace the entire PPSA99874 folder. Press L3 + R3 before Play if desired. Enter VR with both controllers tracked.

## Final console check

Under **VR Settings → PS VR2 & Sense**, set Vibration to 100%. Open **Feedback & gaze**. Set Fishing, Bow tension and Crossbow to 100% for this comparison. Start Hit & fall at 30%. Use Back to save. All new effects default to zero on a fresh instance.

1. Fish with a normal rod. Keep a finger resting on Use (normally L2). Wait for the bobber to dip on a real bite. Expect two 130 ms pulses with a 100 ms gap. Reeling in immediately can end the cue early. Ordinary bobber movement should be quiet. The rod hand receives rumble requests and the Use trigger receives a matching vibration pattern.
2. Compare an uncharged crossbow against an empty hand. Use should resist the first pull, buzz briefly on charge completion and relax. Try a bow with an arrow nocked and squeeze the drawing hand trigger instead of the grip to feel the resistance. Check that item switches and menus release the effects.
3. Compare a direct hit or damaging fall with the settings pulse. Gameplay now uses the same 160 ms duration and strength curve as the button. Confirm normal pointer control after opening a menu and verify settings after relaunch.

If something fails, note which action you tried and save the T14 log. Look for trigger.apply, trigger.buzz.left or trigger.buzz.right, sense.rumble, headset.level, headset.on and headset.off. Zero reports a successful API call. Only a console test can confirm physical feedback.

## Release decision

The [package record](validation.json) and [checksum](SHA256SUMS) identify the candidate. Keep this build private until the console pass. If accepted, use the exact tested ZIP and [draft release notes](RELEASE.md). Eye tracking remains opt-in diagnostics only. Foveated rendering remains unavailable.
