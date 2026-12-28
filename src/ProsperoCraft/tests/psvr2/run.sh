#!/bin/sh
set -eu
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
case "$(uname)" in
    Darwin) platform=darwin ;;
    Linux) platform=linux ;;
esac
export PROSPERO_DIAGNOSTIC_ROOT="$tmp"
c++ -std=c++20 -Wall -Wextra -Werror java17_heap.cpp -o "$tmp/java17_heap"
"$tmp/java17_heap"
c++ -std=c++20 -pthread -Wall -Wextra -Werror java17_stacks.cpp -o "$tmp/java17_stacks"
"$tmp/java17_stacks"
c++ -std=c++20 -Wall -Wextra -Werror menu.cpp -o "$tmp/menu"
"$tmp/menu"
cc -std=c11 -Wall -Wextra -Werror -fPIC -I"${GHOST_VR:-../../../Ghost-VR}/pc/ps5xr/runtime/src" -c ../../client/psvr2/log.c -o "$tmp/log.o"
cc -std=c11 -Wall -Wextra -Werror "$tmp/log.o" -x c -o "$tmp/retry" - <<'C'
#include <assert.h>
int sceKernelGetSystemSwVersion(void *v) { (void)v; return -1; }
void pc_vr_begin(void);
void pc_vr_step(int,const char*,int);
void pc_vr_result(int,float*);
static void attempt(int step, int rc, int result, int expected, unsigned code) {
    float data[4]={0};
    pc_vr_begin();
    pc_vr_step(step,"test",rc);
    pc_vr_result(result,data);
    assert(data[0]==expected);
    assert((((unsigned)data[1]<<16)|(unsigned)data[2])==code);
}
int main(void) {
    attempt(18,35,-3,18,35);
    attempt(3,-1,-3,3,0xffffffffu);
    attempt(18,35,-3,3,0xffffffffu);
    attempt(18,35,-3,3,0xffffffffu);
    attempt(5,-2,-3,5,0xfffffffeu);
    attempt(18,35,-3,5,0xfffffffeu);
    attempt(6,-3,-3,6,0xfffffffdu);
    attempt(18,35,-3,18,35);
    attempt(3,-1,-3,3,0xffffffffu);
    attempt(12,0,0,0,0);
    attempt(18,35,-3,18,35);
}
C
PROSPERO_DIAGNOSTIC_ROOT= "$tmp/retry"
c++ -Wall -Wextra -Werror -std=c++20 -fPIC -shared -I"$JAVA_HOME/include" \
    -I"$JAVA_HOME/include/$platform" -I"${GHOST_VR:-../../../Ghost-VR}/pc/ps5xr/runtime/src" \
    mock.cpp "$tmp/log.o" -o "$tmp/mock.so"
"$JAVA_HOME/bin/javac" -d "$tmp" ClientStartup25.java
"$JAVA_HOME/bin/java" --enable-native-access=ALL-UNNAMED -ea -cp "$tmp" ClientStartup25 "$tmp/mock.so"

grep -q 'S08 Hmd2.open .*0x8A720007' "$tmp/psvr2.log"
grep -q 'S00 firmware .*0x13600000' "$tmp/psvr2.log"
test "$(grep -c 'T143 S00 early.begin' "$tmp/psvr2.log")" = 5
grep -q 'submit.worst.us 6000000' "$tmp/psvr2.log"
test "$(grep -c 'T143 S00 output.firstStereo 1 ' "$tmp/psvr2.log")" = 1
grep -q 'output.eye 2000' "$tmp/psvr2.log"
grep -q 'output.eye.height 2040' "$tmp/psvr2.log"
grep -q 'output.row.pixels 4096' "$tmp/psvr2.log"
grep -q 'output.stereo.bytes 100270080' "$tmp/psvr2.log"
grep -q 'output.eye 1440' "$tmp/psvr2.log"
grep -q 'frame.ui.lateEyes 3 ' "$tmp/psvr2.log"
grep -q 'frame.ui.guiEyes 3 ' "$tmp/psvr2.log"
grep -q 'frame.ui.width 1920 ' "$tmp/psvr2.log"
grep -q 'T143 S00 early.result 0' "$tmp/psvr2.log"
echo "Sense launcher, one-shot early initialization and error logging tests passed"
grep -q "frame.p95.us 20000" "$tmp/psvr2.log"
grep -q "frame.heap.max.mib 4096" "$tmp/psvr2.log"
grep -q 'output.render.hz 120 ' "$tmp/psvr2.log"
grep -q 'frame.tvSkipped 225 ' "$tmp/psvr2.log"
grep -q 'video.vblank.hz.x10 1200 ' "$tmp/psvr2.log"
grep -q 'output.render.hz 90 ' "$tmp/psvr2.log"
grep -q 'output.panel.hz 120 ' "$tmp/psvr2.log"
grep -q 'video.vblank.hz.x10 900 ' "$tmp/psvr2.log"
grep -q 'frame.gpu.stereo.p95.us 9900 ' "$tmp/psvr2.log"
grep -q 'frame.tvSkipped 200 ' "$tmp/psvr2.log"
grep -q 'frame.acquires 100 ' "$tmp/psvr2.log"
grep -q 'frame.present.us 302 ' "$tmp/psvr2.log"
