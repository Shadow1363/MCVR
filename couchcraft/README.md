# MCVR TV co-op · Test 40

This local fork of [Zortos’s Couchcraft 0.2.0](https://github.com/zortos293/Couchcraft/tree/4daf9d24d172f4c3e7e0223c2812672a1dbabff2) uses one Minecraft 26.3 process and one local world. See the [MIT license](LICENSE), [upstream PC notes](UPSTREAM.md) and [MCVR build instructions](../docs/BUILD.md).

## PS5 test

1. Assign two to four DualSense controllers to different PS5 users. Launch MCVR with the host controller. Leave the headset off.
2. Create a new **Fabric Couch Co-op** instance. Keep the default 4 GB heap. Start with no other mods or shaders.
3. Load a disposable singleplayer world. Once the host can move, press **Options** on the second controller. Select Player2 or create a profile. Check that P1 is on the left and P2 is on the right.
4. Join one at a time with Options on P3 and P4. Pick different profiles. Older instances may need **New profile** for additional players. Three players share a wide view and two smaller views. Four players get a 2×2 grid.
5. Move and aim in opposite directions. Press Triangle to open one inventory while the other player moves. Try L1/R1 to change hotbar slots. Disconnect and reconnect P2 under the same console user and check that P1 retains control.
6. Give each guest an identifiable item. Save and quit, close MCVR, reopen the same instance and world, and join with the same guests. Check inventory and location.

The PS5 user selects a controller slot. A separate local guest profile selects the Minecraft identity. Profiles live in the instance’s `config/couchcraft-profiles.json`. The world saves player data by UUID. No second Microsoft login is provided.

The launcher skips Controlify and the VR preset for couch instances. Keep Sodium, Iris, Vitrail and Vivecraft out of this test. VR plus TV and remote multiplayer co-op are outside this build.

For problems, capture the live Minecraft log at `http://<PS5-IP>:8765/exceptions.log` and note the last successful step. Look for `[Couchcraft]` lines for controller detection, profile selection and joining.
