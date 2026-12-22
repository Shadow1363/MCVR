import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

public class WorldTest {
 static void fixture(Path p,String name)throws IOException{
  try(var d=new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(p)))){
   d.writeByte(10);d.writeUTF("");d.writeByte(10);d.writeUTF("Data");
   d.writeByte(9);d.writeUTF("mod");d.writeByte(10);d.writeInt(1);
   d.writeByte(8);d.writeUTF("LevelName");d.writeUTF("Nested");d.writeByte(0);
   d.writeByte(8);d.writeUTF("LevelName");d.writeUTF(name);
   d.writeByte(3);d.writeUTF("GameType");d.writeInt(1);
   d.writeByte(10);d.writeUTF("Version");d.writeByte(8);d.writeUTF("Name");d.writeUTF("26.3");
   d.writeByte(0);d.writeByte(0);d.writeByte(0);
  }
 }
 static void console(Path root,Path sample)throws Exception{
  var lib=new ProsperoLibrary(root);
  var instance=lib.add("Test","26.3",32,"fabric",false,true);
  var game=lib.game(instance);
  var manager=new ProsperoWorlds(game);
  var app=new ProsperoLauncher(null,root,url->{
   if(url.equals("https://cdn.modrinth.com/test.zip"))return Files.newInputStream(sample);
   String json;
   if(url.contains("/search?"))json="""
    {"total_hits":1,"hits":[{"title":"Demo","project_id":"demo","description":"Example","downloads":17}]}
    """;
   else if(url.contains("/project/demo/version?"))json="""
    [{"id":"v1","project_id":"demo","game_versions":["26.3"],"loaders":["datapack"],"version_type":"release","dependencies":[],
     "files":[{"primary":true,"filename":"Demo.zip","url":"https://cdn.modrinth.com/test.zip","size":%d,"hashes":{"sha512":"%s"}}]}]
    """.formatted(Files.size(sample),ProsperoDownloads.hash(sample,"SHA-512"));
   else throw new IOException(url);
   return new ByteArrayInputStream(json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
  });
  ApprovedMenuTest.set(app,"page",5);ApprovedMenuTest.set(app,"row",9);ApprovedMenuTest.set(app,"detail",instance);
  app.tick(0x4000);ApprovedMenuTest.waitIdle(app);
  assert app.tick(0x8000)[82].equals("GAMES");
  assert app.tick(0)[96].length()==6144&&app.tick(0)[97].length()==6144;
  assert app.tick(0x8000)[91].endsWith("OFF");
  app.tick(0x2000);assert app.tick(0x8000)[91].endsWith("OFF");
  assert app.tick(0x8000)[91].endsWith("ON");
  app.tick(0x40);assert app.tick(0x4000)[90].equals("CONFIRM");
  app.tick(0x2000);assert manager.list().isEmpty();
  app.tick(0x4000);app.tick(0x4000);
  var f=ApprovedMenuTest.waitIdle(app);
  assert f[32].equals("Infection"):Arrays.toString(f);
  assert new ProsperoWorlds.Metadata(manager.list().getFirst().path()).enabled.contains("file/infection.zip");
  app.tick(8);f=ApprovedMenuTest.waitIdle(app);
  assert f[82].equals("BROWSE")&&f[32].equals("Demo"):Arrays.toString(f);
  assert app.tick(0x1000)[106].equals("Search data packs");
  ApprovedMenuTest.set(app,"keyboard","test");app.tick(0x8000);f=ApprovedMenuTest.waitIdle(app);
  assert f[92].contains("test"):Arrays.toString(f);
  app.tick(0x4000);app.tick(0x4000);f=ApprovedMenuTest.waitIdle(app);
  assert f[82].equals("INSTALLED")&&f[93].equals("2"):Arrays.toString(f);
  assert manager.list().getFirst().backups().size()==1;
  app.tick(0x4000);app.tick(0x4000);f=ApprovedMenuTest.waitIdle(app);
  assert f[88].equals("Enable pack")&&manager.list().getFirst().backups().size()==2;
  Path dir=Files.createDirectories(game.resolve("saves/template")),archive=root.resolve("map.zip");
  fixture(dir.resolve("level.dat"),"Arena");Files.writeString(dir.resolve("marker"),"arena");
  manager.exportZip(manager.list().stream().filter(e->e.path().equals(dir)).findFirst().orElseThrow(),archive,()->false);
  var packs=new ProsperoPacks(game,"26.3",()->false,new ProsperoDownloads(url->Files.newInputStream(archive)));
  for(boolean valid:new boolean[]{false,true}){
   var pin=new ProsperoDownloads.Pin("https://cdn.modrinth.com/world.zip","SHA-256",valid?ProsperoDownloads.hash(archive,"SHA-256"):"0".repeat(64),Files.size(archive));
   try{
    packs.create(new ProsperoPacks.Preset("lava","Match","26.3","/lava.zip","",pin),null);
    assert valid;
   }catch(IOException e){if(valid)throw e;}
   assert manager.list().size()==(valid?3:2);
  }
  var copy=manager.list().stream().filter(e->e.name().equals("Match")).findFirst().orElseThrow();
  assert Files.readString(copy.path().resolve("marker")).equals("arena")&&packs.list(copy).getFirst().enabled();
  assert new ProsperoWorlds.Metadata(dir).name.equals("Arena");
  System.out.println("PASS console presets, search, install, toggle, backups, verified download and checksum rollback");
 }
 static void modes(Path root)throws Exception{
  var app=new ProsperoLauncher(null,root,null);
  var field=ProsperoLauncher.class.getDeclaredField("library");
  field.setAccessible(true);
  var library=(ProsperoLibrary)field.get(app);
  var couch=library.add("Shared","26.3",32,"fabric",false,true);
  ApprovedMenuTest.set(app,"current",app);
  try{
   ApprovedMenuTest.set(app,"detail",couch);
   ApprovedMenuTest.set(app,"page",4);
   ApprovedMenuTest.set(app,"top",false);
   assert app.tick(0)[82].startsWith("TV ");
   Path saves=library.game(couch).resolve("saves");
   String lava=ProsperoLauncher.createCouchGame("lava");
   assert Files.exists(saves.resolve(lava).resolve("datapacks/lava.zip"));
   assert app.tick(0x8000)[82].startsWith("Auto")&&couch.hybrid;
   assert new ProsperoLibrary(root).instances().getFirst().hybrid;
   ProsperoLauncher.saveMinigames(false);
   assert !new ProsperoLibrary(root).keepMatches();
   String infection=ProsperoLauncher.createCouchGame("infection");
   ProsperoLauncher.saveMinigames(true);
   assert new ProsperoLibrary(root).keepMatches();
   assert !Files.exists(saves.resolve(lava).resolve(".mcvr-round"));
   assert Files.mismatch(saves.resolve(infection).resolve(".mcvr-round"),library.game(couch).resolve(".temporary-"+infection))==-1;
   assert Files.exists(saves.resolve(infection).resolve("datapacks/infection.zip"));
   assert app.tick(0x8000)[82].startsWith("Auto")&&couch.hybrid;
   assert app.tick(0)[71].equals("COUCH");
   assert couch.hasOrganizer()&&couch.organizer==0;
   for(int state:new int[]{1,2,0}){
    library.organizer(couch,state);
    assert new ProsperoLibrary(root).instances().getFirst().organizer==state&&couch.hybrid;
   }
   library.modules(couch,0,3);
   assert new ProsperoLibrary(root).instances().getFirst().mcvr();
   assert app.tick(0x8000)[82].startsWith("Auto")&&couch.hybrid&&couch.removed==0;
   assert new ProsperoLibrary(root).instances().getFirst().hybrid;
   library.modules(couch,1,0);
   var menu=app.tick(0x1000);
   assert menu[11].equals("10")&&menu[82].contains("PS5 Home");
   assert app.tick(0x2000)[11].equals("4");
   var plain=library.add("Plain","26.3",1,"fabric",false);
   var vanilla=library.add("Vanilla","26.3",1,"vanilla",false);
   Path fixture=Files.writeString(root.resolve(".playit-"+couch.id),"test-only");
   library.settings().playitMigrated=false;
   library.save();
   var accounts=new ProsperoLauncher(null,root,null);
   var linked=(ProsperoLibrary)field.get(accounts);
   assert linked.linked()&&!linked.shareEnabled(couch)&&!Files.exists(fixture);
   assert Files.readString(linked.shareKey()).equals("test-only");
   ApprovedMenuTest.set(accounts,"page",3);ApprovedMenuTest.set(accounts,"tab",2);
   ApprovedMenuTest.set(accounts,"top",false);
   for(int n=0;n<4;n++)accounts.tick(0x40);
   assert accounts.tick(0)[82].contains("Local LAN");
   assert accounts.tick(0x4000)[82].contains("playit.gg");
   accounts.tick(0x40);assert accounts.tick(0x4000)[82].contains("Public LAN on");
   assert !linked.announces("test-host");
   linked.announce("test-host");
   assert !linked.announces("other")&&!linked.announces("");
   var reopened=new ProsperoLibrary(root);
   assert reopened.announces("test-host");
   assert reopened.shareEnabled(couch)&&reopened.shareEnabled(plain)&&!reopened.shareEnabled(vanilla);
   var vr=reopened.add("Headset","26.3",32,"fabric",true);
   assert reopened.shareEnabled(vr);
   accounts.tick(0x4000);accounts.tick(0x40);accounts.tick(0x4000);
   assert !new ProsperoLibrary(root).shareEnabled(plain)&&linked.linked();
   accounts.tick(0x4000);accounts.tick(0x40);accounts.tick(0x40);accounts.tick(0x40);accounts.tick(0x4000);
   assert new ProsperoLibrary(root).settings().discordHost.isEmpty();
   assert !new ProsperoLibrary(root).linked()&&!Files.exists(linked.shareKey());
   assert accounts.tick(0)[82].equals("Link playit.gg");
   System.out.println("PASS Accounts playit migration, global opt-in, reload, disable and unlink");
   assert Files.exists(saves.resolve(lava).resolve("level.dat"));
   try{ProsperoLauncher.createCouchGame("other");throw new AssertionError();}catch(ProsperoWorlds.Problem expected){}
   assert new ProsperoWorlds(library.game(couch)).list().size()==2;
   System.out.println("PASS shared TV and VR instance, mode persistence and in-game preset bridge");
  }finally{ApprovedMenuTest.set(app,"current",null);}
 }
 public static void main(String[] args)throws Exception{
  assert ProsperoPacks.parseSeed(" -9223372036854775808 ")==Long.MIN_VALUE;
  assert ProsperoPacks.parseSeed("0")==0L;
  assert ProsperoPacks.parseSeed("Race")=="Race".hashCode();
  Path root=Files.createTempDirectory("test60").toRealPath();
  try{
   var lib=new ProsperoLibrary(root);
   var instance=lib.add("Test","26.3",32,"fabric",true);
   var game=lib.game(instance);
   var manager=new ProsperoWorlds(game);
   Path world=Files.createDirectories(game.resolve("saves/Original"));
   fixture(world.resolve("level.dat"),"Alpha");
   Files.createDirectories(world.resolve("datapacks"));
   Path block=Files.writeString(world.resolve("datapacks/data"),"before");
   var entry=manager.list().getFirst();
   assert entry.info().contains("Creative")&&entry.info().contains("26.3");
   var action=ProsperoWorlds.Action.DUPLICATE;
   try(var file=FileChannel.open(world.resolve("session.lock"),StandardOpenOption.CREATE,StandardOpenOption.WRITE);var lock=file.lock()){
    try{manager.apply(entry,action,null,null,()->false);throw new AssertionError();}catch(ProsperoWorlds.Problem expected){}
   }
   Files.createSymbolicLink(world.resolve("link"),block);
   try{manager.apply(entry,action,null,null,()->false);throw new AssertionError();}catch(ProsperoWorlds.Problem expected){}
   Files.delete(world.resolve("link"));
   int[] checks={0};
   try{manager.apply(entry,action,null,null,()->++checks[0]>8);throw new AssertionError();}catch(ProsperoWorlds.Problem expected){}
   assert manager.list().size()==1;
   manager.apply(entry,ProsperoWorlds.Action.RENAME,"Beta",null,()->false);
   fixture(root.resolve("expected"),"Beta");
   assert Files.mismatch(root.resolve("expected"),world.resolve("level.dat"))==-1;
   var app=new ProsperoLauncher(null,root,null);
   ApprovedMenuTest.set(app,"page",5);ApprovedMenuTest.set(app,"row",4);ApprovedMenuTest.set(app,"detail",instance);
   assert app.tick(0x40)[15].equals("9");app.tick(0x4000);
   var f=ApprovedMenuTest.waitIdle(app);
   assert f[11].equals("19")&&f[32].equals("Beta"):Arrays.toString(f);
   app.tick(0x20);app.tick(0x40);app.tick(0x40);app.tick(0x4000);
   f=ApprovedMenuTest.waitIdle(app);assert f[86].startsWith("Latest"):Arrays.toString(f);
   Files.writeString(block,"after");
   app.tick(0x20);for(int i=0;i<3;i++)app.tick(0x40);
   assert app.tick(0x4000)[11].equals("10");
   app.tick(0x4000);f=ApprovedMenuTest.waitIdle(app);
   assert f[85].equals("Beta (Restored)"):Arrays.toString(f);
   assert Files.readString(manager.list().getLast().path().resolve("datapacks/data")).equals("before");
   assert Files.readString(block).equals("after");
   for(int i=0;i<2;i++)manager.apply(entry,action,null,null,()->false);
   assert manager.list().stream().anyMatch(e->e.name().equals("Beta (Copy) 2"));
   Path archive=root.resolve("world.zip");
   manager.exportZip(manager.list().stream().filter(e->e.name().equals("Beta")).findFirst().orElseThrow(),archive,()->false);
   try(var zip=new ZipFile(archive.toFile())){
    assert zip.getEntry("session.lock")==null;
    assert zip.getEntry("level.dat")!=null;
   }
   Path imported=manager.importZip(archive,()->false);
   assert Files.readString(imported.resolve("datapacks/data")).equals("after");
   assert manager.list().stream().anyMatch(e->e.name().equals("Beta (Imported)"));
   int count=manager.list().size();
   for(String extra:List.of("wrapped/data","../outside","another/level.dat","wrapped/../bad")){
    try(var zip=new ZipOutputStream(Files.newOutputStream(archive))){
     zip.putNextEntry(new ZipEntry("wrapped/level.dat"));
     Files.copy(world.resolve("level.dat"),zip);
     zip.putNextEntry(new ZipEntry(extra));zip.write(7);
    }
    if(extra.equals("wrapped/data")){
     assert Files.size(manager.importZip(archive,()->false).resolve("data"))==1;count++;
    }else try{manager.importZip(archive,()->false);throw new AssertionError();}catch(ProsperoWorlds.Problem expected){}
    assert manager.list().size()==count;
   }
   var packs=new ProsperoPacks(game,"26.3",()->false,new ProsperoDownloads());
   assert packs.create("lava",null).equals("Lava Rises");
   var lava=manager.list().stream().filter(e->e.name().equals("Lava Rises")).findFirst().orElseThrow();
   var metadata=new ProsperoWorlds.Metadata(lava.path());
   assert metadata.enabled.equals(List.of("vanilla","file/lava.zip"));
   assert metadata.version.equals("26.3");
   var pack=packs.list(lava).getFirst();
   assert pack.enabled()&&packs.list(entry).isEmpty();
   packs.toggle(lava,pack.id(),false);
   assert !packs.list(lava).getFirst().enabled();
   metadata=new ProsperoWorlds.Metadata(lava.path());
   assert metadata.disabled.equals(List.of("file/lava.zip"))&&metadata.enabled.equals(List.of("vanilla"));
   packs.toggle(lava,pack.id(),true);
   assert packs.list(lava).getFirst().enabled();
   var saved=manager.list().stream().filter(e->e.path().equals(lava.path())).findFirst().orElseThrow();
   assert saved.backups().size()==2;
   assert new ProsperoWorlds.Metadata(saved.backups().getFirst()).disabled.contains("file/lava.zip");
   assert packs.create("lava",entry).equals("Lava Rises 2");
   assert Files.readString(block).equals("after")&&packs.list(entry).isEmpty();
   try{packs.install(entry,archive,"bad.zip");throw new AssertionError();}catch(ProsperoWorlds.Problem expected){}
   Path sample=Files.copy(lava.path().resolve("datapacks/lava.zip"),root.resolve("test.zip"));
   packs.install(entry,sample,"test.zip");
   assert packs.list(entry).getFirst().enabled()&&packs.list(lava).size()==1;
   assert new ProsperoWorlds.Metadata(world).name.equals("Beta");
   System.out.println("PASS fresh and custom-map presets, isolated packs, backup and selection");
   modes(Files.createDirectory(root.resolve("modes")));
   console(Files.createDirectory(root.resolve("console")),lava.path().resolve("datapacks/lava.zip"));
   System.out.println("World Manager checks passed");
  }finally{try(var files=Files.walk(root)){for(var p:files.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
 }
}
