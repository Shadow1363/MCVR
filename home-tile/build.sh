#!/bin/bash
set -eu
export PATH="/opt/homebrew/opt/llvm/bin:$PATH"
sdk=inputs/ps5-payload-sdk
w=build-display
k="$w/kit/inputs"
out="$w/home-tile"
mkdir -p "$out"
clang -target x86_64-sie-ps5 -fvisibility-nodllstorageclass=default -isysroot "$sdk" -isystem "$sdk/target/include" -march=x86-64 -mno-avx -fno-plt -fno-stack-protector -O2 -std=gnu11 -Wall -Wextra -Werror -c home-tile/main.c -o "$out/tile.o"
ld.lld -m elf_x86_64 -pie --eh-frame-hdr -z max-page-size=0x4000 -T "$k/000-gpu-probe.ld" --version-script "$k/001-app-symbols.map" -e _start -o "$out/tile.pie" "$out/tile.o" "$k/023-crt.o" "$k/092-libSceSystemService.so" "$k/093-libSceUserService.so" "$k/095-libc_stub_weak.so" "$k/096-libkernel.so" --hash-style=gnu
"$w/ps5-native-tool" link --in "$out/tile.pie" --out "$out/tile.elf" --stub-dir "$sdk/target/lib" --module-sdk 0x02000009 --companion-sdk 0x08050001 --file-name eboot.elf
"$w/ps5-native-tool" self --sign --in "$out/tile.elf" --out "$out/eboot.bin" --magic 0x1D3D154F
"$w/ps5-native-tool" self --inspect --file "$out/eboot.bin"
