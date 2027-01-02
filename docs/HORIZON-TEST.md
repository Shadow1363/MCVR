# Minecraft 26.4 and Prospero Horizon · MCVR v1.23

Install the complete PPSA73642 folder. Keep your MCVR library and back up worlds before testing. This release uses the console-tested Test 158 package and brings the 26.4 client changes from ProsperoCraft build 343 into MCVR's 341 base.

## Horizon on PS5

1. Install the full PPSA73642 folder. Select an existing Horizon profile with MCVR login enabled. Play once if the game files are missing.
2. Open **Instance settings** and try **Mods**, **Shaders** or **Resource packs**. Use **Refresh catalog and return** to fetch the list. The screen can go dark briefly while the native client works. The same MCVR list should reopen. Select Install, then press Triangle to apply. Check that the item appears as enabled after the restart.
3. Try **Worlds**, **Servers** and **Skins**. Refresh the profile after adding a save or server in game. Only worlds eligible for direct play and previously saved servers appear here.
4. Select **Controls and graphics** on the instance page. X changes each value. Try invert vertical look, render scale and rumble strength. Triangle applies the changes. Play also applies queued changes. The FPS target controls dynamic resolution and is not a guaranteed frame rate.
5. Use **Quit Game** inside the game. The same MCVR entry should reopen. Circle at the fallback Horizon home screen should also return. Closing the entire app from the PS5 system menu will still exit.
6. On firmware 14.xx use **Fabric MCVR 26.3** with the headset ready. Press L3 + R3 at the launcher. Confirm stereo output, tracking and both Sense controllers. Save psvr2.log if initialization fails. Test 158 brings back the Test 121 Ghost-VR 1.4.16 compatibility changes. One tester reported success on that earlier build. Other firmware revisions need testing.

All entries linked to the same Horizon player share that player's data. Use MCVR login for online play. A separate Horizon sign-in requires a registered client ID.

## Java clients

In Add instance, select 26.4 or 26.4.1, then Vanilla or Fabric. Test a fresh world, save, exit and reopen it. For Fabric, test without extra mods first. Continue using Fabric MCVR on 26.3 for VR, split screen and minigames.

## Account and storage

MCVR login defaults to off. With it on, MCVR can write the current Minecraft access token to a temporary owner-only file under `/data/horizon/accounts`. Other software with access to that folder could use the session until it expires. MCVR never sends the Microsoft refresh token to Horizon. A session file can remain on disk until MCVR reopens. Cleanup checks the file against its original checksum and leaves independently saved Horizon accounts alone. Never share that folder.

If the account already exists in Horizon, MCVR selects its profile and leaves authentication to Horizon. If the Minecraft session has six hours or less remaining, reopen MCVR to refresh it. If private storage is unavailable, switch MCVR login off and use an existing Horizon profile.

All Horizon entries use the same /data/horizon directory, including any existing standalone installation. Removing an MCVR entry leaves that directory intact. Use Instance settings for the available controls and saved worlds. The Java mod manager and memory presets do not apply.

If startup stops before Horizon opens, reopen MCVR once and check startup.log for HORIZON. After handoff, check /data/horizon/title.log and /data/horizon/logs/latest.log. Never share the accounts directory or sign-in codes.

## Firmware 14.xx

PS VR2 support is experimental and may fail to initialize. Use the startup QR code or [join Discord](https://discord.gg/3QaDcshhmY) to help test. Include firmware, headset and the last initialization stage.
