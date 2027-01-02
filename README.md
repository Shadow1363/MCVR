<div align="center">
  <img src="branding/preview.png" alt="MCVR blue visor above a block skyline" width="800">
  <h1>MCVR</h1>
  <p>Minecraft Java Edition on PS5 · Four-player split screen, local or online · Native PS VR2 with Sense controllers · Up to 120 fps · Shaders</p>
  <p><a href="#hybrid-vr-and-tv">Hybrid</a> · <a href="#four-player-split-screen">TV co-op</a> · <a href="#ps-vr2-gameplay">VR gameplay</a> · <a href="#first-launch">First launch</a> · <a href="#controls">Controls</a> · <a href="docs/COMPATIBILITY.md">Mods</a> · <a href="SUPPORT.md">Report a bug</a> · <a href="docs/BUILD.md">Build</a></p>
</div>

**[MCVR v1.23 · Download for PS5](https://github.com/Shadow1363/MCVR/releases/download/v1.23/PPSA73642.zip)** — [Shader guide](#shaders-experimental) · [SHA-256](https://github.com/Shadow1363/MCVR/releases/download/v1.23/SHA256SUMS) · [Roadmap](docs/ROADMAP.md) · [Build history](history/README.md)

## Horizon instance settings and PS VR2 compatibility

**Horizon (Rust) 26.4.1 remains experimental.** Link your Microsoft account with **MCVR login**, then use **Open as**. After setup, Play skips the extra profile screen. In **Instance settings**, manage native mods, shaders, resource packs and skins, or open saved worlds and servers. Choose **Refresh catalog and return** to load a list. Press **Triangle** to apply queued changes or let Play apply them.

**Controls and graphics** includes rumble, adaptive triggers, look sensitivity, render scale and dynamic resolution. **Quit Game** returns to MCVR. Refresh and Apply briefly switch to Horizon in the background, so the screen can go dark. Initial downloads and some game settings still use Horizon’s interface. Instances linked to the same player share Horizon data. Java mods are incompatible with Rust.

**PS VR2 on 14.xx** gains the firmware compatibility changes from [Ghost-VR 1.4.16](https://github.com/theghostonline1/Ghost-VR/releases/tag/v1.4.16). Support remains experimental across firmware revisions. Use **Fabric MCVR on 26.3** for VR, split screen and minigames. With the headset ready, press **L3 + R3** in the launcher. [Join Discord for help](https://discord.gg/3QaDcshhmY).

Try the Mint and Coral themes and preview three new animated backgrounds before saving. On regular Java instances, Square opens controller settings. Fabric MCVR keeps its existing shortcut.

Vanilla and Fabric on 26.4 and 26.4.1 remain experimental.

Only enable MCVR login on a trusted console. It can save a temporary Minecraft session in `/data/horizon/accounts` until you reopen MCVR. Your Microsoft refresh token stays in MCVR. Existing Horizon logins are preserved.

[Horizon setup and troubleshooting](docs/HORIZON-TEST.md)

## Create singleplayer on Minecraft 1.21.1 (experimental)

**Keyboard and mouse recommended.** Create 6.0.10 worked in singleplayer on PS5 with NeoForge 21.1.269. Some items may flicker.

1. Create a separate **Minecraft 1.21.1** instance and select **NeoForge [Experimental]**.
2. Launch once without mods. If prompted, close MCVR fully, reopen it and press Play again.
3. Install **Create 6.0.10** for NeoForge 1.21.1 through **Mods → Browse**. Start a fresh singleplayer world.

**Leave Create Aeronautics and Sable disabled.** Sable 2.0.7 failed to load its native physics library on PS5 during world creation. Back up existing worlds before changing mods.

NeoForge on **26.3** also passed a test without mods. Keep using **Fabric MCVR** on 26.3 for VR, split screen and minigames.

## Start playing

Choose **Fabric MCVR** for PS VR2, four-player TV split screen or hybrid play. Each online player needs a separate Microsoft account with Minecraft Java Edition. Open **Minigames** to play BedWars, SkyWars Solo, Tumble, Hunger Games, Manhunt and more.

In **VR Settings → PS VR2 & Sense → Display & Frame Gen**, try **2000 × 2040 per eye** or adjust Lossless frame generation. Higher resolutions and shaders can lower frame rates. Disable shaders before adding a TV player in VR.

## Fabric for Minecraft 1.18, 1.20.1 and 1.20.4

Create a separate instance, select one of these three versions and choose **Fabric [Experimental]**. Launch it once before adding mods. In **Mods → Browse**, choose Fabric mods for the exact Minecraft version. Add a few at a time so you can identify incompatible combinations.

**Valkyrien Skies is unsupported.** Disable it in existing instances before launching. If a test installation included the experimental adapter, replace the full app folder to avoid leaving old files behind.

Java 17 now uses the launcher's **Java memory** setting. Restart MCVR after changing it. For VR, split screen and minigames, choose **Fabric MCVR** on 26.3.

## Vanilla 1.18 through 1.20.4

Choose **Vanilla** for unmodded play. Version 1.20.1 is supported and the other 12 Java 17 versions are experimental. Back up your worlds before switching versions. Opening a newer world in an older release can damage the save.

## Host a world with playit.gg

1. Open **Accounts** (your username when signed in) and select **Link playit.gg**. Follow the private link on your phone. If you already linked one instance in Test 77 or 78, MCVR reuses that link. If you linked several, choose one.
2. Select **playit.gg → Make Open to LAN public for all Fabric 26.3 worlds**. Sharing starts off. This setting covers existing and future Fabric 26.3 instances on this console.
3. In a world or minigame, choose **Open to LAN**. Send the public address shown in chat to your friends. Anyone with the address can try to join. Close the world to stop forwarding.

**Accounts → playit.gg → Send to Discord** is off by default. Turn it on for your signed-in Minecraft profile to list public worlds in the official MCVR Discord. Anyone who sees the listing can try to join. The listing includes your Minecraft name, world name, public address and player limit. Closing the world requests removal. A lost connection expires after roughly 100 seconds. This feature requires the Discord service to be running. It never lists local-only LAN games.

To keep future LAN games local, select **Accounts → playit.gg → Stop public sharing**. Unlinking removes the shared key from the console. Manage agents and reserved addresses on playit.gg. Hosting supports Java TCP game traffic. Proximity chat needs a separate UDP connection.

## One Fabric MCVR instance

Press **Square** on the instance screen to cycle through **TV**, **VR + TV** and **PS VR2**. New instances start in TV mode. Existing instances keep their saves and selected modes. Manage Couchcraft and Vivecraft under **Mods → Installed**. Removing a bundled mod affects only that instance. Restore it from **Mods → Approved**.

## Modpacks

Open **Mods → Modpacks** on a Fabric instance, select a trusted Modrinth pack and press X again to confirm. You can also import a `.mrpack` through the paired browser. Each install creates a new instance. [Compatibility and limits](docs/MODPACKS.md)

## Co-op Minigames

**[BedWars on Airshow](minigames/bedwars/README.md)** supports 2–16 players across eight teams, including up to four local players. Use wool in the lobby to choose a team, then have P1 hold D-pad Right. Protect your bed, shop with resources and break rival beds to stop respawns. In **Minigame Settings**, enable **Auto Tools** for free starting tools. Standard starts with a sword and offhand shield.

**[SkyWars Solo](minigames/skywars/README.md)** supports 2–12 players, including up to four on one PS5. Choose Stonehenge or Vahido, select one of 35 kits and bridge to the center. The arena rebuilds between rounds. Create a fresh world to get the latest rules.

![Vahido from above](minigames/skywars/previews/vahido.png)

**[Hunger Games](docs/HUNGER-GAMES.md)** brings 2–8 players to Cavern Large. Pick Legacy, Modern or Buffed loot, play solo or in teams and race for two chest refills. Sudden death keeps a fixed 33 × 33 border until one side wins. Start another round in the same world.

**[Tumble](docs/TUMBLE.md)** includes Snow Spleef, Snowball Spleef and TNT Run. Play solo against friends or split into two teams. Each round resets the arena and returns everyone to the lobby. Choose Save and Quit to leave. Create a fresh Tumble world if you used Test 94.

- Choose **Fabric MCVR** on Java 26.3. From Minecraft’s title screen, select **Minigames** and pick **Lava Rises**, **Infection**, **Manhunt**, **Tumble**, **Hunger Games**, **SkyWars Solo** or **BedWars**. Choose a preset or edit **Minigame settings** before starting. In Manhunt, hold the rabbit foot to run or the sword to hunt. Join with Options. P1 holds D-pad Right to start and can press Circle during the countdown to cancel. [Contribute a minigame](https://github.com/Shadow1363/MCVR-Minigames/blob/main/CONTRIBUTING.md).
- **Save Worlds** applies to all new Couch matches. Leave it on to keep worlds in Singleplayer. With saving off, a finished match in Lava Rises, Infection or Manhunt returns to Minigames and removes its temporary world. Quitting early keeps it.
- Use **Instance Settings → Worlds** to browse Modrinth data packs, manage each save and back up changes. Upload custom ZIPs with the paired browser.

[Minigame and data pack guide](docs/DATA-PACKS.md)

## Also in v0.8.4

- Open **Browser uploads / Reports**, pair your device and select an instance → **Worlds**. Download a world as a ZIP or upload a Java save to another instance. Cross-instance transfer was tested on PS5.
- Keep `level.dat` at the ZIP root or inside one folder. Imports and restored backups create independent saves. Check Minecraft versions and required mods before opening a copy.
- Rename, duplicate and back up worlds from the browser. Navigation keeps the pairing form hidden while your session is valid.

## Also in v0.8.3

- **Instance Settings → Worlds** lets you rename, duplicate, back up and restore local worlds. Restores create a new playable copy.
- **Mods** brings Browse, Approved and Installed together with Lucide icons.
- **[Couch voice chat](docs/COUCH-ONLINE.md#shared-voice-chat--test-67)** uses P1’s mic with Simple Voice Chat. Guests listen through the shared output.

## Multiplayer shaders (beta)

Two players can use Vitrail shaders together in a local split-screen world. Shadows can still move incorrectly in one view. Some packs may freeze the game, including Body Camera Shader v1.6.2. Online and hybrid shader support remains experimental.

In **Fabric MCVR**, select **Mods → Approved → Apply shader preset → Confirm preset**. Disable ImmediatelyFast in **Mods → Installed** to match the two-player test. Join with shaders off and enable a pack after both players load in. [Setup and version selection](docs/MOD-PRESET.md) · [Known issues](docs/COMPATIBILITY.md)

## Hybrid VR and TV

**Hybrid co-op** · One PS VR2 player and two DualSense players can share a local world on one PS5. The headset keeps its own view. One guest gets the full TV, and two split the screen. A third TV guest is experimental.

New instances include Sodium. For an existing instance, open **Mods → Approved**. [Compatibility notes](docs/COMPATIBILITY.md)

1. Choose **Fabric MCVR** for Minecraft 26.3. Press **Square** on the instance screen to select VR + TV.
2. Enable VR and enter a single-player world. Keep the headset on.
3. Assign each DualSense to a separate PS5 user. Guests press **Options** one at a time and select different profiles. Hold **Touchpad + Options** to leave.

Hybrid uses shared audio and local worlds. [Setup and troubleshooting](docs/HYBRID.md)

## Four-player split screen

| [Four players offline](https://youtu.be/wHhBWWjHx-s) | [Four players online](https://youtu.be/n-ta9oxgA2E) |
| :---: | :---: |
| [![Watch four players share a local world on PS5](https://i.ytimg.com/vi/wHhBWWjHx-s/hqdefault.jpg)](https://youtu.be/wHhBWWjHx-s) | [![Watch online split screen on PS5](https://i.ytimg.com/vi/n-ta9oxgA2E/hqdefault.jpg)](https://youtu.be/n-ta9oxgA2E) |

Assign each DualSense to a different PS5 user and choose **Fabric MCVR**. Leave the headset off.

- **Offline** · Open a singleplayer world. Each guest presses **Options** and chooses a saved profile or creates one.
- **Online** · Create local guest profiles first. In **Guest Accounts**, link each guest’s Microsoft account and enable P2, P3 or P4 for that player. Once P1 joins a server, each guest presses **Options** to join. [Full setup and troubleshooting](docs/COUCH-ONLINE.md)
- **Controls** · D-pad Left opens chat. Hold Touchpad + Options to leave as a guest. If a spectator item fails after a match, open the inventory with Triangle and select it with Cross.

**Creative inventory search** · Each couch player now has a separate item grid and tab cache. P2–P4 get an on-screen keyboard on the Search tab. P1 can keep using a physical keyboard. Press L3 to reopen the overlay, move with the left stick or D-pad, type with Cross and apply with R2. Circle cancels.

**[Profile skins for TV co-op](https://github.com/Shadow1363/Couchcraft/blob/main/README.md#profile-skins)** · Give a guest a Java username to load its public skin and cache it for offline play. **Mojang skin lookup** is on by default. Turn it off in Couch Co-op before guests join to keep their names local. For a custom override, place a 64×64 or 64×32 PNG such as `Player2.png` in the instance’s `game/cachedImages/skins/` folder. Skins leave guest inventories and account identities unchanged.

**VR features** · [Optional stereo frame generation](lsfg/README.md), persistent 120 Hz and a gameplay FPS overlay. Adaptive 4x reduces the multiplier when game rendering slows down.

MCVR combines the ProsperoCraft launcher, Ghost-VR tracking and Vivecraft motion controls. Choose a resolution for each eye, aim with your hands and reach for your hotbar in VR. The launcher includes a Sense guide and a local browser manager for mods and support.

## PS VR2 gameplay

| [Online multiplayer](https://youtu.be/tOyPWF8JCzY) | [Shader test](https://youtu.be/I58AISuWkjw) |
| :---: | :---: |
| [![Watch Minecraft Java online on PS5 with PS VR2](https://i.ytimg.com/vi/tOyPWF8JCzY/hqdefault.jpg)](https://youtu.be/tOyPWF8JCzY) | [![Watch the Minecraft PS VR2 shader test](https://i.ytimg.com/vi/I58AISuWkjw/hqdefault.jpg)](https://youtu.be/I58AISuWkjw) |

## First launch

> [!IMPORTANT]
> MCVR v1.23 uses **PPSA73642** and a separate library. MCVR builds before Test 16 and ProsperoCraft use **PPSA99874**. Keep your earlier installation and back up worlds before testing. An empty instance list on this edition's first launch is expected. See the [release notes and checksums](https://github.com/Shadow1363/MCVR/releases/tag/v1.23) for this build.

You need a PS5 configured for compatible native homebrew and your own Minecraft Java Edition account. VR requires PS VR2 and both Sense controllers. Minecraft game files are not included.

1. Extract the entire ZIP. Install the **PPSA73642** folder with its `sce_sys` directory intact. Never rename it to the earlier title ID.
2. Open **MCVR** and sign in. For hybrid, follow [Hybrid VR and TV](#hybrid-vr-and-tv). For TV play, follow [Four-player split screen](#four-player-split-screen) above. For solo VR, turn on the headset and both Sense controllers and continue below.
3. Create an instance and select **Loader → Fabric MCVR**. Choose any name. The launcher selects Minecraft 26.3 and the MCVR icon, and supplies Vivecraft. Leave additional Vivecraft JARs out.
4. Press **Square** until **PS VR2** is selected, then choose **Play**. If a previous startup was interrupted, press **L3 + R3** in the launcher before retrying.
5. In Minecraft choose **PS VR2 (MCVR)** and enable VR. Start with the balanced 1440 preset under **VR Settings → PS VR2 & Sense**.

### Shaders (experimental)

New Fabric MCVR instances download Vitrail and its preset mods. For existing instances choose **Mods → Approved → Apply VR preset → Confirm VR preset**. The [preset](docs/MOD-PRESET.md) checks compatibility when downloading mods and may change managed versions.

Upload a shader pack ZIP under **Shaders** through the browser manager. Join your world with shaders off, then select the pack in Vitrail. On a keyboard use **I** for selection and **K** to toggle. Turn shaders off before quitting to reduce the risk of a startup freeze. See [pack results and limitations](docs/COMPATIBILITY.md#test-28-shader-reports).

### Performance

MCVR defaults to an 8 GB Java heap and 60 FPS with 120 Hz reprojection. In v1.23, open **VR Settings → PS VR2 & Sense → Display & Frame Gen** and choose **Native 90 Hz** or **Native 120 Hz**. Restart VR to apply. Both choices persist after successful initialization. Start with 1024 pixels per eye and **Reduce TV updates** on.

Enable **FPS overlay** to see rendered, generated and submitted stereo frames per second. [Lossless 2x or 4x](lsfg/README.md) is an opt-in experiment that requires your own compatible Lossless.dll. See [FPS measurement](docs/COMPATIBILITY.md#reading-fps-in-vr).

In **Settings → Java memory**, 6 GB has been tested on the standard PS5 and 8 GB on PS5 Pro. New installations and saved 4, 9, 11 or 12 GB choices use 8 GB. Other saved choices persist. The rebuilt runtime adds an optional 10 GB heap with an 8 GB soft target. Test 92 confirmed a 10,240 MiB heap limit on console. How much memory you can use during play depends on rendering and other native allocations. Restart MCVR after changing the preset. An interrupted launcher startup falls back to 3 GB. The 7 GB preset and 120 Hz mode remain experimental.

### Existing instances

On the first launch after updating Test 16, MCVR recognizes existing Fabric 26.3 instances named `psvr2` in the same library. Renaming or duplicating one keeps VR enabled. For new instances, only the loader selection enables VR. Change the icon at any time in the instance settings.

Fabric MCVR skips automatic Controlify installation and its keyboard add-on. Existing mod files stay in place. Regular Fabric keeps its usual defaults.

## Organiz Inventory

Open **Mods → Organiz Inventory → Configure** in Minecraft with Mod Menu installed. Select a numbered hotbar slot to assign a category. Choose **Keep** to leave its contents alone or **Auto** to let the sorter fill it. Press **Save**. Settings are shared by players in the same instance.

Open the survival inventory with an empty cursor and press **Sort** beside the recipe book. Keep the inventory open while it finishes. An unavailable category leaves the assigned slot empty unless a full backpack needs the space.

- **Armor** starts off. **Empty slots** fills gaps. **Upgrade** also swaps in stronger armor based on defense, toughness and general Protection. The replaced piece returns to inventory. Special equipment such as elytra and cursed armor stays in place.
- **Bag** orders spare items by item ID or stack size, or preserves their relative order. **Merge stacks** combines matching items up to their limits.
- **Gear** selects the strongest matching item or the first one found. The offhand and crafting grid stay untouched.

Use **Mods → Installed** to disable or remove the mod per instance. Restore it from **Approved**. On multiplayer servers, follow the server’s rules for inventory sorting.

## Controls

Press **Options** in the launcher for the illustrated guide. In flat menus, use either stick to move the pointer, Cross or R2 to select and Circle to go back. In VR, aim with the main hand. Square opens inventory by default.

Turn on **VR Settings → PS VR2 & Sense → Seated controls** to keep hand tracking and use Cross to jump and Circle to crouch without triggering either action by moving your head. **L1 / R1 hotbar** is on by default, independently of seated controls. L1 selects the previous slot and R1 selects the next. Turn it off to use the grips only for interactions. Wrist selection, grabs and drawing a bow take priority when active. The right stick still cycles slots vertically.

<details><summary>Sense controller reference</summary>

![Sense controls](branding/Sense-guide.png)

</details>

The feedback sliders start at zero. Adaptive trigger and motor behavior vary by firmware. Eye tracking and foveated rendering are disabled. See [known limitations and mod reports](docs/COMPATIBILITY.md).

## Help improve MCVR

Open **Browser uploads / Reports** on an instance and scan the QR code. Choose **Report a bug or share a working mod**. Review a local log excerpt, save a text report or open a GitHub draft. [Reporting and privacy](SUPPORT.md)

## Source and credits

[Credits and artwork](CREDITS.md) · [Build instructions](docs/BUILD.md) · [Standalone mod repositories](docs/MODS.md) · [Pinned revisions](sources.json) · [License](LICENSE) · [Notices](NOTICE)

Built on [ProsperoCraft](https://github.com/mateo-cogeanu/ProsperoCraft), [Vivecraft](https://github.com/Vivecraft/VivecraftMod), [Ghost-VR](https://theghostonline.dev/theghostonline/Ghost-VR) and the [PS5 Java runtime](https://github.com/mateo-cogeanu/ps5-java25-homebrew). MCVR is an independent community project, unaffiliated with Sony, Mojang or Microsoft.
