import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import com.google.gson.JsonParser;

public class HomeTileTest {
 static String[] choose(ProsperoLauncher app,int action)throws Exception{
  String[] menu=app.tick(0x1000);
  assert menu[82].contains("PS5 Home"):menu[82];
  for(int n=0;n<action;n++)app.tick(0x40);
  return app.tick(0x4000);
 }
 public static void main(String[] args)throws Exception{
  System.setProperty("mcvr.experimental.standalone","true");
  var root=Files.createTempDirectory("mcvr-home").toRealPath();
  try{
   var lib=new ProsperoLibrary(root);
   var i=lib.add("Family Co-op","26.3",32,"fabric",false,true,true);
   lib.ready(i,true);
   UUID guest=UUID.randomUUID();
   var config=Files.createDirectories(lib.game(i).resolve("config")).resolve("couchcraft-profiles.json");
   Files.writeString(config,"{profiles:[{id:'"+guest+"',name:'GuestOne'}]}");
   var fake=new GuestAccountTest.Fake();
   var app=new ProsperoLauncher(new ProsperoAuth(fake,fake),root,url->{throw new IOException("fixture");});
   GuestAccountTest.set(app,"detail",i);
   GuestAccountTest.set(app,"page",4);GuestAccountTest.set(app,"top",false);
   GuestAccountTest.set(app,"session",GuestAccountTest.user(GuestAccountTest.HOST));
   new ProsperoGuestAccounts(lib,i).save(guest,GuestAccountTest.HOST,GuestAccountTest.user(GuestAccountTest.FIRST),"fixture-refresh");
   app.enableSeat(1,guest,GuestAccountTest.user(GuestAccountTest.FIRST));
   assert choose(app,1)[107].equals("PS5 Home");
   var plan=ProsperoTile.load(root,i.id);
   assert plan.guests().equals(Map.of(1,guest));
   assert !Files.readString(ProsperoTile.file(root,i.id)).contains("fixture-refresh");
   assert ProsperoTile.save(lib,i,plan.host(),plan.guests()).equals(plan);
   var legacy=new ProsperoTile.Plan(i.id,"PPSA91001",plan.host(),plan.guests());
   Files.writeString(ProsperoTile.file(root,i.id),ProsperoTile.JSON.toJson(legacy));
   choose(app,5);
   var retry=ProsperoTile.load(root,i.id);
   assert retry.title().matches("PPSA99[2-8][0-9]{2}")&&retry.guests().equals(legacy.guests());
   var next=ProsperoTile.save(lib,i,plan.host(),Map.of(),true);
   assert !next.title().equals(retry.title())&&next.guests().equals(plan.guests());
   System.out.println("PASS legacy tile recreation and repeated new IDs with saved guest seats");
   try{ProsperoTile.load(root,"../not-an-instance");throw new AssertionError();}catch(IOException expected){}
   var requests=Files.createDirectory(root.resolve("requests"));
   var marker=requests.resolve(".mcvr-next-"+i.id);
   Files.writeString(marker,"MCVR");
   Files.setLastModifiedTime(marker,java.nio.file.attribute.FileTime.fromMillis(System.currentTimeMillis()-125000));
   assert ProsperoTile.consumeRequest(requests,lib,System.currentTimeMillis())==null&&!Files.exists(marker);
   Files.writeString(marker,"MCVR");
   assert i.id.equals(ProsperoTile.consumeRequest(requests,lib,System.currentTimeMillis()));
   assert ProsperoTile.consumeRequest(requests,lib,System.currentTimeMillis())==null;
   var unrelated=Files.writeString(root.resolve("keep"),"MCVR");
   Files.createSymbolicLink(marker,unrelated);
   assert ProsperoTile.consumeRequest(requests,lib,System.currentTimeMillis())==null&&Files.isSymbolicLink(marker);
   choose(app,2);
   GuestAccountTest.set(app,"tileConfirm",true);
   GuestAccountTest.set(app,"cached",null);
   assert app.tick(0)[107].contains("Open Family")&&fake.refreshes==0;
   app.tick(0x2000);assert fake.refreshes==0;
   choose(app,2);
   GuestAccountTest.set(app,"tileConfirm",true);
   app.tick(0x4000);
   System.out.println("PASS single-use home handoff, expiry, symlink rejection, confirm and cancel");
   app.tick(0);
   var end=GuestAccountTest.waitFor(app,false);
   assert fake.devices==0&&fake.refreshes==1:fake.refreshes;
   assert end[107].equals("PS5 debug / game files"):Arrays.toString(end);
   assert !"LAUNCH".equals(end[10]);
   fake.owns=false;
   choose(app,2);app.tick(0);end=GuestAccountTest.waitFor(app,false);
   assert end[107].equals("PS5 debug / P2 sign-in"):end[107];
   GuestAccountTest.set(app,"session",GuestAccountTest.user("3".repeat(32)));
   choose(app,2);assert app.tick(0)[107].equals("PS5 debug / host sign-in");
   choose(app,4);assert !Files.exists(ProsperoTile.file(root,i.id));
   System.out.println("PASS home shortcut saves, checked guest refresh, changed host, failed ownership, failed files and revoke");
   if(args.length>0){
    var source=Path.of(args[0]);
    var files=ProsperoTile.files(source,i,plan);
    var param=JsonParser.parseString(new String(files.get("sce_sys/param.json"))).getAsJsonObject();
    var original=JsonParser.parseString(Files.readString(source.resolve("sce_sys/param.json"))).getAsJsonObject();
    for(String key:List.of("attribute","attribute2","attribute3","downloadDataSize"))assert param.get(key).equals(original.get(key));
    assert param.get("titleId").getAsString().equals(plan.title());
    assert param.getAsJsonObject("localizedParameters").getAsJsonObject("en-US").get("titleName").getAsString().equals(i.name);
    for(var value:files.values()){
     String text=new String(value);
     assert !text.contains("fixture-refresh")&&!text.contains(guest.toString())&&!text.contains(plan.host());
    }
    var home=Files.createDirectory(root.resolve("home"));
    assert ProsperoTile.install(source,home,plan,files);
    var target=home.resolve(plan.title());
    assert Files.mismatch(target.resolve("eboot.bin"),source.resolve("eboot.bin"))==-1;
    assert Files.isExecutable(target.resolve("sce_module/libc.prx"));
    assert Files.exists(target.resolve("assets/java25/lib/modules"));
    assert !Files.exists(target.resolve("forwarder.json"));
    assert ProsperoTile.standalone(target).equals(i.id)&&ProsperoTile.standalone(source)==null;
    assert !ProsperoTile.install(source,home,plan,files);
    assert ProsperoTile.tiles(home,i.id).equals(List.of(plan.title()));
    var zip=root.resolve("export.zip");
    ProsperoTile.archive(source,plan.title(),files,Files.newOutputStream(zip));
    try(var in=new ZipFile(zip.toFile())){
     assert in.size()==ProsperoTile.runtime(source).size()+3;
     assert in.getEntry(plan.title()+"/eboot.bin").getSize()==Files.size(target.resolve("eboot.bin"));
    }
    Path keep=Files.writeString(target.resolve("world.dat"),"keep");
    try{ProsperoTile.remove(source,home,i.id,plan.title());throw new AssertionError();}catch(IOException expected){}
    assert Files.exists(keep)&&Files.exists(target.resolve("eboot.bin"));
    Files.delete(keep);
    Files.createSymbolicLink(keep,unrelated);
    try{ProsperoTile.remove(source,home,i.id,plan.title());throw new AssertionError();}catch(IOException expected){}
    Files.delete(keep);
    try{ProsperoTile.remove(source,home,UUID.randomUUID().toString(),plan.title());throw new AssertionError();}catch(IOException expected){}
    ProsperoTile.remove(source,home,i.id,plan.title());
    assert !Files.exists(target)&&Files.exists(unrelated);
    Files.createDirectories(target.resolve("sce_sys"));
    Files.write(target.resolve("mcvr-instance"),files.get("mcvr-instance"));
    param.addProperty("contentId","UP9000-"+plan.title()+"_00-PS5FORWARDER0000");
    Files.writeString(target.resolve("sce_sys/param.json"),param.toString());
    Files.writeString(target.resolve("forwarder.json"),"{}");
    assert ProsperoTile.tiles(home,i.id).contains(plan.title());
    ProsperoTile.remove(source,home,i.id,plan.title());
    assert !Files.exists(target);
    System.out.println("PASS full runtime, standalone boot ID, account isolation, ZIP, duplicate, guarded removal, legacy removal");
   }
  }finally{try(var files=Files.walk(root)){for(Path f:files.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(f);}}
 }
}
