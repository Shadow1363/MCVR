from pathlib import Path
from zipfile import ZipFile,ZipInfo, ZIP_DEFLATED
from hashlib import sha256
from io import BytesIO
import json,shutil,subprocess
w=Path('build-display')
out=Path('PSVR2-test-160')
out.mkdir(exist_ok=True)
title='PPSA73642'
version='01.000.047'
app=w/'horizon-stage'/title
j=app/'assets/java25'
candidate=out/(title+'.zip')
assert not candidate.exists()
if not app.exists(): shutil.copytree(w/'PPSA99874',app)
# Keep the native client separate from Java and retain its shipped notices.
horizon=Path('inputs/horizon/PPSA99364.zip')
assert sha256(horizon.read_bytes()).hexdigest()=='370f72da0017995ae3a0749fde86fc2e62d738f61ec5f4236e710f674bc3d638'
horizonFiles={'horizon-facts.zip':'horizon-facts.zip',
 'horizon-wasm-std.wasm':'horizon-wasm-std.wasm','GPL-3.0.txt':'licenses/horizon/GPL-3.0.txt',
 'THIRD_PARTY_NOTICES.md':'licenses/horizon/THIRD_PARTY_NOTICES.md'}
with ZipFile(horizon) as rust:
 assert rust.read('PPSA99364/sce_module/libc.prx')==(app/'sce_module/libc.prx').read_bytes()
 for name,dest in horizonFiles.items():
  (app/dest).parent.mkdir(parents=True,exist_ok=True)
  with rust.open('PPSA99364/'+name) as src,(app/dest).open('wb') as dst:shutil.copyfileobj(src,dst)
native=w/'horizon158.bin'
rust_bytes=native.read_bytes()
for tag in (b'mcvr-horizon.request',b'mcvr-horizon.result',b'--prospero-library',b'/app0/eboot.bin',b'Horizon profile synced'):
 assert tag in rust_bytes, tag
del rust_bytes
shutil.copyfile(native,app/'horizon.bin')
(app/'horizon.bin').chmod(0o755)
(app/'licenses/horizon/SOURCE.txt').write_text('Prospero Horizon v0.1.0-alpha.4, by canersin and contributors. Modified by MCVR for direct launch and native content controls. See horizon/apply.py and horizon/mcvr.rs in the accompanying source.\nhttps://github.com/canersin/prospero-horizon/tree/v0.1.0-alpha.4\n')

# NeoForge 1.21.1 uses Nashorn. Compile the Java-only module from source
# so the JAR does not carry the build machine's native ModuleTarget.
import os,tempfile
jdk=Path(os.environ['JAVA_HOME'])
assert 'JAVA_VERSION="25.' in (jdk/'release').read_text()
legal=app/'licenses/jdk.dynalink'
legal.mkdir(parents=True,exist_ok=True)
for notice in (jdk/'legal/jdk.dynalink').iterdir():
 shutil.copyfile(notice,legal/notice.name)
dynalink=j/'ports/jdk.dynalink.jar'
with tempfile.TemporaryDirectory() as tmp:
 root=Path(tmp)
 with ZipFile(jdk/'lib/src.zip') as source,ZipFile(legal/'source.zip','w',ZIP_DEFLATED) as bundled:
  for name in sorted(source.namelist()):
   if name.startswith('jdk.dynalink/') and name.endswith('.java'):
    source.extract(name,root)
    bundled.writestr(name,source.read(name))
 classes=root/'classes'
 subprocess.run([jdk/'bin/javac','-d',classes,*sorted(root.rglob('*.java'))],check=True)
 subprocess.run([jdk/'bin/jar','--create','--file',dynalink,'-C',classes,'.'],check=True)
 with ZipFile(dynalink) as module:
  assert b'ModuleTarget' not in module.read('module-info.class')
  assert 'jdk/dynalink/DynamicLinker.class' in module.namelist()
shutil.copyfile(w/'neo-plugin/mcvr/NeoBindings.class',j/'ports/NeoBindings.class')
(j/'ports/neo211').mkdir(exist_ok=True)
for binding in ('Bootstrap.class','RuntimeAbi.class'):
 shutil.copyfile(w/'neo-plugin/prosperocraft/lwjgl333'/binding,j/'ports/neo211'/binding)
compat17=(w/'mcvr-java17-compat.jar').read_bytes()
with ZipFile(BytesIO(compat17)) as mod17:
 assert not any("WorldIo" in n for n in mod17.namelist())
 assert 'mcvr/java17/mixin/OfflineUpdates.class' in mod17.namelist()
 assert json.loads(mod17.read('fabric.mod.json'))['id']=='mcvr_java17_compat'
(app/'assets/java17/extra/mcvr-java17-compat.jar').write_bytes(compat17)
shim17=(w/'mixin-logging.jar').read_bytes()
(app/'assets/java17/extra/mixin-logging.jar').write_bytes(shim17)
entry17=(w/'classes17/HelloLts.class').read_bytes()
assert entry17[:8]==bytes.fromhex('cafebabe0000003d') and len(entry17)<=65536
assert b'net.fabricmc.loader.impl.launch.knot.KnotClient' in entry17
(app/'assets/java17/classes/HelloLts.class').write_bytes(entry17)
for group in ('331','332'):
 shutil.copyfile(w/'worker339'/f'mcvr{group}.bin',app/f'java17-{group}.bin')
# ProsperoBuild.VERSION gates 341 Fabric startup. Keep the upstream compatibility version.
identity=f'app_version=01.000.341\ntitle_id={title}\n'.encode()
(j/'classes/prosperocraft-build.properties').write_bytes(identity)
assert 'BUILD SUCCESSFUL' in (w/'vivecraft-mod.log').read_text()
assert 'PASS inventory button and 500 sort plans' in (w/'couch-mods.log').read_text()
assert 'PASS Vivecraft loaded, TV seats and headset transitions' in (w/'couch-mods.log').read_text()
assert 'PASS hybrid renderer mixins and headset state restoration' in (w/'couch-mods.log').read_text()
assert 'BUILD SUCCESSFUL' in (w/'couch-mods.log').read_text()
for check in ('PASS spectator bumpers with closed menu','PASS shared forcefield texture mixin','PASS Lava Rises hold threshold, lobby gate, cancel, single start'):
 assert check in (w/'couch-mods.log').read_text()
