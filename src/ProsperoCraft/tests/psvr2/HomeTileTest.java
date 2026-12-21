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
    var files=ProsperoTile.files(Path.of(args[0]),i,plan);
    assert files.get("eboot.bin").length>0&&files.get("sce_module/libc.prx").length>0;
    assert new String(files.get("mcvr-instance")).equals(i.id);
    var param=JsonParser.parseString(new String(files.get("sce_sys/param.json"))).getAsJsonObject();
    assert param.get("downloadDataSize").getAsInt()==256;
    assert param.get("contentId").getAsString().equals("UP9000-"+plan.title()+"_00-PS5FORWARDER0000");
    for(String key:List.of("attribute","attribute2","attribute3"))assert param.get(key).getAsInt()==0;
    assert param.get("titleId").getAsString().equals(plan.title());
    assert param.getAsJsonObject("localizedParameters").getAsJsonObject("en-US").get("titleName").getAsString().equals(i.name);
    var zip=ProsperoTile.archive(plan.title(),files);
    try(var in=new ZipInputStream(new ByteArrayInputStream(zip))){
     for(ZipEntry e;(e=in.getNextEntry())!=null;){
      assert e.getName().startsWith(plan.title()+"/");
      String text=new String(in.readAllBytes());
      assert !text.contains("fixture-refresh")&&!text.contains(guest.toString())&&!text.contains(plan.host());
      if(e.getName().endsWith("forwarder.json"))assert text.contains("PPSA73642")&&text.contains(i.id);
     }
    }
    var home=Files.createDirectory(root.resolve("home"));

    assert ProsperoTile.install(home,plan,files);
    var target=home.resolve(plan.title());
    for(var item:files.entrySet())assert Arrays.equals(Files.readAllBytes(target.resolve(item.getKey())),item.getValue());
    assert Files.isExecutable(target.resolve("sce_module/libc.prx"));
    assert !ProsperoTile.install(home,plan,files);
    var other=ProsperoTile.files(Path.of(args[0]),i,next);
    assert ProsperoTile.install(home,next,other);
    assert Files.exists(target.resolve("eboot.bin"));
    System.out.println("PASS tile title, launch args, account isolation, executable and collision protection");
   }
  }finally{try(var files=Files.walk(root)){for(Path f:files.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(f);}}
 }
}
