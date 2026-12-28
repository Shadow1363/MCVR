# Building MCVR

The [source overlay](../src) contains each modified file in full. [sources.json](../sources.json) pins the upstream repositories, base revisions and final Git tree IDs. Each project retains its upstream licensing and attribution.

From a fresh clone run `python3 restore.py` to fetch the pinned bases, apply the four [cumulative patches](../patches) and verify the reconstructed trees. Run `python3 restore.py --verify` with existing checkouts to validate the patches using temporary indexes. The restored project directories are ignored by the parent repository. Update the overlay, patches and manifest together for future releases.

The [LSFG backend](../lsfg) builds from source with Vulkan headers. Set `VK_INCLUDE` to the directory containing `vulkan/vulkan.h` before running compile.sh. Building MCVR requires no proprietary shader file.

## Distribution checklist

Before distributing binaries, match each component to its [notices](../CREDITS.md) and source revision. Prepare the full corresponding sources, build instructions and matching OpenAL source and relink materials alongside the binary, with checksums. The test ZIP alone does not provide these materials. Review third-party distribution terms before release.

## Discord listings

Set the public HTTPS origin in `MCVR_DISCORD_URL` before building Couchcraft to change the destination in `mcvr-playit.jar`. The default for v1.2 is `https://notsureyet.breathofshadows.com`. A process environment variable of the same name overrides the bundled origin at runtime. Keep bot credentials exclusively on the server. The client sends host, world, address and optional player limit to `/v1/world` only for an opted-in Minecraft profile with a public Playit tunnel.

## Build reference

The [build scripts](../build-display) target macOS with JDK 25, LLVM 23, Cairo, pkg-config, ImageMagick 7, Node.js 22+, Python 3.11+, Vulkan headers and the PS5 homebrew toolchain. Set `VK_INCLUDE` to the Vulkan include directory. Supply the original 316 release ZIP as `inputs/PPSA99874.zip`, the matching `inputs/client316-build-validation.json` and `inputs/client316-openal-source-relink.zip`, the SDK under `inputs/ps5-payload-sdk` and the compatible converter at `build-display/ps5-native-tool`. The control executable matched upstream exactly, though intermediate debug symbols differed.

First build the [v1.1 embedded runtime](../runtime/zgc10/README.md). Run from the root after restoring sources and supplying those inputs. Keep downloaded release ZIPs separate. Packaging requires a fresh output path and regenerates the local validation record and checksum.

```sh
export JAVA_HOME=/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:/opt/homebrew/opt/llvm/bin:$PATH"
unzip -q inputs/PPSA99874.zip -d build-display
# Extract the five pinned maps from the v1.2 install ZIP.
unzip -p inputs/PPSA73642.zip PPSA73642/assets/java25/client-probe.jar > build-display/release-probe.jar
for map in tumble cavern stonehenge vahido airshow; do
  unzip -p build-display/release-probe.jar "$map-map.zip" > "build-display/$map-map.zip"
done
python3 minigames/tools/test_skywars.py
python3 minigames/tools/test_chest_slots.py
python3 minigames/tools/test_arena_rules.py
python3 minigames/tools/test_hunger.py
python3 minigames/tools/test_tumble.py
(cd VivecraftMod && ./gradlew --no-daemon -Pproject.build.excludeForge=true -Pproject.build.excludeNeoforge=true :fabric:build) > build-display/fabric108.log 2>&1
VivecraftMod/gradlew --no-daemon -p couchcraft build hybridChecks > build-display/couch120.log 2>&1
bash branding/render.sh
bash build-display/compile.sh
bash build-display/test.sh
bash support/check.sh
python3 build-display/link.py > build-display/link2.log 2>&1
python3 build-display/package.py
python3 build-display/test_cursor.py
(cd PSVR2-test-120 && shasum -a 256 -c SHA256SUMS)
```

After hardware testing, copy sce_sys/param.json and sce_sys/icon0.png from the approved ZIP to the repository’s sce_sys directory. Update the tag and test folder in store/prepare.py and follow the [catalog checks](../store/README.md).

The source package and relink control use upstream PPSA99874. The output directory, native diagnostics and Java title identity use PPSA73642. Keep the Java compatibility property app_version at 01.000.316 because the inherited launcher gates Fabric features on it. MCVR's separate contentVersion is set in build-display/package.py. The native launcher version is set in build-display/compile.sh.

The report page is generated from support/index.html during compilation. Update its build label and log filter alongside the native test identifier. Use a clean staging directory for each build. Compare the local validation record (`validation.json` in the output directory) and [store checklist](../store/README.md) before any release.

After verifying the pinned source trees and tagging the release, run `python3 release_sources.py v1.2 build-display/MCVR-v1.2-sources.tar.gz`. This exporter excludes Windows DLLs and executables, including upstream treadmill binaries and unrelated test fixtures. The PS5 Fabric build also excludes desktop OpenVR native dependencies. Run Gradle directly in the exported source trees, or use restore.py in a fresh Git checkout.

Test builds stay local. When updating the pinned source trees, copy their four cumulative patches into `patches/` and run `python3 restore.py --verify` before committing `sources.json`.

### Launcher icons

The native build uses the checked-in lucide_icons.hpp. To update it, install Playwright with Chromium and run `node branding/lucide.cjs` from the repository root after restoring the source tree. Set CHROME_BIN for a local Chromium executable. Copy the generated header into the matching src/ProsperoCraft directory before taking a snapshot. The inputs under branding/lucide come from lucide-static 0.468.0.
