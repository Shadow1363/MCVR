# Test 80 · Automatic TV and headset co-op

New Fabric MCVR instances include Couchcraft and Vivecraft together plus the approved starter preset. Existing instances keep their mod choices. If you removed or disabled one of the two built-in mods, press **Square** on the instance screen to restore both. The instance should say **Auto / TV or VR + TV**. Individual overrides remain under Mods → Installed.

## PS5 checks

1. With both mods loaded, leave VR off in Minecraft. Load a normal world or a minigame. Use a second DualSense on a separate console profile and press Options. Check that P2 gets the profile picker and a working split view. Try P3 and P4 if available.
2. With VR off, confirm Guest Accounts is available and test a configured guest on a supported Java server.
3. Use the same instance with VR on. Check that P1 has headset output and that joining guests share the TV. Check the TV split again with VR off. If Minecraft allows switching in a world, verify guest controls, menu scale and viewports survive the transition.
4. Disable a bundled mod under Installed, reopen the instance, and check that the override is preserved until explicitly restored.

The automated tests cover a loaded Vivecraft bridge with VR off, simulated headset transitions and seat choices. Physical controller and display transitions need console testing.
