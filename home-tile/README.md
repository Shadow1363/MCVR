# MCVR Home · Test 83

A small PS5 app that opens one configured MCVR instance. Requires MCVR PPSA73642 with shortcut support. First tries a local launcher compatible with the [PS5 Forwarder v1 launch protocol](https://github.com/heydemoura/ps5-forwarder-format/blob/main/SPEC.md). If the connection fails, the tile asks PS5 to open MCVR directly. This may be denied. The tile never starts a launcher service. It requests only PPSA73642 with one fixed option and a validated instance UUID.

1. Open MCVR, sign in and play the instance once. For online guests, use Guest Accounts to enable the desired P2–P4 seats. A saved shortcut lets anyone using this console start those profiles. Use it only on a trusted console.
2. On the instance page press Triangle and choose Save shortcut. The saved configuration uses that host and the enabled guests. Test saved launch exercises this configuration inside MCVR.
3. If MCVR can write the homebrew directory and the generated ID is free, it stages the tile there. Otherwise choose Triangle → Browser / export, pair and open the instance in the web manager. Expand PS5 Home shortcut. Download and extract the ZIP to your homebrew directory. Check the generated title ID is unused before copying. Never replace another title. Close MCVR and allow the console to register it.
4. If a shortcut failed or was removed from the PS5 menu, press Triangle on the original instance and select **Recreate shortcut with a new title ID**. This keeps the saved guest assignments and writes a separate folder. Check for a verified title ID, close MCVR and wait for registration. Old folders are left untouched.
5. Start the new tile. Look for **MCVR Home: Tile started**. Without that notification, report the exact PS5 mount or launch error and title ID. MCVR checks the saved host and refreshes linked guests. Offline profiles stay offline. Press Options on guest controllers in a world to join. If a check fails, read the PS5 notification and MCVR debug message. Fix the link and save again. Select Disable direct launch to revoke the shortcut, then remove the tile on the console.

If prompted, use PS Home to open MCVR within two minutes. Press X to confirm or Circle to cancel. This one-time request only identifies an already saved instance. If storage fails, use Triangle → Test saved launch. The tile waits for PS Home to switch apps or close it. Recreate existing tiles to install Test 83.

The tile uses the instance name and a 512-pixel version of its icon at export. Changes to artwork or name require re-export and registration. Worlds, mods and accounts stay with MCVR. The console's usual crash reports apply once the game starts.

## Source and credits

MCVR contributors, GPL-3.0-or-later. Build from the MCVR source release with the inputs in docs/BUILD.md. Run bash home-tile/build.sh after build-display/link.py. Uses the PS5 native app startup and linker layout from BlackBearReloaded via the ProsperoCraft relink kit, and the same libc.prx as the MCVR install. See MCVR credits and licenses. Thanks to heydemoura for the published protocol. Icon credits and upstream license files accompany the exported tile.
