#!/bin/bash
set -eu
export JAVA_HOME=${JAVA_HOME:-/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home}
export PATH=/opt/homebrew/opt/llvm/bin:$PATH
rt=ps5-java25-homebrew/Development
sdk=inputs/ps5-payload-sdk
xr=Ghost-VR/pc/ps5xr/runtime/src
w=build-display
python3 support/embed.py
bash lsfg/build.sh
java=$w/PPSA99874/assets/java25
neoLibs=${MCVR_NEO_LIBS:-$w/neo/trial/neoforge/21.1.269/libraries}
modlauncher="$neoLibs/cpw/mods/modlauncher/11.0.5/modlauncher-11.0.5.jar"
neoasm="$neoLibs/org/ow2/asm/asm/9.10.1/asm-9.10.1.jar"
test "$(shasum -a 256 "$modlauncher" | cut -d' ' -f1)" = fd9b9fc7cf043d2264ea0113eac6b258f0a71fece5b00e831bfbdf9726c78a24
test "$(shasum -a 256 "$neoasm" | cut -d' ' -f1)" = ed825d10ab1399c8c0cb669e688cf0c8c82629b4c8399b58352b68e92ca10fcb
javac -proc:none -cp "$modlauncher:$neoasm:$java/ports/lwjgl-3.3.3-ps5-overlay.jar" -d "$w/neo-plugin" ProsperoCraft/client/neo211/mcvr/NeoBindings.java
lwjglroot=${MCVR_LWJGL_LIBS:-"$HOME/Library/Application Support/PrismLauncher/libraries/org/lwjgl"}
javac -proc:none -cp "$java/ports/lwjgl-3.3.3-ps5-overlay.jar:$lwjglroot/lwjgl/3.3.3/lwjgl-3.3.3.jar:$lwjglroot/lwjgl-glfw/3.3.3/lwjgl-glfw-3.3.3.jar" -d "$w/neo-plugin" ProsperoCraft/client/ports/lwjgl333/java/prosperocraft/lwjgl333/{Bootstrap,RuntimeAbi}.java
jdk=$rt/.tools/java25/openjdk
if [ ! -f "$jdk/src/hotspot/share/runtime/ps5StartupTrace.hpp" ]; then
 mkdir -p "$jdk"
 for patch in $(grep -l '^+++ b/src/hotspot/share/runtime/ps5StartupTrace.hpp' "$rt"/java25/patches/*.patch |sort); do
  git apply --directory="$jdk" --include="*/ps5StartupTrace.hpp" - < "$patch"
 done
fi
PYTHONPATH=ProsperoCraft/tools python3 - <<'PY'
from build_launcher_toolkit import dispatch
from pathlib import Path
from zipfile import ZipFile
import re
w=Path('build-display')
dispatch(w)
cp,=re.findall(rb'-Djava\.class\.path=[^\0]+',ZipFile('inputs/341/PPSA99874.zip').read('PPSA99874/eboot.bin'))
assert b'lwjgl-tinyfd' in cp and b'"' not in cp
(w/'client_classpath.hpp').write_text('#pragma once\n#define CLIENT_CLASSPATH_OPTION "'+cp.decode()+'"\n')
PY
flags=(-target x86_64-sie-ps5 -fvisibility-nodllstorageclass=default -isysroot "$sdk" -isystem "$sdk/target/include/c++/v1" -isystem "$sdk/target/include" -march=x86-64 -mno-avx -mno-avx2 -mno-fma -O2 -fno-stack-protector -fno-plt -femulated-tls -ffunction-sections -fdata-sections -I"$xr")
clang "${flags[@]}" -std=gnu11 -DPS5_PROBE_MAPPED_UPLOAD -Dclient_gpu_stage=mcvr_upload_stage -c ProsperoCraft/client/ports/zink/legacy_buffer_upload.c -o "$w/legacy-mapped.o"
for f in "$xr/psvr2.c" Ghost-VR/core/gvr_stats.c ProsperoCraft/client/psvr2/log.c; do
 clang "${flags[@]}" -DPROSPERO_PSVR2=1 -IGhost-VR/core -std=gnu11 -c "$f" -o "$w/$(basename "$f").o"
done
clang++ "${flags[@]}" -std=c++20 -Wall -Wextra -Werror -fno-exceptions -fno-rtti \
 -DMCVR_LSFG=1 -DPROSPERO_{PSVR2,ZGC_SINGLE_OLD_WORKER,LARGE_MOD_HEAP,EXTENDED_NATIVE_DIRECT,MOD_MEMORY_PRESSURE,ZINK_PIPELINE_SHADERS,ZINK_SYNC_COMPILE,PERSISTENT_SHADER_CACHE,HOST_BETA,WORLD2612_OBSERVER,CHUNK_WORKERS_5}=1 \
 -DPROSPERO_LWJGL333_CLOSURE_RESERVE=512 '-DPROSPERO_APP_VERSION="01.000.043"' \
 -I"$rt"/{native/renderer,build/native,src,native,java25/probe,java25/platform} -I"$w" \
 -IProsperoCraft/client/native -IProsperoCraft/client/launcher/toolkit/src \
 -I"${VK_INCLUDE:-$HOME/Downloads/longshot_oberon/deps/cpm/vulkanheaders/v1.4.345/include}" \
 -I"$JAVA_HOME/include" -I"$JAVA_HOME/include/darwin" \
 -c ProsperoCraft/client/save_headroom/bootstrap.cpp -o "$w/main-vr.o"
"$JAVA_HOME/bin/javac" --release 25 -cp "$java/ports/lwjgl-3.4.3-ps5-modules.jar:$java/ports/lwjgl-3.4.3-ps5-platform.jar:$java/ports/lwjgl-glfw-3.4.1-ps5-callback343.jar:$java/ports/lwjgl-tinyfd-3.4.1.jar:$java/client/jars/*:$java/client-probe.jar" -d "$w/classes" ProsperoCraft/client/startup/ClientStartup25.java ProsperoCraft/client/launcher/java/{ProsperoLauncher,ProsperoAuth,ProsperoHorizon,ProsperoVersions,ProsperoInstall,ProsperoSession,ProsperoExit,ProsperoNeoForge,ProsperoNeoPins,ProsperoDownloads,ProsperoGraphics,ProsperoJava17,ProsperoFabric,ProsperoTile,ProsperoWorlds,ProsperoPacks,ProsperoGuestAccounts,ProsperoAccountStore,ProsperoModrinth,ProsperoModpack,ProsperoDependencies,ProsperoHeap,ProsperoVR,ProsperoTheme,ProsperoLibrary,ProsperoWeb,ProsperoWebPage,ProsperoStorageRoot}.java

"$JAVA_HOME/bin/javac" --release 17 -d "$w/classes17" ProsperoCraft/client/java17_bootstrap/HelloLts.java
"$JAVA_HOME/bin/javac" --release 8 -Xlint:-options -d "$w/shim17" ProsperoCraft/client/java17_bootstrap/fabric-compat/{Messager,Diagnostic}.java
"$JAVA_HOME/bin/jar" cf "$w/mixin-logging.jar" -C "$w/shim17" javax
w=build-display
compat=ProsperoCraft/client/java17_bootstrap/mcvr-compat
mixin=${MCVR_MIXIN_JAR:-"$HOME/.gradle/caches/modules-2/files-2.1/net.fabricmc/sponge-mixin/0.17.4+mixin.0.8.7/5f66cc9f59b8efaa942155a3d5a30599bf6640dd/sponge-mixin-0.17.4+mixin.0.8.7.jar"}
test "$(shasum -a 256 "$mixin" | cut -d ' ' -f 1)" = 1f0ae44db7295f8626f33b1dc0ad7f043d8954a8d6847247875fcc5dfcecc934
"$JAVA_HOME/bin/javac" --release 17 -proc:none -cp "$mixin" -d "$w/compat17" "$compat/OfflineUpdates.java"
"$JAVA_HOME/bin/jar" cf "$w/mcvr-java17-compat.jar" -C "$w/compat17" mcvr/java17/mixin/OfflineUpdates.class -C "$compat" fabric.mod.json -C "$compat" mcvr-java17.mixins.json
