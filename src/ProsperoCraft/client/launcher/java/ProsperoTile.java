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
 static Plan load(Path root,String id)throws IOException{
  Path f=file(root,id);
  if(!Files.isRegularFile(f,LinkOption.NOFOLLOW_LINKS)||Files.size(f)>4096)throw new IOException("Save the shortcut in MCVR first");
  Plan p=JSON.fromJson(Files.readString(f),Plan.class);
  if(p==null||!id.equals(p.instance)||p.title==null||!p.title.matches("PPSA9[0-8][0-9]{3}")||p.host==null||p.host.isBlank()
    ||p.guests==null||p.guests.size()>3||p.guests.entrySet().stream().anyMatch(e->e.getKey()==null||e.getKey()<1||e.getKey()>3||e.getValue()==null)
    ||new HashSet<>(p.guests.values()).size()!=p.guests.size())throw new IOException("Invalid shortcut settings");
  return p;
 }
 static Plan save(ProsperoLibrary lib,ProsperoLibrary.Instance i,String host,Map<Integer,UUID> guests)throws Exception{
  Path dest=file(lib.root,i.id);
  String title;
  if(Files.exists(dest,LinkOption.NOFOLLOW_LINKS))title=load(lib.root,i.id).title;
  else{
   Set<String> used=new HashSet<>();
   for(var other:lib.instances())if(Files.isRegularFile(file(lib.root,other.id)))used.add(load(lib.root,other.id).title);
   int start=Math.floorMod(i.id.hashCode(),9000);
   int offset=0;
   do{
    if(offset>=9000)throw new IOException("No free tile slots");
    title="PPSA"+(90000+(start+offset++)%9000);
   }while(used.contains(title)||Files.exists(HOME.resolve(title),LinkOption.NOFOLLOW_LINKS)||Files.exists(Path.of("/user/app",title),LinkOption.NOFOLLOW_LINKS));
  }
  Plan plan=new Plan(i.id,title,host,Map.copyOf(guests));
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
  param.addProperty("contentId","IV9999-"+title+"_00-MCVRINSTANCE0001");
  param.addProperty("downloadDataSize",0);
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
  if(!Files.isDirectory(home,LinkOption.NOFOLLOW_LINKS))return false;
  if(!data.containsKey("eboot.bin")||!data.containsKey("sce_module/libc.prx"))throw new IOException("Incomplete tile");
  ProsperoStorageRoot.noLinks(home);
  Path target=home.resolve(p.title);
  if(Files.exists(target,LinkOption.NOFOLLOW_LINKS))return false;
  Path stage=Files.createTempDirectory(home,".mcvr-");
  try{
   for(var item:data.entrySet()){
    Path f=stage.resolve(item.getKey());
    Files.createDirectories(f.getParent());
    Files.write(f,item.getValue(),StandardOpenOption.CREATE_NEW);
    if(item.getKey().equals("eboot.bin")&&!f.toFile().setExecutable(true,false))throw new IOException("Cannot mark executable");
   }
   Files.setPosixFilePermissions(stage,java.nio.file.attribute.PosixFilePermissions.fromString("rwxr-xr-x"));
   Files.move(stage,target);
   return true;
  }finally{
   if(Files.exists(stage,LinkOption.NOFOLLOW_LINKS))try(var paths=Files.walk(stage)){
    for(Path f:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(f);
   }
  }
 }
}
