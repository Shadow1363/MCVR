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
 // Keep management of previously installed tiles while creation is paused.
 static final boolean CREATION_ENABLED=Boolean.getBoolean("mcvr.experimental.standalone");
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

  param.addProperty("contentId","IV9999-"+title+"_00-MCVRINSTANCE0001");
  param.getAsJsonObject("localizedParameters").getAsJsonObject("en-US").addProperty("titleName",i.name);
  data.put("sce_sys/param.json",JSON.toJson(param).getBytes(UTF_8));
  data.put("sce_sys/icon0.png",Files.readAllBytes(app.resolve("assets/java25/home-icons/"+i.icon+".png")));
  data.put("mcvr-instance",i.id.getBytes(UTF_8));
  return data;
 }
 static final Path SHARED=Path.of("/data/MCVR/library"),LEGACY=Path.of("/download0/MCVR");
 static final Path COPY=Path.of("/download0/.mcvr-share-library");
 static String standalone(Path app)throws IOException{
  if(!Files.exists(app.resolve("mcvr-instance"),LinkOption.NOFOLLOW_LINKS))return null;
  if(!Files.isRegularFile(app.resolve("mcvr-instance"),LinkOption.NOFOLLOW_LINKS)||Files.size(app.resolve("mcvr-instance"))!=36)
   throw new IOException("Invalid standalone instance");
  String id=Files.readString(app.resolve("mcvr-instance"));
  file(app,id);
  return id;
 }
 static Map<String,String> runtime(Path app)throws IOException{
  var list=new LinkedHashMap<String,String>();
  for(var e:JsonParser.parseString(Files.readString(app.resolve("assets/mcvr-home/runtime.json"))).getAsJsonObject().entrySet()){
   String name=e.getKey();
   if(name.isBlank()||name.contains("..")||name.contains("\\")||Path.of(name).isAbsolute()||
      !Set.of("assets","licenses","sce_sys","sce_module","eboot.bin").contains(Path.of(name).getName(0).toString()))
    throw new IOException("Invalid runtime path");
   list.put(name,e.getValue().getAsString());
  }
  if(!list.keySet().containsAll(List.of("eboot.bin","sce_module/libc.prx","assets/java25/lib/modules")))throw new IOException("Incomplete runtime");
  return list;
 }
 static void stream(Path source,OutputStream out,String hash)throws IOException{
  try(var in=Files.newInputStream(source,LinkOption.NOFOLLOW_LINKS)){
   var md=java.security.MessageDigest.getInstance("SHA-256");
   byte[] buf=new byte[65536];
   for(int n;(n=in.read(buf))!=-1;){
    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
    md.update(buf,0,n);out.write(buf,0,n);
   }
   if(!HexFormat.of().formatHex(md.digest()).equals(hash))throw new IOException("Runtime verification failed");
  }catch(java.security.NoSuchAlgorithmException ex){throw new IOException(ex);}
 }
 static Path source(Path app,String name){
  return app.resolve(name.equals("eboot.bin")?"assets/mcvr-home/eboot.bin":name);
 }
 static void archive(Path app,String title,Map<String,byte[]> data,OutputStream out)throws IOException{
  try(var zip=new ZipOutputStream(out)){
   zip.setLevel(1);
   for(var item:runtime(app).entrySet()){
    zip.putNextEntry(new ZipEntry(title+"/"+item.getKey()));
    stream(source(app,item.getKey()),zip,item.getValue());zip.closeEntry();
   }
   for(var item:data.entrySet()){
    zip.putNextEntry(new ZipEntry(title+"/"+item.getKey()));
    zip.write(item.getValue());zip.closeEntry();
   }
  }
 }
 static void mode(Path path,boolean executable)throws IOException{
  Files.setPosixFilePermissions(path,java.nio.file.attribute.PosixFilePermissions.fromString(executable?"rwxr-xr-x":"rw-r--r--"));
 }
 static boolean install(Path app,Path home,Plan p,Map<String,byte[]> data)throws IOException{
  if(!Files.isDirectory(home,LinkOption.NOFOLLOW_LINKS))throw new IOException("Home directory unavailable");
  ProsperoStorageRoot.noLinks(home);
  Path target=home.resolve(p.title);
  if(Files.exists(target,LinkOption.NOFOLLOW_LINKS))return false;
  var entries=runtime(app);
  Path stage=Files.createTempDirectory(home,".mcvr-");
  try{
   for(var item:entries.entrySet()){
    String name=item.getKey();Path f=stage.resolve(name);
    Files.createDirectories(f.getParent());
    try(var out=new BufferedOutputStream(Files.newOutputStream(f,StandardOpenOption.CREATE_NEW))){
     stream(source(app,name),out,item.getValue());
    }
    mode(f,name.equals("eboot.bin")||name.endsWith(".prx")||name.endsWith(".so"));
    stream(f,OutputStream.nullOutputStream(),item.getValue());
   }
   for(var item:data.entrySet()){
    Path f=stage.resolve(item.getKey());
    Files.createDirectories(f.getParent());
    Files.write(f,item.getValue(),StandardOpenOption.CREATE_NEW);
    mode(f,false);
    if(!Arrays.equals(Files.readAllBytes(f),item.getValue()))throw new IOException("Tile verification failed");
   }
   try(var paths=Files.walk(stage)){for(var d:paths.filter(Files::isDirectory).toList())mode(d,true);}
   if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
   Files.move(stage,target);
   return true;
  }finally{
   if(Files.exists(stage,LinkOption.NOFOLLOW_LINKS))try(var paths=Files.walk(stage)){
    for(Path f:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(f);
   }
  }
 }
 static boolean owned(Path folder,String id){
  String title=folder.getFileName().toString();
  if(!title.matches("PPSA9[0-9]{4}")||title.equals("PPSA99874"))return false;
  try{
   Path param=folder.resolve("sce_sys/param.json");
   ProsperoStorageRoot.noLinks(param);
   if(!id.equals(standalone(folder))||Files.size(param)>65536)return false;
   var meta=JsonParser.parseString(Files.readString(param)).getAsJsonObject();
   String content=meta.get("contentId").getAsString();
   return title.equals(meta.get("titleId").getAsString())&&(content.equals("IV9999-"+title+"_00-MCVRINSTANCE0001")||
     content.equals("UP9000-"+title+"_00-PS5FORWARDER0000")&&Files.isRegularFile(folder.resolve("forwarder.json"),LinkOption.NOFOLLOW_LINKS));
  }catch(Exception ignored){return false;}
 }
 static List<String> tiles(Path home,String id)throws IOException{
  ProsperoStorageRoot.noLinks(home);
  List<String> result=new ArrayList<>();
  try(var dirs=Files.newDirectoryStream(home,"PPSA9*")){
   for(Path dir:dirs)if(owned(dir,id))result.add(dir.getFileName().toString());
  }
  return result.stream().sorted().toList();
 }
 static void remove(Path app,Path home,String id,String title)throws IOException{
  ProsperoStorageRoot.noLinks(home);
  Path folder=home.resolve(title);
  if(!title.matches("PPSA9[0-9]{4}")||!owned(folder,id))throw new IOException("Unrecognized shortcut");
  Set<String> allowed=new HashSet<>(List.of("mcvr-instance","sce_sys/param.json","sce_sys/icon0.png"));
  if(Files.exists(folder.resolve("forwarder.json"),LinkOption.NOFOLLOW_LINKS)){
   allowed.addAll(List.of("forwarder.json","eboot.bin","sce_module/libc.prx","licenses/attribution.json","licenses/UPSTREAM-LICENSE","licenses/UPSTREAM-COPYING.md","licenses/MCVR/LICENSE","licenses/MCVR/main.c","licenses/MCVR/build.sh","licenses/MCVR/README.md"));
  }else allowed.addAll(runtime(app).keySet());
  Set<String> dirs=new HashSet<>();
  for(String name:allowed)for(Path d=Path.of(name).getParent();d!=null;d=d.getParent())dirs.add(d.toString());
  List<Path> paths;
  try(var walk=Files.walk(folder)){paths=walk.sorted(Comparator.reverseOrder()).toList();}
  for(Path f:paths){
   if(f.equals(folder))continue;
   String name=folder.relativize(f).toString();
   if(Files.isDirectory(f,LinkOption.NOFOLLOW_LINKS)?!dirs.contains(name):
      !Files.isRegularFile(f,LinkOption.NOFOLLOW_LINKS)||!allowed.contains(name))throw new IOException("Unexpected shortcut files");
  }
  for(Path f:paths)Files.delete(f);
 }
}
