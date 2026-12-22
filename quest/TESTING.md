# MCVR Quest Test 103

**Experimental. A tester confirmed video works with occasional brief freezes.** Based on [MCVR v0.9.3](https://github.com/Shadow1363/MCVR/releases/tag/v0.9.3).

Minecraft Java 26.3 runs on PS5. Ghost VR Wireless carries the picture, audio and tracking between the PS5 and a standalone Quest. Quest 3 is the first test target. No PS VR2 is needed for this path.

**Back up your worlds and instances first.** This preview uses the same PPSA73642 title ID as stable MCVR and replaces its app files. Keep the [stable v0.9.3 package](https://github.com/Shadow1363/MCVR/releases/tag/v0.9.3) for rollback. You need your own Minecraft Java Edition account.

## Before opening MCVR

1. Use a trusted local network. A wired PS5 and a Quest on nearby 5 GHz Wi-Fi are preferable. Keep the TV visible for setup. Its picture and the console audio mix will be streamed.
2. Confirm [Ghost VR streaming](https://theghostonline.dev/manual/ghost-vr/stream-to-headset.html) works first. Use **Ghost VR Wireless 26.9-gv2** from [Ghost VR releases](https://theghostonline.dev/theghostonline/Ghost-VR/releases). The stock WiVRn client uses a different protocol.
3. Ghost VR must already have set up its capture helper through **Stream to headset** on a supported game tile. Leave Payload Manager running. MCVR uses that existing installation and Ghost VR's pairing settings. Close the other game before launching MCVR.

## First run

1. Install the full **PPSA73642** folder from the Test 103 ZIP (00.008.103). Use DualSense in the launcher.
2. Under **Settings**, scroll to **VR headset** and press **X** to change **PS VR2** to **Quest**. This choice lasts one launch. Start with 6 GB and shaders off. Skip L3 + R3.
3. Press **Play** on a **Fabric MCVR** instance with Vivecraft enabled. Use one player for this test. During startup, open Ghost VR Wireless on Quest and choose **MCVR Quest**. If discovery fails, try **Add server** with the PS5's LAN address. Pair using the console prompt or Ghost VR's **Settings → Streaming → Stream to headset**. Do not share the PIN.
4. Leave Minecraft on its title screen. The Quest button indicates that it is waiting. Connect from the headset without pressing VR mode. The title screen checks twice per second and starts VR once. If you switch VR off or video fails to start, reconnect and use VR mode to retry. The TV should show two views side by side. This build requests 960 × 1080 per eye at up to 60 streamed frames per second. The headset can refresh faster.
5. In an unshaded world, check each eye separately, turn slowly, then check sound and both Touch controllers. Test pointing, selecting, moving, turning, breaking and placing blocks, inventory and the wrist hotbar. Pause if the view is reversed, unstable or uncomfortable.
6. Remove the headset briefly, reconnect, and report whether video, sound and controls recover. Quit MCVR to end the streaming session. Relaunching defaults to PS VR2.

## Touch controls in Test 103

- Use DualSense for the MCVR launcher. In the flat Minecraft menu after wireless connection, move the right stick to show the cursor.
- In VR, point the right Touch controller. Trigger or A selects. B backs out or opens the pause menu. Moving the right stick switches to a stick cursor for that screen. Recenter or open another screen to return to aiming. These are the default right-handed bindings.
- Face forward and hold **left Menu** for one second. The title screen resets horizontal position and facing. In a world, the view rotates around the current head position. Height is preserved. The headset’s recenter signal is also handled when transmitted.
- If the connection drops, check whether the app remains open and whether the headset can reconnect. The PS5 log entry `quest.worker.stack 0` indicates successful fallback worker creation. A missing entry can mean normal thread creation succeeded.

## What to report

Send the headset model, Quest OS, PS5 model and firmware, Ghost VR and Wireless versions, and the last working step. Say whether the TV showed two eyes, whether the headset displayed both correctly, and which controls responded.

While the game is open, use **Support** on the local MCVR web page to preview the VR log. If it froze, reopen only the launcher and collect the log before the next game. Share only the relevant T103 lines after review. Never share pairing files, PINs, account details or a complete console dump.

- `quest.discovery.start 0` means MCVR started its wireless backend.
- `quest.listening 1` marks the open listener. `quest.client.accept 1` shows the client reached it.
- `quest.capture.begin 1` and `quest.capture.ready 1` bracket video startup. Look for `quest.session.shared 1`. Include any `quest.worker.alloc`, `quest.worker.reserve`, `quest.worker.setstack`, `quest.worker.error` or `quest.capture.thread.error` values.
- `quest.connected 1` means a headset connected.
- `quest.output.start 0` means the output path opened. It does not confirm receipt of video.
- `quest.video.first` and `quest.audio.hz` indicate video and audio activity. Increasing `quest.decoded` indicates client decode feedback.
- `frame.sense 3` means both Touch controllers reported tracked poses through the shared input bridge.

The overlay counts submissions. It cannot measure exactly what the headset displayed. PS VR2 refresh settings, adaptive triggers and Lossless frame generation are disabled on the Quest path.
