# Building MCVR

The [source overlay](../src) contains each modified file in full. [sources.json](../sources.json) pins the upstream repositories, base revisions and final Git tree IDs. Each project retains its upstream licensing and attribution.

Clone with `git clone --recurse-submodules` or initialize the [mod repositories](MODS.md) with `git submodule update --init --recursive`. From a fresh clone run `python3 restore.py` to fetch the pinned bases, apply the three [cumulative patches](../patches) and verify the reconstructed trees. Run `python3 restore.py --verify` with existing checkouts to validate the patches using temporary indexes. The three reconstructed directories are ignored by the parent repository. Update the overlay, patches and manifest together for future releases.

The [LSFG backend](../lsfg) builds from source with Vulkan headers. Set `VK_INCLUDE` to the directory containing `vulkan/vulkan.h` before running compile.sh. Building MCVR requires no proprietary shader file.

Set `MCVR_NEO_LIBS` to the NeoForge 21.1.269 libraries directory with ModLauncher 11.0.5 and ASM 9.10.1 for compiling the PS5 binding service. The build checks both SHA-256 digests. Set `MCVR_LWJGL_LIBS` to the Maven `org/lwjgl` directory containing LWJGL and GLFW 3.3.3 for compiling the NeoForge bootstrap.

NeoForge 1.21.1 needs Dynalink for Nashorn. Use a full OpenJDK 25 with `lib/src.zip` and `legal/jdk.dynalink`. The packaging step compiles the portable module and includes its source and notices. Only the 1.21.1 NeoForge boot adds it to the module path.

## Distribution checklist

Before distributing binaries, match each component to its [notices](../CREDITS.md) and source revision. Prepare the full corresponding sources, build instructions and matching OpenAL source and relink materials alongside the binary, with checksums. The test ZIP alone does not provide these materials. Review third-party distribution terms before release.

## Discord listings

Set the public HTTPS origin in `MCVR_DISCORD_URL` before building MCVR-Playit to change the destination in `mcvr-playit.jar`. The default for v1.23 is `https://notsureyet.breathofshadows.com`. A process environment variable of the same name overrides the bundled origin at runtime. Keep bot credentials exclusively on the server. The client sends host, world, address and optional player limit to `/v1/world` only for an opted-in Minecraft profile with a public Playit tunnel.

## Build reference

The [build scripts](../build-display) target macOS with JDK 25, LLVM 23, Cairo, pkg-config, ImageMagick 7, Node.js 22+, Python 3.11+, Vulkan headers and the PS5 homebrew toolchain. Set `VK_INCLUDE` to the Vulkan include directory. Supply the original 341 release ZIP as `inputs/341/PPSA99874.zip`, the matching `inputs/341/client341-build-validation.json` and `inputs/341/client341-openal-source-relink.zip`, the SDK under `inputs/ps5-payload-sdk` and the compatible converter at `build-display/ps5-native-tool`. The control executable matched upstream exactly, though intermediate debug symbols differed.

First build the [v1.1 embedded runtime](../runtime/zgc10/README.md). Run from the root after restoring sources and supplying those inputs. Keep downloaded release ZIPs separate. Packaging requires a fresh output path and regenerates the local validation record and checksum.

