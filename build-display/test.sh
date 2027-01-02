#!/bin/bash
set -eu
export JAVA_HOME=${JAVA_HOME:-/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home}
export PATH="$JAVA_HOME/bin:/opt/homebrew/opt/llvm/bin:$PATH"
w=build-display
j=$w/PPSA99874/assets/java25
java -Xverify:all "$w/BootstrapIsolationTest.java" "$w/classes17/HelloLts.class"
javac -d "$w/test" ProsperoCraft/tests/psvr2/LauncherTest.java -cp "$w/classes:$j/client-probe.jar:$j/client/jars/*"
java -ea -cp "$w/test:$w/classes:$j/client-probe.jar:$j/client/jars/*" LauncherTest mods/Vivecraft-PSVR2/build/libs/*fabric.jar
sh ProsperoCraft/tests/psvr2/run.sh
PS5_SDK="$PWD/inputs/ps5-payload-sdk" sh ProsperoCraft/tests/psvr2/check-sdk.sh
mod=$(echo mods/Vivecraft-PSVR2/build/libs/*fabric.jar)
python3 support/test_shader_ui.py "$mod"
javac -cp "$mod" -d "$w/test" mods/Vivecraft-PSVR2/tests/psvr2/SenseHandTest.java
java -ea -cp "$w/test:$mod" org.vivecraft.client_vr.provider.psvr2.SenseHandTest
javac -cp "$mod" -d "$w/test" mods/Vivecraft-PSVR2/tests/psvr2/FrameStatsTest.java
java -ea -cp "$w/test:$mod" org.vivecraft.client_vr.provider.psvr2.FrameStatsTest
c++ -std=c++20 -Wall -Wextra -Werror ProsperoCraft/tests/psvr2/heap.cpp -o "$w/test/heap"
javac -cp "$w/classes" -d "$w/test" ProsperoCraft/tests/psvr2/HeapTest.java
java -ea -cp "$w/test:$w/classes" HeapTest "$PWD/$w/test/heap"
cp26="$w/test:$w/classes:$j/client-probe.jar:$j/client/jars/*"
javac -cp "$cp26" -d "$w/test" ProsperoCraft/tests/psvr2/{PresetTest,WorldTest,ModpackTest,ApprovedMenuTest,GuestAccountTest,HomeTileTest}.java
java -ea -cp "$cp26" ModpackTest
java -ea -cp "$cp26" ApprovedMenuTest
python3 minigames/tools/validate.py "$w/test"
java -ea -cp "$cp26" WorldTest
java -ea -cp "$cp26" GuestAccountTest
java -ea -cp "$cp26" HomeTileTest
java -ea -cp "$cp26" PresetTest
if [ -f "$w/modcheck/loader.jar" ]; then
 java -ea -cp "$cp26" PresetTest "$w/modcheck" "$mod"
fi
c++ -std=c++20 ProsperoCraft/tests/psvr2/approved.cpp -o "$w/test/approved"
"$w/test/approved"
c++ -std=c++20 ProsperoCraft/tests/psvr2/java17_report.cpp -o "$w/test/java17-report"
"$w/test/java17-report" "$w/test/java17-fixture.log"
(
set -eu
d=$(mktemp -d "$PWD/build-display/nio.XXXXXXXX")
root="$d/instances/"
cache="${root}test/game/.fabric/remappedJars"
mkdir -p "$cache"
touch "${root}test/game/client.jar"
cc -Daccess=denied "-DLTS_NIO_ROOTS=\"$root\"" -c ProsperoCraft/client/java17_bootstrap/mcvr_nio_access.c -o "$d/check.o"
cc ProsperoCraft/tests/psvr2/nio_fabric.c "$d/check.o" -o "$d/check"
"$d/check" "$cache/client-intermediary.jar.tmp" "${root}test/game/client.jar"
)
