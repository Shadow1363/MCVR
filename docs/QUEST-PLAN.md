# MCVR • Quest support (unscheduled)

Run Minecraft on PS5 and stream stereo video and audio to a Quest on the local network. Return head and Touch controller tracking to Vivecraft. Start with one headset and document its model, software versions and measured limits.

[Ghost-VR](https://theghostonline.dev/theghostonline/Ghost-VR) documents [streaming to a headset](https://theghostonline.dev/manual/ghost-vr/stream-to-headset.html) for PC VR titles through Ghost VR Wireless, based on [WiVRn](https://github.com/WiVRn/WiVRn). MCVR is a native PS5 title. Confirm the remote backend can serve it before promising support. Venture runs Quest software on PS5 and serves a different direction.

- [ ] Compare the pinned Ghost-VR remote/backend/psvr2_remote.cpp interface with MCVR’s local session, tracking and stereo buffer calls. Audit remote/server, encoder, audio and client dependencies. Review licenses, notices and compatible client distribution.
- [ ] Add an explicit local PS VR2 or remote Quest selection. Prove opt-in pairing, headset discovery and disconnect with no PS VR2 attached. Keep pairing data and poses out of shared logs.
- [ ] Send a left/right test pattern and audio, then an unshaded world at a supported refresh rate. Verify projection, eye separation, predicted poses, audio sync, recentering and reconnect.
- [ ] Map Touch hands, grips, triggers, sticks and buttons to Vivecraft. Test launcher navigation, interaction, inventory and loss of focus. Hide PS VR2-only hardware controls.
- [ ] Measure encode, network, decode and display delays separately, including jitter and packet loss. Check controller latency, recovery and local PS VR2 regression. Test shaders and frame generation separately only after plain streaming passes.
