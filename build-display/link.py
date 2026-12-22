"""Relink the verified 316 release twice, first without changes as a control."""
from pathlib import Path
from zipfile import ZipFile
import json, hashlib, os, re, subprocess, shutil
w=Path('build-display')
kit=w/'kit'
libs=w/'libs'
sdk=Path('inputs/ps5-payload-sdk/target/lib')
tool=w/'ps5-native-tool'
def sha(p):
 with p.open('rb') as f: return hashlib.file_digest(f,'sha256').hexdigest()
def run(*args):
 subprocess.run(list(map(str,args)),check=True)
release=json.loads(Path('inputs/client316-build-validation.json').read_text())
source=Path('inputs/client316-openal-source-relink.zip')
assert sha(source)=='9ec4573cf5e3dc7da3ebdaf1fdda1547fd0cdc20f4c39d11eadb41764c5d707d'
assert sha(Path('inputs/PPSA99874.zip'))==release['package_sha256']=='2d85a2fabd172f73efbf06e164cfe193f5778b13aa8eef3ac49d07c2e5f78af1'
if not (kit/'manifest.json').exists():
 with ZipFile(source) as z:
  for name in z.namelist():
   if name=='manifest.json' or name.startswith('inputs/'):
    assert '..' not in Path(name).parts
    z.extract(name,kit)
manifest=json.loads((kit/'manifest.json').read_text())
assert manifest['original_elf_sha256']==release['symbols_sha256']
libs.mkdir(exist_ok=True)
for f in manifest['files']:
 p=kit/f['path']
 assert sha(p)==f['sha256'],p
 if p.suffix in ('.so','.a'):
  dest=libs/p.name.split('-',1)[1]
  if not dest.exists(): os.link(p,dest)
def build(vr):
 name='psvr2' if vr else 'baseline'
 pie=w/(name+'.pie')
 args=[]
 replaced=[]
 for x in manifest['arguments']:
  if x=='{OUTPUT}': args.append(pie)
  elif x=='-L{LIBRARY_DIR}': args.append('-L'+str(libs))
  elif x.startswith('inputs/'):
   p=kit/x
   if vr and x=='inputs/129-embedded-jvm.o':
    rebuilt=w/'zgc10/embedded-jvm.o'
    assert sha(rebuilt)==(w/'zgc10/verified.sha256').read_text().strip()
    assert sha(rebuilt)!=sha(p)
    args.append(rebuilt)
    continue
   if re.fullmatch(r'inputs/\d+-main316\.o',x):
    assert (w/'client_classpath.hpp').read_bytes().split(b'"')[1]+b'\0' in p.read_bytes()
    replaced.append(x)
    if vr:
     args.extend(w/'lsfg30'/(src.name+'.o') for src in sorted(Path('lsfg/ps5sx2').glob('*.cpp')))
     args.append(w/'lsfg30/probe.cpp.o')
     q=w/'quest'
     args.extend([w/'main-vr.o',q/'dispatch.o',q/'hmd.o',w/'gvr_stats.c.o',w/'log.c.o'])
     remote=sorted((q/'obj').glob('*.cpp.o'))
     assert len(remote)==22
     args.extend(remote+[q/'wivrn-deps/openssl-3.5.5/libcrypto.a',sdk/'libc++experimental.a'])
     continue
   args.append(p)
  else: args.append(x)
 assert len(replaced)==1,[x for x in manifest['arguments'] if 'main' in x]
 if vr:
  for mod in ['SceSysmodule','SceVideoOut','SceUserService','ScePad']:
   lib='lib'+mod+'.so'
   if not any(str(x).endswith(lib) for x in args):args.append(sdk/lib)
 (w/(name+'.rsp')).write_text(''.join(json.dumps(str(x))+'\n' for x in args))
 run('ld.lld','@'+str(w/(name+'.rsp')))
 print(name,'symbols',sha(pie),flush=True)
 if not vr: print('Reference symbol match:',sha(pie)==release['symbols_sha256'])
 elf=w/(name+'.elf')
 out=w/(name+'.bin')
 extra=[]
 for lib in ['libSceMouse.so','libSceAudioIn.so','libSceAgc.so','libSceAgcDriver.so']:
  extra.extend(['--stub',libs/lib])
 run(tool,'link','--in',pie,'--out',elf,'--stub-dir',sdk,*extra,'--module-sdk','0x02000009','--companion-sdk','0x08050001','--file-name','eboot.elf')
 run(tool,'self','--sign','--in',elf,'--out',out,'--magic','0x1D3D154F')
 run(tool,'self','--inspect','--file',out)
 print(name,'eboot',sha(out),flush=True)
 if not vr: assert sha(out)==release['eboot_sha256'],'Unmodified eboot mismatch'
 else:
  symbols=subprocess.check_output(['llvm-nm','-C',pie],text=True)
  for target in ['remote_psvr2_submit','remote_psvr2_get_controller','mcvr_select_quest','ps5xr_remote_audio','prospero_vr::dispatch','psvr2_init_output','psvr2_begin_frame','psvr2_submit','psvr2_shutdown','psvr2_get_controller','psvr2_poll','psvr2_haptic','scePadVrControllerReadState','scePadVrControllerSetTriggerEffects']:
   assert target in symbols,target
  assert b'psvr2\0' in out.read_bytes()
build(False)
build(True)
