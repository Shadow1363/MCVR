# Online couch co-op feasibility

The four-player TV build shares one Minecraft process. It has one launcher account and an integrated server. The guest connector opens local memory connections. The local player UUID is a save key and the skin lookup is cosmetic. Neither authenticates a remote player.

## First experiment

Use a private Java server with normal account authentication, matching the client version. Start with two separately entitled accounts. Keep singleplayer guest saves untouched.

1. Add a local profile to account mapping using the verified Java profile ID. Keep sign-in data separate from the guest JSON. Support independent sign-out and reject duplicate active accounts.
2. Give each player their own authenticated user, profile keys, chat state and connection lifecycle. Check each account’s multiplayer permissions. Route asynchronous login callbacks to the correct player even if another viewport is active.
3. Have the host choose the server and each guest explicitly join. Verify distinct names and UUIDs on the server, independent movement and chat, then disconnect P2 and verify P1 stays connected. Check that expired sign-ins never fall back to the host account.
4. Expand to three and four players. Measure CPU time, heap, renderer memory and network use. Exercise server transfers, respawns, resource packs and reconnects.

A Bedwars server also needs compatible versions and rules allowing the client. Use its own party and team controls. Split screen shares information between players, which can affect fair play. Do not assume public server approval.
