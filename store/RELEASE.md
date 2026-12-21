# MCVR v0.9.1 · Manhunt and 10 GB Java heap

**[Download PPSA73642.zip for PS5](https://github.com/Shadow1363/MCVR/releases/download/v0.9.1/PPSA73642.zip)**. This is the exact Test 92 build (00.008.092). If you already installed Test 92, you’re up to date. Back up your worlds before updating.

## Play Manhunt

Create a fresh world from **Minigames → Manhunt** on Fabric MCVR for Minecraft Java 26.3. Pick Classic, Teams or Infection. Choose a seed and tune the head start, protection, boosts and drops. The host can change the rules in **Minigame settings** above **Couch Co-op** before starting.

Hold the rabbit foot to run or the sword to hunt. P1 holds D-pad Right to start. The 16 × 16 lobby border opens at match start. Each hunter gets a compass pointing to the nearest active runner in the same dimension.

## Java memory

The rebuilt PS5 Java 25 runtime adds **10 GB** under **Settings → Java memory**. Fully close and reopen MCVR after selecting it. The console test confirmed a 10,240 MiB heap limit. The 8 GB soft target lets the collector reclaim memory earlier. This test did not fill the entire heap. Leave the default at 8 GB if you experience instability.

Saved 4, 9, 11 and 12 GB settings move to 8 GB. Other supported choices persist. An interrupted startup can restore 3 GB for recovery.

## More changes

- Local guests queue automatically during loading. A corner notification shows the wait without covering role text. Press Circle on the waiting controller to cancel.
- Manhunt uses an eight-chunk client render limit. Your saved video settings stay unchanged.
- Returning players go back to their respawn point after the spectator countdown.
- Upload custom instance icons through the browser. The launcher no longer offers Server Beta.

[Setup](https://github.com/Shadow1363/MCVR/blob/v0.9.1/README.md) · [Contribute a minigame](https://github.com/Shadow1363/MCVR-Minigames/blob/main/CONTRIBUTING.md) · [Build instructions](https://github.com/Shadow1363/MCVR/blob/v0.9.1/docs/BUILD.md) · [Credits and licenses](https://github.com/Shadow1363/MCVR/blob/v0.9.1/CREDITS.md)