assert 'integrity: valid' in (w/'link2.log').read_text()

base=Path('inputs/341/PPSA99874.zip')
def digest(p):return sha256(p.read_bytes()).hexdigest()
assert digest(base)=='7a5a5848daf1acfe103df62b5db5b0d73762e1ea01ec83836cf5e9e24ddb6ed0'
assert digest(w/'baseline.bin')=='3ebac520c2a748bd6751fbf650c6ed56933d2f92385eda1f3bb918b92348c2b5'
assert digest(w/'psvr2.bin')!=digest(w/'baseline.bin')
assert b'Submitted full-bright quad batch before buffer reuse' in (w/'psvr2.bin').read_bytes()
assert digest(j/'lib/modules')=='ab25d50269f303a4d2f6718e610f80afd8d512916ce3fee1e654b28cd258305e'
binary=(w/'psvr2.bin').read_bytes()
runtime_object=w/'zgc10/embedded-jvm.o'
assert str(runtime_object) in (w/'psvr2.rsp').read_text()
assert digest(runtime_object)==(w/'zgc10/verified.sha256').read_text().strip()
assert '129-embedded-jvm.o' not in (w/'psvr2.rsp').read_text()
assert b"JAVA17 REPORT" in binary and b"mc120-java17-bootstrap.log" in binary
assert b'PPSA99874' not in binary and b'Forest\0' not in binary
for tag in [b'room.corners',b'submit.noPending',b'Hmd2.table',b'VrTracker2.table',b'output.firstStereo',b'mirror.disable',b'output.hybridTV',b'PPSA73642',b'/support',b'Share a working mod',b'menu.right.connected',b'init.thread.create',b'tracker.initialize',b'psvr2.log',b'PS VR2 Sense controls',b'WRIST HOTBAR',b'flat.sense',b'video.scanout',b'frame.sense',b'early.request',b'tracker.initialize.enter',b'menu.left.open',b'/psvr2.log',b'PSVR2 T160',b'feedback.thread',b'headset.test',b'trigger.buzz.left',b'trigger.test.left',b'headset.level',b'MCVR',b'vulkan.foveation.extensions',b'output.eye',b'submit.fps.x10',b'PS VR2 support']:
 assert tag in binary,tag
shutil.copyfile(w/'psvr2.bin',app/'eboot.bin')
classes={p.name:p.read_bytes() for p in (w/'classes').glob('*.class')}
assert all(n+'.class' in classes for n in ('ProsperoNeoForge','ProsperoNeoPins','ProsperoDownloads','ProsperoGraphics'))
assert b'NeoForge' in classes['ProsperoLauncher.class'] and b'neoforge.mods.toml' in classes['ProsperoWeb.class']
for name,data in classes.items():
 assert data[:8]==bytes.fromhex('cafebabe00000045')
 (j/'classes'/name).write_bytes(data)
subprocess.run(['python3','minigames/tools/validate.py',str(w/'games')],check=True)
games=json.loads((w/'games/minigames.json').read_text())
resources={name:(w/'games'/name).read_bytes() for name in ['minigames.json']+[g['id']+'.zip' for g in games]}
for game in games:
 for world in game['worlds']:
  pin=world.get('map',{})
  if pin.get('url','').startswith('bundled:'):
   name=world['id']+'-map.zip'
   data=(w/name).read_bytes()
   assert len(data)==pin['size'] and __import__('hashlib').sha256(data).hexdigest()==pin['hash']
   resources[name]=data
lava=resources['lava.zip']
with ZipFile(BytesIO(lava)) as pack:
 tiles=pack.read('data/mcvr_lava/function/tile.mcfunction').decode().splitlines()
 assert len(tiles)==32
 covered=set()
 for i in range(16):
  clean,fill=tiles[i*2:i*2+2]
  assert all(f'#tile internal matches {i} ' in line for line in (clean,fill))
  coords=fill.split(' run fill ')[1].split()
  assert coords[6:]==['lava'] and coords[1]==coords[4]=='~'
  x,z,X,Z=[int(coords[j][1:]) for j in (0,2,3,5)]
  assert clean.endswith(f'fill ~{x} ~ ~{z} ~{X} ~3 ~{Z} air replace #lavarising:illegal')
  cells={(a,b) for a in range(x,X+1) for b in range(z,Z+1)}
  assert 0<len(cells)<=1681 and covered.isdisjoint(cells)
  covered.update(cells)
 assert covered=={(a,b) for a in range(-80,81) for b in range(-80,81)}
 assert b'mcvr_lava:main' in pack.read('data/lavarising/function/system/riser/main.mcfunction')
infection=resources['infection.zip']
for payload,ns in [(lava,'lavarising'),(infection,'infection')]:
 with ZipFile(BytesIO(payload)) as datapack:
  folder='data/'+ns+'/function/'
  assert b'gamerule immediate_respawn true' in datapack.read(folder+'load.mcfunction')
  assert b'gamemode survival' in datapack.read(folder+'mcvr_wait.mcfunction')
  winners=[file for file in datapack.namelist() if file.startswith(folder+'system/win/') and '/go' in file]
  assert len(winners)==(4 if ns=='lavarising' else 2)
  assert all(b'#mcvr_return' in datapack.read(file) for file in winners)