```sh
export JAVA_HOME=/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:/opt/homebrew/opt/llvm/bin:$PATH"
unzip -q inputs/341/PPSA99874.zip -d build-display
# Use the upstream Rust resources and notices. The packager verifies the ZIP digest and shared libc.
mkdir -p inputs/horizon
gh release download v0.1.0-alpha.4 -R canersin/prospero-horizon -p PPSA99364.zip -D inputs/horizon
# Provide the matching source alongside the test build.
git clone --depth 1 --branch v0.1.0-alpha.4 https://github.com/canersin/prospero-horizon.git build-display/horizon
python3 horizon/source.py build-display/horizon build-display/prospero-horizon-source.tar.gz
# Follow horizon/README.md to build the modified build-display/horizon158.bin on Linux.
# Extract the five pinned maps from the v1.22 install ZIP.
unzip -p inputs/PPSA73642.zip PPSA73642/assets/java25/client-probe.jar > build-display/release-probe.jar
for map in tumble cavern stonehenge vahido airshow; do
  unzip -p build-display/release-probe.jar "$map-map.zip" > "build-display/$map-map.zip"
done
python3 minigames/tools/test_skywars.py
python3 minigames/tools/test_chest_slots.py
python3 minigames/tools/test_arena_rules.py
python3 minigames/tools/test_hunger.py
python3 minigames/tools/test_tumble.py
(cd mods/Vivecraft-PSVR2 && ./gradlew --no-daemon :fabric:build) > build-display/vivecraft-mod.log 2>&1
(cd mods/Organiz-Inventory && ./gradlew --no-daemon build)
(cd mods/MCVR-Playit && ./gradlew --no-daemon build)
(cd mods/Couchcraft && ./gradlew --no-daemon -PmcvrIntegration build hybridChecks) > build-display/couch-mods.log 2>&1
bash branding/render.sh
# Set MCVR_MIXIN_JAR if net.fabricmc:sponge-mixin:0.17.4+mixin.0.8.7
# is outside the default Gradle cache. This is a compile-only dependency.
bash build-display/compile.sh
bash build-display/test.sh
bash support/check.sh
python3 build-display/link.py > build-display/link2.log 2>&1
mkdir -p build-display/worker339/runtime
git -C ps5-java25-homebrew fetch origin bc5c1e21ce8285e96a4ef160f38726cc50150d06
git -C ps5-java25-homebrew archive bc5c1e21ce8285e96a4ef160f38726cc50150d06 Development/java25/lts Development/native | tar -x -C build-display/worker339/runtime
curl -fsSL https://raw.githubusercontent.com/openjdk/jdk17u/jdk-17.0.14%2B7/src/java.base/share/native/include/jni.h -o build-display/worker339/jni.h
python3 build-display/worker.py
python3 build-display/package.py
python3 build-display/test_cursor.py
(cd PSVR2-test-160 && shasum -a 256 -c SHA256SUMS)
```

After hardware testing, copy sce_sys/param.json and sce_sys/icon0.png from the approved ZIP to the repository’s sce_sys directory. Update the tag and test folder in store/prepare.py and follow the [catalog checks](../store/README.md).

The source package and relink control use upstream PPSA99874. The output directory, native diagnostics and Java title identity use PPSA73642. Keep the Java compatibility property app_version at 01.000.341 because the inherited launcher gates Fabric features on it. MCVR's separate contentVersion is set in build-display/package.py. The native launcher version is set in build-display/compile.sh.

The report page is generated from support/index.html during compilation. Update its build label and log filter alongside the native test identifier. Use a clean staging directory for each build. Compare the local validation record (`validation.json` in the output directory) and [store checklist](../store/README.md) before any release.

After verifying the pinned source trees and tagging the release, run `python3 release_sources.py v1.23 build-display/MCVR-v1.23-sources.tar.gz`. This exporter excludes Windows DLLs and executables, including upstream treadmill binaries and unrelated test fixtures. The PS5 Fabric build also excludes desktop OpenVR native dependencies. Run Gradle directly in the exported source trees, or use restore.py in a fresh Git checkout.

Test builds stay local. When updating the pinned source trees, copy their three cumulative patches into `patches/` and run `python3 restore.py --verify` before committing `sources.json`.

### Launcher icons

The native build uses the checked-in lucide_icons.hpp. To update it, install Playwright with Chromium and run `node branding/lucide.cjs` from the repository root after restoring the source tree. Set CHROME_BIN for a local Chromium executable. Copy the generated header into the matching src/ProsperoCraft directory before taking a snapshot. The inputs under branding/lucide come from lucide-static 0.468.0.

### Java 17 startup troubleshooting

MCVR v1.23 uses Serial GC and two Minecraft background workers for both Java 17 executables. Worker 331 runs Vanilla 1.18 through 1.20.1 and worker 332 runs 1.20.2 through 1.20.4. Both use the active launcher heap preset. Java 17 uses a separate native thread stack fallback with a 64 MiB budget. Experimental Fabric is enabled for 1.18, 1.20.1 and 1.20.4.

After a failure, reopen the launcher and inspect the newest `JAVA17 REPORT` entries in `/startup.log` on the diagnostic server. Match report timestamps to the failed run. An older fault record can persist across launches. Look for `OpenAL PS5 ready`, `Minecraft main invoked`, and the first failure type and frame. A failure in `Thread.start` warrants checking the thread warnings and heap counters before changing memory settings.
