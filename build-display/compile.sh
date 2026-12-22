#!/bin/bash
set -eu
bash quest/backend.sh
export JAVA_HOME=${JAVA_HOME:-/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home}
export PATH=/opt/homebrew/opt/llvm/bin:$PATH
rt=ps5-java25-homebrew/Development
sdk=inputs/ps5-payload-sdk
xr=Ghost-VR/pc/ps5xr/runtime/src
w=build-display
python3 support/embed.py
bash lsfg/build.sh
java=$w/PPSA99874/assets/java25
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
cp,=re.findall(rb'-Djava\.class\.path=[^\0]+',ZipFile('inputs/PPSA99874.zip').read('PPSA99874/eboot.bin'))
assert b'lwjgl-tinyfd' in cp and b'"' not in cp
(w/'client_classpath.hpp').write_text('#pragma once\n#define CLIENT_CLASSPATH_OPTION "'+cp.decode()+'"\n')
PY
flags=(-target x86_64-sie-ps5 -fvisibility-nodllstorageclass=default -isysroot "$sdk" -isystem "$sdk/target/include/c++/v1" -isystem "$sdk/target/include" -march=x86-64 -mno-avx -mno-avx2 -mno-fma -O2 -fno-stack-protector -fno-plt -femulated-tls -ffunction-sections -fdata-sections -I"$xr")
for f in "$xr/psvr2.c" Ghost-VR/core/gvr_stats.c ProsperoCraft/client/psvr2/log.c; do
 clang "${flags[@]}" -DPROSPERO_PSVR2=1 -IGhost-VR/core -std=gnu11 -c "$f" -o "$w/$(basename "$f").o"
done
clang++ "${flags[@]}" -std=c++20 -Wall -Wextra -Werror -fno-exceptions -fno-rtti \
 -DMCVR_LSFG=1 -DMCVR_QUEST=1 -DPROSPERO_{PSVR2,ZGC_SINGLE_OLD_WORKER,LARGE_MOD_HEAP,EXTENDED_NATIVE_DIRECT,MOD_MEMORY_PRESSURE,ZINK_PIPELINE_SHADERS,ZINK_SYNC_COMPILE,PERSISTENT_SHADER_CACHE,HOST_BETA,WORLD2612_OBSERVER,CHUNK_WORKERS_5}=1 \
 -DPROSPERO_LWJGL333_CLOSURE_RESERVE=512 '-DPROSPERO_APP_VERSION="00.008.103"' \
 -I"$rt"/{native/renderer,build/native,src,native,java25/probe,java25/platform} -I"$w" \
 -IProsperoCraft/client/native -IProsperoCraft/client/launcher/toolkit/src \
 -I"${VK_INCLUDE:-$HOME/Downloads/longshot_oberon/deps/cpm/vulkanheaders/v1.4.345/include}" \
 -I"$JAVA_HOME/include" -I"$JAVA_HOME/include/darwin" \
 -c ProsperoCraft/client/save_headroom/bootstrap.cpp -o "$w/main-vr.o"
"$JAVA_HOME/bin/javac" --release 25 -cp "$java/ports/lwjgl-3.4.3-ps5-modules.jar:$java/ports/lwjgl-3.4.3-ps5-platform.jar:$java/ports/lwjgl-glfw-3.4.1-ps5-callback343.jar:$java/ports/lwjgl-tinyfd-3.4.1.jar:$java/client/jars/*:$java/client-probe.jar" -d "$w/classes" ProsperoCraft/client/startup/ClientStartup25.java ProsperoCraft/client/launcher/java/{ProsperoLauncher,ProsperoTile,ProsperoWorlds,ProsperoPacks,ProsperoGuestAccounts,ProsperoAccountStore,ProsperoModrinth,ProsperoModpack,ProsperoDependencies,ProsperoHeap,ProsperoVR,ProsperoTheme,ProsperoLibrary,ProsperoWeb,ProsperoWebPage,ProsperoStorageRoot}.java
