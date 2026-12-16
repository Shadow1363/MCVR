#!/bin/sh
set -eu
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
case "$(uname)" in
    Darwin) platform=darwin ;;
    Linux) platform=linux ;;
esac
c++ -Wall -Wextra -Werror -std=c++20 -fPIC -shared -I"$JAVA_HOME/include" \
    -I"$JAVA_HOME/include/$platform" -I"${GHOST_VR:-../../../Ghost-VR}/pc/ps5xr/runtime/src" \
    mock.cpp -o "$tmp/mock.so"
"$JAVA_HOME/bin/javac" -d "$tmp" ClientStartup25.java
"$JAVA_HOME/bin/java" --enable-native-access=ALL-UNNAMED -ea -cp "$tmp" ClientStartup25 "$tmp/mock.so"
