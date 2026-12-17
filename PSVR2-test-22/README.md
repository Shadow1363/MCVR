# MCVR v0.4 • Test 22

Local PS5 experiment for PPSA73642, version 00.004.022. Back up worlds and install the extracted app folder over Test 21. The default stays at 60 rendered FPS with 120 Hz reprojection. Java memory presets are unchanged.

## Compare on PS5

1. Use a disposable world, Sodium, no shaders and 1280 pixels per eye. Keep the same Java memory, batching, render distance and TV mirror settings throughout. Check that the Minecraft FPS limit is at least 90.
2. Open **VR Settings → PS VR2 & Sense**. Turn on **GPU timing**. Leave **90 Hz next start** off. Start VR, warm up, and play a fixed route for 60 seconds. Save the full log at `http://<PS5-IP>:8765/psvr2.log`.
3. Turn on **90 Hz next start** and save settings. Fully exit and relaunch the game, then start VR. This requests native 90 Hz for one VR initialization. The switch clears before initialization, so seeing it off during the run is expected. Repeat the same route. Stop if you notice discomfort, flicker or persistent stutter. Save the log again before it rotates.
4. Restart VR without selecting 90 Hz again to return to 60 FPS. If the headset rejects 90 Hz during output setup, the provider tries the original mode once. If the optional timestamp probe causes trouble, disable GPU timing and retry.
5. Only compare 1440 per eye after the lower resolution runs smoothly. Save each log separately. Profiles can affect memory and chunk loading, so change one setting at a time.

## Reading results

Run `python3 support/frame_report.py psvr2.log`. The quick support form holds only the last 40 lines. Use the full log for comparisons.

- `output.request.hz` is the requested render rate. `output.render.hz` and `output.panel.hz` describe the configured runtime mode. A new 60 request immediately after a failed 90 attempt indicates fallback.
- `video.vblank.hz.x10` measures VR port cadence in tenths of a hertz. The port runs at app cadence in half-rate mode. `submit.fps.x10` measures successful app submissions. A 90 Hz configuration alone does not establish 90 FPS.
- Every 300 intervals the app reports p50 and p95 submission intervals and counts over the current budget (11.11 ms at 90, 16.67 ms at 60). Check long stalls separately. Small timing jitter near the budget can increase the count.
- GPU timing requests markers every fifth frame on the graphics queue. Stereo spans the Vivecraft VR passes and GUI. Copy spans the following eye transfer and synchronization. Both can include queue gaps. These are partial timeline intervals, not isolated shader costs or whole-frame GPU utilization. The existing queue wait completes before readback. Zero samples means unavailable or off.
- Native output selection, simulated 90 Hz rejection and restart, timing arithmetic and package integrity are host-tested. PS5 support, GPU timestamps and sustainable performance still require hardware tests.

[Validation](validation.json) · [SHA-256](SHA256SUMS)
