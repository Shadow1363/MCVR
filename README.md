<div align="center">
  <img src="branding/preview.png" alt="MCVR blue visor above a block skyline" width="800">
  <h1>MCVR</h1>
  <p>Minecraft Java Edition in native stereo on PS5 with PS VR2 and Sense controllers.</p>
  <p><a href="#first-launch">First launch</a> · <a href="#controls">Controls</a> · <a href="COMPATIBILITY.md">Mods</a> · <a href="SUPPORT.md">Report a bug</a> · <a href="BUILD.md">Build</a></p>
</div>

**v0.3 · Private store candidate** — [Test 16 checklist](PSVR2-test-16/README.md) · [SHA-256](PSVR2-test-16/SHA256SUMS) · [Roadmap](ROADMAP.md)

MCVR combines the ProsperoCraft launcher, Ghost-VR tracking and Vivecraft motion controls. Choose a resolution for each eye, aim with your hands and reach for your hotbar in VR. The launcher includes a Sense guide and a local browser manager for mods and support.

> [!IMPORTANT]
> Test 16 uses **PPSA73642** and a separate library. Earlier MCVR builds and ProsperoCraft use **PPSA99874**. Keep your earlier installation and back up worlds before testing. An empty instance list on this edition's first launch is expected. The new build has passed host tests and awaits PS5 validation.

## First launch

You need a PS5 configured for compatible native homebrew, PS VR2, both Sense controllers and your own Minecraft Java Edition account. Minecraft game files are not included.

1. Extract the entire test ZIP. Install the **PPSA73642** folder with its `sce_sys` directory intact. Never rename it to the earlier title ID.
2. Turn on the headset and both controllers, then open **MCVR**. Sign in through the launcher.
3. Create a **Fabric 26.3** instance named **psvr2**. MCVR supplies Vivecraft for this instance. Leave additional Vivecraft JARs out.
4. Choose **Play**. If a previous startup was interrupted, press **L3 + R3** in the launcher before retrying.
5. In Minecraft choose **PS VR2 (MCVR)** and enable VR. Start with the balanced 1440 preset under **VR Settings → PS VR2 & Sense**.

## Controls

Press **Options** in the launcher for the illustrated guide. In flat menus, use either stick to move the pointer, Cross or R2 to select and Circle to go back. In VR, aim with the main hand. Square opens inventory by default.

<details><summary>Sense controller reference</summary>

![Sense controls](PSVR2-test-10/Sense-guide.png)

</details>

The feedback sliders start at zero. Adaptive trigger and motor behavior vary by firmware. Eye tracking and foveated rendering are disabled. See [known limitations and mod reports](COMPATIBILITY.md).

## Help improve MCVR

Open **Browser uploads / Reports** on an instance and scan the QR code. Choose **Report a bug or share a working mod**. Review a local log excerpt, save a text report or open a GitHub draft. [Reporting and privacy](SUPPORT.md)

## Source and credits

[Build instructions](BUILD.md) · [Pinned revisions](sources.json) · [License](LICENSE) · [Notices](NOTICE)

Built on [ProsperoCraft](https://github.com/mateo-cogeanu/ProsperoCraft), [Vivecraft](https://github.com/Vivecraft/VivecraftMod), [Ghost-VR](https://theghostonline.dev/theghostonline/Ghost-VR) and the [PS5 Java runtime](https://github.com/mateo-cogeanu/ps5-java25-homebrew). MCVR is an independent community project, unaffiliated with Sony, Mojang or Microsoft.
