# Online couch co-op

## v0.7 · Two to four players online

All players share the TV and Minecraft process. Each online player needs their own eligible Java account, multiplayer permission and a controller assigned to a different PS5 user.

1. In **Fabric Couch Co-op**, create any missing guest profiles by joining a local world. Return to the launcher and sign in as the host.
2. In **Guest Accounts**, link the separate guest accounts. Scroll past the Verify and Unlink rows. Choose **Enable P2 online** and, as needed, **Enable P3 online** and **Enable P4 online**, each with a different name. Reopen Guest Accounts after each selection. The assigned rows change to **Disable**. Disable a seat to reassign it without unlinking the account.
3. Have P1 join a compatible server. Each enabled player presses **Options** on their own controller. Joins are queued in order of arrival. The player number follows the controller slot. Check the names before moving or sending chat.
4. With three players, P1 gets the top half and two guests share the bottom. Four players get a 2×2 grid. Guests can leave by holding **Touchpad + Options** for two seconds and rejoin with **Options** while P1 stays connected.
5. Choose a server that allows multiple players from one network. For troubleshooting, the console’s log server on port 8765 records per-player entries in `startup-tail.log`.

If the server sends a required pack that cannot be shared, or asks a guest to transfer servers, the affected guest can disconnect. Have P1 load the destination and pack first. After changing host connections, enable the guest accounts again. Spectator item use can still fail. Open the inventory with Triangle and select the item with Cross.

## Shared voice chat • Test 67

With Simple Voice Chat installed, P1 controls the microphone, push-to-talk, settings and local mic test. P2–P4 hear the same voices as P1 through the shared PS5 output. Distance and direction follow P1. Guests have no separate microphone, voice connection or listening position. Anyone close to P1’s microphone may still be audible.

Choose P1’s controller mic in PS5 Sound settings. For the setup tested with Test 66, connect headphones to the TV and use System Default in Simple Voice Chat. Stop the local mic test before talking online. Use TV speakers or another shared output when both players need to hear.

## Controls and troubleshooting · rejoining, packs and controller chat

- After a guest disconnect, press **Options** on that controller to retry with the same account while P1 stays connected. Each attempt checks the launcher sessions, the Java profile and multiplayer permissions. Re-enable guests after changing host servers or when the sign-in expires.
- Have P1 accept and finish loading any server resource pack first. All views share resources. Guests can use a pack with a matching SHA-1 hash that is active in P1’s resource manager. Guests decline unmatched optional packs. A required pack without a verifiable match or a server transfer ends the guest connection. Check the MCVR_COUCH lines in startup-tail.log for the specific reason.
- Press **D-pad Left** in the world for chat. Use the item-search keyboard with **Cross** to type, **Square** to delete, **Triangle** for a space, **R2** to submit and **Circle** to cancel. The slash key starts commands. L3 toggles the overlay while the vanilla chat field is open.
- **L1/R1** select a hotbar slot. **L2** uses the item and **R2** attacks. After a match, if normal use fails, press **D-pad Right** online to focus that slot in the inventory. Confirm with **Cross** or **L2**. This shortcut is disabled in Creative. If that fails in spectator mode, press Triangle and click the item with Cross.
## Managing guest accounts


1. Open the existing **Fabric Couch Co-op** instance in the launcher. Choose **Guest Accounts** beneath Repair Download. If the list is empty, first join a local world with a guest and return to the launcher.
2. Choose **Link Microsoft account** next to a saved guest. Use a different Microsoft account with a playable Java Edition profile. Complete the Microsoft device sign-in on your own phone. Keep the code private. Circle cancels.
3. Verify the guest’s Java name on the success message. Reopen **Guest Accounts** and choose **Verify** to check the saved sign-in. The host account should be unchanged.
4. Select the guest in a local world. Its Java name appears beside its local name. The local UUID, inventory, offline skin lookup and world ownership remain unchanged.
5. To remove one link, choose **Unlink** and confirm. A guest deleted in Minecraft can still be unlinked from the launcher. Remove links before giving someone else the console.

Up to three distinct guest accounts are remembered per instance. Credentials stay in a separate encrypted launcher store. Its key is stored on the same filesystem, so protect the library and its backups. Anyone with access to the console can use the launcher. Copying a game instance does not copy its account links. Unlinking removes the local sign-in and does not revoke Microsoft permissions elsewhere.

A Bedwars server also needs compatible versions and rules allowing the client. Use its own party and team controls. Split screen shares information between players, which can affect fair play. Do not assume public server approval.
