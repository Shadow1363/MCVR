#!/bin/bash
set -eu
export PATH="/opt/homebrew/opt/llvm/bin:$PATH"
D=build-display/quest/wivrn-deps
export GHOSTVR_REFS="$PWD/build-display/quest"
R=Ghost-VR/remote
B=build-display/quest
mkdir -p "$B/obj"
W=$B/wivrn-src
if [ ! -f "$W/.patched" ]; then
 mkdir -p "$W"
 tar xzf "$D/WiVRn-26.9.tar.gz" -C "$W"
 for patch in "$PWD"/"$R"/patches/wivrn/*.patch; do
  (cd "$W" && GIT_CEILING_DIRECTORIES="$GHOSTVR_REFS" git apply --whitespace=nowarn "$patch")
 done
 touch "$W/.patched"
fi
MON=$D/monado-f037264d23e2472a444a157370647fcd601ed81b
sdk=inputs/ps5-payload-sdk
RT=Ghost-VR/pc/ps5xr/runtime/src
python3 "$R/tools/gen_psvr2_dispatch.py" "$RT/psvr2.h" "$B/dispatch"
flags=(-target x86_64-sie-ps5 -fvisibility-nodllstorageclass=default -isysroot "$sdk" -isystem "$sdk/target/include/c++/v1" -isystem "$sdk/target/include" -march=x86-64 -fPIC -O2 -fno-stack-protector -femulated-tls -ffunction-sections -fdata-sections -I"$RT")
cxx=(-std=c++23 -fexperimental-library -fexceptions -fcxx-exceptions -DGV_WIVRN_PS5=1 -Wno-c++11-narrowing -include "$R/compat/gv_wivrn_compat.h" -I"$R/compat/ps5-shim" -I"$R/compat" -I"$R/server" -I"$R/backend" -I"$R/compat/wivrn-shim" -I"$W/server" -isystem "$W/common" -isystem "$W/external" -isystem "$D/pfr-boost-1.89.0/include" -isystem "$D/OpenXR-SDK-release-1.1.58/include" -isystem "$D/openssl-3.5.5/include" -isystem "$MON/src/xrt/include" -isystem "$MON/src/xrt/auxiliary" -isystem "$D/eigen-3.4.0")
srcs=("$W"/common/{wivrn_sockets,crypto,smp,secrets}.cpp "$R"/server/{gv_keys,gv_connection,gv_mdns,gv_bitstream,gv_log,gv_session,gv_video}.cpp "$W"/server/driver/{clock_offset,tracking_control,pose_list,view_list,xrt_cast}.cpp "$W"/server/encoder/idr_handler.cpp "$MON"/src/xrt/auxiliary/math/{m_base,m_space,m_quatexpmap}.cpp "$R"/backend/{psvr2_remote,frame_encoder_helper}.cpp)
pids=()
for src in "${srcs[@]}"; do
 o="$B/obj/$(basename "$src").o"
 extra=(-DMCVR_QUEST=1)
 if [[ $src == */psvr2_remote.cpp ]]; then extra=(-DMCVR_QUEST=1 -include "$B/dispatch/remote_rename.h"); fi
 if [[ ! -f "$o" || "$src" -nt "$o" || "$R/server/gv_thread.h" -nt "$o" || "$R/server/gv_session.h" -nt "$o" || "$0" -nt "$o" ]]; then
 clang++ "${flags[@]}" "${cxx[@]}" "${extra[@]}" -w -c "$src" -o "$o" 2>"$o.err" &
 pids+=("$!")
 while [ "$(jobs -r|wc -l)" -ge 4 ]; do sleep .2; done
 fi
done
for pid in "${pids[@]+"${pids[@]}"}"; do wait "$pid" || { grep -h "error:" "$B"/obj/*.err | head; exit 1; }; done
for src in "${srcs[@]}"; do o="$B/obj/$(basename "$src").o"; if [[ ! -f "$o" ]]; then head -10 "$o.err"; exit 1; fi; done
python3 quest/dispatch.py
clang "${flags[@]}" -std=gnu11 -DPROSPERO_PSVR2=1 -include "$B/dispatch/hmd_rename.h" -IGhost-VR/core -c "$RT/psvr2.c" -o "$B/hmd.o"
clang "${flags[@]}" -std=gnu11 -c "$B/dispatch/psvr2_dispatch.c" -o "$B/dispatch.o"
