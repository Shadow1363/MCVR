# MCVR v0.45 • Test 24

Local hardware candidate for PPSA73642, content version 00.004.524. Back up worlds, close MCVR, and install the complete extracted folder over v0.4. Keep your existing Fabric PSVR2 instance. No DLL is required.

## Native 120 Hz comparison

1. Arm VR with L3 + R3 before Play. Use the same world, location, view, render distance and mods for both passes. Set Minecraft to Unlimited and use 1024 pixels per eye. Leave the memory preset unchanged.
2. In **VR Settings → PS VR2 & Sense**, enable **Reduce TV updates**, **Batch eye copies** and **GPU timing**. For a baseline enable **Native 90 Hz** and restart VR. Let chunks load, then play for a minute. Save the PS VR2 log before it rotates.
3. Enable **Try 120 Hz once** and restart VR. This temporarily overrides the saved mode. The switch clears on startup. Check the settings heading for the active mode, then check F3 and repeat the same route. Save the second log.
4. Restart VR to return to your saved mode. If output setup rejects native 120 Hz, MCVR retries at 60 FPS with 120 Hz reprojection for that session. It does not switch automatically when gameplay FPS drops.

## Reading the results

Run `python3 support/frame_report.py path/to/psvr2.log` for each capture. Compare submissions per second, p95 and intervals over budget. Native 120 targets 8.33 ms per frame. Full tracking with reduced TV updates should yield about 75 TV presents per 300 frames at 120 Hz and 100 at 90 Hz. Loss of tracking restores full TV updates.

Check both `output.render.hz` and `output.panel.hz`. A 120 Hz panel can also run with 60 FPS reprojection. Use `submit.fps.x10` divided by ten to check successful submissions. The heading and panel rate alone cannot prove 120 FPS.

[Host validation](validation.json) · [Checksum](SHA256SUMS) · [Lossless Scaling investigation](../docs/LOSSLESS-SCALING.md)