for name,data in resources.items():(j/'classes'/name).write_bytes(data)
with ZipFile(base) as src,ZipFile(BytesIO(src.read('PPSA99874/assets/java25/client-probe.jar'))) as old,ZipFile(j/'client-probe.jar','w',ZIP_DEFLATED) as new:
 for name,data in resources.items():new.writestr(name,data)
 for item in old.infolist():
  if item.filename not in classes:new.writestr(item,identity if item.filename=='prosperocraft-build.properties' else old.read(item))
 for name,data in sorted(classes.items()):new.writestr(ZipInfo(name),data,ZIP_DEFLATED)
couch=j/'ports/couchcraft-mcvr.jar'
shutil.copyfile('mods/Couchcraft/build/libs/couchcraft-0.2.0+mcvr.44.jar',couch)
organizer=j/'ports/organiz-inventory.jar'
shutil.copyfile('mods/Organiz-Inventory/build/libs/organiz-inventory.jar',organizer)
with ZipFile(organizer) as inventory:
 assert not inventory.testzip() and json.loads(inventory.read('fabric.mod.json'))['id']=='organiz_inventory'
 assert 'dev/mcvr/organize/mixin/InventoryMixin.class' in inventory.namelist()
 assert json.loads(inventory.read('fabric.mod.json'))['entrypoints']['modmenu']==['dev.mcvr.organize.ModMenuIntegration']
 assert all('dev/mcvr/organize/'+name+'.class' in inventory.namelist() for name in ['SortSettings','OrganizerScreen','ModMenuIntegration'])
 assert not any(name.startswith('com/terraformersmc/') for name in inventory.namelist())
 assert 'PASS saved organizer settings' in (w/'couch-mods.log').read_text()
 assert not any(n.startswith('dev/couchcraft/') for n in inventory.namelist())
playit=j/'ports/mcvr-playit.jar'
shutil.copyfile('mods/MCVR-Playit/build/libs/mcvr-playit.jar',playit)
with ZipFile(playit) as lan:
 assert not lan.testzip() and json.loads(lan.read('fabric.mod.json'))['id']=='mcvr_playit'
 assert {'PLAYIT-LICENSE.txt','dev/mcvr/lan/mixin/LanMixin.class','gg/playit/PlayitAgent.class','dev/mcvr/lan/LanSession.class'} <= set(lan.namelist())
 assert 'PASS LAN port fallback and loopback' in (w/'couch-mods.log').read_text()
 for hook in ['LanPortMixin','ListenerAccess','WorldPortMixin']:
  assert 'dev/mcvr/lan/mixin/'+hook+'.class' in lan.namelist()
 assert 'dev/mcvr/lan/DiscordListing.class' in lan.namelist()
 assert lan.read('mcvr-discord-url.txt').strip().startswith(b'https://')
 assert 'PASS LAN lifecycle and mixin' in (w/'couch-mods.log').read_text()
