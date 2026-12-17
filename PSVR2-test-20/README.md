# MCVR v0.4 • Test 20

Local test package for PPSA73642, version 00.004.020. Back up worlds and use a disposable test world. Install the entire extracted app folder over Test 19. No new instance is needed.

## Launcher settings

Open **Settings → Java memory** below Storage. Confirm a preset, close the entire MCVR app and start it again. The launcher and every instance use the same JVM. The setting shows the active size and any pending change.

| Preset | Java heap limit | ZGC soft target |
| --- | ---: | ---: |
| Standard (default) | 3072 MiB | 2304 MiB |
| Enhanced (test) | 4096 MiB | 3072 MiB |
| Extended (experimental) | 5120 MiB | 4096 MiB |

All start at 128 MiB. A larger maximum can leave less memory for native code, textures and headset buffers as the heap grows. These values are Java heap limits only.

## Console comparison

1. Run Standard for a minute after warmup. Keep Batch eye copies off, with identical mods, render distance, mirror, eye resolution and world route for each run.
2. Save the full logs at `http://<PS5-IP>:8765/psvr2.log` and `http://<PS5-IP>:8765/gc.log` before closing the app. Record which preset and instance were used.
3. Choose Enhanced and restart MCVR. Confirm 4 GB active in Settings and 4096 MiB in F3. Repeat the same route, including chunk loading and opening inventory.
4. Only try Extended if Enhanced remains stable. Return to Standard and restart if you see crashes, tracking interruptions or visual errors.

The VR log includes used, committed and maximum heap samples every 300 successful frame intervals. The GC log records Java collection activity. `python3 support/frame_report.py psvr2.log` summarizes sample ranges and frame timing. Use a separate log per run for comparisons.

## Recovery

Before Java starts, MCVR moves the saved larger preset to a temporary boot file. After launcher initialization Java restores it. If startup is interrupted before that checkpoint, reopen the app to fall back to Standard. A crash after reaching the launcher does not reset the preset. Select Standard manually in that case.

For manual recovery with MCVR closed, remove only `mcvr-heap.cfg` and `mcvr-heap.boot` if present from the active reports directory, normally `/data/MCVR/reports` or `/download0` on legacy storage.

The Java 25 host tests cover preset selection, restart persistence, interrupted startup and invalid configuration. PS5 memory headroom is unverified. [Validation](validation.json) · [Checksum](SHA256SUMS)
