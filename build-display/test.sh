#!/bin/bash
set -eu
export JAVA_HOME=${JAVA_HOME:-/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home}
export PATH="$JAVA_HOME/bin:/opt/homebrew/opt/llvm/bin:$PATH"
w=build-display
j=$w/PPSA99874/assets/java25
javac -d "$w/test" ProsperoCraft/tests/psvr2/LauncherTest.java -cp "$w/classes:$j/client-probe.jar:$j/client/jars/*"
java -ea -cp "$w/test:$w/classes:$j/client-probe.jar:$j/client/jars/*" LauncherTest VivecraftMod/build/libs/*fabric.jar
sh ProsperoCraft/tests/psvr2/run.sh
PS5_SDK="$PWD/inputs/ps5-payload-sdk" sh ProsperoCraft/tests/psvr2/check-sdk.sh
mod=$(echo VivecraftMod/build/libs/*fabric.jar)
python3 support/test_shader_ui.py "$mod"
javac -cp "$mod" -d "$w/test" VivecraftMod/tests/psvr2/SenseHandTest.java
java -ea -cp "$w/test:$mod" org.vivecraft.client_vr.provider.psvr2.SenseHandTest
javac -cp "$mod" -d "$w/test" VivecraftMod/tests/psvr2/FrameStatsTest.java
java -ea -cp "$w/test:$mod" org.vivecraft.client_vr.provider.psvr2.FrameStatsTest
c++ -std=c++20 -Wall -Wextra -Werror ProsperoCraft/tests/psvr2/heap.cpp -o "$w/test/heap"
javac -cp "$w/classes" -d "$w/test" ProsperoCraft/tests/psvr2/HeapTest.java
java -ea -cp "$w/test:$w/classes" HeapTest "$PWD/$w/test/heap"
cp26="$w/test:$w/classes:$j/client-probe.jar:$j/client/jars/*"
javac -cp "$cp26" -d "$w/test" ProsperoCraft/tests/psvr2/{PresetTest,WorldTest,ApprovedMenuTest,GuestAccountTest,HomeTileTest}.java
java -ea -cp "$cp26" ApprovedMenuTest
(cd minigames/infection && zip -q -r ../../build-display/test/infection.zip data pack.mcmeta LICENSE README.md pack.png)
(cd minigames/lava && zip -q -r ../../build-display/test/lava.zip data pack.mcmeta LICENSE README.md pack.png)
java -ea -cp "$cp26" WorldTest
java -ea -cp "$cp26" GuestAccountTest
java -ea -cp "$cp26" HomeTileTest
java -ea -cp "$cp26" PresetTest
if [ -f "$w/modcheck/loader.jar" ]; then
 java -ea -cp "$cp26" PresetTest "$w/modcheck" "$mod"
fi
c++ -std=c++20 ProsperoCraft/tests/psvr2/approved.cpp -o "$w/test/approved"
"$w/test/approved"
