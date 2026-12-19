#!/bin/sh
# Isolated cross-link, not an eboot or an installable package.
set -eu
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
ghost=${GHOST_VR:-../../../Ghost-VR}
xr="$ghost/pc/ps5xr/runtime/src"
sdk=${PS5_SDK:?Set PS5_SDK to the PS5 payload SDK}
case "$(uname)" in
    Darwin) platform=darwin ;;
    Linux) platform=linux ;;
esac
set -- -DPROSPERO_PSVR2=1 -target x86_64-sie-ps5 -fvisibility-nodllstorageclass=default -isysroot "$sdk" \
    -isystem "$sdk/target/include/c++/v1" -isystem "$sdk/target/include" \
    -march=x86-64 -mno-avx -mno-avx2 -mno-fma -O2 -fno-stack-protector -fno-plt \
    -femulated-tls -ffunction-sections -fdata-sections -I"$xr" -I"$ghost/core"
for source in "$xr/psvr2.c" "$ghost/core/gvr_stats.c" ../../client/psvr2/log.c; do
    clang "$@" -std=gnu11 -c "$source" -o "$tmp/$(basename "$source").o"
done
# Host JDK JNI declaration smoke test only. The full package uses runtime headers.
printf '#include "bridge.hpp"\nauto vr_entry() {return prospero_vr::dispatch;}\n' |
    clang++ "$@" -std=c++20 -Wall -Wextra -Werror -fno-exceptions -fno-rtti \
    -I../../client/psvr2 -I../../../build-display -I"$JAVA_HOME/include" -I"$JAVA_HOME/include/$platform" \
    -x c++ -c -o "$tmp/bridge.o" -
printf 'int client_wsi_cursor(_Bool show,float x,float y,int c){return 0;}' | clang "$@" -x c -c -o "$tmp/cursor.o" -
ld.lld -shared --no-undefined --gc-sections "$tmp"/*.o -L"$sdk/target/lib" \
    -L../../../build-display/libs -lSceAudioIn -lSceSysmodule -lSceVideoOut -lSceUserService -lScePad -lkernel -lSceLibcInternal -o "$tmp/test.so"
echo 'PS VR2 isolated SDK link passed'
