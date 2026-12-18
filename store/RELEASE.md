# MCVR v0.67.1 · Creative inventory search

Download **PPSA73642.zip** (00.007.042). Back up your worlds before installing. This replaces other MCVR builds, including the Quest preview. Minecraft Java Edition ownership is required.

**Creative inventory search** · Each couch player now has a separate item grid and tab cache. P2–P4 get an on-screen keyboard on the Search tab. P1 can keep using a physical keyboard. Press L3 to reopen the overlay, move with the left stick or D-pad, type with Cross and apply with R2. Circle cancels.

**[Profile skins for TV co-op](https://github.com/Shadow1363/MCVR/blob/v0.67.1/couchcraft/README.md#profile-skins--test-42)** · Give a guest a Java username to load its public skin and cache it for offline play. **Mojang skin lookup** is on by default. Turn it off in Couch Co-op before guests join to keep their names local. For a custom override, place a 64×64 or 64×32 PNG such as `Player2.png` in the instance’s `game/cachedImages/skins/` folder. Skins leave guest inventories and account identities unchanged.

1. Assign two to four DualSense controllers to different PS5 users.
2. Create a **Fabric Couch Co-op** instance and load a singleplayer world on the TV.
3. Press **Options** on each additional controller in turn and choose a distinct local guest profile. Use the left stick to move the pointer, Cross to select and Circle to go back.

Three players get one wide view and two smaller views. Four players get a 2×2 grid. All views share a single game process. Reuse the same guest profile to keep its world inventory. The TV mode uses a modified [Couchcraft by Zortos](https://github.com/zortos293/Couchcraft). Keep shaders, Sodium and Controlify out of this instance.

Couch co-op supports local worlds. Remote servers and simultaneous VR plus TV play are outside this mode.

For VR, keep using **Fabric PSVR2**. The source archive, relink kit and checksums are provided separately below.
