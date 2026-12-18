#!/bin/bash
set -eu
export PATH="/opt/homebrew/opt/llvm/bin:$PATH"
sdk="$PWD/inputs/ps5-payload-sdk"
cd build-display/quest/wivrn-deps/openssl-3.5.5
export CC=clang AR=llvm-ar RANLIB=llvm-ranlib
export CFLAGS="-target x86_64-sie-ps5 -fvisibility-nodllstorageclass=default -isysroot \"$sdk\" -isystem \"$sdk/target/include\" -march=x86-64 -fPIC -fno-stack-protector -femulated-tls -ffunction-sections -fdata-sections -O2"
./Configure BSD-x86_64 no-shared no-tests no-apps no-asm no-dso no-engine no-async no-module no-autoload-config no-docs
make -j5 build_generated libcrypto.a
