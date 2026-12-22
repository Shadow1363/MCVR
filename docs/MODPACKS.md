# Fabric modpacks in Test 93

Use a Fabric or Fabric MCVR instance as a template. Its Minecraft version and controller/VR mode carry over to a new instance. Its installed mods, worlds, and settings stay in the original instance. The new instance uses MCVR’s normal Fabric loader for that Minecraft version and skips the automatic starter mod preset.

## From a controller

1. Open the instance settings and choose **Mods → Modpacks**.
2. Search Modrinth or browse the results for that Minecraft version.
3. Press **X** on a pack. Press **X** again to install it, or **Circle** to cancel.
4. Choose Play on the new instance. The first launch may download Minecraft and Fabric.

## From a browser

1. Open **Browser / reports** on the PS5 and pair the browser.
2. Choose a Fabric instance matching the pack’s Minecraft version.
3. Expand **Import a Modrinth modpack**, choose a trusted `.mrpack` and select **Create new instance**.
4. Leave the manager open while the console downloads the files. The browser opens the new instance on success.

## Compatibility

Mods run code. Install only packs you trust. The importer checks the [Modrinth pack format](https://support.modrinth.com/en/articles/8802351-modrinth-modpack-format-mrpack), the Minecraft version, the Fabric loader type and the SHA-512 digest of each remote file. These checks cannot guarantee that a desktop mod works with PS5 graphics, inputs or Java. The pack's exact Fabric loader version is not installed separately.

- Required client downloads must be hosted on the Modrinth CDN. Optional and server-only downloads are skipped.
- Supported content includes Fabric JARs in `mods/`, `config/`, `defaultconfigs/`, `resourcepacks/`, `shaderpacks/` and `options.txt`. Client overrides take precedence over common overrides. Unsupported paths stop the import.
- The archive and each file are limited to 256 MiB. The total declared content limit is 2 GiB.
- Fabric MCVR rejects packs that supply Controlify, CouchCraft or Vivecraft themselves. Use a plain Fabric template for those packs. A successful import does not confirm controller support.
- CurseForge ZIPs, Forge, NeoForge and Quilt packs are outside this test.
