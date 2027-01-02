# MCVR native client integration

Test 158 builds Prospero Horizon v0.1.0-alpha.4 (864e5e9377458c10844354a6ec5fdb4dd8d0f416) with a small PS5 launcher adapter. The client remains a separate native process. Existing Horizon profiles, game data and worlds stay under `/data/horizon`. All MCVR entries linked to the same player use the same native content and settings.

## Build

On Linux, follow Horizon's `docs/ps5.md` to prepare Rust with rust-src, the PS5 Vulkan driver and the SDK. The test uses SDK 88d6e41ec7ee7e76d871ff14cd78b5cc4c8e5989 and a local PS5_Vulkan driver at 3f3ee69607013b345d2baa6d6a37c86745649a08 with the radv-link.sh recipe from 7f492b4c6f67a4e8c8c67a4272cfeef22abea9cc. Use LLD 23 (rust-lld in GNU mode) for the SDK linker. Apply the adapter to a clean Git clone before compiling. The source archive already includes the changes.

```sh
python3 horizon/apply.py build-display/horizon
export RUSTC_WRAPPER="$PWD/horizon/low-memory.sh"
cd build-display/horizon
export CARGO_BUILD_JOBS=1 CARGO_PROFILE_FAST_INCREMENTAL=false CARGO_PROFILE_FAST_OPT_LEVEL=2
export HORIZON_MSA_CLIENT_ID=""
export HORIZON_GAME_BUILD_ID=864e5e9377458c10844354a6ec5fdb4dd8d0f416
python3 tools/ps5/cargo.py build --profile fast -p horizon-ps5-title --features system-allocator
python3 tools/ps5/package.py fast
cp dist/PPSA99364/eboot.bin ../horizon158.bin
```

Test 158 uses the low-memory wrapper with Rust 1.101.0, disabling optimization for the main client crate. Omit RUSTC_WRAPPER on larger builders for better game performance. For low-memory builders set the compiler thread count in .cargo/config.toml to 2. MCVR only needs the converted eboot from the native packaging step. Its packager gets the matching facts, Wasm standard library and notices from the digest-pinned upstream ZIP and checks the shared libc. No game downloads or player credentials belong in the build.

## Handoff

MCVR writes a single-use request under `/download0` containing an action, an optional profile name and an optional saved world or server identifier. Rust matches destinations against the active profile's save and server lists. Clean exits reload `/app0/eboot.bin` with `--prospero-library`. MCVR consumes the origin record to restore the correct entry. Circle on the fallback Horizon home screen also returns to MCVR.

The MCVR menu owns the lists and queues per-profile settings, installs and toggles. Refresh and Apply briefly replace MCVR with the native process without opening a second configuration menu. Horizon reads its own registry and pack formats, resolves dependencies, validates downloads and writes a new content index before returning. Selecting Play also processes queued changes. Use Clear all pending changes to drop queued requests after a failed sync. Completed downloads remain installed.

The native game and MCVR have separate graphics and controller settings. Use MCVR login for online play. A standalone sign-in needs a separately registered client ID. The first game download, account recovery and game-specific settings outside the MCVR menu can still use Horizon's interface.
