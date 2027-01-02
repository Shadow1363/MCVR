import com.google.gson.*;
import java.util.*;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardOpenOption.*;

/** Adapter for Prospero Horizon alpha.4's accounts.rs and profiles.rs.
 * An opt-in guest session only. Never pass a Microsoft refresh token to another client. */
final class ProsperoHorizon {
 private static void write(Path path,String data)throws IOException{
  ProsperoStorageRoot.noLinks(path.getParent());
  Path tmp=Files.createTempFile(path.getParent(),"mcvr-", ".new");
  try{
   Files.writeString(tmp,data,WRITE,TRUNCATE_EXISTING,NOFOLLOW_LINKS);
   Files.move(tmp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
  }finally{Files.deleteIfExists(tmp);}
 }
 static void request(String action,String player)throws IOException{request(action,player,"","","");}
 static void request(String action,String player,String target,String instance,String category)throws IOException{
  if(!Set.of("mods","packs","shaders","sync","world","server","play").contains(action)||!player.matches("[A-Za-z0-9_]{0,16}")||
    target.length()>512||target.chars().anyMatch(Character::isISOControl)||!instance.matches("[A-Za-z0-9_-]{0,64}"))throw new IOException("Invalid Horizon request");
  if(!target.isEmpty()!=Set.of("world","server").contains(action))throw new IOException("Missing destination");
  Files.deleteIfExists(marker().resolveSibling("mcvr-horizon.result"));
  write(marker().resolveSibling("mcvr-horizon.origin"),String.join("\n",instance,category,player));
  write(marker().resolveSibling("mcvr-horizon.request"),action+"\n"+player+(target.isEmpty()?"":"\n"+target));
 }
 static String consume(String part)throws IOException{
  var path=marker().resolveSibling("mcvr-horizon."+part);
  String text=read(path,"");
  Files.deleteIfExists(path);
  return text;
 }
 private static String read(Path path,String fallback)throws IOException{
  if(!Files.exists(path,NOFOLLOW_LINKS))return fallback;
  ProsperoStorageRoot.noLinks(path);
  if(!Files.isRegularFile(path,NOFOLLOW_LINKS)||Files.size(path)>2097152)throw new IOException("Invalid Horizon index");
  return Files.readString(path);
 }
 static final class Content{
  record Entry(String key,String label,boolean on){}
  record Range(int saved,List<Integer> choices){
   int current(String key,JsonObject changes){
    for(int n:choices)if(changes.has(key+"="+n))return n;
    return saved;
   }
   void advance(String key,JsonObject changes){
    int value=current(key,changes);
    for(int n:choices)changes.remove(key+"="+n);
    int next=choices.get((choices.indexOf(value)+1)%choices.size());
    if(next!=saved)changes.addProperty(key+"="+next,true);
   }
  }
  final Map<String,Range> ranges=new HashMap<>();
  final String category;
  final boolean downloads;
  final List<Entry> entries=new ArrayList<>();
  final JsonObject pending;
  final Path file;
  Content(String category,String player)throws IOException{
   this.category=category;
   downloads=Set.of("mods","packs","shaders").contains(category);
   if(player.isEmpty()){
    String last=read(HOME.resolve("horizon-launcher.txt"),"").strip();
    player=last.lines().map(String::strip).filter(s->s.startsWith("last:")).map(s->s.substring(5)).findFirst().orElse("");
   }
   if(!player.matches("[A-Za-z0-9_]{0,16}"))throw new IOException("Check your Horizon profile");
   String base="mcvr-content-"+player.toLowerCase(Locale.ROOT);
   file=marker().resolveSibling(base+".pending");
   pending=JsonParser.parseString(read(file,"{}")).getAsJsonObject();
   for(var value:JsonParser.parseString(read(file.resolveSibling(base+".json"),"[]")).getAsJsonArray()){
    var item=value.getAsJsonObject();
    if(category.equals("settings")&&category.equals(item.get("category").getAsString())&&item.has("choices")){
     List<Integer> values=new ArrayList<>();
     for(var choice:item.getAsJsonArray("choices"))values.add(choice.getAsInt());
     if(!values.isEmpty())ranges.put("settings/"+item.get("id").getAsString(),new Range(item.get("value").getAsInt(),values));
    }
    if(category.equals(item.get("category").getAsString()))
     entries.add(new Entry(category+"/"+item.get("id").getAsString(),item.get("name").getAsString().replaceAll("\\p{Cntrl}"," "),item.get("on").getAsBoolean()));
   }
   if(downloads)for(var value:JsonParser.parseString(read(file.resolveSibling(base+"."+category+".catalog"),"[]")).getAsJsonArray()){
    var item=value.getAsJsonObject();
    entries.add(new Entry("get/"+category+"/"+item.get("id").getAsString(),item.get("name").getAsString().replaceAll("\\p{Cntrl}"," "),false));
   }
  }
  boolean active(Entry e){return pending.has(e.key)?pending.get(e.key).getAsBoolean():e.on;}
  boolean quick(){return category.equals("worlds")||category.equals("servers");}
  String title(){return "Horizon / "+switch(category){
   case "mods"->"Mods";case "packs"->"Resource packs";case "worlds"->"Worlds";case "servers"->"Servers";
   case "skins"->"Skins";case "settings"->"Controls and graphics";default->"Shaders";};}
  List<String> labels(){
   List<String> out=new ArrayList<>();
   out.add(downloads?"Refresh catalog and return":"Refresh profile and return");
   for(var e:entries){
    String status=quick()?(category.equals("worlds")?"Play":"Join"):e.key.startsWith("get/")?(active(e)?"Queued":"Install"):
      (active(e)?"On":"Off")+(pending.has(e.key)?" *":"");
    Range range=ranges.get(e.key);
    if(range!=null){
     int value=range.current(e.key,pending);
     status=value+(value==range.saved?"":" *");
    }
    out.add(status+"  /  "+e.label);
   }
   if(pending.size()>0){out.add("Apply changes and return");out.add("Clear all pending changes");}
   return out;
  }
  void clear()throws IOException{Files.deleteIfExists(file);pending.keySet().clear();}
  void set(Entry e,boolean on){if(e.on==on)pending.remove(e.key);else pending.addProperty(e.key,on);}
  void toggle(int index)throws IOException{
   Entry e=entries.get(index);
   boolean on=!active(e);
   var before=pending.deepCopy();
   if(ranges.containsKey(e.key))ranges.get(e.key).advance(e.key,pending);
   else{
    if(category.equals("skins"))on=true;
    if(on&&(category.equals("shaders")||category.equals("skins")))for(var other:entries)set(other,false);
    set(e,on);
   }
   try{
    if(pending.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8).length>262144)throw new IOException("Apply changes first");
    write(file,pending.toString());
   }catch(IOException fail){pending.keySet().clear();before.entrySet().forEach(v->pending.add(v.getKey(),v.getValue()));throw fail;}
  }
 }
 static final Path HOME=Path.of("/data/horizon");
 static Path marker(){return Path.of(System.getProperty("ps5.report.root","/download0"),"mcvr-horizon-lease");}
 static final class Refused extends IOException {Refused(String message){super(message);}}
 private static String hash(byte[] bytes)throws Exception {
  return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
 }
 private static void directory(Path path)throws IOException{
  ProsperoStorageRoot.noLinks(path);
  Files.createDirectories(path);
  ProsperoStorageRoot.noLinks(path);
 }
 private static void privateFile(Path file)throws IOException{
  var mode=PosixFilePermissions.fromString("rw-------");
  Files.createFile(file,PosixFilePermissions.asFileAttribute(mode));
  if(!Files.getPosixFilePermissions(file,NOFOLLOW_LINKS).equals(mode))
   throw new IOException("Private storage unavailable");
 }
 // Delete only the exact bytes we wrote. An independently renewed account must survive.
 static void cleanup(Path home,Path lease)throws Exception{
  ProsperoStorageRoot.noLinks(lease);
  if(Files.notExists(lease,NOFOLLOW_LINKS))return;
  if(!Files.isRegularFile(lease,NOFOLLOW_LINKS)||Files.size(lease)>128)throw new IOException();
  String record=Files.readString(lease);
  if(!record.matches("[a-f0-9]{32} [a-f0-9]{64}"))throw new IOException();
  Path account=home.resolve("accounts").resolve(record.substring(0,32)+".json");
  ProsperoStorageRoot.noLinks(account);
  if(!Files.notExists(account,NOFOLLOW_LINKS)){
   if(!Files.isRegularFile(account,NOFOLLOW_LINKS))throw new IOException();
   if(Files.size(account)<=65536&&hash(Files.readAllBytes(account)).equals(record.substring(33)))
    Files.delete(account);
  }
  Files.delete(lease);
 }
 private static void select(Path home,String name)throws Exception{
  Path first=home.resolve("horizon-player.txt");
  ProsperoStorageRoot.noLinks(first);
  final String profileName=name;
  boolean primary=Files.isRegularFile(first,NOFOLLOW_LINKS)&&Files.size(first)<4096&&
   Files.readString(first).lines().anyMatch(line->line.equalsIgnoreCase("name:"+profileName));
  if(!primary){
   Path profiles=home.resolve("splitscreen/profiles");
   directory(profiles);
   Path folder=profiles.resolve(name);
   try(var entries=Files.newDirectoryStream(profiles)){
    for(Path item:entries)if(item.getFileName().toString().equalsIgnoreCase(name)){folder=item;break;}
   }
   directory(folder);
   if(!Files.notExists(folder.resolve(".hidden"),NOFOLLOW_LINKS))
    throw new Refused("This Horizon profile is hidden. Restore it in Horizon first.");
   Path player=folder.resolve("horizon-player.txt");
   if(Files.notExists(player,NOFOLLOW_LINKS))Files.writeString(player,"name:"+name+"\n",CREATE_NEW);
   name=folder.getFileName().toString();
  }
  Path last=home.resolve("horizon-launcher.txt");
  ProsperoStorageRoot.noLinks(last);
  Path temp=Files.createTempFile(home,".mcvr-profile-", ".tmp");
  try{
   Files.writeString(temp,"last:"+name+"\n",WRITE,TRUNCATE_EXISTING,NOFOLLOW_LINKS);
   Files.move(temp,last,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
  }finally{Files.deleteIfExists(temp);}
 }
 static void prepare(Path home,Path lease,ProsperoAuth.Session session,long now)throws Exception{
  String id=session.id.toLowerCase(Locale.ROOT);
  if(!id.matches("[a-f0-9]{32}")||!session.name.matches("[A-Za-z0-9_]{1,16}")||session.accessToken().isBlank())
   throw new Refused("Select a verified Minecraft account.");
  cleanup(home,lease);
  Path accounts=home.resolve("accounts");
  directory(accounts);
  Path target=accounts.resolve(id+".json");
  ProsperoStorageRoot.noLinks(target);
  if(!Files.notExists(target,NOFOLLOW_LINKS)){
   // Respect the native client's existing login and independent renewal.
   if(!Files.isRegularFile(target,NOFOLLOW_LINKS))throw new IOException();
   select(home,session.name);return;
  }
  // Horizon attempts renewal within six hours. It has a separate OAuth client.
  if(session.expiresAtSeconds()<=now/1000+6*3600+120)
   throw new Refused("Minecraft session too short. Reopen MCVR to refresh or turn MCVR login off.");
  select(home,session.name);
  var json=new JsonObject();
  json.addProperty("name",session.name);json.addProperty("uuid",id);
  json.addProperty("refresh_token","");json.addProperty("minecraft_token",session.accessToken());
  json.addProperty("expires_at",session.expiresAtSeconds());
  byte[] data=json.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
  if(data.length>65536)throw new IOException();
  // Keep only a checksum and UUID in the app's private cleanup record.
  Files.writeString(lease,id+" "+hash(data),CREATE_NEW,WRITE);
  try{
   privateFile(target);
   try{Files.write(target,data,WRITE,NOFOLLOW_LINKS);}
   catch(Exception failure){Files.deleteIfExists(target);throw failure;}
  }catch(Exception failure){Files.deleteIfExists(lease);throw failure;}
 }
}
