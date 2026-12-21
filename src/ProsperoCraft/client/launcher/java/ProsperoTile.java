// SPDX-License-Identifier: GPL-3.0-or-later
import com.google.gson.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import static java.nio.charset.StandardCharsets.UTF_8;

/** The public tile contains presentation data and an instance UUID only.
 * Sign-in and seat selection stay inside MCVR's private library. */
final class ProsperoTile {
 static final Path APP=Path.of("/app0"), HOME=Path.of("/data/homebrew");
 static final Gson JSON=new Gson();
 record Plan(String instance,String title,String host,Map<Integer,UUID> guests){}
 static Path file(Path root,String id)throws IOException{
  if(id==null||!id.matches("[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}"))throw new IOException("Invalid instance ID");
  return root.resolve(".home-"+id+".json");
 }
 // Only offer a local handoff for an already saved instance. Shared storage
 // cannot trigger account verification until the user explicitly confirms it.
 static String consumeRequest(Path home,ProsperoLibrary lib,long now){
  String newest=null;long stamp=0;
  for(var instance:lib.instances()){
   try{
    if(!Files.isRegularFile(file(lib.root,instance.id),LinkOption.NOFOLLOW_LINKS))continue;
    var f=home.resolve(".mcvr-next-"+instance.id);
    var attr=Files.readAttributes(f,java.nio.file.attribute.BasicFileAttributes.class,LinkOption.NOFOLLOW_LINKS);
    if(!attr.isRegularFile()||attr.size()!=4)continue;
    try(var in=Files.newInputStream(f,LinkOption.NOFOLLOW_LINKS)){
     if(!Arrays.equals(in.readNBytes(5),new byte[]{77,67,86,82}))continue;
    }
    if(!Files.deleteIfExists(f))continue;
    long when=attr.lastModifiedTime().toMillis();
    if(when>stamp&&when<=now+2000&&when>=now-120000){newest=instance.id;stamp=when;}
   }catch(IOException|UnsupportedOperationException ignored){}
  }
  return newest;
 }
 static Plan load(Path root,String id)throws IOException{
  Path f=file(root,id);
  if(!Files.isRegularFile(f,LinkOption.NOFOLLOW_LINKS)||Files.size(f)>4096)throw new IOException("Save the shortcut in MCVR first");
  Plan p=JSON.fromJson(Files.readString(f),Plan.class);
  if(p==null||!id.equals(p.instance)||p.title==null||!p.title.matches("PPSA9[0-9]{4}")||p.host==null||p.host.isBlank()
    ||p.guests==null||p.guests.size()>3||p.guests.entrySet().stream().anyMatch(e->e.getKey()==null||e.getKey()<1||e.getKey()>3||e.getValue()==null)
    ||new HashSet<>(p.guests.values()).size()!=p.guests.size())throw new IOException("Invalid shortcut settings");
  return p;
 }
 static Plan save(ProsperoLibrary lib,ProsperoLibrary.Instance i,String host,Map<Integer,UUID> guests)throws Exception{
  return save(lib,i,host,guests,false);
 }
 static Plan save(ProsperoLibrary lib,ProsperoLibrary.Instance i,String host,Map<Integer,UUID> guests,boolean fresh)throws Exception{
  Path dest=file(lib.root,i.id);
  Plan previous=Files.exists(dest,LinkOption.NOFOLLOW_LINKS)?load(lib.root,i.id):null;
  if(previous!=null&&!fresh)return persist(dest,new Plan(i.id,previous.title,host,Map.copyOf(guests)));
  String title;
  if(previous!=null){
   host=previous.host;guests=previous.guests;
  }
  {
   Set<String> used=new HashSet<>(List.of("PPSA99874"));
   for(var other:lib.instances())if(Files.isRegularFile(file(lib.root,other.id)))used.add(load(lib.root,other.id).title);
   int start=previous==null?Math.floorMod(i.id.hashCode(),700):Math.floorMod(Integer.parseInt(previous.title.substring(4))-99200+1,700);
   int offset=0;
   do{
    if(offset>=700)throw new IOException("No free tile slots");
    title="PPSA"+(99200+(start+offset++)%700);
   }while(used.contains(title)||Files.exists(HOME.resolve(title),LinkOption.NOFOLLOW_LINKS)||Files.exists(Path.of("/user/app",title),LinkOption.NOFOLLOW_LINKS));
  }
  return persist(dest,new Plan(i.id,title,host,Map.copyOf(guests)));
 }
 private static Plan persist(Path dest,Plan plan)throws IOException{
  ProsperoInstall.save(dest,JSON.toJson(plan));
  return plan;
 }
 static Map<String,byte[]> files(Path app,ProsperoLibrary.Instance i,Plan p)throws IOException{
  if(!p.instance.equals(i.id))throw new IOException("Wrong tile");
  String title=p.title;
  Map<String,byte[]> data=new LinkedHashMap<>();
  var param=JsonParser.parseString(Files.readString(app.resolve("sce_sys/param.json"))).getAsJsonObject();
  param.addProperty("titleId",title);
  param.addProperty("conceptId",title.substring(4));
  // A launch tile has its own storage and presentation metadata, independent of the JVM app.
  param.addProperty("contentId","UP9000-"+title+"_00-PS5FORWARDER0000");
  param.addProperty("contentVersion","01.000.000");
  for(String key:List.of("attribute","attribute2","attribute3"))param.addProperty(key,0);
  param.addProperty("downloadDataSize",256);
  param.getAsJsonObject("localizedParameters").getAsJsonObject("en-US").addProperty("titleName",i.name);
  data.put("sce_sys/param.json",JSON.toJson(param).getBytes(UTF_8));
  data.put("sce_sys/icon0.png",Files.readAllBytes(app.resolve("assets/java25/home-icons/"+i.icon+".png")));
  data.put("forwarder.json",JSON.toJson(Map.of("target","PPSA73642","args",List.of("--mcvr-instance",i.id))).getBytes(UTF_8));
  for(String name:List.of("attribution.json","UPSTREAM-LICENSE","UPSTREAM-COPYING.md"))
   data.put("licenses/"+name,Files.readAllBytes(app.resolve("assets/java25/launcher-icons/"+name)));
  data.put("mcvr-instance",i.id.getBytes(UTF_8));
  data.put("eboot.bin",Files.readAllBytes(app.resolve("assets/mcvr-home/eboot.bin")));
  data.put("sce_module/libc.prx",Files.readAllBytes(app.resolve("sce_module/libc.prx")));
  for(String name:List.of("LICENSE","main.c","build.sh","README.md"))
   data.put("licenses/MCVR/"+name,Files.readAllBytes(app.resolve("assets/mcvr-home/"+name)));
  return data;
 }
 static byte[] archive(String title,Map<String,byte[]> data)throws IOException{
  var buffer=new ByteArrayOutputStream();
  try(var zip=new ZipOutputStream(buffer)){
   for(var item:data.entrySet()){
    zip.putNextEntry(new ZipEntry(title+"/"+item.getKey()));
    zip.write(item.getValue());zip.closeEntry();
   }
  }
  return buffer.toByteArray();
 }
 static boolean install(Path home,Plan p,Map<String,byte[]> data)throws IOException{
  if(!Files.isDirectory(home,LinkOption.NOFOLLOW_LINKS))throw new IOException("Home directory unavailable");
  if(!data.containsKey("eboot.bin")||!data.containsKey("sce_module/libc.prx"))throw new IOException("Incomplete tile");
  ProsperoStorageRoot.noLinks(home);
  Path target=home.resolve(p.title);
  if(Files.exists(target,LinkOption.NOFOLLOW_LINKS))return false;
  Path stage=Files.createTempDirectory(home,".mcvr-");
  try{
   for(var item:data.entrySet()){
    Path f=stage.resolve(item.getKey());
    Files.createDirectories(f.getParent());
    Files.write(f,item.getValue(),StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE);
    boolean executable=item.getKey().equals("eboot.bin")||item.getKey().endsWith(".prx");
    Files.setPosixFilePermissions(f,java.nio.file.attribute.PosixFilePermissions.fromString(executable?"rwxr-xr-x":"rw-r--r--"));
    if(!Arrays.equals(Files.readAllBytes(f),item.getValue()))throw new IOException("Tile write verification failed");
    Files.setPosixFilePermissions(f.getParent(),java.nio.file.attribute.PosixFilePermissions.fromString("rwxr-xr-x"));
   }
   Files.setPosixFilePermissions(stage,java.nio.file.attribute.PosixFilePermissions.fromString("rwxr-xr-x"));
   Files.move(stage,target);
   for(var item:data.entrySet()){
    if(!Arrays.equals(Files.readAllBytes(target.resolve(item.getKey())),item.getValue()))
     throw new IOException("Tile directory verification failed");
   }
   return true;
  }finally{
   if(Files.exists(stage,LinkOption.NOFOLLOW_LINKS))try(var paths=Files.walk(stage)){
    for(Path f:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(f);
   }
  }
 }
}
