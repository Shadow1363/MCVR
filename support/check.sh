#!/bin/bash
set -eu
python3 support/embed.py
node support/test.mjs
c++ -std=c++20 -DPROSPERO_PSVR2=1 -Ibuild-display -Ips5-java25-homebrew/Development/java25/probe support/test-route.cpp -o build-display/report-test
build-display/report-test
echo "PASS MCVR native report page"
