# MCVR v0.4 • Test 19

Local PS5 test build, version 00.004.019. Back up worlds and settings before installing the complete PPSA73642 folder over v0.3.1. It shares the existing MCVR library. Leave the public release and store listing on v0.3.1 during testing.

## Compare eye submission modes

1. Use the same Fabric PSVR2 instance, world and Sodium version. Start with Balanced (1440), 100% Vivecraft resolution, 8 chunks of render distance and 4 of simulation. Keep shaders off and the TV mirror unchanged.
2. Warm up for one minute. In **VR Settings → PS VR2 & Sense**, leave **Batch eye copies** off. Walk a repeatable route for 60 seconds.
3. Turn the option on and repeat. Check text, rapid turns, hands and both eyes for flicker or stale images. If anything looks wrong or feels uncomfortable, stop and turn the option off. It applies immediately.
4. Save the full console log at `http://<PS5-IP>:8765/psvr2.log` while the game is open, substituting your PS5 address if needed. Logs rotate at 64 KiB. Save each pair before repeating. Repeat three times for a stronger comparison. Exclude menus and loading windows when evaluating gameplay.
5. Run `python3 support/frame_report.py psvr2.log` from the repository root or share the log with the developer after review.

## Read the results

Each window contains 300 successful inter-submission intervals. Changing modes clears the partial window. Mode 0 uses the original two submissions. Mode 1 queues the eye copies after the render commands and submits once. Both modes retain the transfer barriers, coherent mapped buffers and queue wait before Hmd2 reads the slot.

- Compare p50 and p95 intervals and counts above 16.67 ms. Lower is better. The script reports medians of complete windows, so the p95 column is a median of window percentiles.
- Record, queueSubmit, idle, hmd and mirror are average CPU wall times per window in microseconds in the raw log. Mirror measures command setup and blit dispatch. No mirror samples means the mirror cost is unknown.
- Queue idle includes previously submitted work. These measurements cannot isolate GPU copy or world rendering time. The existing five-second FPS counters run independently and can span a setting change.

[Package validation](validation.json) · [SHA-256](SHA256SUMS)
