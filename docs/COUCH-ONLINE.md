# Online couch co-op feasibility

The four-player TV build shares one Minecraft process. It has one active host account and an integrated server. Test 43 adds saved guest account links for a future online mode. The guest connector opens local memory connections. The local player UUID is a save key and the skin lookup is cosmetic. Neither authenticates a remote player.

## Test 43 · v0.68 guest accounts

1. Open the existing **Fabric Couch Co-op** instance in the launcher. Choose **Guest Accounts** beneath Repair Download. If the list is empty, first join a local world with a guest and return to the launcher.
2. Choose **Link Microsoft account** next to a saved guest. Use a different Microsoft account with a playable Java Edition profile. Complete the Microsoft device sign-in on your own phone. Keep the code private. Circle cancels.
3. Verify the guest’s Java name on the success message. Reopen **Guest Accounts** and choose **Verify** to check the saved sign-in. The host account should be unchanged. Test a full restart before adding the other guests.
4. Select the guest in a local world. Its Java name appears beside its local name. The local UUID, inventory, offline skin lookup and world ownership remain unchanged.
5. To remove one link, choose **Unlink** and confirm. A guest deleted in Minecraft can still be unlinked from the launcher. Remove links before giving someone else the console.

Up to three distinct guest accounts are remembered per instance. Credentials stay in a separate encrypted launcher store. Its key is stored on the same filesystem, so protect the library and its backups. Anyone with access to the console can use the launcher. Copying a game instance does not copy its account links. Unlinking removes the local sign-in and does not revoke Microsoft permissions elsewhere.

Local tests use simulated Microsoft, Xbox and Minecraft responses. Test 43 needs a real console sign-in. No remote guest connections are enabled yet.

## Next experiment · authenticated multiplayer

Use a private Java server with normal account authentication, matching the client version. Start with two separately entitled accounts. Keep singleplayer guest saves untouched.

1. Recheck linked Java IDs and ownership before every online join. Reject duplicate active accounts, including the current host.
2. Give each player their own authenticated user, profile keys, chat state and connection lifecycle. Check each account’s multiplayer permissions. Route asynchronous login callbacks to the correct player even if another viewport is active.
3. Have the host choose the server and each guest explicitly join. Verify distinct names and UUIDs on the server, independent movement and chat, then disconnect P2 and verify P1 stays connected. Check that expired sign-ins never fall back to the host account.
4. Expand to three and four players. Measure CPU time, heap, renderer memory and network use. Exercise server transfers, respawns, resource packs and reconnects.

A Bedwars server also needs compatible versions and rules allowing the client. Use its own party and team controls. Split screen shares information between players, which can affect fair play. Do not assume public server approval.
