#!/bin/bash
# Ghost-VR's settings and loopback tests against the same patched WiVRn headers as the console.
set -eu
R=Ghost-VR/remote
B=build-display/quest
W=$B/wivrn-src
D=$B/wivrn-deps
O=/opt/homebrew/opt/openssl@3
flags=(-std=c++23 -O1 -w -Wno-c++11-narrowing -DGV_WIVRN_V4_SOCKETS=1 -include "$R/compat/gv_wivrn_compat.h" -I"$R/compat" -I"$R/server" -I"$R/backend" -isystem "$W/common" -isystem "$W/external" -isystem "$D/pfr-boost-1.89.0/include" -isystem "$D/OpenXR-SDK-release-1.1.58/include" -isystem "$O/include")
clang++ "${flags[@]}" "$R/tests/test_settings.cpp" -o "$B/settings"
"$B/settings"
clang++ "${flags[@]}" "$R/tools/protocol_hash.cpp" "$W"/common/{crypto,smp}.cpp -L"$O/lib" -lcrypto -o "$B/protocol"
"$B/protocol"
clang++ "${flags[@]}" "$R/tests/test_connection.cpp" "$W"/common/{wivrn_sockets,crypto,smp,secrets}.cpp "$R"/server/{gv_keys,gv_connection,gv_mdns,gv_bitstream}.cpp -L"$O/lib" -lcrypto -o "$B/connection"
TMPDIR="$PWD/$B" "$B/connection"
