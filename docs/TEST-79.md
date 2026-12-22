# Test 79 · Shared playit.gg account

Open **Accounts** (your username when signed in) and select **playit.gg**. This replaces the Triangle shortcut on an individual instance.

- One existing link moves automatically. If you linked several instances separately, choose which link to use in Accounts. You can also link a new agent on your phone.
- Public sharing starts off on upgrade. Select **Make Open to LAN public for all Fabric 26.3 worlds** to enable it. This affects existing and future Fabric 26.3 instances, including TV, VR, hybrid and plain Fabric. Other Minecraft versions and vanilla cannot load this Fabric mod.
- Opening a world alone does not publish it. Open to LAN starts public TCP forwarding while enabled. Only share worlds you want to make reachable online. Closing the world stops forwarding. Stop public sharing to keep the account linked for later.
- Unlink removes the shared link locally. Revoke agents or remove reserved tunnels on playit.gg. Voice chat UDP is separate.

## Console release checks

1. Upgrade from Test 78. Confirm your account shows **LAN LOCAL**. If you had one previous link, no new approval should be needed.
2. Turn sharing on once. Host a disposable minigame via LAN, connect externally using the address in chat, then exit and verify disconnection.
3. Launch another Fabric 26.3 instance. Host a normal world via LAN and verify the public address works without another login.
4. Disable sharing in Accounts. Relaunch the first instance, open to LAN and confirm only local hosting starts.
