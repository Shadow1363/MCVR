# MCVR v0.4 • Test 21

Test package for PPSA73642, version 00.004.021. Back up worlds and install the entire extracted folder over Test 20. Existing instances stay in the same library.

**Settings → Java memory** applies to all instances after closing and reopening the app.

| Preset | Maximum Java heap | ZGC soft target |
| --- | ---: | ---: |
| Compact (recovery) | 3072 MiB | 2304 MiB |
| Standard (default) | 4096 MiB | 3072 MiB |
| Extended (experimental) | 5120 MiB | 4096 MiB |

Existing 4 GB and 5 GB selections carry over. Test 20 did not create a settings file for 3 GB. Those installations start with 4 GB on upgrade. Choose Compact once to stay at 3 GB across future launches.

## Checks

1. Verify that an existing 5 GB selection still shows Extended. Switch to Standard and restart. Check the launcher for 4 GB active, F3 for 4096 MiB and the VR log for `frame.heap.max.mib 4096`.
2. Choose Compact, restart twice and confirm it stays at 3 GB. Return to Standard after testing.
3. If startup is interrupted before launcher initialization completes on a first or subsequent 4 or 5 GB boot, the following launch falls back to Compact and saves it. Crashes after launcher initialization do not trigger this guard.

For manual recovery with the app closed, write the single character `3` without a newline to `mcvr-heap.cfg` in the active reports directory (`/data/MCVR/reports` or `/download0`). Removing the config returns to the 4 GB default when no boot marker exists.

## Test 20 observations

The PS5 Pro tester reported a successful 5 GB run. The supplied 4 GB and 5 GB sessions both used 1440 per eye and batched copies. Median submission rate was 59.5 FPS in both sessions. Highest sampled Java heap use was 2898 MiB and 3680 MiB respectively. The GC excerpt contains only the ZGC startup line. These observations do not establish a performance advantage or memory headroom on other consoles.

[Package validation](validation.json) · [SHA-256](SHA256SUMS)
