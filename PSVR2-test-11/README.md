# v0.3 Test 11 • Feedback and gaze

Local PS5 test candidate. The automated [build record](validation.json) covers the package and the [checksum](SHA256SUMS) identifies this build. Console behavior remains unverified. Keep [v0.2](../RELEASE.md) available for rollback and back up instances and worlds before replacing the app with the same title ID.

Install the whole extracted PPSA99874 directory. Launch the existing psvr2 instance with the bundled Vivecraft. Use the usual manual VR toggle. Go to **VR Settings → PS VR2 & Sense → Feedback & gaze**. Use Back to save. All new controls default to off. Raising a slider enables its effect and zero disables it. The existing Vibration setting scales controller rumble. Start low and try one setting at a time.

| Control | What to check |
|---|---|
| Hit & fall | A short headset pulse after direct damage or a damaging fall. Hits within 400 ms are filtered. |
| Explosions | Headset feedback fades to zero at 16 blocks. |
| Bow tension | With an arrow nocked, press the drawing hand trigger to feel resistance change during the draw. Grip still works. |
| Crossbow | The Use trigger resists during charging and briefly stiffens on charge completion. |
| Mining | Sustained block breaking pulses the main controller according to hardness. |
| Fishing | Controller pulses on nibbles, with stronger feedback and Use trigger resistance on a bite. This slider controls Vivecraft's usual fishing rumble too. |
| Heartbeat | Both controllers pulse at or below one quarter health. |
| Thunder | A nearby thunder sound packet triggers controller rumble. |
| Underwater | A soft periodic pulse while submerged. |
| Eye tracking | Opt-in gaze availability test. Play with both controllers tracked for at least 10 seconds. No gaze coordinates are logged. |

Check that feedback stops when opening a menu, swapping items or losing tracking. Try reversing hands, reconnecting, toggling VR off and on, and restarting the instance. Confirm settings persist and that resetting defaults on Feedback & gaze turns these settings off.

## Logs

Look for T11 entries in psvr2.log while the app is running. A zero feedback.thread result means the cutoff worker started. The headset target duration is 60 ms. Trigger commands time out after 200 ms without renewal. A nonzero worker start result disables both kinds of output for the session.

With eye tracking enabled, look for gaze.start and gaze.valid.percent. A percentage measures valid polls, not gaze accuracy or latency. Fixed and gaze-driven foveation show N/A. No rendering changes are active. The vulkan.foveation.extensions mask uses bits 1 and 2 for available and enabled fragment shading rate, and 4 and 8 for available and enabled fragment density maps. An extension alone does not confirm that the needed features work.
