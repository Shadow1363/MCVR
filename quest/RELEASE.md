# MCVR Quest Test 103

Experimental. A tester confirmed video works with occasional brief freezes. This branch includes v0.9.3 and the experimental Ghost VR Wireless provider. [Tester guide](https://github.com/Shadow1363/MCVR/blob/v0.9.3-quest.1/quest/TESTING.md)

Select **Settings → VR headset → Quest** before Play. Wait at the Minecraft title screen and connect from Ghost VR Wireless. A connected headset should activate VR once without pressing VR mode.

The capture path uses one fewer worker and reports startup failures. If it fails, capture the T103 lines from the VR log. The test uses the same PS5 title ID as stable MCVR. Back up instances before installing.

Download **PPSA73642.zip**. Back up your instances and worlds before installing. This replaces the stable app and uses test version 00.008.103. Keep [stable v0.9.3](https://github.com/Shadow1363/MCVR/releases/tag/v0.9.3) for rollback.

Requires Ghost VR Wireless 26.9-gv2 and the capture helper described in the tester guide. Start with one player and shaders off. This build streams up to 960 × 1080 per eye at 60 fps.
