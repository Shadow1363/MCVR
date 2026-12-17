# MCVR

![MCVR blue visor and voxel skyline](branding/preview.png)

**[Download v0.2 for PS5](https://github.com/Shadow1363/ProsperoCraft-PSVR2/releases/tag/v0.2)** · [Release notes](RELEASE.md) · [Roadmap](ROADMAP.md)

MCVR is a PS VR2 and Sense fork of ProsperoCraft using Ghost-VR and Vivecraft. The last stable release is v0.2 under the original name. The [MCVR v0.3 candidate](PSVR2-test-15/README.md) retains the existing title ID and instance layout.

![Sense controller guide preview](PSVR2-test-10/Sense-guide.png)

## Play v0.2

1. Back up your instances and worlds. This build shares title ID `PPSA99874` with ProsperoCraft 01.000.316. Keep your previous installation for rollback.
2. Turn on PS VR2 and both Sense controllers. Install the complete extracted folder including `sce_sys/param.json`. The VR-only title profile can require the headset at launch.
3. Preload is automatic. If it fails, restart and press **L3 + R3** together before Play to retry. Press **Options** to see the controller guide.
4. Open a Fabric 26.3 instance named `psvr2` with the bundled Vivecraft. Leave separate Vivecraft JARs out. Controlify and its keyboard add-on are skipped for this instance.
5. Use either stick to move the Minecraft cursor. Cross or R2 selects and Circle goes back. Choose **PS VR2 (ProsperoCraft)** and enable VR manually. Standing mode is locked for Sense support. Point the main hand to select in VR.

See the [controls and diagnostics guide](PSVR2-test-10/README.md) and [checksum](PSVR2-test-10/SHA256SUMS). The [automated build record](PSVR2-test-10/validation.json) predates console testing.

## Development build

See [Test 15](PSVR2-test-15/README.md) for feedback controls and the new launcher theme. Eye tracking is disabled pending [v0.6 research](V0.6-PLAN.md). Console testing is pending.

## Source

The [source overlay](src/) contains each modified file in full. The history replays 19 local changes across four projects and records the original commit IDs. [sources.json](sources.json) pins the upstream repositories, base revisions and final Git tree IDs. Each project retains its upstream licensing and attribution.

From a fresh clone run `python3 restore.py` to fetch the pinned bases, apply the four [cumulative patches](PSVR2-test-15/) and verify the reconstructed trees. Run `python3 restore.py --verify` with existing checkouts to validate the patches using temporary indexes. The restored project directories are ignored by the parent repository. Update the overlay, patches and manifest together for future releases.

## Build reference

The [build scripts](build-display/) target macOS with JDK 25, LLVM 23, Cairo, pkg-config, ImageMagick 7, Python 3.11+, Vulkan headers and the PS5 homebrew toolchain. Set `VK_INCLUDE` to the Vulkan include directory. Supply the original 316 release ZIP as `inputs/PPSA99874.zip`, the matching `inputs/client316-build-validation.json` and `inputs/client316-openal-source-relink.zip`, the SDK under `inputs/ps5-payload-sdk` and the compatible converter at `build-display/ps5-native-tool`. The control executable matched upstream exactly, though intermediate debug symbols differed.

Run from the root after restoring sources and supplying those inputs. Keep downloaded release ZIPs separate. Packaging requires a fresh output path and regenerates the local validation record and checksum.

```sh
export PATH="/opt/homebrew/opt/llvm/bin:$PATH"
unzip -q inputs/PPSA99874.zip -d build-display
(cd VivecraftMod && ./gradlew --no-daemon -Pproject.build.excludeForge=true -Pproject.build.excludeNeoforge=true :fabric:build) > build-display/fabric15.log 2>&1
bash branding/render.sh
bash build-display/compile.sh
bash build-display/test.sh
python3 build-display/link.py > build-display/link2.log 2>&1
python3 build-display/package.py
python3 build-display/test_cursor.py
```
