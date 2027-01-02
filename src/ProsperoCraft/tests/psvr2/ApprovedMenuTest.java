import java.nio.file.*;
import java.util.Comparator;

public class ApprovedMenuTest {
 static void set(ProsperoLauncher app,String name,Object value)throws Exception{
  var field=ProsperoLauncher.class.getDeclaredField(name);
  field.setAccessible(true);field.set(app,value);
 }
 static String[] waitIdle(ProsperoLauncher app)throws Exception {
  for(int i=0;i<300;i++){
   var f=app.tick(0);
   if(!"BUSY".equals(f[64]))return f;
   Thread.sleep(10);
  }
  throw new AssertionError("menu busy");
 }
 public static void main(String[] args)throws Exception{
  Path root=Files.createTempDirectory("mcvr-approved").toRealPath();
  try{
   var reader=new ProsperoLauncher(null,root,null);
   set(reader,"page",7);set(reader,"row",1);
   var welcome=reader.tick(0);
   assert welcome[108].equals("discord.gg/3QaDcshhmY");
   var invite=ProsperoQrCode.encodeText("https://"+welcome[108],ProsperoQrCode.Ecc.MEDIUM);
   String[] matrix=welcome[102].split(":");
   int side=invite.size+8;
   assert Integer.parseInt(matrix[0])==side && matrix[1].length()==side*side;
   for(int i=0;i<side*side;i++)assert (matrix[1].charAt(i)=='1')==invite.getModule(i%side-4,i/side-4);
   assert reader.tick(0x4000)[11].equals("0");
   assert reader.checkLossless(root).contains("Missing app folder");
   Path folder=Files.createDirectory(root.resolve("lossless"));
   Path file=Files.createFile(folder.resolve("lossless.dll"));
   assert reader.checkLossless(root).contains("Missing or empty");
   Files.writeString(file,"fixture");
   assert reader.checkLossless(root).isEmpty();
   try(var arena=java.lang.foreign.Arena.ofConfined()){
    Path chosen=ProsperoLauncher.findLossless(root);
    assert chosen.equals(file);
    var data=ProsperoLauncher.readLossless(chosen,arena);
    assert data.isDirect()&&data.remaining()==7&&data.capacity()==7;
    assert java.nio.charset.StandardCharsets.UTF_8.decode(data).toString().equals("fixture");
   }
   assert ProsperoLauncher.losslessResult(0).contains("Passed 4");
   for(int i=-1;i>=-10;--i)assert !ProsperoLauncher.losslessResult(i).contains("Passed");
   Files.delete(file);
   Files.createSymbolicLink(file,Files.writeString(root.resolve("other"),"fixture"));
   assert reader.checkLossless(root).contains("Missing or empty");
   Files.delete(file);
   var lib=new ProsperoLibrary(root);
   var vr=lib.add("Approved","26.3",32,"fabric",true);
   byte[] sample=java.util.Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAIAAAACACAIAAABMXPacAAAA+UlEQVR4nO3RQQ0AIAzAwHlBG/LwiIw9ekkFNLk592mxWT+IBwBAOwAA2gEA0A4AgHYAALQDAKAdAADtAABoBwBAOwAA2gEA0A4AgHYAALQDAKAdAADtAABoBwBAOwAA2gEA0A4AgHYAALQDAKAdAADtAABoBwBAOwAA2gEA0A4AgHYAALQDAKAdAADtAABoBwBAOwAA2gEA0A4AgHYAALQDAKAdAADtAABoBwBAOwAA2gEA0A4AgHYAALQDAKAdAADtAABoBwBAOwAA2gEA0A4AgHYAALQDAKAdAADtAABoBwBAOwAA2gEA0A4AgHYAALQDAKAdAADtPgG+RIQ8woTfAAAAAElFTkSuQmCC");
   lib.artwork(vr,sample);
   var reopened=new ProsperoLibrary(root);
   assert reopened.artwork(reopened.instances().getFirst()).equals("2365ad".repeat(1024));
   try{lib.artwork(vr,new byte[]{1,2,3});throw new AssertionError();}catch(java.io.IOException expected){}
   assert java.util.Arrays.equals(lib.artworkBytes(vr),sample);
   var preview=new ProsperoLauncher(null,root,null);
   set(preview,"page",0);
   assert preview.tick(0)[96].length()==6144;
   set(preview,"page",4);set(preview,"detail",vr);set(preview,"cached",null);
   assert preview.tick(0)[96].length()==6144;
   lib.icon(vr,32);assert lib.artwork(vr).isEmpty()&&lib.artworkBytes(vr)==null;
   assert !ProsperoWebPage.HTML.contains("srv-action")&&ProsperoWebPage.HTML.contains("change-icon");
   assert ProsperoHeap.LABELS.get(ProsperoHeap.SIZES.indexOf(6)).contains("tested on PS5")&&ProsperoHeap.LABELS.get(ProsperoHeap.SIZES.indexOf(8)).contains("tested on PS5 Pro");
   System.out.println("PASS icon persistence, invalid image rollback, preview, built-in reset, server removal and memory labels");
   var app=new ProsperoLauncher(null,root,null);
   var bindings=new ProsperoLauncher(null,root,null);
   set(bindings,"page",13);set(bindings,"row",1);
   assert bindings.tick(0)[83].equals("28");
   assert bindings.tick(0x4000)[83].equals("7");
   bindings.tick(0x40);bindings.tick(0x4000);
   assert new ProsperoLibrary(root).settings().inputExtras[0]==1;
   for(int bind=2;bind<=5;bind++){
    set(bindings,"row",bind);
    bindings.tick(0x4000);bindings.tick(0x40);bindings.tick(0x4000);
    assert new ProsperoLibrary(root).settings().inputExtras[bind-1]==ProsperoInput.CODES.get(1);
   }
   set(bindings,"row",0);bindings.tick(0x4000);
   assert java.util.Arrays.equals(new ProsperoLibrary(root).settings().inputExtras,new int[5]);
   System.out.println("PASS keyboard, single/double touchpad and reset persistence");
   var grid=new ProsperoLauncher(null,root,null);
   var items=java.util.stream.IntStream.range(0,32).mapToObj(i->new ProsperoModrinth.Local("Item "+i,"item"+i+".jar","",ProsperoModrinth.Kind.MOD,false)).toList();
   set(grid,"detail",vr);set(grid,"page",12);set(grid,"row",4);
   set(grid,"contentInstalled",true);set(grid,"installedGrid",true);set(grid,"installedIcons",true);
   set(grid,"allInstalled",items);set(grid,"localContent",items);set(grid,"contentTotal",32);
   var icons=grid.tick(0);assert icons[93].equals("16")&&icons[47].equals("[I] Item 15");
   assert grid.tick(0x800)[32].equals("[I] Item 16");
   assert grid.tick(0x100)[32].equals("[I] Item 0");
   assert grid.tick(0x200)[32].equals("[I] Item 16");
   assert grid.tick(0x400)[32].equals("[I] Item 0");
   System.out.println("PASS 16 icon slots and both pairs of shoulder buttons");
   for(String version:java.util.List.of("26.4","26.4.1")){
    assert ProsperoVersions.catalog(version,"release",false);
    for(String loader:java.util.List.of("vanilla","fabric")){
     assert ProsperoLauncher.launchable(version,loader)&&ProsperoLauncher.experimental(version,loader);
    }
    assert !ProsperoLauncher.launchable(version,"neoforge");
   }
   assert !ProsperoLauncher.launchable("26.4","horizon");
   assert ProsperoLauncher.residentJnaPath("libraries/jna-5.19.1-mojang.jar");
   var lookRoot=Files.createDirectory(root.resolve("personalization"));
   var lookLib=new ProsperoLibrary(lookRoot);
   var vanilla=lookLib.add("Java","26.4.1",0,"vanilla",false,false,false);
   var look=new ProsperoLauncher(null,lookRoot,null);
   set(look,"page",4);set(look,"detail",vanilla);set(look,"top",false);
   assert look.tick(0x8000)[11].equals("13");
   assert look.tick(0x2000)[11].equals("4");
   set(look,"page",2);set(look,"row",7);
   String oldBackground=look.tick(0x4000)[75];
   set(look,"row",11);assert look.tick(0x40)[75].equals("13");
   assert look.tick(0x2000)[75].equals(oldBackground);
   look.tick(0x4000);set(look,"row",12);look.tick(0x4000);
   set(look,"row",6);look.tick(0x4000);set(look,"row",7);look.tick(0x4000);
   var savedLook=new ProsperoLibrary(lookRoot).settings();
   assert savedLook.theme==7&&savedLook.background==13;
   System.out.println("PASS Java controller shortcut, wallpaper preview, cancel and theme persistence");
   var rustRoot=Files.createDirectory(root.resolve("rust"));
   var rust=new ProsperoLauncher(null,rustRoot,null);
   set(rust,"versions",java.util.List.of(new ProsperoInstall.Version("26.4","release","",""),new ProsperoInstall.Version("26.4.1","release","","")));
   set(rust,"page",1);set(rust,"row",1);
   var options=rust.tick(0x4000);assert options[83].equals("5")&&options[89].contains("Rust");
   set(rust,"row",4);var draft=rust.tick(0x4000);
   assert draft[23].equals("26.4.1")&&draft[82].contains("Rust");
   set(rust,"row",4);var created=rust.tick(0x4000);
   assert created[6].equals("Open Horizon")&&created[71].equals("HORIZON");
   assert rust.tick(0x4000)[10].equals("WAIT");
   var persisted=new ProsperoLibrary(rustRoot).instances().getFirst();
   assert persisted.horizon()&&!persisted.defaultContentPending&&!persisted.mcvr();
   for(String name:java.util.List.of("horizon.bin","horizon-facts.zip","horizon-wasm-std.wasm"))Files.writeString(rustRoot.resolve(name),"fixture");
   ProsperoLauncher.verifyHorizon(rustRoot);
   System.out.println("PASS 26.4 Java loaders, Horizon selection, persistence and missing-file fallback");
   String uuid="1234567890abcdef1234567890abcdef";
   long now=System.currentTimeMillis();
   var signed=new ProsperoAuth.Session("Example",uuid,"dummy-game-access",now+86400000);
   set(rust,"session",signed);set(rust,"row",2);
   assert rust.tick(0x4000)[6].equals("Open as Example");
   assert new ProsperoLibrary(rustRoot).instances().getFirst().horizonAccount.equals(uuid);
   assert rust.tick(0x4000)[83].endsWith("Off");
   String report=System.getProperty("ps5.report.root");
   System.setProperty("ps5.report.root",rustRoot.toString());
   try{
    Files.writeString(rustRoot.resolve("mcvr-content-example.json"),"""
     [{"category":"mods","id":"test","name":"Native Mod","on":false},
      {"category":"shaders","id":"a","name":"First","on":true},
      {"category":"shaders","id":"b","name":"Second","on":false}]
     """);
    assert rust.tick(0x4000)[83].endsWith("On");
    set(rust,"row",1);assert rust.tick(0x4000)[103].equals("HORIZON");
    set(rust,"row",2);var nativeList=rust.tick(0x4000);
    assert nativeList[82].equals("Horizon / Mods")&&nativeList[83].equals("2");
    set(rust,"row",1);rust.tick(0x4000);
    var shaders=new ProsperoHorizon.Content("shaders","Example");
    shaders.toggle(1);
    assert !shaders.active(shaders.entries.get(0))&&shaders.active(shaders.entries.get(1));
    assert new ProsperoHorizon.Content("mods","Example").labels().get(1).startsWith("On *");
    assert new ProsperoHorizon.Content("mods","Another").entries.isEmpty();
    ProsperoHorizon.request("play","Example");
    assert Files.readString(rustRoot.resolve("mcvr-horizon.request")).equals("play\nExample");
    try{ProsperoHorizon.request("mods","../Test");throw new AssertionError();}catch(java.io.IOException expected){}
    try{ProsperoHorizon.request("other","Example");throw new AssertionError();}catch(java.io.IOException expected){}
    Files.createSymbolicLink(rustRoot.resolve("mcvr-content-link.json"),Path.of("mcvr-content-example.json"));
    try{new ProsperoHorizon.Content("mods","Link");throw new AssertionError();}catch(java.io.IOException expected){}
    rust.tick(0x2000);rust.tick(0x2000);set(rust,"row",2);rust.tick(0x4000);
    Files.writeString(rustRoot.resolve("mcvr-content-example.mods.catalog"),"""
     [{"id":"hud","name":"New HUD"}]
     """);
    var mods=new ProsperoHorizon.Content("mods","Example");
    assert mods.labels().get(2).startsWith("Install");
    mods.toggle(1);assert mods.labels().get(2).startsWith("Queued");
    mods.clear();
    Files.writeString(rustRoot.resolve("mcvr-content-example.json"),"""
     [{"category":"worlds","id":"world1","name":"First","on":false},
      {"category":"settings","id":"scale","name":"Resolution","on":false,"choices":[75,100],"value":100}]
     """);
    var gfx=new ProsperoHorizon.Content("settings","Example");
    assert gfx.labels().get(1).startsWith("100");
    gfx.toggle(0);assert gfx.labels().get(1).startsWith("75 *");
    gfx.toggle(0);assert gfx.pending.size()==0;
    ProsperoHorizon.request("sync","Example","",persisted.id,"worlds");
    var resume=ProsperoLauncher.class.getDeclaredMethod("resumeHorizon");
    resume.setAccessible(true);
    var returned=new ProsperoLauncher(null,rustRoot,null);
    resume.invoke(returned);
    var worlds=returned.tick(0);
    assert worlds[82].equals("Horizon / Worlds")&&worlds[86].contains("First");
    assert ProsperoHorizon.consume("origin").isEmpty();
    try{ProsperoHorizon.request("server","Example","bad\nextra",persisted.id,"");throw new AssertionError();}catch(java.io.IOException expected){}
    System.out.println("PASS native catalog queue, number cycles, safe quick play and return to MCVR settings");
    System.out.println("PASS Horizon settings, native content toggles, shader exclusivity, profile separation and request validation");
   }finally{if(report==null)System.clearProperty("ps5.report.root");else System.setProperty("ps5.report.root",report);}
   Path home=rustRoot.resolve("native"),lease=rustRoot.resolve("lease"),account=home.resolve("accounts/"+uuid+".json");
   ProsperoHorizon.prepare(home,lease,signed,now);
   assert Files.readString(home.resolve("horizon-launcher.txt")).equals("last:Example\n");
   assert Files.readString(home.resolve("splitscreen/profiles/Example/horizon-player.txt")).equals("name:Example\n");
   var guest=com.google.gson.JsonParser.parseString(Files.readString(account)).getAsJsonObject();
   assert guest.get("refresh_token").getAsString().isEmpty();
   assert guest.get("minecraft_token").getAsString().equals("dummy-game-access");
   assert guest.get("expires_at").getAsLong()==(now+86400000)/1000;
   assert !Files.readString(lease).contains("dummy-game-access");
   assert Files.getPosixFilePermissions(account).equals(java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
   ProsperoHorizon.cleanup(home,lease);
   assert Files.notExists(account)&&Files.notExists(lease);
   try{ProsperoHorizon.prepare(home,lease,signed,now+80000000);throw new AssertionError();}
   catch(ProsperoHorizon.Refused expected){assert Files.notExists(account);}
   ProsperoHorizon.prepare(home,lease,signed,now);
   Files.writeString(account,"native-login");
   ProsperoHorizon.cleanup(home,lease);
   ProsperoHorizon.prepare(home,lease,signed,now);
   assert Files.readString(account).equals("native-login")&&Files.notExists(lease);
   Files.delete(account);
   Files.createSymbolicLink(account,rustRoot.resolve("external"));
   try{ProsperoHorizon.prepare(home,lease,signed,now);throw new AssertionError();}
   catch(java.io.IOException expected){assert Files.notExists(rustRoot.resolve("external"));}
   Files.delete(account);
   System.out.println("PASS Horizon opt-in, preselection, session lifetime, private mode, cleanup and existing login preservation");
   var memory=new ProsperoLauncher(null,root,null);
   set(memory,"page",10);set(memory,"dropdownKind",13);set(memory,"row",4);
   String[] bottom=memory.tick(0x40);
   assert bottom[83].equals("6") && bottom[84].equals("0") && bottom[89].contains("8 GB") && bottom[90].contains("10 GB");
   var settings=new ProsperoLauncher(null,root,null);
   set(settings,"page",2);set(settings,"row",11);
   String[] check=settings.tick(0);
   assert check[83].equals("12")&&check[84].equals("6")&&check[1].equals("OFF")&&check[87].equals("Not found");
   String[] refreshed=settings.tick(0x4000);
   assert refreshed[87].equals("Not found")&&refreshed[83].equals("12");
   set(app,"detail",vr);set(app,"page",12);set(app,"row",38);
   assert app.tick(0)[95].equals("Apply VR preset");
   app.tick(0x20);app.tick(0x4000);
   var f=waitIdle(app);
   assert f[103].equals("APPROVED")&&f[83].equals("11"):f[103]+" "+f[2];
   assert f[111].equals("[ ] Sodium")&&f[92].equals("Search approved");
   assert f[107].contains("Fabric MCVR");
   app.tick(0x20);app.tick(0x4000);
   assert waitIdle(app)[103].equals("INSTALLED");
   int click=(1<<28)|(12<<20)|(3<<16)|0x8000;
   assert app.tick(click|3)[123].equals("GRID");
   assert app.tick(click|3)[123].equals("ICONS");
   assert app.tick(0)[32].startsWith("[");
   assert app.tick(click|3)[123].equals("LIST");
   assert app.tick(click|4)[85].equals("Enable for this instance");
   app.tick(0x4000);waitIdle(app);assert vr.hybrid;
   assert app.tick(click|4)[85].equals("Disable for this instance");
   app.tick(0x4000);waitIdle(app);assert vr.psvr2&&!vr.couch;
   app.tick(click|36);
   assert waitIdle(app)[103].equals("APPROVED");
   assert app.tick(click|39)[95].equals("Confirm preset");
   assert app.tick(0x80)[95].equals("Apply VR preset");
   var actions=app.tick(click|4);
   assert actions[11].equals("10")&&actions[82].contains("Sodium")&&actions[85].equals("Add to queue");
   assert app.tick(0x2000)[111].equals("[ ] Sodium");
   app.tick(click|4);assert app.tick(0x4000)[111].equals("[X] Sodium");
   app.tick(click|4);assert app.tick(0x4000)[111].equals("[ ] Sodium");
   app.tick(click|5);app.tick(0x2000);
   app.tick(click|37);waitIdle(app);app.tick(click|36);waitIdle(app);
   app.tick(0x40);assert app.tick(0x40)[15].equals("5");
   Path mods=Files.createDirectories(lib.game(vr).resolve("mods"));
   try(var zip=new java.util.zip.ZipOutputStream(Files.newOutputStream(mods.resolve("local.jar")))){
    zip.putNextEntry(new java.util.zip.ZipEntry("fabric.mod.json"));
    zip.write("{\"id\":\"sample\",\"version\":\"1.2\",\"depends\":{\"minecraft\":\"26.3\"}}".getBytes());
   }
   app.tick(click|37);var files=waitIdle(app);assert files[111].equals("[I] local.jar"):files[111];
   assert app.tick(click|4)[85].equals("Disable mod");
   app.tick(0x4000);assert waitIdle(app)[111].equals("[D] local.jar");
   app.tick(click|4);app.tick(0x40);app.tick(0x4000);
   var requirements=waitIdle(app);
   assert requirements[82].contains("1.2")&&requirements[85].contains("minecraft"):requirements[2];
   app.tick(0x2000);
   app.tick(click|4);app.tick(0x40);app.tick(0x40);app.tick(0x40);
   assert app.tick(0x4000)[11].equals("14");
   assert app.tick(0x2000)[111].equals("[D] local.jar");
   assert Files.exists(mods.resolve("local.jar.disabled"));
   app.tick(click|2);var enabled=app.tick(0);assert enabled[93].equals("2")&&enabled[112].contains("Organiz Inventory"):enabled[112];
   app.tick(click|2);assert app.tick(0)[93].equals("2");
   app.tick(0x2000);
   var open=ProsperoLauncher.class.getDeclaredMethod("openContent",ProsperoModrinth.Kind.class);
   open.setAccessible(true);open.invoke(app,ProsperoModrinth.Kind.MOD);
   var restored=waitIdle(app);assert restored[103].equals("INSTALLED")&&restored[124].equals("Disabled"):restored[11]+" "+restored[103]+" "+restored[124]+" "+restored[2];
   var couch=lib.add("Couch","26.3",32,"fabric",false,true);
   var tv=new ProsperoLauncher(null,root,null);
   set(tv,"detail",couch);set(tv,"page",12);set(tv,"row",38);
   tv.tick(0x20);tv.tick(0x4000);
   var menu=waitIdle(tv);
   assert menu[95].equals("Apply shader preset") && menu[111].equals("[ ] Sodium");
   assert menu[112].equals("[ ] FerriteCore") && menu[113].equals("[ ] Mod Menu");
   assert tv.tick(click|39)[95].equals("Confirm preset");
   var client=new ProsperoModrinth(new ProsperoDownloads(url->{
    if(!url.contains("modpack"))throw new java.io.IOException("Expected modpack search");
    return new java.io.ByteArrayInputStream("""
      {"hits":[{"project_id":"MockPack","title":"Demo","description":"Test pack","downloads":123}],"total_hits":1}
      """.getBytes());
   }));
   set(tv,"modrinth",client);
   tv.tick(click|37);waitIdle(tv);
   assert tv.tick(0x20)[15].equals("40");
   tv.tick(click|40);
   var packs=waitIdle(tv);
   assert packs[103].equals("PACKS")&&packs[111].equals("[ ] Demo"):packs[2];
   assert tv.tick(click|4)[2].contains("Press X again");
   assert tv.tick(0x2000)[11].equals("12");
   tv.tick(click|36);assert waitIdle(tv)[103].equals("APPROVED");
   System.out.println("PASS modpack tab, pointer, confirmation and cancel");
   System.out.println("PASS fixed tabs, remembered selection, mod actions, disabled filter, uninstall cancel and presets");
  }finally{
   try(var paths=Files.walk(root)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.delete(p);}
  }
 }
}