# Test 116 captured a null world during field initialization, crashing on the first fireball.
bytecode=subprocess.check_output(['javap','-classpath',str(couch),'-c','-p','dev.couchcraft.context.BedWars'],text=True)
assert bytecode.index('Field level:Lnet/minecraft/server/level/ServerLevel;') < bytecode.index('BedUtilities."<init>"')
with ZipFile(couch) as jar:
 assert "PASS minigame host commands and mass kill guard" in (w/"couch-mods.log").read_text()
 assert "dev/couchcraft/mixin/MinigameCommandMixin.class" in jar.namelist()
 assert "PASS BedWars tool progression and colored death notices" in (w/"couch-mods.log").read_text()
 assert "PASS BedWars stack validation, mob limits and dragon bounds" in (w/"couch-mods.log").read_text()
 assert "PASS BedWars teams, build bounds, schedule, Airshow map and server mixins" in (w/"couch-mods.log").read_text()
 for name in ("BedWars","BedShop","BedUtilities"): assert "dev/couchcraft/context/"+name+".class" in jar.namelist()
 assert "PASS arena pearl border and normal impact checks" in (w/"couch-mods.log").read_text()
 assert "PASS SkyWars owner, AI, explosion, snowball and egg mixins" in (w/"couch-mods.log").read_text()
 assert "PASS strongest sword, blocks and spare bow in backpack" in (w/"couch-mods.log").read_text()
 assert 'gg/playit/PlayitAgent.class' not in jar.namelist()
 assert 'dev/couchcraft/context/SkyWarsMenu.class' in jar.namelist()
 for entry in ['data/skywars/kits.json','previews/stonehenge.png','previews/vahido.png']:
  prefix='mcvr-minigames' if entry.startswith('data') else 'assets/couchcraft/textures/minigames'
  assert jar.read(f'{prefix}/skywars/{entry}')==Path('minigames/skywars',entry).read_bytes()
 screen=jar.read('dev/couchcraft/gui/MinigamesScreen.class')
 assert b'Save worlds' in screen and b'saveMinigames' in screen
 assert b'textures/minigames/' in jar.read('dev/couchcraft/gui/MinigamesScreen$GameRow.class')
 for game in [g['id'] for g in games]:
  icon=Path('minigames',game,'pack.png')
  if icon.exists():assert jar.read('assets/couchcraft/textures/minigames/'+game+'/pack.png')==icon.read_bytes()
 assert b'deleteLevel' in jar.read('dev/couchcraft/context/MatchReturn.class')
 assert 'dev/couchcraft/context/JoinDelay.class' in jar.namelist()
 assert 'PASS local join delay' in (w/'couch-mods.log').read_text()
 assert 'PASS victory return' in (w/'couch-mods.log').read_text()
 assert 'PASS flooded arena model' in (w/'couch-mods.log').read_text()
 for hook in ('LavaLevelMixin','LavaContactMixin'):
  assert hook in json.loads(jar.read('couchcraft.mixins.json'))['client']
  assert 'dev/couchcraft/mixin/'+hook+'.class' in jar.namelist()
 assert b'waterTicksSkipped' in jar.read('dev/couchcraft/context/LavaFront.class')
 assert 'MinigamesTitleMixin' in json.loads(jar.read('couchcraft.mixins.json'))['client']
 assert b'createCouchGame' in jar.read('dev/couchcraft/gui/MinigamesScreen.class')
 assert 'PASS Minigames title mixin' in (w/'couch-mods.log').read_text()
 assert 'WorldBorderRendererMixin' in json.loads(jar.read('couchcraft.mixins.json'))['client']
 assert b'shareForcefield' in jar.read('dev/couchcraft/mixin/WorldBorderRendererMixin.class')
 assert b'trigger setup set ' in jar.read('dev/couchcraft/input/PadController$Match.class')
 assert 'PauseScreenMixin' in json.loads(jar.read('couchcraft.mixins.json'))['client']
 ids=json.loads(jar.read('mcvr-minigames/catalog.json'))
 assert ids==json.loads(Path('minigames/catalog.json').read_text())
 for game_id in ids:
  definition=json.loads(jar.read(f'mcvr-minigames/{game_id}/game.json'))
  assert definition==json.loads(Path(f'minigames/{game_id}/game.json').read_text())
  assert definition['trigger']>0 and game_id+'.zip' in resources
 assert 'dev/couchcraft/input/LavaCountdown.class' in jar.namelist()
 assert json.loads(jar.read('fabric.mod.json'))['id']=='couchcraft'
 assert 'sodium' not in json.loads(jar.read('fabric.mod.json'))['breaks']
 for hook in ('VoiceListenerMixin','VoiceHudMixin','VoiceKeyMixin','VoiceTalkMixin','VoiceInputMixin','VoiceMonitorMixin','VoiceSendMixin','VoicePlaybackMixin','VoiceManagerMixin'):
  assert hook.encode() in jar.read('couchcraft.mixins.json')
  assert 'dev/couchcraft/mixin/'+hook+'.class' in jar.namelist()
 assert b'VoiceChannelMixin' in jar.read('couchcraft.mixins.json')
 assert b'VitrailRegistryMixin' in jar.read('couchcraft.mixins.json')
 assert b'shaderRegistryStamp' in jar.read('dev/couchcraft/mixin/VitrailRegistryMixin.class')
 assert not any(n.startswith('dev/vitrail/') for n in jar.namelist())
 assert b'playerFrame' in jar.read('dev/couchcraft/mixin/VitrailViewMixin.class')
 assert b'Compositor' in jar.read('dev/couchcraft/context/Hybrid.class')
 assert b'hybrid deferred guest screen' in jar.read('dev/couchcraft/mixin/MinecraftMixin.class')
 assert b'HybridTV' in jar.read('dev/couchcraft/context/Hybrid.class')
 controller=jar.read('dev/couchcraft/input/PadController.class')
 assert b'SDL_WarpMouseInWindow' not in controller and b'onMove' in controller
 assert jar.read('OfflineSkins-MIT.txt')==Path('notices/OfflineSkins-MIT.txt').read_bytes()
 assert b'cachedImages/skins' in jar.read('dev/couchcraft/skin/CouchSkins.class')
 assert b'openChatScreen' in controller and b'focusHotbar' in controller
 assert b'SUCCESSFULLY_LOADED' in jar.read('dev/couchcraft/net/GuestPacks.class')
 assert b'finishCouchUser' in jar.read('dev/couchcraft/net/OnlineGuest.class')
 assert b'touchpadMouse' in controller and b'toggleCrouch' in controller
 assert b'checkpoint' in jar.read('dev/couchcraft/input/ConsolePads.class')
 assert b'positionPackets=' in jar.read('dev/couchcraft/context/PlayerContext.class')
 assert b'mcvr.online.guest.' in jar.read('dev/couchcraft/net/OnlineGuest.class')
 assert b'putIfAbsent' in jar.read('dev/couchcraft/context/Couch$JoinQueue.class')
 assert b'takeCouchUser' in jar.read('dev/couchcraft/net/OnlineGuest.class')
 assert {'OnlineMinecraftMixin','ClientHandshakePacketListenerImplMixin','PlayerInfoMixin','access.SkinInvoker'} <= set(json.loads(jar.read('couchcraft.mixins.json'))['client'])
 assert b'mcvr.guest.java.' in jar.read('dev/couchcraft/gui/ProfileSelectScreen.class')
 assert b'SearchKeyboard' in controller
 assert b'CreativeState' in jar.read('dev/couchcraft/context/PlayerContext.class')
 assert not any('CreativeSmoke' in n for n in jar.namelist())
 assert b'ps5-slot:' in jar.read('dev/couchcraft/input/Gamepad.class')
 assert jar.read('LICENSE')==Path('notices/Couchcraft-MIT.txt').read_bytes()
mod=j/'ports/vivecraft-psvr2.jar'
shutil.copyfile(next(Path('mods/Vivecraft-PSVR2/build/libs').glob('*fabric.jar')),mod)
art={'icon0.png':w/'icon0.png','pic0.dds':w/'mcvr.dds','pic1.dds':w/'mcvr.dds'}
for name,path in art.items(): shutil.copyfile(path,app/'sce_sys'/name)
param=app/'sce_sys/param.json'
metadata=json.loads(ZipFile(base).read('PPSA99874/sce_sys/param.json'))
metadata.update(attribute=0x62000000, attribute3=0x4080c40,titleId=title,conceptId=title[4:],contentId="IV9999-"+title+"_00-MCVRPSVR20000001",contentVersion=version)
metadata['localizedParameters']['en-US']['titleName']='MCVR'
param.write_text(json.dumps(metadata,indent=2)+'\n')
# Preserve relative links in the packaged credits.
credits=['CREDITS.md','mods/MCVR-Playit/src/main/resources/PLAYIT-LICENSE.txt','NOTICE','LICENSE','sources.json','src/ProsperoCraft/NOTICE','src/ProsperoCraft/LICENSE','src/Ghost-VR/LICENSE','src/Ghost-VR/THIRD_PARTY_NOTICES.md','mods/Vivecraft-PSVR2/LICENSE.md']
credits.extend(str(p) for p in Path('notices').iterdir() if p.is_file() and not p.name.startswith('.'))
for path in credits:
 dst=app/'licenses/MCVR'/path
 dst.parent.mkdir(parents=True,exist_ok=True)
 shutil.copyfile(path,dst)
