# MCVR v0.4

**Native 90 Hz is now available for PS VR2.** In Minecraft, open **VR Settings → PS VR2 & Sense**, enable **Native 90 Hz**, leave **Reduce TV updates** on and restart VR. The instance remembers the mode after a successful start. If the headset rejects the mode, MCVR retries the default 60 FPS with 120 Hz reprojection.

## What to expect

With reduced TV updates, MCVR sends the TV one image every three tracked frames. That means about 30 TV updates per second when the headset receives 90. Normal TV updates resume outside VR, at 60 FPS or when tracking drops.

In one PS5 Pro run at 1024 pixels per eye with a 5 GB heap, median headset submissions rose from **59.9 FPS** with full TV updates to **89.8 FPS** with reduced updates. Frame rates dipped during the run. Base PS5 performance is unverified. Check F3 for FPS. The settings heading shows the selected mode.

## Other changes

- The default Java heap is now 4 GB. Choose 3 GB for recovery or try 5 GB in the launcher.
- Optional batched eye copies and GPU timing help compare performance. The [frame report tool](https://github.com/Shadow1363/MCVR/blob/v0.4/support/frame_report.py) summarizes timing logs locally.

## Install or update

Back up your worlds. Extract **PPSA73642.zip** and install the complete **PPSA73642** folder over v0.3.1. The PS5 content version is **00.004.023**. Existing MCVR instances stay in the same library. Older PPSA99874 installations use separate storage.

For a new instance, select **Fabric PSVR2** and choose any name. MCVR supplies Vivecraft for Minecraft 26.3. You need your own Minecraft Java Edition account.

## Known limitations

An earlier test build reported a single-player protocol error after the Vivecraft archive changed. It did not recur in this run. Back up your worlds and [report repeat failures](https://github.com/Shadow1363/MCVR/blob/v0.4/SUPPORT.md). Haptics vary by firmware. Eye tracking and foveated rendering remain disabled.

Developers can download **MCVR-v0.4-sources.tar.gz**, the OpenAL source and relink kit, build validation JSON and SHA256SUMS. See [build instructions](https://github.com/Shadow1363/MCVR/blob/v0.4/docs/BUILD.md) and [credits](https://github.com/Shadow1363/MCVR/blob/v0.4/CREDITS.md).
