# Test 77 · Unified Fabric and optional playit.gg hosting

This local build shares title PPSA73642 with v0.8.5. Back up important saves before testing.

## One instance

1. Create Fabric MCVR on Minecraft 26.3. It starts in TV mode. Check an existing Couch or PS VR2 instance keeps its original mode.
2. On the instance page press Square to cycle TV, VR + TV and PS VR2. Relaunch each mode and check that the same saves are listed.
3. In Mods → Installed toggle Couchcraft or Vivecraft and verify the resulting mode. Disable both to use plain Fabric. Uninstall one and check that Square skips modes that require it. Use Mods → Approved to restore and enable it. Other instances and bundled app files should stay unchanged.

## Optional public Minecraft Java server

1. Start with sharing off. Open a world to LAN and check there is no playit.gg message. Close the world.
2. On the instance page press Triangle and choose Link. Open the private claim URL on your phone, sign in to playit.gg and approve this agent. Keep the code private. Check Circle can cancel a pending link.
3. Linking alone leaves sharing off. Use Triangle again to enable public sharing for this instance. Every subsequent Open to LAN here will request internet access for the world. Use a disposable world and only trusted mods. Anyone with the address can try to join.
4. Open to LAN with a chosen port. Look for the same port in host chat followed by the public address. Test from outside the home network with a Java client. Leave the world and verify the remote client disconnects and cannot rejoin. Repeat with a different port.
5. Disable sharing or unlink via Triangle. Unlink removes the local key. Remove the agent in the playit.gg dashboard to revoke it remotely.

The optional mod forwards Minecraft Java TCP to the published port on loopback. Voice chat UDP is outside this test. Closing the world stops the agent and preserves the account's tunnel allocation for reuse. A connection failure should leave local LAN available. No public access or account approval was exercised in offline tests.
