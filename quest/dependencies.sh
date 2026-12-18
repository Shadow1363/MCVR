#!/bin/bash
# Run from the repository root with the release's Quest source bundle.
set -euo pipefail
D=build-display/quest/wivrn-deps
mkdir -p "$D"
tar xzf "${1:?Supply the matching Quest dependency source archive}" -C "$D"
(cd "$D" && shasum -a 256 -c ../../../quest/SHA256SUMS)
while read -r digest name; do
 if [[ $name != WiVRn-* ]]; then tar xzf "$D/$name" -C "$D"; fi
done < quest/SHA256SUMS
bash quest/crypto.sh
