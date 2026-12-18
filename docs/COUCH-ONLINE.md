# Online couch co-op

## Test 47 · three and four players online

This local test extends the two-player v0.69 release. All four players share the TV and Minecraft process. Each online player needs their own eligible Java account, multiplayer permission and a controller assigned to a different PS5 user.

1. In **Fabric Couch Co-op**, create any missing guest profiles by joining a local world. Return to the launcher and sign in as the host.
2. In **Guest Accounts**, link the separate guest accounts. Scroll past the Verify and Unlink rows. Choose **Enable P2 online**, **Enable P3 online**, and optionally **Enable P4 online**, each with a different name. Reopen Guest Accounts after each selection. The assigned rows change to **Disable**. Disable a seat to reassign it without unlinking the account.
3. Have P1 join a compatible server. Each enabled player presses **Options** on their own controller. Joins are queued in order of arrival. The player number follows the controller slot. Check the names before moving or sending chat.
4. Confirm P1 has the top half with two guests below, then add the fourth player for a 2×2 grid. Try P3 leaving with **Touchpad + Options** held for two seconds and rejoining with **Options** while P2 and P4 continue. Verify that inventory, movement, chat and disconnects stay independent.
5. Test on a server that allows multiple players from one network. Keep the app open after testing so the per-player entries in startup-tail.log can be reviewed. The extra views and connections still need PS5 performance testing.

If the server sends a required pack that cannot be shared, or asks a guest to transfer servers, the affected guest can disconnect. Have P1 load the destination and pack first. After changing host connections, enable the guest accounts again. Spectator item use can still fail. Open the inventory with Triangle and select the item with Cross.

## Test 46 · rejoining, packs and controller chat

- Enable P2 in the launcher as described below. After a guest disconnect, press **Options** on P2 to retry with the same account while P1 stays connected. Each attempt checks the launcher sessions, the Java profile and multiplayer permissions. Re-enable P2 after changing host servers or when the sign-in expires.
- Have P1 accept and finish loading any server resource pack first. The two views share resources. P2 can use a pack with a matching SHA-1 hash that is active in P1’s resource manager. P2 declines unmatched optional packs. A required pack without a verifiable match or a server transfer ends the guest connection. Check the MCVR_COUCH lines in startup-tail.log for the specific reason.
- Press **D-pad Left** in the world for chat. Use the item-search keyboard with **Cross** to type, **Square** to delete, **Triangle** for a space, **R2** to submit and **Circle** to cancel. The slash key starts commands. L3 toggles the overlay while the vanilla chat field is open.
- **L1/R1** select a hotbar slot. **L2** uses the item and **R2** attacks. After a match, if normal use fails, press **D-pad Right** online to focus that slot in the inventory. Confirm with **Cross** or **L2**. This shortcut is disabled in Creative. When spectating with hotbar items and no active spectator menu, L2 opens the same focused inventory.
- Test each player’s chat identity, P2 leaving and rejoining, an optional pack, and a required pack. Confirm P1 keeps their resources when P2 leaves. Server-side chat and interaction rules still apply.

## Test 45 · controller and movement checks

- With a USB keyboard attached, move P1 with the left stick, then release it and try WASD. Test both controllers simultaneously.
- Swipe to look around or move the menu cursor. Press the touchpad to click and hold it to drag. In the world the click still shows the player list.
- Press R3 once to crouch and again to stand. In Controller settings, switch **Toggle crouch** off for hold mode. **Touchpad mouse** can also be switched off.
- Open Creative search with L3. Check the cursor and search on each viewport.
- Online, compare 30 seconds of walking straight, moving diagonally and sprinting with P1 alone and then with P2. Remote stick movement uses eight directions. Local worlds retain analog speed.
- The console’s port 8765 startup-tail.log records MCVR_COUCH lines every 15 seconds per remote player. Compare server-reported latency, the largest client frame gap, pad activity and incoming player position packet counts. Those packets include ordinary teleports and spawns. A high count alone cannot diagnose the cause.

## Test 44 · v0.69 two-player trial

Use a private Java 26.3 server with online mode enabled, two accounts with Java Edition and multiplayer access, and two DualSense controllers. Allow both players on the server. Leave server resource packs off.

1. Sign in as the host and open **Fabric Couch Co-op → Guest Accounts**. See Test 43 below for first-time linking.
2. Scroll past the unlink rows to **Enable P2 online** for the second Java name. Wait for confirmation and launch this instance.
3. Have P1 join through Multiplayer. Once P1 has spawned, press **Options** on P2. Check the join hint for the selected Java name.
4. Check both names and distinct UUIDs on the server. Test independent movement, items and signed chat. Hold **Touchpad + Options** on P2 for about two seconds. Verify P1 stays connected.
5. Repeat with P2 omitted from the server allowlist. Check that only P2 is rejected. Try leaving as P1 during P2 login. Recheck four-player local play and saved inventories.

Enable P2 again in the launcher before each attempt. Only the display name goes into the join hint. A one-use handoff supplies the client session in memory. Use trusted mods only, as client mods run in the same JVM. P2 connects to P1’s resolved endpoint with a separate authenticated Minecraft connection. Remote play uses the server’s player data. Singleplayer continues to use saved local profiles.

Realms, server transfers, server pack requests, remote P3 and P4, and automatic reconnect are outside this test. Local checks cover simulated authorization, the client mixins and permission checks. Two real logins, chat, controller behavior and independent disconnects need PS5 validation.

## Test 43 · v0.68 guest accounts

1. Open the existing **Fabric Couch Co-op** instance in the launcher. Choose **Guest Accounts** beneath Repair Download. If the list is empty, first join a local world with a guest and return to the launcher.
2. Choose **Link Microsoft account** next to a saved guest. Use a different Microsoft account with a playable Java Edition profile. Complete the Microsoft device sign-in on your own phone. Keep the code private. Circle cancels.
3. Verify the guest’s Java name on the success message. Reopen **Guest Accounts** and choose **Verify** to check the saved sign-in. The host account should be unchanged. Test a full restart before adding the other guests.
4. Select the guest in a local world. Its Java name appears beside its local name. The local UUID, inventory, offline skin lookup and world ownership remain unchanged.
5. To remove one link, choose **Unlink** and confirm. A guest deleted in Minecraft can still be unlinked from the launcher. Remove links before giving someone else the console.

Up to three distinct guest accounts are remembered per instance. Credentials stay in a separate encrypted launcher store. Its key is stored on the same filesystem, so protect the library and its backups. Anyone with access to the console can use the launcher. Copying a game instance does not copy its account links. Unlinking removes the local sign-in and does not revoke Microsoft permissions elsewhere.

## Later tests

Expand to three and four authenticated players after the two-player trial. Measure CPU time, heap, renderer memory and network use. Exercise respawns, resource packs, transfers and reconnects.

A Bedwars server also needs compatible versions and rules allowing the client. Use its own party and team controls. Split screen shares information between players, which can affect fair play. Do not assume public server approval.
