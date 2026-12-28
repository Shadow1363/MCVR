import java.nio.file.*;
import java.util.*;
import java.io.*;
import com.google.gson.*;

public class PresetTest {
 public static void main(String[] args)throws Exception {
  assert ProsperoModrinth.approved("").total()==8;
  assert ProsperoModrinth.approved("Ferrite",true).hits().getFirst().id().equals("uXXizFIs");
  assert ProsperoModrinth.approved("Mod Menu",true).hits().getFirst().id().equals("mOgUt4GM");
  assert ProsperoModrinth.approved("SODIUM").total()==2;
  assert ProsperoModrinth.approved("Vitrail").total()==1;
  assert ProsperoModrinth.defaultMods("fabric").getFirst().title().equals("Controlify");
  if(args.length==0)return;
  Path cache=Path.of(args[0]),root=Files.createTempDirectory("mcvr-preset").toRealPath();
  Map<String,Path> assets=new HashMap<>();
  Map<String,String> metadata=new HashMap<>();
  boolean full=Files.exists(cache.resolve("placeholder-api.json"));
  var slugs=new ArrayList<>(List.of("fabric-api","sodium","sodium-extra","immediatelyfast","vitrail-shaders"));
  if(full)slugs.addAll(List.of("modmenu","placeholder-api","ferrite-core"));
  for(String slug:slugs){
   String data=Files.readString(cache.resolve(slug+".json"));
   for(var el:JsonParser.parseString(data).getAsJsonArray()){
    var v=el.getAsJsonObject();
    metadata.put("version/"+v.get("id").getAsString(),v.toString());
    metadata.put("project/"+v.get("project_id").getAsString()+"/version",data);
    for(var item:v.getAsJsonArray("files")){
     var f=item.getAsJsonObject();
     assets.put(f.get("url").getAsString(),cache.resolve(f.get("filename").getAsString()));
    }
   }
  }
  var client=new ProsperoModrinth(new ProsperoDownloads(url->{
   if(assets.containsKey(url))return Files.newInputStream(assets.get(url));
   String key=url.substring(ProsperoModrinth.API.length()).split("[?]")[0];
   return new ByteArrayInputStream(Objects.requireNonNull(metadata.get(key),key).getBytes());
  }));
  try(var checker=new ProsperoDependencies.Versions(cache.resolve("loader.jar"),"0.20.1")){
   if(full){
    for(var target:List.of(client.forCouch(false),client.forCouch(true),client.forVR())){
     var game=Files.createDirectories(Files.createTempDirectory(root,"starter").resolve("game"));
     target.installPreset(game,"26.3","fabric",checker,(s,n,m)->{},()->false,false,true);
     var mods=target.installed(game).files;
     System.out.println("Starter "+mods.stream().map(f->f.filename()).toList());
     for(var hit:ProsperoModrinth.approved("",true).hits())assert mods.stream().anyMatch(f->f.project().equals(hit.id())):hit;
     assert mods.stream().noneMatch(f->f.filename().toLowerCase().contains("controlify"));
    }
    return;
   }
   String sodium=ProsperoModrinth.SODIUM;
   var picker=client.releases(sodium,"26.3","fabric",()->false);
   assert picker.size()>8&&picker.stream().anyMatch(v->v.channel().equals("beta"));
   assert client.releases(sodium,"1.20.1","fabric",()->false).isEmpty();
   try{client.releases(sodium,"26.3","forge",()->false);throw new AssertionError();}
   catch(IOException expected){assert expected.getMessage().contains("Fabric");}
   var menuRoot=Files.createDirectories(root.resolve("menu"));
   var library=new ProsperoLibrary(menuRoot);
   var instance=library.add("Versions","26.3",32,"fabric",true);
   var app=new ProsperoLauncher(null,menuRoot,null);
   ApprovedMenuTest.set(app,"modrinth",client);
   ApprovedMenuTest.set(app,"detail",instance);ApprovedMenuTest.set(app,"page",12);ApprovedMenuTest.set(app,"row",18);
   app.tick(0x20);app.tick(0x4000);ApprovedMenuTest.waitIdle(app);app.tick(0x40);app.tick(0x40);
   app.tick(0x1000);var menu=ApprovedMenuTest.waitIdle(app);
   assert menu[82].contains("Fabric 26.3")&&menu[85].contains("Automatic"):menu[82]+menu[2];
   app.tick(0x2000);assert client.queue(library.game(instance)).isEmpty();
   app.tick(0x1000);ApprovedMenuTest.waitIdle(app);
   app.tick(0x200);app.tick(0x4000);
   assert client.queue(library.game(instance)).getFirst().version().equals(picker.get(7).id());
   app.tick(0x1000);ApprovedMenuTest.waitIdle(app);app.tick(0x100);app.tick(0x4000);
   assert client.queue(library.game(instance)).getFirst().version().isEmpty();
   System.out.println("PASS Fabric version menu, cancel, paging, manual queue and automatic reset");
   var plain=Files.createDirectories(root.resolve("plain/game"));
   client.select(plain,new ProsperoModrinth.Selection(sodium,"Sodium",ProsperoModrinth.Kind.MOD,"bAZQdGpg","0.9.2"));
   client.downloadAll(plain,"26.3","fabric",(s,n,m)->{},()->false,f->{},checker);
   assert Files.isRegularFile(plain.resolve("mods/sodium-fabric-0.9.2+mc26.3.jar"));
   assert client.queue(plain).isEmpty();
   System.out.println("PASS plain Fabric selected version");
   for(var queueClient:List.of(client,client.forCouch(false))){
    var trial=Files.createDirectories(Files.createTempDirectory(root,"confirm").resolve("game"));
    queueClient.select(trial,new ProsperoModrinth.Selection(sodium,"Sodium",ProsperoModrinth.Kind.MOD,"WpLMZKBh","0.9.4"));
    queueClient.downloadAll(trial,"26.3","fabric",(s,n,m)->{},()->false,f->{},checker);
    queueClient.toggle(trial,new ProsperoModrinth.Selection(ProsperoModrinth.VITRAIL,"Vitrail",ProsperoModrinth.Kind.MOD));
    try{queueClient.downloadAll(trial,"26.3","fabric",(s,n,m)->{},()->false,f->{},checker);throw new AssertionError("missing confirmation");}
    catch(ProsperoModrinth.ConfirmSodium prompt){
     assert queueClient.queue(trial).size()==1;
     assert Files.exists(trial.resolve("mods/sodium-fabric-0.9.4+mc26.3.jar"));
     queueClient.downloadQueued(trial,"26.3","fabric",(s,n,m)->{},()->false,f->{},checker,prompt.change);
     assert queueClient.queue(trial).isEmpty();
     assert Files.exists(trial.resolve("mods/sodium-fabric-0.9.2+mc26.3.jar"));
    }
   }
   System.out.println("PASS Vitrail confirmation, cancel state and approved managed Sodium replacement");
   var manualGame=Files.createDirectories(root.resolve("picker/game"));
   var coop=client.forCouch(false);
   for(String release:List.of("WpLMZKBh","bAZQdGpg")){
    coop.select(manualGame,new ProsperoModrinth.Selection(sodium,"Sodium",ProsperoModrinth.Kind.MOD,release,release));
    coop.downloadAll(manualGame,"26.3","fabric",(s,n,m)->{},()->false,f->{},checker);
    assert coop.installed(manualGame).files.stream().anyMatch(f->f.project().equals(sodium)&&f.version().equals(release));
   }
   coop.select(manualGame,new ProsperoModrinth.Selection(sodium,"Sodium",ProsperoModrinth.Kind.MOD,"WpLMZKBh","0.9.4"));
   coop.select(manualGame,new ProsperoModrinth.Selection(ProsperoModrinth.VITRAIL,"Vitrail",ProsperoModrinth.Kind.MOD,"Q3nKuPKJ","0.13.0-beta"));
   try{coop.downloadAll(manualGame,"26.3","fabric",(s,n,m)->{},()->false,f->{},checker);throw new AssertionError();}
   catch(IOException expected){assert expected.getMessage().contains("compatible graphics"):expected;}
   assert coop.queue(manualGame).size()==2;
   assert Files.isRegularFile(manualGame.resolve("mods/sodium-fabric-0.9.2+mc26.3.jar"));
   System.out.println("PASS selected Sodium downgrade and incompatible Vitrail pair kept queued");
   var couchGame=Files.createDirectories(root.resolve("couch/game"));
   var vitrail=cache.resolve("vitrail-0.13.0-beta+mc26.3.jar");
   var latest=cache.resolve("sodium-fabric-0.9.4+mc26.3.jar");
   ProsperoDependencies.verifyGraphics(List.of(latest),false,"26.3");
   ProsperoDependencies.verifyGraphics(List.of(vitrail,cache.resolve("sodium-fabric-0.9.2+mc26.3.jar")),false,"26.3");
   for(boolean launch:List.of(true,false)){
    try{
     if(launch)ProsperoDependencies.prepareJavaCompatibility(List.of(vitrail,latest),couchGame,"26.3");
     else ProsperoDependencies.verifyGraphics(List.of(vitrail,latest),false,"26.3");
     throw new AssertionError("Vitrail + Sodium 0.9.4 accepted");
    }catch(IOException e){assert e.getMessage().contains("Sodium 0.9.2"):e;}
   }
   System.out.println("PASS Vitrail startup and install checks");
   var couchClient=client.forCouch(false);
   if(args.length>2){
    var folder=Files.createDirectories(couchGame.resolve("mods"));
    for(var name:List.of("ferritecore-9.0.0-fabric.jar","modmenu-21.0.3.jar","placeholder-api-3.2.0+26.3.jar"))
     Files.copy(Path.of(args[2],name),folder.resolve(name));
   }
   couchClient.installVR(couchGame,"26.3","fabric",checker,(s,n,m)->{},()->false,true);
   assert couchClient.installed(couchGame).files.stream().map(f->f.project()).collect(java.util.stream.Collectors.toSet()).equals(ProsperoModrinth.VR_PINS.keySet());
   if(args.length>2){
    for(var name:List.of("ferritecore-9.0.0-fabric.jar","modmenu-21.0.3.jar","placeholder-api-3.2.0+26.3.jar"))
     assert Files.mismatch(Path.of(args[2],name),couchGame.resolve("mods").resolve(name))==-1;
    System.out.println("PASS preserves FerriteCore, Mod Menu and Placeholder API");
   }
   System.out.println("PASS Couch shader preset installs only the five graphics projects");
   var game=Files.createDirectories(root.resolve("fresh/game"));
   client.installVR(game,"26.3","fabric",checker,(s,n,m)->{},()->false,false);
   assert client.installed(game).files.size()==5;
   var paths=new ArrayList<Path>();
   for(var f:client.installed(game).files){
    assert ProsperoModrinth.VR_PINS.get(f.project()).equals(f.version());
    paths.add(game.resolve("mods").resolve(f.filename()));
   }
   if(args.length>1)paths.add(Path.of(args[1]));
   assert ProsperoDependencies.requiredUpdates(paths,"26.3",checker).isEmpty();
   // A later Vitrail supports the current Sodium pair. Use a synthetic manifest,
   // not a claim that a future shader release has actually worked on PS5.
   String key="project/oSIKhgz3/version";
   String original=metadata.get(key);
   var listing=JsonParser.parseString(original).getAsJsonArray();
   var future=listing.get(0).getAsJsonObject().deepCopy();
   future.addProperty("id","FutureVR");
   future.addProperty("date_published","2030-01-01T00:00:00Z");
   future.addProperty("version_number","0.14.0+mc26.3");
   var files=future.getAsJsonArray("files");
   var resource=files.get(0).getAsJsonObject();
   String url="https://cdn.modrinth.com/data/oSIKhgz3/versions/FutureVR/future.jar";
   resource.addProperty("url",url);resource.addProperty("filename","future.jar");
   Path fixture=root.resolve("future.jar");
   assets.put(url,fixture);
   listing.add(future);
   var upgrade=Files.createDirectories(root.resolve("upgrade/game"));
   client.installVR(upgrade,"26.3","fabric",checker,(s,n,m)->{},()->false,false);
   for(boolean conflict:List.of(false,true)){
    try(var out=new java.util.zip.ZipOutputStream(Files.newOutputStream(fixture))){
     out.putNextEntry(new java.util.zip.ZipEntry("fabric.mod.json"));
     out.write(("{\"id\":\"vitrail\",\"version\":\"0.14.0\",\"depends\":{\"sodium\":\">=0.9.4\"}"+
         (conflict?",\"breaks\":{\"sodium\":\">=0.9.4\"}":"")+"}").getBytes());
    }
    resource.addProperty("size",Files.size(fixture));
    resource.getAsJsonObject("hashes").addProperty("sha512",ProsperoDownloads.hash(fixture,"SHA-512"));
    metadata.put(key,listing.toString());metadata.put("version/FutureVR",future.toString());
    if(!conflict){
     var selection=new ProsperoModrinth.Selection("5ZwdcRci","ImmediatelyFast",ProsperoModrinth.Kind.MOD);
     client.toggle(upgrade,selection);
     client.forVR().downloadAll(upgrade,"26.3","fabric",(s,n,m)->{},()->false,f->{},checker);
     assert client.installed(upgrade).files.stream().map(f->f.version()).toList().containsAll(List.of("FutureVR","WpLMZKBh","x7dhlTg5"));
     assert client.queue(upgrade).isEmpty();
     try(var backups=Files.walk(upgrade.getParent().resolve("content-updates"))){
      assert backups.filter(Files::isRegularFile).count()==3;
     }
    }
    var trial=Files.createDirectories(root.resolve("next-"+conflict+"/game"));
    client.installVR(trial,"26.3","fabric",checker,(s,n,m)->{},()->false,false);
    var ids=client.installed(trial).files.stream().map(f->f.version()).toList();
    assert ids.containsAll(conflict?List.of("Q3nKuPKJ","bAZQdGpg","fs5l9Q1U"):List.of("FutureVR","WpLMZKBh","x7dhlTg5")):ids;
   }
   metadata.put(key,original);
   System.out.println("PASS future catalog, upgraded Sodium pair, rejected Fabric breaks and fallback");
   var manual=Files.createDirectories(root.resolve("manual/game"));
   Files.createDirectories(manual.resolve("mods"));
   var renamed=manual.resolve("mods/my-sodium.jar");
   Files.copy(cache.resolve("sodium-fabric-0.9.4+mc26.3.jar"),renamed);
   try{client.installVR(manual,"26.3","fabric",checker,(s,n,m)->{},()->false,true);throw new AssertionError();}
   catch(IOException e){assert e.getMessage().contains("Manual sodium"):e;}
   assert Files.mismatch(renamed,cache.resolve("sodium-fabric-0.9.4+mc26.3.jar"))==-1;
   assert client.installed(manual).files.isEmpty();
   var disabled=client.local(game,ProsperoModrinth.Kind.MOD).getFirst();
   client.toggleEnabled(game,disabled);
   try{client.installVR(game,"26.3","fabric",checker,(s,n,m)->{},()->false,true);throw new AssertionError();}
   catch(IOException e){assert e.getMessage().contains("disabled"):e;}
   assert Files.exists(game.resolve("mods").resolve(disabled.filename()+".disabled"));
   var interrupted=Files.createDirectories(root.resolve("interrupted/game"));
   boolean[] cancel={false};
   try{client.installVR(interrupted,"26.3","fabric",checker,(s,n,m)->{if(n>0)cancel[0]=true;},()->cancel[0],false);throw new AssertionError();}
   catch(Exception expected){assert cancel[0];}
   assert client.installed(interrupted).files.isEmpty()&&!Files.exists(interrupted.resolve("mods"));
   System.out.println("PASS manual and disabled mods preserved, cancellation before publish");
   var old=Files.createDirectories(root.resolve("old/game"));
   var mod=ProsperoModrinth.Kind.MOD;
   for(var id:List.of("P7dR8mSH","AANobbMI","PtjYWJkn"))
    client.toggle(old,new ProsperoModrinth.Selection(id,id,mod));
   client.downloadAll(old,"26.3","fabric",(s,n,m)->{},()->false,f->{},checker);
   client.toggle(old,new ProsperoModrinth.Selection("oSIKhgz3","Vitrail",mod));
   try{client.forVR().downloadAll(old,"26.3","fabric",(s,n,m)->{},()->false,f->{},checker);throw new AssertionError();}
   catch(IOException e){assert e.getMessage().contains("Approved"):e;}
   assert client.queue(old).size()==1;
   client.installVR(old,"26.3","fabric",checker,(s,n,m)->{},()->false,true);
   assert client.queue(old).isEmpty();
   assert client.installed(old).files.size()==5;
   try(var saved=Files.walk(old.getParent().resolve("content-updates"))){
    assert saved.filter(Files::isRegularFile).count()==2;
   }
   try(var jars=Files.list(old.resolve("mods"))){assert jars.count()==5;}
   System.out.println("PASS fresh preset, Fabric dependencies, managed pair rollback copies and stale queue cleanup");
  }finally{
   try(var files=Files.walk(root)){for(var p:files.sorted(Comparator.reverseOrder()).toList())Files.delete(p);}
  }
 }
}