shutil.copytree('Ghost-VR/LICENSES',app/'licenses/MCVR/src/Ghost-VR/LICENSES',dirs_exist_ok=True)
shutil.copyfile('ProsperoCraft/NOTICE',app/'licenses/ProsperoCraft-NOTICE.txt')
for path,name in [('Ghost-VR/LICENSE','Ghost-VR-LICENSE.txt'),('Ghost-VR/THIRD_PARTY_NOTICES.md','Ghost-VR-NOTICES.md'),('mods/Vivecraft-PSVR2/LICENSE.md','Vivecraft-LICENSE.md')]:
 shutil.copyfile(path,app/'licenses'/name)
(app/'licenses/PSVR2-TEST.txt').write_text("""MCVR PS VR2 Test 160. Includes Test 121 firmware support and MCVR-managed Horizon profiles. No upstream endorsement.
ProsperoCraft 01.000.341 modified with a VR startup bridge and optional Fabric mod selection.
MCVR uses PPSA73642 and separate library storage. Reports and mod suggestions are optional.
PS VR2 output uses Ghost-VR PS5XR and core/gvr_stats.c, modified from revision 676174a94f62cd0e0cc505efd60c35e051ded1d6
https://theghostonline.dev/theghostonline/Ghost-VR
PS5XR firmware compatibility data and Sense trigger update from Ghost-VR v1.4.16
https://github.com/theghostonline1/Ghost-VR/tree/bdd4ad72f401cf66a91cc182a4fba7f9e3a301e9
PS5XR play area, frame repeat and haptic status from Ghost-VR v1.5.7
https://github.com/theghostonline1/Ghost-VR/tree/c8ca405ab1ca5f731c47f9add746ece0c7caeb52
Modified Vivecraft 1.3.19 for Minecraft 26.3 includes PS VR2 Sense tracking and the Fabric PSVR2 profile.
https://github.com/Vivecraft/VivecraftMod
LSFG stereo frame generation adapted from Swordpdf/PS5SX2 6ca7271e90ae0b7907d602fdd2543ba1796edfb6.
Copyright 2026 swordpdf and Eden Emulator Project, 2025 lsfg-vk. GPL-3.0-or-later.
https://github.com/Swordpdf/PS5SX2
No Lossless Scaling shaders or DLL are included.
Java 17 workers modified for MCVR storage and the embedded OpenAL PS5 backend.
All bundled upstream validation records apply only to their original inputs.
""")
forward=app/'assets/mcvr-home'
forward.mkdir(exist_ok=True)
# Standalone creation is paused. Retain the file list for removing existing apps.
# Reuse the exact launcher icon set and include shell-sized copies.
import base64,re
tiles=j/'home-icons'
tiles.mkdir(exist_ok=True)
images=re.findall(r'"(iVBOR[^"]+)"',Path('ProsperoCraft/client/launcher/java/ProsperoWebIcons.java').read_text())
assert len(images)==32
for idx,encoded in enumerate(images):
 subprocess.run(['magick','png:-','-filter','point','-resize','432x432','-gravity','center','-background','#06162f','-extent','512x512','-alpha','remove','-strip','PNG24:'+str(tiles/f'{idx}.png')],input=base64.b64decode(encoded),check=True)
shutil.copyfile(app/'sce_sys/icon0.png',tiles/'32.png')
runtime={}
for entry in sorted(app.rglob('*')):
 rel=entry.relative_to(app).as_posix()
 if not entry.is_file() or rel.startswith(('assets/mcvr-home/','lossless/')) or entry.suffix.lower()=='.dll' or rel in ('sce_sys/param.json','sce_sys/icon0.png'): continue
 assert not entry.is_symlink()
 runtime[rel]=digest(entry)
(forward/'runtime.json').write_text(json.dumps(runtime))
with ZipFile(candidate,'x',ZIP_DEFLATED) as z:
 for file in sorted(app.rglob('*')):
  # User-provided Lossless Scaling files must never enter an install archive.
  if forward in file.parents and file.name!='runtime.json': continue
  if file.relative_to(app).parts[0].lower() == 'lossless' or file.suffix.lower()=='.dll':
   continue
  if file.is_file():
   info=ZipInfo(file.relative_to(app.parent).as_posix())
   info.external_attr=0o100777<<16
   z.writestr(info,file.read_bytes(),ZIP_DEFLATED)
