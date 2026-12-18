#!/bin/bash
set -eu
obj=$(mktemp -d)
trap 'rm -rf "$obj"' EXIT
cp="$obj:build-display/PPSA99874/assets/java25/client/jars/*"
for lib in lwjgl lwjgl-shaderc; do
 for jar in "$HOME"/.gradle/caches/modules-2/files-2.1/org.lwjgl/$lib/3.4.3/*/*natives-macos-arm64.jar;do cp="$cp:$jar";done
done
javac -proc:none -cp "$cp" -d "$obj" lsfg/tests/CompileStub.java
c++ -std=c++20 -I"$VK_INCLUDE" lsfg/tests/check.cpp lsfg/ps5sx2/*.cpp -o "$obj/check"
cp lsfg/tests/*.comp "$obj/"
for expected in -10 0; do
 if [ "$expected" = 0 ]; then
  # Known 24-pixel motion. Shift the current square back half a step for the positive control.
  sed 's/mix(a, b, cb.timestamp)/textureLod(sampler2D(current_frame, edge_sampler), uv + vec2(12.0,0.0) \/ vec2(size), 0.0)/' lsfg/tests/stub_generate.comp > "$obj/stub_generate.comp"
 fi
 java --enable-native-access=ALL-UNNAMED -cp "$cp" CompileStub "$obj" "$obj"
 mkdir "$obj/$expected"
 cp "$obj/"*.spv "$obj/$expected/"
 "$obj/check" "$obj/$expected" "$VK_LOADER" "$expected"
done
