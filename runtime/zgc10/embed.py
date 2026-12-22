"""Merge the isolated Test 92 HotSpot objects for the PS5 static application."""
import hashlib
import json
import re
import shutil
import subprocess
import sys
from pathlib import Path

root = Path(__file__).resolve().parents[2]
port = Path(sys.argv[1]).resolve()
jdk = port / ".tools/java25/openjdk"
vm = jdk / "build/ps5-zgc/hotspot/variant-server/libjvm/objs"
out = root / "build-display/zgc10"
out.mkdir(exist_ok=True)
obj = out / "embedded-jvm.o"
pin = json.loads((root / "ps5-java25-homebrew/Development/java25/upstream.json").read_text())
if subprocess.check_output(["git","-C",jdk,"rev-parse","HEAD"],text=True).strip() != pin["commit"]:
    raise ValueError("Unexpected OpenJDK source revision")
header = jdk / "src/hotspot/share/gc/z/ps5ZBacking.hpp"
probe = port / "java25/probe/zgc_backing.hpp"
if probe.read_bytes() != header.read_bytes() or "maximum_granules = 5120;" not in header.read_text():
    raise ValueError("Expected the 10 GiB backing table")
files = list(vm.glob("*.o"))
if len(files)!=1221 or (vm/"zPhysicalMemoryBacking_bsd.o").stat().st_mtime < header.stat().st_mtime:
    raise ValueError(f"Incomplete or stale HotSpot build ({len(files)} objects)")
llvm = Path(shutil.which("llvm-config")).parent
lld = shutil.which("ld.lld")
subprocess.run([sys.executable,port/"tools/java25_embedded_hotspot.py",
    "--objects", vm, "--output", obj,"--llvm-bin", llvm, "--lld",lld],check=True)
symbols = subprocess.check_output([llvm/"llvm-nm","-C","-S","--defined-only",obj],text=True)
for name in ("ZCollectedHeap::initialize()", "C2Compiler::initialize()", "ZPhysicalMemoryBacking::ZPhysicalMemoryBacking(unsigned long)"):
    if name not in symbols:
        raise ValueError("Missing " + name)
ledger = re.search(r"^\S+\s+([0-9a-f]+)\s+\w\s+ps5_native_direct::state\(\)::value$",symbols,re.M)
if not ledger or int(ledger[1],16) != 72+49152*32:
    raise ValueError("Native memory ledger layout differs from client 316")
digest = hashlib.sha256(obj.read_bytes()).hexdigest()
(out/"verified.sha256").write_text(digest+"\n")
print("Verified embedded HotSpot", digest)