with ZipFile(candidate) as z,ZipFile(base) as original:
 assert not z.testzip()
 assert title+'/assets/mcvr-home/eboot.bin' not in z.namelist()
 installed=json.loads(z.read('PPSA73642/sce_sys/param.json'))
 expected=json.loads(original.read('PPSA99874/sce_sys/param.json'))
 expected['localizedParameters']['en-US']['titleName']='MCVR'
 expected.update(attribute=0x62000000, attribute3=0x4080c40,titleId=title,conceptId=title[4:],contentId="IV9999-"+title+"_00-MCVRPSVR20000001",contentVersion=version)
 assert installed==expected
 assert b'-Xmx4096m' not in binary and b'-Dmcvr.heap=4' not in binary
 for gb in (9,11,12):
  assert f'-Xmx{gb*1024}m'.encode() not in binary and f'-Dmcvr.heap={gb}'.encode() not in binary
 with ZipFile(BytesIO(z.read(title+'/assets/java25/ports/lwjgl-3.4.3-ps5-platform.jar'))) as platform:
  assert platform.read('org/lwjgl/system/Configuration.class').startswith(bytes.fromhex('cafebabe'))
 for gb in (3,5,6,7,8,10):
  assert f'-Xmx{gb*1024}m'.encode() in binary and f'-Dmcvr.heap={gb}'.encode() in binary
  assert f'-XX:SoftMaxHeapSize={2304 if gb==3 else 8192 if gb==10 else (gb-1)*1024}m'.encode() in binary
 for flag in (b'mcvr-heap.boot',b'heap.max.mib'):
  assert flag in binary,flag
 assert not any(n.lower().endswith('.dll') for n in z.namelist())
 assert b'lsfg.bytes' in binary and b'lsfg.midpoint.eyes' in binary and b'lsfg.modules' in binary
 assert b'Stereo test' not in binary and b'Test 50% flow' not in classes['ProsperoLauncher.class']
 assert b'lsfg.pace.vblank' in binary and b'lsfg.pace.sleep.us' in binary
 assert b'lsfg.live.pitch' in binary and b'lsfg.live.height' in binary
 assert b'Lossless.dll' in classes['ProsperoLauncher.class'] and b'Lossless Scaling' in binary
 assert b'GB (experimental)' in classes['ProsperoHeap.class']
 assert b'Default  8 GB (tested on PS5 Pro)' in classes['ProsperoHeap.class']
 assert b'High  6 GB (tested on PS5)' in classes['ProsperoHeap.class']
 assert b'frame.%s' in binary and b'queueSubmit.us' in binary
 for name,path in art.items(): assert z.read('PPSA73642/sce_sys/'+name)==path.read_bytes()
 assert b'MCVR' in classes['ProsperoWebPage.class'] and b'MCVR' in classes['ProsperoTheme.class']
 assert b'gaze.valid.percent' not in binary
 assert z.read('PPSA73642/assets/java25/ports/organiz-inventory.jar')==organizer.read_bytes()
 assert z.read('PPSA73642/assets/java25/ports/mcvr-playit.jar')==playit.read_bytes()
 assert z.read('PPSA73642/assets/java25/ports/couchcraft-mcvr.jar')==couch.read_bytes()
 assert not any('/licenses/Quest-' in n for n in z.namelist())
 assert len(z.namelist())==len(set(z.namelist()))
 assert all(n.startswith('PPSA73642/') and '..' not in Path(n).parts for n in z.namelist())
 names={n.replace('PPSA99874/',title+'/',1):n for n in original.namelist()}
 assert set(names)<=set(z.namelist())
 assert z.read(title+"/assets/java17/classes/HelloLts.class")==entry17
 assert z.read(title+"/assets/java17/extra/mixin-logging.jar")==shim17
 assert z.read(title+"/assets/java17/extra/mcvr-java17-compat.jar")==compat17
 assert b"Fabric17Loader" not in entry17 and title+"/assets/java17/classes/Fabric17Loader.class" not in z.namelist()
 for worker in ("java17-331.bin","java17-332.bin"):
  group=worker[7:10]
  assert (w/"worker339"/f"control{group}.bin").read_bytes()==original.read("PPSA99874/"+worker)
  image=z.read(title+"/"+worker)
  for gb in (3,5,6,7,8,10):
   assert f'-Xmx{gb*1024}m'.encode() in image
  assert b'--mcvr-heap' in image and b'Java 17 direct heap reserved' in image
  assert b'-Xmx2048m' not in image
  assert image==(w/"worker339"/f"mcvr{group}.bin").read_bytes()
  assert all(token in image for token in (b"OpenAL PS5 ready",b"/data/MCVR/library/instances/",b"/download0/MCVR/cache/"))
  assert ("/app0/"+worker).encode() in binary
 changed=[n for n in names if z.read(n)!=original.read(names[n])]
 added=sorted(set(z.namelist())-set(names))
 assert all(n.startswith('PPSA73642/assets/java25/classes/') or n in {'PPSA73642/sce_sys/'+a for a in art} or n in ['PPSA73642/assets/java17/classes/HelloLts.class','PPSA73642/java17-331.bin','PPSA73642/java17-332.bin','PPSA73642/eboot.bin','PPSA73642/sce_sys/param.json','PPSA73642/assets/java25/client-probe.jar'] for n in changed)
 assert z.read(title+'/assets/java25/ports/NeoBindings.class')==(w/'neo-plugin/mcvr/NeoBindings.class').read_bytes()
 assert b'/app0/assets/java25/ports/jdk.dynalink.jar' in binary
 assert z.read(title+'/assets/java25/ports/jdk.dynalink.jar')==dynalink.read_bytes()
 with ZipFile(horizon) as rust:
  for name,dest in horizonFiles.items():
   assert z.getinfo(title+'/'+dest).CRC==rust.getinfo('PPSA99364/'+name).CRC
 assert z.read(title+"/horizon.bin")==native.read_bytes()
 assert b'/app0/horizon.bin' in binary and b'VR on firmware 14.xx' in binary
 assert z.read('PPSA73642/eboot.bin')==(w/'psvr2.bin').read_bytes()
 with ZipFile(BytesIO(z.read('PPSA73642/assets/java25/client-probe.jar'))) as probe:
  assert not probe.testzip()
  assert 'ProsperoTile.class' in probe.namelist() and b'--mcvr-instance' in binary
  for idx in range(33):
   assert z.read(f'{title}/assets/java25/home-icons/{idx}.png')[16:24]==bytes.fromhex('0000020000000200')
  assert b'Hybrid TV routing must precede VR output' in probe.read('ClientStartup25.class')
  for state in (b'Currently Active', b'Currently Off'):
   assert b'Send to Discord  /  ' + state in probe.read('ProsperoLauncher.class')
  assert b'Link playit.gg' in probe.read('ProsperoLauncher.class')
  assert b'TRIANGLE  playit.gg' not in probe.read('ProsperoLauncher.class')
  assert b'.playit-account' in probe.read('ProsperoLibrary.class')
  assert b'Restore both mods' in probe.read('ProsperoLauncher.class') and b'createCouchGame' in probe.read('ProsperoLauncher.class')
  assert b'Server [BETA]' not in binary and b'srv-action' not in probe.read('ProsperoWebPage.class')
  assert b'change-icon' in probe.read('ProsperoWebPage.class') and b'mcvr-icon.png' in probe.read('ProsperoLibrary.class')
  assert b'Guest accounts' in binary and b'Guest accounts' in probe.read('ProsperoLauncher.class')
  assert b'finishCouchUser' in probe.read('ProsperoLauncher.class')
  assert b'publishSeats' in probe.read('ProsperoLauncher.class') and b'mcvr.online.guest.' in probe.read('ProsperoLauncher.class')
  assert b'takeCouchUser' in probe.read('ProsperoLauncher.class')
  assert b'mcvr.guest.java.' in probe.read('ProsperoGuestAccounts.class')
  assert b'couch-accounts-' in probe.read('ProsperoAccountStore.class')
  assert 'GuestAccountTest.class' not in probe.namelist()
  assert b'Checking releases' in probe.read('ProsperoModrinth$VRSearch.class')
  assert b'https://discord.gg/3QaDcshhmY' in probe.read('ProsperoLauncher$Welcome.class')
  assert all(t in binary for t in (b'Three ways to play',b'Split screen',b'Hybrid',b'Help test on Discord',b'Experimental. May not work.',b'Fabric MCVR loader',b'Host worlds in one click with playit.gg',b'Up to 4 players online',b'Built-in minigames'))
  assert b'Apply VR preset' in probe.read('ProsperoLauncher.class') and b'Approved' in binary
  assert b'Vitrail needs Sodium 0.9.2' in probe.read('ProsperoDependencies.class')
  assert b'pickVersion' in probe.read('ProsperoLauncher.class') and b'releases' in probe.read('ProsperoModrinth.class')
  assert b'openModTab' in probe.read('ProsperoLauncher.class') and b'modDetails' in probe.read('ProsperoLauncher.class')
  assert 'ProsperoModpack.class' in probe.namelist()
  assert 'ProsperoWorlds.class' in probe.namelist()
  assert b'Apply shader preset' in probe.read('ProsperoLauncher.class')
  assert all(token in probe.read('ProsperoModrinth.class') for token in (b'FerriteCore',b'Mod Menu',b'Placeholder API',b'eXts2L7r',b'uXXizFIs',b'mOgUt4GM'))
  for key in (b'wlxCP3za',b'bAZQdGpg',b'fs5l9Q1U',b'T5V2fmpY',b'Q3nKuPKJ'):
   assert key in probe.read('ProsperoModrinth.class')
  assert b'Java memory (restart required)' in probe.read('ProsperoLauncher.class')
  assert b'Default  8 GB' in probe.read('ProsperoHeap.class') and b'Compact  3 GB' in probe.read('ProsperoHeap.class')
  assert b'mcvr-heap.cfg' in probe.read('ProsperoHeap.class')
  for path in credits: assert z.read(title+'/licenses/MCVR/'+path)==Path(path).read_bytes()
  for name,token in [('ProsperoLauncher',b'SKIPPED_PSVR2'),('ProsperoLibrary$Instance',b'Fabric MCVR'),('ProsperoLibrary',b'MCVR'),('ProsperoWeb',b'ProsperoWebPage')]:
   data=probe.read(name+'.class')
   assert token in data and data==z.read(title+'/assets/java25/classes/'+name+'.class')
  assert probe.read('prosperocraft-build.properties')==identity==z.read(title+'/assets/java25/classes/prosperocraft-build.properties')
  assert b'/data/MCVR' in classes['ProsperoStorageRoot.class'] and b'/data/ProsperoCraft' not in classes['ProsperoStorageRoot.class']
  assert b':8765/support' in classes['ProsperoWebPage.class']
  for name,data in classes.items(): assert probe.read(name)==data==z.read('PPSA73642/assets/java25/classes/'+name)
  assert b'(I[FLjava/nio/ByteBuffer;Ljava/nio/ByteBuffer;Ljava/nio/ByteBuffer;)I' in probe.read('ClientStartup25.class')
 with ZipFile(BytesIO(z.read('PPSA73642/assets/java25/ports/vivecraft-psvr2.jar'))) as vr:
  assert not vr.testzip()
  assert b'maxMemory' in vr.read('org/vivecraft/client_vr/provider/psvr2/FrameStats.class')
  def check_vr_resources(jar):
   for entry in jar.namelist():
    name=entry.lower()
    if name.endswith(('.dll','.dylib','.so','.exe')) or name.startswith(('natives/katvr/','natives/infinadeck/')):
     raise ValueError("Unexpected desktop Vivecraft resource "+entry)
    if name.endswith('.jar'):
     with ZipFile(BytesIO(jar.read(entry))) as nested:
      check_vr_resources(nested)
  check_vr_resources(vr)
  for dep in json.loads(vr.read('fabric.mod.json')).get('jars',[]): assert dep['file'] in vr.namelist()
  assert json.loads(vr.read('fabric.mod.json'))['id']=='vivecraft'
  assert b'prosperocraft.psvr2' in vr.read('org/vivecraft/client_vr/settings/VRSettings.class')
  assert b'ClientStartup25' in vr.read('org/vivecraft/client_vr/provider/psvr2/PSVR2.class')
  pause=vr.read('org/vivecraft/mixin/client_vr/gui/screens/PauseScreenVRMixin.class')
  assert b'vivecraft.gui.screenshot' not in pause and b'vivecraft.gui.calibrateheight' in pause
  assert b'MCVR inventory drag interval' in vr.read('org/vivecraft/client_vr/gameplay/screenhandlers/GuiHandler.class')
  provider=vr.read('org/vivecraft/client_vr/provider/psvr2/PSVR2.class')
  assert b'prosperocraft.psvr2' in vr.read('org/vivecraft/mixin/client/ResourceLoadStateTrackerMixin.class')
  assert b'HybridTV' in vr.read('org/vivecraft/mixin/client_vr/MinecraftVRMixin.class')
  assert b'mcvr.hybrid' in vr.read('org/vivecraft/client_vr/provider/psvr2/HybridTV.class')
  assert b'SenseCursor' in vr.read('org/vivecraft/mixin/client_vr/MinecraftVRMixin.class')
  assert b'PS5_TEMPORARY_CONTROLS' in vr.read('org/vivecraft/client_vr/provider/psvr2/SenseCursor.class')
  feedback=vr.read('org/vivecraft/client/gui/settings/GuiPSFeedback.class')
  effects=vr.read('org/vivecraft/client_vr/provider/psvr2/SenseEffects.class')
  labels=json.loads(vr.read('assets/vivecraft/lang/en_us.json'))
  assert b'BiteCue' in effects
  assert b'fishing' in vr.read('org/vivecraft/mixin/client_vr/world/FishingHookVRMixin.class')
  assert b'testFeedback' in feedback and b'cancelFeedbackTest' in feedback
  assert 'L2' in labels['vivecraft.options.psleft']
  assert b'psGaze' not in effects and b'PSVR_GAZE' not in vr.read('org/vivecraft/client_vr/settings/VRSettings.class')
  assert not any('%' in value for key,value in labels.items() if key.startswith('vivecraft.options.PSVR_'))
  for key in 'HIT BLAST BOW CROSSBOW MINING FISH HEART THUNDER WATER'.split():
   assert ('PSVR_'+key).encode() in feedback and ('ps'+key.title()).encode() in effects
   assert labels['vivecraft.options.PSVR_'+key+'.tooltip']
  assert b'PSVR_EYE' in vr.read('org/vivecraft/client/gui/settings/GuiPSVRSettings.class')
  for name in ['client_vr/settings/VRSettings','client/gui/settings/GuiMainVRSettings','client_vr/provider/psvr2/PSVR2']:
   assert b'standingOnly' in vr.read('org/vivecraft/'+name+'.class')
  for token in [b'psEye',b'psDeadzone',b'psSwapInventory',b'headset VR mode',b'VR worker unavailable',b'Hmd2 initialize',b'headset open',b'eye buffer registration',b'updateHands',b'controllerPose',b'keyFreeMoveStrafe',b'keyVRInteract',b'keyRotateAxis',b'KEY_LEFT_CLICK',b'triggerHapticPulse',b'feedback']:
   assert token in provider,token
  assert b'blocked' in vr.read('org/vivecraft/client_vr/provider/psvr2/SenseHand.class')
  assert b'provider/psvr2/PSVR2' in vr.read('org/vivecraft/client_vr/provider/openvr_lwjgl/VRInputAction.class')
  mixin=vr.read('org/vivecraft/mixin/client_vr/MinecraftVRMixin.class')
  for hook in (b'acquireNextTexture()V', b'present()V', b'limitDisplayFPS(I)V', b'recordPresent', b'skipTV'):
   assert hook in mixin,hook
  assert b'recordShaderGui' in provider and b'frame.ui.lateEyes' in binary
  assert b'activeRate' in provider and b'tvSkipped' in binary
  assert labels['vivecraft.options.eyeprofile.full']=='2000 × 2040'
  assert b'FULL' in vr.read('org/vivecraft/client_vr/settings/VRSettings$EyeProfile.class')
  assert b'output.eye.height' in binary and b'output.row.pixels' in binary and b'output.frame' in binary
  assert labels['vivecraft.options.PSVR_NEXT90']=='Native 90 Hz'
  assert '90 Hz' in labels['vivecraft.options.screen.psvr.90']
  assert '120 Hz' in labels['vivecraft.options.screen.psvr.120']
  for opt in ('PSVR_FRAMEGEN','PSVR_FPS','PSVR_TRY120','PSVR_NEXT90','PSVR_GPU','PSVR_SLOW_TV'):
   assert opt.encode() in vr.read('org/vivecraft/client/gui/settings/GuiPSDisplay.class')
   assert labels['vivecraft.options.'+opt+'.tooltip']
  assert b'writeTimestamp' in vr.read('org/vivecraft/client_vr/provider/psvr2/GpuTimings.class')
  assert b'startGpuTiming' in vr.read('org/vivecraft/mixin/client_vr/MinecraftVRMixin.class')
  assert all(s in binary for s in (b'output.render.hz',b'video.vblank.hz.x10',b'gpu.stereo.p95.us'))
  assert b'PSVR_BATCH' in vr.read('org/vivecraft/client/gui/settings/GuiPSVRSettings.class')
  assert labels['vivecraft.options.PSVR_BATCH']=='Batch eye copies'
  assert b'recordMirror' in vr.read('org/vivecraft/mixin/client_vr/MinecraftVRMixin.class')
  assert b'FrameStats' in provider and b'psBatch' in vr.read('org/vivecraft/client_vr/provider/psvr2/PSVR2$1.class')
  assert b'vkCmdCopyImageToBuffer' in vr.read('org/vivecraft/client_vr/provider/psvr2/StereoBuffers.class')
 record={'build':'MCVR PS VR2 Test 160','attribute3':installed['attribute3'],'console':'UNTESTED','horizon_sha256':digest(native),'titleId':metadata['titleId'],'baseVersion':'01.000.341','contentVersion':version,'base_zip_sha256':digest(base),'base_eboot_reproduced':True,'intermediate_symbols_match':digest(w/'baseline.pie')==json.loads(Path('inputs/341/client341-build-validation.json').read_text())['symbols_sha256'],'zip_sha256':digest(candidate),'zip_bytes':candidate.stat().st_size,'eboot_sha256':digest(app/'eboot.bin'),'mod_sha256':digest(mod),'runtime_image_sha256':digest(j/'lib/modules'),'files':len(z.namelist()),'changed':changed,'added':added}
 # Promote root metadata from the tested ZIP separately after hardware approval.
 (out/'validation.json').write_text(json.dumps(record,indent=2)+'\n')
 (out/'SHA256SUMS').write_text(record['zip_sha256']+'  PPSA73642.zip\n')
 print(record)
