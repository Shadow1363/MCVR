import com.google.gson.JsonObject;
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
