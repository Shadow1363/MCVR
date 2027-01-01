# Mod compatibility

## NeoForge (experimental)

[Create 6.0.10 on Minecraft 1.21.1](NEOFORGE-TEST.md) worked in PS5 singleplayer with NeoForge 21.1.269. Keyboard and mouse are recommended. Some items flicker. Create Aeronautics with Sable 2.0.7 crashes during world loading. NeoForge 26.3 was tested without mods.

## Fabric MCVR

MCVR targets Minecraft Java 26.3 with Fabric and bundled Vivecraft. The following combinations have been reported working by players. Test 25 ran on PS5 Pro at 1024 pixels per eye with a 6 GB Java heap and native 120 Hz selected. Exact mod versions were unavailable in the performance logs.

| Mod or feature | Reported support | Notes |
| --- | --- | --- |
| Vitrail | Experimental | Player confirmed the GUI returned with shaders on Test 28. See pack-specific limits below. |
| Sodium | Working in solo VR, TV co-op and three-player hybrid | TV co-op confirmed with 0.9.4+mc26.3. |
| FerriteCore | Working in TV co-op | 9.0.0 on Minecraft 26.3 |
| Mod Menu | Working in TV co-op | 21.0.3 with Placeholder API 3.2.0+26.3 |
| Vitrail in TV co-op and hybrid | Experimental in Test 55 | Vitrail 0.13.0-beta crashes on world entry with Sodium 0.9.4 even with shader packs off. Desktop chunk renderer checks pass with Sodium 0.9.2 and Sodium Extra 0.9.5. PS5 split-screen rendering remains unverified. |
| Sodium Extra | Working in VR | The FPS overlay can count multiple render passes per headset frame. |
| ImmediatelyFast | Working in VR | Tested in the same mod set. Individual performance gains were not measured. |
| Proximity voice chat | Reported working in multiplayer | Exact voice chat mod and version still need confirmation. |
| Fast Loader | Launched alongside Sodium in an earlier test | No isolated performance or stability test yet. |

### Reading FPS in VR

