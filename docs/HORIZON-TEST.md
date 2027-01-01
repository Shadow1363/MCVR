# Minecraft 26.4 and Prospero Horizon · MCVR v1.22

Install the complete PPSA73642 folder. Keep your MCVR library and back up worlds before testing. This release uses the console-tested Test 156 package and brings the 26.4 client changes from ProsperoCraft build 343 into MCVR's 341 base.

## Java clients

In Add instance, select 26.4 or 26.4.1, then Vanilla or Fabric. Test a fresh world, save, exit and reopen it. For Fabric, test without extra mods first. Continue using Fabric MCVR on 26.3 for VR, split screen and minigames.

## Native Rust client

1. In MCVR, sign in to a Microsoft account that owns Minecraft Java Edition. Wait for the account name to appear.
2. Create or select an existing **Horizon (Rust)** entry. The loader selects 26.4.1.
3. On a trusted PS5, select **MCVR login / Off** to turn it on for that entry. Confirm the **Open as** button shows the correct player. If you change accounts, turn the setting off and on to link the new player.
4. Press **Open as**. Check the selected Horizon profile. On first launch choose **Download the game**. Then choose Play. Horizon still handles its own download, profile screen and game settings.
5. Exit to the PS5 home screen. Reopen MCVR to clean up the session. Check the entry still shows the right player on the next launch.

The switch defaults to off. With it on, MCVR can write the current Minecraft access token to a temporary owner-only file under `/data/horizon/accounts`. Other software with access to that folder could use the session until it expires. MCVR never sends the Microsoft refresh token to Horizon. A session file can remain on disk until MCVR reopens. Cleanup checks the file against its original checksum and leaves independently saved Horizon accounts alone. Never share that folder.

If the account already exists in Horizon, MCVR selects its profile and leaves authentication to Horizon. If the Minecraft session has six hours or less remaining, reopen MCVR to refresh it. If private storage is unavailable, switch MCVR login off and use Horizon's native sign-in.

All Horizon entries use the same /data/horizon directory, including any existing standalone installation. Removing an MCVR entry leaves that directory intact. Use Horizon's controls for its settings and worlds. The Java mod manager and memory presets do not apply.

If startup stops before Horizon opens, reopen MCVR once and check startup.log for HORIZON. After handoff, check /data/horizon/title.log and /data/horizon/logs/latest.log. Never share the accounts directory or sign-in codes.

## Firmware 14.xx

PS VR2 support is experimental and may fail to initialize. Use the startup QR code or [join Discord](https://discord.gg/3QaDcshhmY) to help test. Include firmware, headset and the last initialization stage.
