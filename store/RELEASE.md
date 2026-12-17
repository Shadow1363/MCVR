# MCVR v0.45

**Try native 120 Hz on PS VR2** and choose an optional 6 GB Java heap. This release uses the console-tested Test 25 build, PPSA73642 version 00.004.525.

## Try 120 Hz

In **VR Settings → PS VR2 & Sense**, start at 1024 pixels per eye, enable **Reduce TV updates** and **Try 120 Hz once**, then restart VR. The TV updates every fourth tracked frame. The next VR start returns to your saved mode. If output setup rejects 120 Hz, MCVR retries at 60 FPS with 120 Hz reprojection.

A PS5 Pro run with batched eye copies, reduced TV updates and 6 GB averaged 113.9 stereo submissions per second over 26,700 intervals and 119.7 over the final 11,700. Measured panel refresh was 119.8 Hz. Results vary by world, mods and hardware. Base PS5 performance remains unverified. Sodium Extra can count multiple render passes per headset frame.

## Memory and mods

In launcher **Settings → Java memory**, choose **High 6 GB (experimental)** and fully close and reopen MCVR. This applies to all instances. Standard 4 GB remains the default. The 3 GB and 5 GB choices remain available.

Players reported Sodium, Sodium Extra, ImmediatelyFast and proximity voice chat working. Exact versions are unconfirmed. **Leave shader packs off for now.** A player reported crashes and an obstructed headset view. See [mod compatibility](https://github.com/Shadow1363/MCVR/blob/v0.45/docs/COMPATIBILITY.md).

## Install

Back up your worlds. Extract **PPSA73642.zip** and install the complete PPSA73642 folder over v0.4. Keep your existing instances. For a new instance choose **Fabric PSVR2**. MCVR supplies Vivecraft for Minecraft 26.3. You need your own Minecraft Java Edition account.

[Setup and tests](https://github.com/Shadow1363/MCVR/blob/v0.45/PSVR2-test-25/README.md) · [Support](https://github.com/Shadow1363/MCVR/blob/v0.45/SUPPORT.md) · [Build instructions](https://github.com/Shadow1363/MCVR/blob/v0.45/docs/BUILD.md) · [Credits](https://github.com/Shadow1363/MCVR/blob/v0.45/CREDITS.md)

Developers should use **MCVR-v0.45-sources.tar.gz** for the complete source trees. The OpenAL source and relink kit, validation JSON and SHA256SUMS are attached.
