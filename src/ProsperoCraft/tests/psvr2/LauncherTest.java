import java.nio.file.*;
import java.io.File;

public class LauncherTest {
 public static void main(String[] args)throws Exception {
  for(String version:"1.18 1.18.1 1.18.2 1.19 1.19.1 1.19.2 1.19.3 1.19.4 1.20 1.20.1 1.20.2 1.20.3 1.20.4".split(" ")){
   assert ProsperoVersions.catalog(version,"release",false):version;
   assert ProsperoLauncher.launchable(version,"vanilla"):version;
   assert ProsperoLauncher.experimental(version,"vanilla")!=version.equals("1.20.1"):version;
   boolean enabled=java.util.Set.of("1.18","1.20.1","1.20.4").contains(version);
   assert ProsperoLauncher.launchable(version,"fabric")==enabled:version;
   assert ProsperoLauncher.experimental(version,"fabric")==enabled:version;
   for(String loader:new String[]{"forge","neoforge"})assert !ProsperoLauncher.launchable(version,loader);
  }
  System.out.println("PASS Java 17 catalog, three Fabric versions and 12 experimental badges");
  for(String v:java.util.List.of("26.3","1.21.1")){
   assert ProsperoLauncher.launchable(v,"neoforge")&&ProsperoLauncher.experimental(v,"neoforge");
   var plan=new ProsperoNeoForge(Path.of("cache"),v);
   assert plan.p.steps().length==(v.equals("26.3")?1:5);
   assert plan.p.main().equals(v.equals("26.3")?"net.neoforged.fml.startup.Client":"cpw.mods.bootstraplauncher.BootstrapLauncher");
   for(var pin:plan.p.files()){
    ProsperoDownloads.safe(pin[1]);
    assert pin[2].matches("[a-f0-9]{64}")&&Long.parseLong(pin[3])>0;
    assert plan.root.resolve(pin[0]).normalize().startsWith(plan.root);
   }
  }
  assert !ProsperoLauncher.launchable("26.2","neoforge")&&!ProsperoLauncher.launchable("1.21.2","neoforge");
  assert ProsperoModrinth.defaultMods("neoforge").isEmpty();
  System.out.println("PASS NeoForge version gates and pinned official client plans");
  Path game=Files.createTempDirectory("vr-launch").toRealPath();
  var neoLibrary=new ProsperoLibrary(Files.createDirectories(game.resolve("neo")));
  for(String v:java.util.List.of("26.3","1.21.1")){
   var instance=neoLibrary.add("Neo "+v,v,1,"neoforge");
   assert instance.loaderLabel().equals("NeoForge")&&!instance.defaultContentPending&&!instance.mcvr();
  }
  assert new ProsperoLibrary(game.resolve("neo")).instances().size()==2;
  Path sample=game.resolve("mod.jar");
  try(var zip=new java.util.zip.ZipOutputStream(Files.newOutputStream(sample))){
   zip.putNextEntry(new java.util.zip.ZipEntry("META-INF/neoforge.mods.toml"));
   zip.write("modLoader=\"javafml\"".getBytes());zip.closeEntry();
  }
  ProsperoWeb.inspect(sample,"mods","neoforge");
  try{ProsperoWeb.inspect(sample,"mods","fabric");throw new AssertionError();}catch(java.io.IOException expected){}
  var picker=new ProsperoModrinth(new ProsperoDownloads(url->{
   assert java.net.URLDecoder.decode(url,java.nio.charset.StandardCharsets.UTF_8).contains("neoforge");
   String item="{\"project_id\":\"test\",\"id\":\"LOADER\",\"loaders\":[\"LOADER\"],\"game_versions\":[\"26.3\"],\"files\":[{\"filename\":\"mod.jar\",\"hashes\":{\"sha1\":\"abc\"},\"url\":\"https://cdn.modrinth.com/test.jar\",\"size\":123}]}";
   return new java.io.ByteArrayInputStream(("["+item.replace("LOADER","fabric")+","+item.replace("LOADER","neoforge")+"]").getBytes());
  })).forLoader("neoforge");
  var releases=picker.releases("test","26.3","neoforge",()->false);
  assert releases.size()==1&&releases.getFirst().id().equals("neoforge");
  Files.delete(sample);
  try(var paths=Files.walk(game.resolve("neo"))){
   for(var path:paths.sorted(java.util.Comparator.reverseOrder()).toList())Files.delete(path);
  }
  System.out.println("PASS NeoForge instance persistence, upload validation and mixed-loader filtering");
  for(String v:java.util.List.of("1.18","1.20.1","1.20.4")){
   ProsperoFabric.prepareJava17Cache(game,v);
   Path cached=game.resolve(".fabric/remappedJars/minecraft-"+v+"-0.20.1/client-intermediary.jar");
   Files.writeString(cached,"existing");
   ProsperoFabric.prepareJava17Cache(game,v);
   assert Files.readString(cached).equals("existing")&&Files.isDirectory(game.resolve(".fabric/processedMods"));
  }
  Path linked=Files.createDirectory(game.resolve("linked"));
  Files.createSymbolicLink(linked.resolve(".fabric"),game.resolve(".fabric"));
  try{ProsperoFabric.prepareJava17Cache(linked,"1.20.1");throw new AssertionError("Linked cache accepted");}
  catch(java.io.IOException expected){}
  Files.delete(linked.resolve(".fabric"));
  Files.delete(linked);
  try(var paths=Files.walk(game.resolve(".fabric"))){
   for(Path entry:paths.sorted(java.util.Comparator.reverseOrder()).toList())Files.delete(entry);
  }
  System.out.println("PASS Fabric remap cache creation, reuse and linked-folder rejection");
  Path jar=Path.of(args[0]).toAbsolutePath();
  Path mods=Files.createDirectory(game.resolve("mods"));
  Path installed=mods.resolve("renamed.jar");
  try {
   Path root=Files.createDirectory(game.resolve("library"));
   try {
    var library=new ProsperoLibrary(root);
    assert ProsperoLibrary.MCVR_ICON==32;
    var flat=library.add("psvr2","26.3",1,"fabric");
    var vr=library.add("Adventure","26.3",32,"fabric",true);
    assert !flat.psvr2&&flat.defaultContentPending;
    assert vr.psvr2&&vr.defaultContentPending&&vr.loaderLabel().equals("Fabric MCVR");
    library.defaultContentInstalled(vr);
    library.rename(vr,"Sky");
    var copy=library.duplicate(vr,(text,done,size)->{},()->false);
    assert copy.psvr2&&copy.icon==32&&!copy.defaultContentPending;
    try{library.add("Wrong","26.2",1,"fabric",true);throw new AssertionError();}catch(java.io.IOException expected){}
    var couch=library.add("Together","26.3",32,"fabric",false,true);
    assert !couch.psvr2&&couch.defaultContentPending&&couch.loaderLabel().equals("Fabric MCVR");
    assert library.duplicate(couch,(text,done,size)->{},()->false).couch;
    try{library.add("Wrong","26.2",1,"fabric",false,true);throw new AssertionError();}catch(java.io.IOException expected){}
    try{library.add("Wrong","26.3",1,"fabric",true,true);throw new AssertionError();}catch(java.io.IOException expected){}
    assert new ProsperoLibrary(root).instances().stream().filter(i->i.couch).count()==2;
    var saved=new ProsperoLibrary(root).instances();
    assert saved.stream().filter(i->i.psvr2).count()==2;
    assert saved.stream().anyMatch(i->i.name.equals("Sky")&&i.psvr2);
    var hybrid=library.add("Hybrid","26.3",32,"fabric",false,true,true);
    assert hybrid.hybrid&&hybrid.couch&&!hybrid.psvr2&&hybrid.defaultContentPending;
    assert hybrid.loaderLabel().equals("Fabric MCVR");
    library.changeMode(hybrid,false);
    assert new ProsperoLibrary(root).instances().stream().noneMatch(i->i.hybrid);
    library.changeMode(hybrid,true);
    assert library.duplicate(hybrid,(text,done,size)->{},()->false).hybrid;
    assert new ProsperoLibrary(root).instances().stream().filter(i->i.hybrid).count()==2;
    Path file=root.resolve("library.json");
    Files.writeString(file,Files.readString(file).replaceFirst("\"vrProfilesRevision\" *: *1","\"vrProfilesRevision\":0"));
    var old=new ProsperoLibrary(root).instances().stream().filter(i->i.name.equals("psvr2")).findFirst().orElseThrow();
    assert old.psvr2&&!old.defaultContentPending;
   } finally {
    try(var paths=Files.walk(root)){for(var path:paths.sorted(java.util.Comparator.reverseOrder()).toList())Files.delete(path);}
   }
   ProsperoVR.prepareCouch(jar);
   ProsperoVR.prepareCouch(jar);
   assert System.getProperty("fabric.addMods").equals(jar.toString());
   assert System.getProperty("fabric.debug.disableModIds").contains("controlify");
   assert "0".equals(System.getProperty("ps5.temporaryControls"));
   assert System.getProperty("fabric.debug.disableModIds").contains("vivecraft");
   assert java.util.Collections.disjoint(java.util.Arrays.asList(System.getProperty("fabric.debug.disableModIds").split(",")),java.util.List.of("sodium","sodium-extra","immediatelyfast","vitrail","modmenu","ferritecore"));
   ProsperoVR.prepareCouch(jar,true);
   assert Boolean.getBoolean("mcvr.hybrid");
   assert !System.getProperty("fabric.debug.disableModIds").contains("vivecraft");
   assert java.util.Collections.disjoint(java.util.Arrays.asList(System.getProperty("fabric.debug.disableModIds").split(",")),java.util.List.of("sodium","sodium-extra","immediatelyfast","vitrail","modmenu","ferritecore"));
   assert System.getProperty("fabric.debug.disableModIds").contains("iris");
   System.clearProperty("mcvr.hybrid");
   for(String key:new String[]{"fabric.addMods","fabric.debug.disableModIds","ps5.temporaryControls"})System.clearProperty(key);
   assert ProsperoVR.armPreload(game,false);
   assert !ProsperoVR.armPreload(game,false);
   assert ProsperoVR.armPreload(game,true);
   ProsperoVR.finishPreload(game);
   assert ProsperoVR.armPreload(game,false);
   ProsperoVR.finishPreload(game);
   assert "OFF".equals(ProsperoVR.prepare(false,"26.3","fabric",game,jar));
   assert "OFF".equals(ProsperoVR.prepare(true,"26.2","fabric",game,jar));
   assert "OFF".equals(ProsperoVR.prepare(true,"26.3","vanilla",game,jar));
   assert "NOT_BUNDLED".equals(ProsperoVR.prepare(true,"26.3","fabric",game,installed));
   Files.copy(jar,installed);
   assert "EXISTING_MOD".equals(ProsperoVR.prepare(true,"26.3","fabric",game,jar));
   assert System.getProperty("prosperocraft.psvr2")==null;
   assert System.getProperty("fabric.debug.disableModIds")==null;
   System.setProperty("fabric.debug.disableModIds","keep");
   Files.delete(installed);
   System.setProperty("fabric.addMods","controlify-keyboard.jar");
   for(int i=0;i<2;i++)
    assert "BUNDLED".equals(ProsperoVR.prepare(true,"26.3","fabric",game,jar));
   assert System.getProperty("fabric.addMods").equals("controlify-keyboard.jar"+File.pathSeparator+jar);
   assert Boolean.getBoolean("prosperocraft.psvr2");
   assert System.getProperty("fabric.debug.disableModIds").equals("keep,controlify,prosperocraft_controlify_keyboard");
   System.out.println("VR instance selection, duplicate detection and mod path checks passed");
  } finally {
   Files.deleteIfExists(installed);Files.delete(mods);Files.delete(game);
  }
 }
}
