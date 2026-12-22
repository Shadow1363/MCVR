# MCVR Quest Test 101

**Awaiting Quest 3 testing** on the v0.9.3 codebase. [Instructions and log markers](../quest/TESTING.md)

Test 53 reached the wireless listener, completed a headset connection and then aborted with an uncaught native thread creation error. Its log ends before output startup completed. It does not pinpoint the failed worker.

Test 101 checks the connection from the title screen and attempts VR once, without waiting on the render thread. The TV capture path records presentation timestamps directly, saving one native worker. Capture startup now reports failures back to Vivecraft. PS VR2 remains the default.

## Hardware checks

- Connect once during game loading and once from the title screen without pressing VR mode.
- Check stereo video, audio, Touch aiming, the menu cursor and recentering.
- Turn VR off and confirm it stays off. Manually re-enable it and check reconnection.
- Verify that launching with PS VR2 selected starts no wireless listener.
- Test shaders and multiple players separately after the plain wireless path works. The TV is required for stereo capture and cannot show an independent guest view in this mode.
