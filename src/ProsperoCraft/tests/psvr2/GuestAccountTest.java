import java.nio.file.*;
import java.util.*;
import com.google.gson.JsonParser;

public class GuestAccountTest {
 static final String HOST="0".repeat(32), FIRST="1".repeat(32);
 static final class Fake implements ProsperoAuth.Transport, ProsperoAuth.Clock {
  int devices,refreshes; boolean block,owns=true;
  public long millis(){return System.currentTimeMillis();}
  public void sleep(long ms)throws InterruptedException{if(block)Thread.sleep(15000);}
  public ProsperoAuth.Reply send(ProsperoAuth.Endpoint ep,String method,String type,String body,String bearer){
   String json=switch(ep){
    case DEVICE->{devices++;yield "{device_code:'fixture',user_code:'TEST1234',verification_uri:'https://www.microsoft.com/link',expires_in:900}";}
    case TOKEN->{if(body.contains("grant_type=refresh_token"))refreshes++;yield "{access_token:'fixture-access',refresh_token:'fixture-refresh'}";}
    case XBOX,XSTS->"{Token:'fixture-xbox',DisplayClaims:{xui:[{uhs:'123'}]}}";
    case MINECRAFT->"{access_token:'fixture-game',expires_in:3600}";
    case LICENSE->owns?"{items:[{name:'game_minecraft'}]}":"{items:[]}";
    case PROFILE->"{name:'VerifiedOne',id:'"+FIRST+"'}";
   };
   return new ProsperoAuth.Reply(200,JsonParser.parseString(json).getAsJsonObject(),ep);
  }
 }
 static void set(ProsperoLauncher app,String name,Object value)throws Exception{
  var f=ProsperoLauncher.class.getDeclaredField(name);f.setAccessible(true);f.set(app,value);
 }
 static String[] waitFor(ProsperoLauncher app,boolean code)throws Exception{
  for(int i=0;i<300;i++){
   var f=app.tick(0);
   if(code?f[3].equals("TEST1234"):!f[64].equals("BUSY"))return f;
   Thread.sleep(10);
  }
  throw new AssertionError("Timed out");
 }
 static ProsperoAuth.Session user(String id){return new ProsperoAuth.Session("Fixture",id,"fixture-game",Long.MAX_VALUE);}
 public static void main(String[] args)throws Exception{
  var root=Files.createTempDirectory("mcvr-guest-check").toRealPath();
  try{
   var lib=new ProsperoLibrary(root);
   var instance=lib.add("Family","26.3",32,"fabric",false,true);
   var config=Files.createDirectories(lib.game(instance).resolve("config")).resolve("couchcraft-profiles.json");
   UUID a=UUID.randomUUID(),b=UUID.randomUUID(),c=UUID.randomUUID(),d=UUID.randomUUID();
   String profiles="{profiles:[{id:'"+a+"',name:'GuestOne'},{id:'"+b+"',name:'GuestTwo'},{id:'"+c+"',name:'GuestThree'},{id:'"+d+"',name:'GuestFour'}]}";
   Files.writeString(config,profiles);
   var fake=new Fake();var app=new ProsperoLauncher(new ProsperoAuth(fake,fake),root,null);
   set(app,"detail",instance);set(app,"page",4);set(app,"row",2);set(app,"top",false);set(app,"session",user(HOST));
   assert app.tick(0x40)[71].equals("COUCH");
   assert app.tick(0x4000)[85].contains("GuestOne");
   fake.block=true;app.tick(0x4000);
   var screen=waitFor(app,true);
   assert screen[71].equals("GUEST")&&screen[5].equals("GuestOne");
   app.tick(0x2000);waitFor(app,false);
   assert !ProsperoGuestAccounts.store(lib,instance).exists();
   fake.block=false;fake.owns=false;
   app.tick(0x4000);app.tick(0x4000);waitFor(app,false);
   assert !ProsperoGuestAccounts.store(lib,instance).exists();
   fake.owns=true;app.tick(0x4000);app.tick(0x4000);
   var linked=waitFor(app,false);assert linked[2].contains("VerifiedOne"):linked[2];
   assert linked[5].equals("Fixture")&&linked[3].isEmpty();
   assert app.tick(0x4000)[85].startsWith("Verify");
   app.tick(0x4000);waitFor(app,false);
   assert fake.refreshes==1;
   app.tick(0x4000);
   for(int i=0;i<5;i++)app.tick(0x40);
   app.tick(0x4000);
   var enabled=waitFor(app,false);
   assert enabled[2].contains("P2 online enabled"):enabled[2];
   assert fake.refreshes==2;
   assert ProsperoLauncher.takeCouchUser()==null;
   Files.writeString(config,profiles.replace("GuestOne","Renamed"));
   var manager=new ProsperoGuestAccounts(lib,instance);
   assert manager.actions().getFirst().label().contains("Renamed / VerifiedOne");
   for(String duplicate:List.of(FIRST,HOST)){
    try{manager.save(b,HOST,user(duplicate),"fixture-refresh");throw new AssertionError();}
    catch(ProsperoGuestAccounts.Problem expected){}
   }
   manager.save(b,HOST,user("2".repeat(32)),"fixture-refresh");
   manager.save(c,HOST,user("3".repeat(32)),"fixture-refresh");
   try{manager.checkCapacity(d);throw new AssertionError();}catch(ProsperoGuestAccounts.Problem expected){}
   manager.publishNames(HOST);
   assert "VerifiedOne".equals(System.getProperty(ProsperoGuestAccounts.DISPLAY+a));
   assert !new ProsperoAccountStore(root).exists();
   var copy=lib.duplicate(instance,(text,done,size)->{},()->false);
   assert !ProsperoGuestAccounts.store(lib,copy).exists();
   try(var paths=Files.walk(root)){
    for(var path:paths.filter(Files::isRegularFile).toList()){
     String data=new String(Files.readAllBytes(path),java.nio.charset.StandardCharsets.ISO_8859_1);
     assert !data.contains("fixture-refresh")&&!data.contains("fixture-game");
    }
   }
   manager.unlink(b);manager.unlink(c);
   app.tick(0x4000);
   for(int i=0;i<4;i++)app.tick(0x40);
   assert app.tick(0x4000)[82].startsWith("Unlink");
   app.tick(0x40);app.tick(0x4000);
   assert !ProsperoGuestAccounts.store(lib,instance).exists();
   System.out.println("PASS guest device flow, cancellation, ownership, host isolation, refresh, rename, limits, duplicates and unlink");
  }finally{
   try(var paths=Files.walk(root)){for(var path:paths.sorted(Comparator.reverseOrder()).toList())Files.delete(path);}
  }
 }
}
