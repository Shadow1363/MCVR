# NeoForge on PS5 — v1.21

Create a new instance. Choose the Minecraft version first, then **NeoForge [Experimental]**. Use a keyboard and mouse for gameplay. No controller mod is installed automatically. Keep an existing Fabric MCVR instance for PS VR2, couch co-op, and minigames.

| Minecraft | NeoForge | First launch |
|---|---|---|
| 26.3 | 26.3.0.119 | Install online and launch directly. |
| 1.21.1 | 21.1.269 | Install online and press Play. When prompted, close MCVR fully, reopen it, then play this instance again. |

The 1.21.1 module request is consumed at the next launcher startup. If another session starts without those modules, repeat the restart when prompted. Initial setup downloads verified dependencies and processes the client locally. Keep MCVR open during preparation. No Minecraft client or prepatched game JAR is in the install ZIP.

Test a new singleplayer world without mods first. Save and reopen it. Then try a client-side NeoForge mod matching the exact Minecraft version through Mods → Browse or upload a JAR containing `META-INF/neoforge.mods.toml` in the web manager. Check its dependencies separately for manual uploads. Fabric modpacks and the Fabric Approved catalog are separate.

The official installer profiles come from [NeoForge Maven](https://maven.neoforged.net/releases/net/neoforged/neoforge/). The 1.21.1 profile also needs Mojang client mappings. The launcher verifies SHA-256 pins before invoking processors, uses the Java 25 worker, and disables the desktop early progress window in new configs. On 1.21.1 the launcher prepares a private copy of Mixin with an optional dependency on java.instrument, which the PS5 runtime omits. The original library stays unchanged.

## Create singleplayer on Minecraft 1.21.1 (experimental)

**Keyboard and mouse recommended.** Create 6.0.10 worked in singleplayer on PS5 with NeoForge 21.1.269. Some items may flicker.

1. Create a separate **Minecraft 1.21.1** instance and select **NeoForge [Experimental]**.
2. Launch once without mods. If prompted, close MCVR fully, reopen it and press Play again.
3. Install **Create 6.0.10** for NeoForge 1.21.1 through **Mods → Browse**. Start a fresh singleplayer world.

**Leave Create Aeronautics and Sable disabled.** Sable 2.0.7 failed to load its native physics library on PS5 during world creation. Back up existing worlds before changing mods.

NeoForge on **26.3** also passed a test without mods. Keep using **Fabric MCVR** on 26.3 for VR, split screen and minigames.

If launch fails, reopen MCVR once and leave the launcher open to preserve diagnostics.
