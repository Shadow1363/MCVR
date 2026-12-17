# MCVR v0.4 • Test 23

Local PS5 build 00.004.023 for PPSA73642. Back up your worlds and install the entire extracted app folder over Test 22. Keep your existing instance.

## What changed

- **Native 90 Hz** persists per instance after successful VR initialization. Test 22 cleared its one-shot request, so select it again. On a 90 Hz output setup error MCVR retries at 60 FPS with 120 Hz reprojection. A failed initialization leaves native 90 Hz off.
- The **PS VR2 & Sense** heading displays the configured mode. Check F3 and the submission log for actual frame rate.
- **Reduce TV updates** is enabled by default at 90 Hz. It acquires a TV image once every three tracked frames. At 90 FPS that works out to about 30 TV updates per second. The TV can look less smooth. Turning the option off takes effect immediately. Tracking loss, non-VR play and 60 FPS mode keep normal TV presentation.
- The new measurements separate TV image acquisition, presentation, the Minecraft limiter call, headset poll and CPU time spent issuing VR passes. The VR pass interval excludes final copy and headset submission. GPU samples overlap CPU timings.

## Single-session comparison

1. Match the last Test 22 run at 1024 pixels per eye with 5 GB, Batch eye copies on, GPU timing on and Minecraft set to Unlimited. Keep the same mods, location and view.
2. Enable Native 90 Hz in VR Settings → PS VR2 & Sense. Save and restart VR. Confirm the heading shows native 90 Hz. Warm up the world.
3. Set Reduce TV updates off. Close settings and play for 45 seconds. Turn it on and repeat the same route for 45 seconds. Stop if you see visual errors or feel uncomfortable. Check F3 in both modes. Disable Native 90 Hz and restart VR to go back to the previous mode.
4. While still in game, collect the full native stderr log from the console's port 8765 at `/native-stderr.log`, or save `/psvr2.log` separately after each pass because it rotates. Review before sharing. Run `python3 support/frame_report.py <log-file>` locally.

## Interpretation

Compare submissions per second, interval p95 and the per-frame averages. A complete steady tracked window at reduced TV cadence should show around 100 TV acquisitions and 200 skipped acquisitions per 300 headset intervals. The limiter call count can be zero with Unlimited. A nonzero count by itself does not mean the limiter slept. Vivecraft normally cancels the work inside the limiter for this provider. The last limiter argument is a setting, not a measurement.

Host tests cover cadence, the return to full updates, simulated headset fallback and counter reporting.

## Console results after packaging

On PS5 Pro at 1024 pixels per eye with a 5 GB heap, the median submission rate was 59.9 FPS across 12 full TV update windows and 89.8 FPS across 30 reduced TV update windows. Occasional dips remained. Base PS5 results are pending.

[Validation](validation.json) · [SHA-256](SHA256SUMS)
