#!/bin/bash
set -eu
sdk=inputs/ps5-payload-sdk
w=build-display/lsfg30
mkdir -p "$w"
flags=(-target x86_64-sie-ps5 -fvisibility-nodllstorageclass=default -isysroot "$sdk" -isystem "$sdk/target/include/c++/v1" -isystem "$sdk/target/include" -march=x86-64 -mno-avx -mno-avx2 -mno-fma -O2 -fno-stack-protector -fno-plt -femulated-tls -ffunction-sections -fdata-sections -std=c++20 -fno-exceptions -fno-rtti -I"${VK_INCLUDE:-$HOME/Downloads/longshot_oberon/deps/cpm/vulkanheaders/v1.4.345/include}")
for src in lsfg/ps5sx2/*.cpp lsfg/probe.cpp; do
    obj="$w/$(basename "$src").o"
    clang++ "${flags[@]}" -c "$src" -o "$obj"
done
