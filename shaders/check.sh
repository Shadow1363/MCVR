#!/usr/bin/env bash
set -eu
python3 shaders/build.py
j=build-display/PPSA99874/assets/java25
cp="build-display/test:build-display/classes:build-display/vitrail-263.jar:$j/client-probe.jar:$j/client/jars/*"
for lib in lwjgl lwjgl-shaderc; do
 for jar in "$HOME"/.gradle/caches/modules-2/files-2.1/org.lwjgl/$lib/3.4.3/*/*natives-macos-arm64.jar; do cp="$cp:$jar"; done
done
cp="$cp:$(find "$HOME"/.gradle/caches/modules-2/files-2.1/org.joml/joml/1.10.9 -name joml-1.10.9.jar | head -1)"
javac -proc:none -cp "$cp" -d build-display/test shaders/CheckPack.java
java --enable-native-access=ALL-UNNAMED -cp "$cp" CheckPack build-display/shaders/MCVR-{Clear,Daylight}.zip
