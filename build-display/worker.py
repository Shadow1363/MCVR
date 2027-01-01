"""Rebuild both Java 17 entry points against the matching 341 runtime."""
import hashlib,json,os,subprocess as sp,zipfile
from pathlib import Path
w=Path("build-display")
d=w/"worker339"
rt=d/"runtime/Development"
kit=w/"kit341"
sdk=Path("inputs/ps5-payload-sdk")
tool=w/"ps5-native-tool"
def run(*args):sp.run(args,check=True)
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
source=Path("inputs/341/client341-openal-source-relink.zip")
assert sha(source)=="83cba1375c0aa526e35ba2132db812470110832d0cc7686348212975d1183519"
with zipfile.ZipFile(source) as archive:
 for n in archive.namelist():
  if n.startswith(("worker-inputs/","worker-33")):archive.extract(n,d)
assert sha(d/"jni.h")=="1266aea5b9f5d5db1cb6f8e5c6c43cfa7f80bc4f72d7fe42c6131bb939dc70f4"
base=["-target","x86_64-sie-ps5","-fvisibility-nodllstorageclass=default","-isysroot",sdk,"-isystem",sdk/"target/include","-O2","-fno-stack-protector","-femulated-tls"]
roots=[root+"/"+name+"/" for root in ("/download0/MCVR","/data/MCVR/library") for name in ("cache","instances")]
run("clang",*base,"-std=c11",'-DLTS_MAJOR="17"',"-DLTS_JAVA17_FILE_ROOTS","-DLTS_NIO_ROOTS="+",".join(map(json.dumps,roots)),"-c",rt/"java25/lts/nio_realpath.c","-o",d/"paths.o")
run("clang",*base,"-std=c11","-DLTS_NIO_ROOTS="+",".join(map(json.dumps,roots)),"-c","ProsperoCraft/client/java17_bootstrap/mcvr_nio_access.c","-o",d/"exists.o")
for group in ["331","332"]:
 data=json.loads((d/f"worker-{group}.json").read_text())
 main=d/f"main-{group}.o"
 run("clang++","-DJNICALL=","-isystem",sdk/"target/include/c++/v1",*base,"-I",d,"-I",Path(os.environ["JAVA_HOME"])/"include/darwin","-I",rt/"java25/lts/probe","-I",rt/"native/renderer","-I","ps5-java25-homebrew/Development/src","-std=c++20","-Wall","-Wextra","-Werror","-fno-plt","-fno-exceptions","-fno-rtti","-ffunction-sections","-fdata-sections",f'-DPROSPERO_JAVA17_WORKER="{group}"',*(["-DPROSPERO_JAVA17_EARLY_HEAP=1"] if group=="331" else []),"-c","ProsperoCraft/client/java17_bootstrap/startup.cpp","-o",main)
 for modified in [False,True]:
  name=("mcvr" if modified else "control")+group
  pie,elf,out=[d/(name+suffix) for suffix in [".pie",".elf",".bin"]]
  args=[]
  for x in data["args"]:
   if x=="{OUTPUT}":x=pie
   elif x=="-L{LIBRARY_DIR}":x="-L"+str(w/"libs")
   elif x.startswith("inputs/"):x=kit/x
   elif x.startswith("worker-inputs/"):
    if modified and x.endswith(f"-main-{group}.o"):x=main
    elif modified and x.endswith("-embedded-jvm.o"):
     run("llvm-objcopy","--redefine-sym=pthread_create=mcvr_jvm_create",d/x,d/"jvm-stacks.o")
     x=d/"jvm-stacks.o"
    elif modified and x.endswith("-embedded-nio.o"):
     # Scope descriptor-based existence checks to Java NIO.
     run("llvm-objcopy","--redefine-sym=access=mcvr_nio_access","--weaken-symbol=lts_nio_realpath","--weaken-symbol=lts_file_realpath",d/x,d/"nio.o")
     args.extend([d/"paths.o",d/"exists.o"])
     x=d/"nio.o"
    else:x=d/x
   args.append(x)
  if modified:args.extend(["--wrap=_ZN17ReservedHeapSpaceC1EmmmPKc","--wrap=_ZN2os18pd_uncommit_memoryEPcmb"])
  run("ld.lld",*args)
  run(tool,"link","--in",pie,"--out",elf,"--stub-dir",sdk/"target/lib",*[v for lib in ("SceAgc","SceAgcDriver","SceMouse","SceAudioIn","SceSystemService") for v in ("--stub",w/"libs"/("lib"+lib+".so"))],"--module-sdk","0x02000009","--companion-sdk","0x08050001","--file-name","eboot.elf")
  run(tool,"self","--sign","--in",elf,"--out",out,"--magic","0x1D3D154F")
  run(tool,"self","--inspect","--file",out)
  print(name,sha(out),flush=True)
  if not modified:assert sha(out)==sha(w/f"PPSA99874/java17-{group}.bin")
  else:
   binary=out.read_bytes()
   assert b"OpenAL PS5 ready" in binary and all(root.encode() in binary for root in roots)
   assert main in args and d/"paths.o" in args
