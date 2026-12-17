# Test 12 • Headset and gaze diagnostics

Test 11 reported feedback.thread 35. The PS5 SDK defines 35 as EAGAIN. No headset pulses or adaptive trigger effects reached the hardware through that worker. Controller rumble follows a separate path. Eight gaze starts succeeded, and 26 of 39 reporting windows had 100% valid polls. Both Vulkan extension pairs were absent from the reported mask.

Use the [Test 11 install and controls guide](../PSVR2-test-11/README.md) with this build. Back up instances and worlds before replacing the app. Use automatic preload or L3 + R3 before Play.

1. Enter VR. Open VR Settings → PS VR2 & Sense → Feedback & gaze. Choose **Test headset pulse**. This sends a single 100 ms pulse at 25% of the native amplitude range regardless of the gameplay sliders. Allow one second between presses. Record the button response and whether you felt it.
2. Enable Eye tracking. Enter a world, keep both controllers tracked and your head still. Look between opposite corners for 15 seconds. Turn eye tracking off after testing.
3. For Sense feedback, set Vibration above zero and try Mining and Crossbow separately. Save the T12 log while the launcher is running.

| Log entry | Interpretation |
|---|---|
| feedback.thread | Zero means the cutoff worker started. Test 12 attempts startup during preload and retries at VR open if needed. |
| headset.test | Zero means the call returned success. −1 indicates inactive VR, −2 cooldown, −3 worker unavailable and −4 unavailable headset API. |
| headset.on / headset.off | Native API return codes for starting and stopping the motor. |
| sense.rumble / trigger.bind / trigger.apply | Sampled controller output results. Zero means success. |
| gaze.valid.percent / gaze.changed | Validity per window and a flag for a roughly five-degree change from the first valid orientation. This cannot establish accuracy or latency. No coordinates are logged. |
| vulkan.extensions.count / vulkan.foveation.extensions | A nonempty list and a zero mask indicate neither tested rendering extension was reported. |

Rendering is unchanged. Fixed and gaze-driven foveation remain unavailable. Console testing is pending.