[Sodium Extra’s Minecraft 26.3 counter](https://github.com/FlashyReese/sodium-extra/blob/aba03dc8e8bf1d85f7c62b13e5450f5f06c54d9d/common/src/main/java/me/flashyreese/mods/sodiumextra/mixin/fps/MixinGameRenderer.java#L10-L15) samples every call to `GameRenderer.render()`. Vivecraft can render the interface and each eye separately. At 120 stereo frames per second, three calls per frame explain an overlay reading near 360. Other views may change the pass count, so avoid using a fixed divisor.

Test 34 splits submissions into `submit.render.x10` and `submit.generated.x10`. Divide each by 10 for FPS. The overlay shows these rates over a shorter window. A submission can still be dropped by the display.

For total headset submissions, divide `submit.fps.x10` by 10 in the PS VR2 log. For panel refresh, divide `video.vblank.hz.x10` by 10. The Test 25 capture averaged 113.9 stereo submissions/s across 26,700 intervals, rising to 119.7 over the final 11,700 intervals with 119.8 Hz measured refresh. This is one run with occasional dips. It does not isolate the effect of any mod.

### Test 27 preset

[New Fabric PSVR2 instances](MOD-PRESET.md) automatically install Fabric API, Sodium, Sodium Extra, ImmediatelyFast and experimental Vitrail. Open **Mods → Approved** from Browse or Installed to see player-tested performance mods. Choose **Apply VR preset** to switch an existing VR installation. Installing a preset mod rechecks current Modrinth releases against enabled preset mods. Apply the full preset again to check for updates without waiting for a new MCVR build. Approved describes prior player reports, not a hardware certification of these exact versions.

### Installation and reporting

The launcher skips Controlify and its keyboard add-on for the bundled VR instance. Avoid duplicate Vivecraft installations. Shader packs are optional. See the reports below before enabling one.

**Working mod reports** should include exact versions, dependencies and a project link. Try one change at a time in a backed-up world. Check both eyes, moving and turning, menus, world loading and a full relaunch. [Send a report](../SUPPORT.md).

**Known limitations** include inconsistent controller vibration, experimental adaptive trigger feedback and a standing-only control mode. Eye tracking and foveation are disabled.

## Shader hands and menus in v0.5.1

A PS5 Pro player confirmed the fix for shader hands and held items obstructing the view during interactions. The session used BSL v10.1.9 with Vitrail. Minecraft debug text and the profiler now hide temporarily in VR menus. This change leaves third-party FPS counters alone.

## Test 28 shader reports

PS5 Pro, Minecraft 26.3, PS VR2, Fabric Loader 0.20.1, Fabric API 0.169.4, Sodium 0.9.2, Sodium Extra 0.9.5, ImmediatelyFast 1.17.2, Vitrail 0.13.0-beta, 1440 pixels per eye, 6 GB Java heap. These results apply to the tested files and settings.

| Pack | Observed result |
| --- | --- |
| Photon v1.4 | Failed to compile the world0/composite14 fragment shader at generated line 1393. The compiler found no matching ofTexture overload and rejected the rgb swizzle. |
| Super Duper Vanilla (version unknown) | Failed twice in the world0/deferred1 vertex shader. The compiler rejected tokens after #if directives starting at generated line 961. |
| Complementary Reimagined r5.10.1 | Rendered on first entry. One fresh launch froze shortly afterward. The log ends without a recorded Java exception or VM abort. Enabling the pack after joining worked in the next session. |
| Complementary Unbound r5.10.1 | Rejoining with the pack active briefly stalled and recovered. |

### Cold launch comparison

Vitrail reloads the pack when world registries become available. Both Complementary joins reused 14 translated programs and allocated 166 MiB of colour targets. The earlier session also had Vivecraft menu world geometry building with no completion logged. The next session finished that work before shaders were enabled. This suggests a test for overlapping startup work. It does not establish why the first session stopped.

For a controlled comparison, set **Menu World Settings → Worlds → None** before closing Minecraft. Restart with Reimagined still enabled and enter the same world with unchanged graphics settings. Compare with a fresh launch using the original Worlds setting. If the game freezes, save exceptions.log, native-stderr.log and gc.log from the launcher before another restart. Keep raw logs private.

For regular play while investigating, turn shaders off before quitting and enable them after the world settles.

## Local split-screen shader test 57

On Test 56 with ImmediatelyFast disabled, two players joined an integrated server. Vitrail 0.13.0-beta repeatedly requested a pack reload as the active player changed. After selecting BSL v10.1.9 the renderer kept rebuilding 958 × 1080 targets and slowed to roughly one frame per second.

Couchcraft mcvr.14 uses the host registry identity for Vitrail's reload check when a local guest shares the host's dimension. The players keep separate registry data. Remote servers and different dimensions retain Vitrail's normal behavior.

Pending PS5 verification, keep ImmediatelyFast disabled, Sodium 0.9.2 and Sodium Extra 0.9.5 installed. Join with two players in the same dimension, then select BSL. Check both views for smooth movement and correct lighting. In exceptions.log, check that repeated registry reload messages and target allocations stop once the pack settles.

## Split-screen camera and shadow test 58

Couchcraft mcvr.15 gives Vitrail 0.13.0-beta a separate camera history per player. While split, it requests fresh shadow passes and disables Vitrail's shared temporal accumulation. Shader packs can still implement their own history effects. Redrawing shadows may reduce frame rate.

Desktop TV and hybrid checks exercised 600 switches across three simulated seats. Two-player PS5 testing showed partial success. Shadow artifacts and pack freezes remain possible. Test BSL with ImmediatelyFast off, one player stationary and the other rotating and walking. Swap roles. Check for moving shadows, ghosting and frame rate changes. If needed, disable the pack's TAA and motion blur for comparison. Body Camera Shader v1.6.2 froze after rendering on Test 57. A fix has yet to be confirmed.

## Test 61 • Online couch voice and shader reloads

PS5 verification pending. Test 59 with Simple Voice Chat 2.6.28+26.3 reset the shared voice connection on P2 join. Vitrail 0.13.0-beta logged repeated registry reloads with BSL 10.1.9.

Couchcraft mcvr.16 keeps the voice connection on P1. One microphone transmits from P1's location. P2 joining or leaving should leave P1 connected. No independent guest microphone or proximity stream is provided. The same-dimension Vitrail reload check now covers remote couch guests too. Actual world registries stay separate.

1. Select the DualSense input and headset output in PS5 Sound settings. Route game audio to the headset. In Simple Voice Chat use the PS5 system microphone and PS5 Speakers. Check mute and activation mode.
2. With shaders off, have a remote player verify P1 can speak and hear them. Join P2, leave and rejoin. Check two-way audio each time. Look for "voice P1 retained" in exceptions.log and check that joining P2 does not restart voice.
3. Enable BSL with both players in the same dimension. Check both views, movement and audio. A continuing stream of "reloading the pack" messages after loading indicates a regression.

## Test 62 • Dual input test, multiplayer transfers and exit diagnostics

- In launcher Settings, open Two-player microphones with two controllers assigned to separate PS5 users. Connect the headset to the second controller. With both players ready, press X. Speak in turn as prompted. Each pair shows the strongest average input levels for P1 and P2 during that turn. The test discards audio and logs only levels and status. Circle cancels. Cross-talk, mute or a shared system route can make the result inconclusive. Gameplay still uses Test 61 shared voice until separate inputs and voice clients are working.
- When P1 changes regions via a Minecraft transfer, wait for the destination to load, then press Options on P2 for a fresh join. The launcher keeps the selection pending for up to 60 seconds for the specific transfer connection. An ordinary disconnect still clears guests. Servers that accept only transferred connections may reject a fresh join.
- After quitting normally, check the PS5_SESSION AUDIT result in exceptions.log. The clean-return check allows up to two seconds for logs and shutdown to settle. A failed audit still reports a failure.

## Test 63 • Launcher microphone detection

Test 62 returned 0xffffffff on every launcher test attempt. Its preflight depended on the guest controller handle that SDL normally opens in game. Test 63 gets the two signed-in PS5 users directly. Sign in only P1 and P2 for this test so the second input is unambiguous. Open Settings → Two-player microphones and press X once. During the two prompts, speak into the requested mic only. The diagnostic reports input-open failures separately and logs aggregate level and mute counts, without audio or user IDs. Separate in-game voice connections remain pending hardware verification.

## Test 64 • Couch voice input

Test 63 opened both signed-in users' inputs. Neither reported mute during the prompts. The second pass showed a stronger signal from each prompted input. In-game, Simple Voice Chat opened one system source. An audio worker also lost the player level while P2 loaded.

1. In PS5 Sound settings choose the controller mic for the speaking user, when available. Keep the headset as output. If a wired headset takes over that controller's input, use the other user's bare controller.
2. In the launcher choose Settings → Game microphone. P1 is the default. P2 requires exactly two signed-in users and resets when the launcher restarts. The selection applies to the game's OpenAL microphone for that launch. Get the second user's agreement before selecting their mic.
3. In a Couch instance with Simple Voice Chat 2.6.28, select PS5 mic +12 dB. Try +24 dB only for quiet input. These are gain profiles for the chosen system input. Default and PS5 system microphone use normal gain. Leave the system mute and voice activation settings under player control.
4. Test with a nearby remote player before and after P2 joins. Check the MCVR_MIC frame peaks and sendOk/sendFailed counts in exceptions.log. Successful sends are local reports and cannot confirm audibility at the receiver. Check for AudioChannel errors when P2 loads.

This build keeps one proximity connection at P1's position. The physical source for each user follows PS5 routing. No audio samples are logged.

## Test 65 • Unamplified voice and repeated world audio

Test 64 reported sustained voice sends and audible white noise with +12 dB. Test 65 removes both software boosts. Old boost selections open the default microphone without gain. P1 uses the ProsperoCraft system input path. The optional P2 route remains available. Voice diagnostics count silent and repeated frames and measure levels without saving speech.

Check the system microphone level first, then use Simple Voice Chat's System Default in a fresh game launch without running the dual microphone test. Compare a short quiet interval with speaking. Adjust voice activation so quiet does not trigger transmission. Have a nearby remote player verify audibility, then join P2. The log's send count only measures local sends.

For game audio, trigger one block sound and then rapid distinct block sounds near both players. Test 65 matches delayed positional sound copies between seats in the same dimension for up to 350 ms. This does not filter the separate voice channel or headset monitoring.

## Test 66 • Local mic playback

Test 65 confirmed that remote players heard P1 with headphones connected to the TV and the DualSense acting as input. The launcher level test ended before its second prompt. Its meters do not play audio.

Couchcraft mcvr.20 selects Simple Voice Chat's raw monitor path during the in-game mic test. The mod retains control of speaker volume and temporarily reserves the shared mic for the local test. Stop testing before talking to other players. Normal gameplay keeps the same activation, mute and network behavior. The console still has one voice connection at P1's position.

Start with low headphone volume. In the Couch instance, open Simple Voice Chat settings and use the test button for five seconds. Repeat after P2 joins. Check MCVR_MIC localPlayback and volume to confirm the mod calls speaker playback. This does not establish that samples reached the headphones. maxReadGapMs measures the longest gap between application reads, including pauses when switching modes. Compare a steady gameplay interval to one containing the reported cutouts.

## Test 67 • Shared voice release candidate

Test 66 logs showed three P2 joins with the primary voice connection retained. P1's mic test worked on console. The logs also showed a separate Vitrail pack reload loop and missing shader directory errors.

Test 67 keeps one P1 microphone and one mix from P1's position. It removes experimental guest input selection and the dual mic diagnostic. Guest render passes no longer set the voice listener. Guest views show a listen-only join badge and omit the local mic HUD. Simple Voice Chat remains optional.

On PS5, start with shaders off. Have a remote player speak while P1 stands still. Turn P2 around and walk away, then leave and rejoin. Check that the remote voice stays at the same volume and direction, only P1 can operate the mic test, and P1 can still transmit. A guest speaking near P1's physical mic can still be heard.
