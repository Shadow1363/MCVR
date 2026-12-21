# Test 78 · LAN hosting

Test 77 on PS5 reported two TCP BindException failures with category PERMISSION before publication, while the launcher's system-assigned TCP port check passed. The logs did not record the requested port or the reason for the platform restriction.

Test 78 first requests the selected port. If binding a positive port throws BindException, it retries once with port zero so the OS selects a free port. The live listener supplies the port for the LAN beacon, host chat and optional playit.gg forwarding. Other errors propagate to Minecraft. Local-only hosts get the same fix without starting the public agent.

## Console checks

1. With playit.gg off, open a normal world to LAN. Use the port shown in chat to connect from another device on the LAN. Close the world.
2. Repeat with a minigame. Verify the second local player can still join.
3. With playit.gg linked and explicitly enabled, host a disposable world on LAN. The port shown in chat must match the playit.gg connection message. Test an external connection and disconnect by closing the world.
4. If publication fails, keep the app open and check exceptions.log for the requested port, retry and final result under [MCVR] LAN. If local hosting works but no domain appears, diagnose the agent separately.
