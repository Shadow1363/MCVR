# MCVR credits

MCVR is an independent fork by Shadow1363. Changes through 2026-12-17 include native stereo output, the PS VR2 Vivecraft provider, Sense controls, launcher profiles, artwork, separate storage and local reports. The [source manifest](sources.json) identifies the upstream revisions. See [NOTICE](NOTICE) and the [GPL](LICENSE) for the fork. Each component retains its own license and exceptions.

## Code used in MCVR

- [Prospero Horizon v0.1.0-alpha.4](https://github.com/canersin/prospero-horizon/tree/v0.1.0-alpha.4) by canersin and [Horizon](https://github.com/horizon-rust/horizon) contributors provides the experimental native Rust client for Minecraft 26.4.1. MCVR builds `horizon.bin` with [direct launch and profile content controls](horizon/). The linked build ships under GPL-3.0 with its notices in `licenses/horizon`.
- Java 26.4 and 26.4.1 support incorporates [ProsperoCraft build 343](https://github.com/mateo-cogeanu/ProsperoCraft/commit/7b6244580d9d933af9afe37f2bec3df16cd23282).

- The Java 17 workers use [mateo-cogeanu’s PS5 runtime](https://github.com/mateo-cogeanu/ps5-java25-homebrew/tree/bc5c1e21ce8285e96a4ef160f38726cc50150d06/Development/java25/lts) and [OpenJDK 17](https://github.com/battleblow/jdk17u/tree/7d679b0486460f9f534e5e955dd192993d1ff5ef). MCVR adapts the storage paths, audio startup, thread settings and diagnostics. The release includes runtime sources, patches and the upstream notices.

- [ProsperoCraft](https://github.com/mateo-cogeanu/ProsperoCraft) provides the launcher, installation and game startup. Copyright © 2026 mateo-cogeanu, ProsperoCraft. [GPL-3.0-or-later](src/ProsperoCraft/LICENSE) · [Full upstream notice](src/ProsperoCraft/NOTICE)
- [Ghost-VR](https://theghostonline.dev/theghostonline/Ghost-VR) provides PS5XR and tracking statistics. The firmware compatibility tables and Sense trigger update come from [Ghost-VR v1.4.16](https://github.com/theghostonline1/Ghost-VR/tree/bdd4ad72f401cf66a91cc182a4fba7f9e3a301e9). Play area support, frame repeat handling and vibration status come from [Ghost-VR v1.5.7](https://github.com/theghostonline1/Ghost-VR/tree/c8ca405ab1ca5f731c47f9add746ece0c7caeb52). Copyright © 2026 theghostonline. [GPL-3.0-or-later](src/Ghost-VR/LICENSE) · [Third-party notices](src/Ghost-VR/THIRD_PARTY_NOTICES.md)
- [Vivecraft](https://github.com/Vivecraft/VivecraftMod) provides stereo rendering and motion controls. Thanks to the Vivecraft team and contributors, and to Pete Tabram and Mark Browning for Minecrift © 2013. [LGPLv3 and component licenses](mods/Vivecraft-PSVR2/LICENSE.md)
- [PS5 Java 25](https://github.com/mateo-cogeanu/ps5-java25-homebrew) by mateo-cogeanu and contributors provides the runtime. Thanks to BlackBearReloaded for the PS5 native app boilerplate, the PS5 payload SDK team, and the OpenJDK, Mesa/RADV, SDL, LWJGL, OpenAL Soft, libwebp and STB contributors. [Runtime notices](notices/PS5-Java.md). MCVR v0.9.1 expands the ZGC backing table in the [PS5 port of FreeBSD OpenJDK](https://github.com/freebsd/openjdk/tree/b219cdec88ca2e165711f63b8158ab78303facc8). The release includes the patched OpenJDK sources and [build steps](runtime/zgc10/README.md).
- [Fabric](https://fabricmc.net/) provides the mod loader. Mod and pack thumbnails belong to their authors. Minecraft belongs to Mojang. Players supply their own account and download game files separately.

- [Playit Companion core](https://github.com/playit-cloud/playit-companion/tree/806f8b0ddeb05b20cf0904c45ef2efff1fb82a5e/core) provides the Java agent and protocol adapted for optional LAN sharing. © 2025 Skye. [MIT license](mods/MCVR-Playit/src/main/resources/PLAYIT-LICENSE.txt)

## Bundled minigames

- [Manhunt](minigames/manhunt/README.md) is the MCVR data pack by Shadow1363, distributed under [GPL-3.0-or-later](minigames/manhunt/LICENSE).
- [BedWars](minigames/bedwars/README.md) uses an MCVR [GPL-3.0-or-later pack](minigames/bedwars/LICENSE) and Couchcraft server code. Shadow1363 supplied the Airshow save. Credit for the original Airshow arena belongs to its creators. The code license does not cover the map. Gameplay draws on Hypixel Bed Wars.
- [SkyWars Solo](minigames/skywars/README.md) is an MCVR [GPL-3.0-or-later data pack](minigames/skywars/LICENSE). Shadow1363 supplied the Stonehenge and Vahido saves. The data pack license excludes the maps.
- [Hunger Games](minigames/hunger/README.md) is an MCVR [GPL-3.0-or-later data pack](minigames/hunger/LICENSE). Shadow1363 supplied the separate Cavern Large arena. The data pack license excludes the map.
- [Tumble](minigames/tumble/README.md) is an MCVR [GPL-3.0-or-later data pack](minigames/tumble/LICENSE). The separate Tumble - Default arena was supplied by Shadow1363 for this build. The data pack license does not cover the map.
- [Infection](https://github.com/Shadow1363/infection/tree/df7bb1a6b2066fff2634eb4fac375a3c5f9c9a06) from Shadow1363’s repository, originally by [Plexion](https://l.plexion.dev/infection). See the [adaptation notes](minigames/infection/README.md) and [GPLv3 license](minigames/infection/LICENSE).
- [Lava Rises](https://github.com/Shadow1363/LavaRises/tree/0afcc5c2b207269afb97c428f44ec5877a029969) from Shadow1363's repository, with the original breathofshadows.com attribution, functions, pack metadata and [GPL v3 license](minigames/lava/LICENSE). The source is in `minigames/lava`. MCVR provides the world creator and browser integration.

## Mods downloaded by the VR preset

Thanks to the developers of [Vitrail](https://modrinth.com/mod/vitrail-shaders), [Fabric API](https://modrinth.com/mod/fabric-api), [Sodium](https://modrinth.com/mod/sodium), [Sodium Extra](https://modrinth.com/mod/sodium-extra) and [ImmediatelyFast](https://modrinth.com/mod/immediatelyfast). The launcher obtains these mods from Modrinth. Each project retains its own license.

## Launcher and artwork

[Mihawk’s PS5_VKHomebrewUI](https://github.com/mihawk-99/PS5_VKHomebrewUI) builds on [BlackBearReloaded’s ps5-homebrew-ui](https://github.com/blackbearreloaded/ps5-homebrew-ui). The package retains the toolkit and Inter font notices under `assets/java25/launcher-toolkit`.

[MultiMC](https://github.com/MultiMC/Launcher) and [Prism Launcher](https://github.com/PrismLauncher/PrismLauncher) contributors supplied the inherited instance icons. Artwork by AutiOne, Boba, ely, Fulmine, gon sawa, Pankakes, tobimori and Zeke was rasterized to 72 × 72 under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). See [individual credits](notices/attribution.json), [upstream copying terms](notices/UPSTREAM-COPYING.md) and [license](notices/UPSTREAM-LICENSE). The MCVR mark is a separate addition.

## References

[ViVR by thenayr](https://github.com/thenayr/vivr) was reviewed as a reference. Ghost-VR also credits [PS5 React](https://github.com/half144/ps5-react) by half144 and contributors, [WiVRn](https://github.com/WiVRn/WiVRn) by Guillaume Meunier, Patrick Nicolas and contributors, and [EVO Player](https://github.com/sainsaji/EVO-PLAYER-PS5) by sainsaji. MCVR uses the local headset path and does not bundle those streaming applications or ViVR.

No affiliation with or endorsement by Sony, Mojang, Microsoft or the upstream projects is implied.

## Stereo frame generation

The [MCVR frame generation backend](lsfg/README.md) adapts [PS5SX2](https://github.com/Swordpdf/PS5SX2/tree/6ca7271e90ae0b7907d602fdd2543ba1796edfb6/ps5/coreorbis/orbis-shims/lsfg) by Swordpdf, based on the Eden Emulator Project and lsfg-vk. Copyright © 2026 swordpdf and Eden Emulator Project, © 2025 lsfg-vk. The adapted code is GPL-3.0-or-later. Lossless Scaling and its shaders are supplied separately by their owner.

## Couchcraft

The optional TV co-op mode adapts [Couchcraft by Zortos](https://github.com/zortos293/Couchcraft/tree/4daf9d24d172f4c3e7e0223c2812672a1dbabff2) under the [MIT license](notices/Couchcraft-MIT.txt). MCVR supports up to four players, binds PS5 user slots to DualSense controllers and defaults to a left/right split.

## OfflineSkins

MCVR adapts [zlainsama’s OfflineSkins](https://github.com/zlainsama/OfflineSkins/tree/7d538fdbefc0c769c193ad4dc272c19e907a0712) name-based skin lookup and arm model detection for the Fabric couch client. See the [MIT license](notices/OfflineSkins-MIT.txt).

### Launcher icons

[Lucide](https://lucide.dev/) 0.468.0 by the Lucide contributors, including Feather artwork by Cole Bemis. MCVR rasterizes the original SVGs for the native launcher. [ISC and MIT notices](notices/Lucide-LICENSE.txt).
