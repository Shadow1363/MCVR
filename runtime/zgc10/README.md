# Test 92 embedded Java runtime

Start in the restored MCVR project. Use an empty build folder with no spaces in its absolute path. The build requires GNU Make 4.4.1, Autoconf 2.72, M4, Clang, LLVM 23, LLD and a host JDK 25. Keep the original PS5 Java port and the 316 relink kit unchanged.

```sh
root="$PWD"
port=$(mktemp -d /private/tmp/mcvr-jdk92.XXXXXX)
mkdir -p "$port/.tools/native-sdk"
cp -R inputs/ps5-payload-sdk "$port/.tools/native-sdk/"
cp -R ps5-java25-homebrew/Development/{java25,tools} "$port/"
cd "$port"
python3 "$root/runtime/zgc10/prepare.py"
python3 tools/java25_source.py --zgc --build-hotspot
```

Inspect build/java25/hotspot-build.log. The upstream SDK can reject the standalone shared-library link after all 1,221 target objects compile. Only that final link is optional. Resolve compiler errors before merging the embedded object. Run the host fixtures with Apple Clang.

```sh
python3 tools/test_java25_zgc_backing.py
python3 tools/test_java25_zgc_address_window.py
cd "$root"
PATH="/opt/homebrew/opt/llvm/bin:$PATH" python3 runtime/zgc10/embed.py "$port"
```

The change expands the backing table from 4,096 to 5,120 entries of 2 MiB each. It retains the original virtual address window, native allocator and direct-memory mapping rules. Test 92 sets a 10 GiB maximum and an 8 GiB soft target only when explicitly selected. The default is 8 GiB. Tests allocate individual granules around the boundary. They do not exercise 10 GiB of simultaneous physical allocations. Test 92 confirmed startup at 10,240 MiB and a completed major collection on console. Simultaneous use of the full heap and sustained gameplay under memory pressure remain unverified.
