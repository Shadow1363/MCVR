/* SPDX-License-Identifier: GPL-3.0-or-later */
import com.google.gson.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.zip.*;

final class ProsperoPacks {
 static final long LIMIT=256L<<20;
 static final int PAGE=12;
 record Preset(String id,String title,String version,String resource,String instructions,ProsperoDownloads.Pin map){}
 record World(String id,String title,ProsperoDownloads.Pin map,JsonArray points){}
 record Option(String key,String objective,List<Integer> values){}
 record Definition(String id,String title,String version,String hint,int trigger,List<World> worlds,List<Option> settings){}
 static final Gson JSON=new Gson();
 static final List<Definition> CATALOG=catalog();
 private static List<Definition> catalog(){
  try(var in=ProsperoPacks.class.getResourceAsStream("/minigames.json")){
   if(in==null)return List.of();
   return List.of(JSON.fromJson(new InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8),Definition[].class));
  }catch(IOException ex){throw new UncheckedIOException(ex);}
 }
 static final List<Preset> GAMES=CATALOG.stream().map(d->new Preset(d.id,d.title,d.version,"/"+d.id+".zip",
   d.hint+" P1 holds D-pad Right to start. Circle cancels. Or use /trigger setup set "+d.trigger+".",d.worlds.getFirst().map)).toList();
 static List<World> maps(String id){
  return CATALOG.stream().filter(g->g.id.equals(id)).findFirst().orElseThrow().worlds;
 }
 static String hint(String id){return CATALOG.stream().filter(g->g.id.equals(id)).findFirst().orElseThrow().hint;}
 String configured(String id,String world,int[] settings,boolean keep)throws Exception{
  return configured(id,world,settings,keep,"");
 }
 String configured(String id,String world,int[] settings,boolean keep,String seed)throws Exception{
  return createSave(preset(id),null,keep,world,settings,seed).folder();
 }
 static long parseSeed(String input){
  String value=input.trim();
  if(value.isEmpty())return new Random().nextLong();
  try{return Long.parseLong(value);}catch(NumberFormatException ignored){return value.hashCode();}
 }
 String createMap(String id,String world,boolean keep)throws Exception{
  return createSave(preset(id),null,keep,world,null).name();
 }
 // Only reviewed pack metadata supplies keys and coordinates. UI values are numeric choices.
 private static void installGame(Preset preset,World world,int[] settings,Path target)throws Exception{
  Definition d=CATALOG.stream().filter(g->g.id.equals(preset.id)).findFirst().orElseThrow();
  StringBuilder init=new StringBuilder("execute if score #mcvr_config internal matches 1 run return 0\n");
  init.append("data modify storage mcvr:world config set value {id:\"").append(world.id)
      .append("\",points:").append(world.points).append("}\n");
  if(settings!=null){
   require(settings.length==d.settings.size(),"Refresh game settings.");
   for(int n=0;n<settings.length;n++){
    var option=d.settings.get(n);
    require(option.values.contains(settings[n])&&option.key.matches("[a-z][a-z0-9_]{0,31}")&&Set.of("internal","global").contains(option.objective),"Invalid option.");
    init.append("scoreboard players set ").append(option.key).append(' ').append(option.objective).append(' ').append(settings[n]).append('\n');
   }
  }
  init.append("scoreboard players set #mcvr_config internal 1\n");
  try(var raw=ProsperoPacks.class.getResourceAsStream(preset.resource)){
   require(raw!=null,"Missing game resource.");
   try(var in=new ZipInputStream(raw);var out=new ZipOutputStream(Files.newOutputStream(target,StandardOpenOption.CREATE_NEW))){
    for(ZipEntry e;(e=in.getNextEntry())!=null;){
     out.putNextEntry(new ZipEntry(e.getName()));
     if(e.getName().equals("data/minecraft/tags/function/load.json")){
      var tag=JsonParser.parseString(new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
      tag.getAsJsonArray("values").add("mcvr:world");
      out.write(tag.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
     }else in.transferTo(out);
     out.closeEntry();
    }
    out.putNextEntry(new ZipEntry("data/mcvr/function/world.mcfunction"));
    out.write(init.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    out.closeEntry();
   }
  }
 }
 record Pack(String id,String name,boolean enabled){}
 private final Path game;
 private final String version;
 private final ProsperoWorlds worlds;
 private final BooleanSupplier cancel;
 private final ProsperoDownloads downloads;
 ProsperoPacks(Path game,String version,BooleanSupplier cancel,ProsperoDownloads downloads){
  this.game=game;this.version=version;this.cancel=cancel;this.downloads=downloads;worlds=new ProsperoWorlds(game);
 }
 static void require(boolean ok,String message)throws IOException{
  if(!ok)throw new ProsperoWorlds.Problem(message);
 }
 List<Pack> list(ProsperoWorlds.Entry entry)throws IOException{
  Path dir=entry.path().resolve("datapacks");
  ProsperoDownloads.noLinks(dir);
  if(!Files.exists(dir))return List.of();
  var meta=new ProsperoWorlds.Metadata(entry.path());
  var result=new ArrayList<Pack>();
  try(var files=Files.list(dir)){
   for(Path p:files.sorted().toList()){
    String name=p.getFileName().toString();
    if(name.startsWith(".")||Files.isSymbolicLink(p))continue;
    if(Files.isRegularFile(p)&&name.endsWith(".zip")||Files.isDirectory(p)&&Files.isRegularFile(p.resolve("pack.mcmeta"),LinkOption.NOFOLLOW_LINKS))
     result.add(new Pack(ProsperoWeb.worldId(p),name,!meta.disabled.contains("file/"+name)));
   }
  }
  return result;
 }
 void toggle(ProsperoWorlds.Entry entry,String id,boolean active)throws IOException{
  var pack=list(entry).stream().filter(p->p.id.equals(id)).findFirst().orElseThrow(()->new ProsperoWorlds.Problem("Refresh the pack list."));
  require(pack.enabled!=active,"Pack selection already changed.");
  worlds.apply(entry,ProsperoWorlds.Action.BACKUP,null,null,cancel,()->
    new ProsperoWorlds.Metadata(entry.path()).selection(entry.path(),"file/"+pack.name,active));
 }
 static int format(JsonElement raw,boolean upper)throws IOException{
  if(raw.isJsonArray()){
   var array=raw.getAsJsonArray();
   require(array.size()==1||array.size()==2,"Invalid pack version.");
   int major=array.get(0).getAsInt(),minor=array.size()==2?array.get(1).getAsInt():upper?999:0;
   require(major>=0&&major<10000&&minor>=0&&minor<1000,"Invalid pack version.");
   return major*1000+minor;
  }
  int major=raw.getAsInt();
  require(major>=0&&major<10000,"Invalid pack version.");
  return major*1000+(upper?999:0);
 }
 void validate(Path path)throws IOException{
  require(Files.size(path)>0&&Files.size(path)<=LIMIT,"Choose a ZIP up to 256 MiB.");
  try(var zip=new ZipFile(path.toFile())){
   require(zip.size()<50000,"Too many data pack entries.");
   boolean data=false;
   long total=0;
   var names=new HashSet<String>();
   byte[] buffer=new byte[65536];
   for(var it=zip.entries();it.hasMoreElements();){
    var e=it.nextElement();String name=e.getName();
    ProsperoWorlds.validEntry(e.isDirectory()?name.substring(0,name.length()-1):name);
    if(e.isDirectory())continue;
    require(names.add(name)&&e.getSize()>=0&&e.getSize()<=(1L<<30)-total,"Duplicate file or oversized data pack.");
    if(name.startsWith("data/")&&name.split("/").length>=3)data=true;
    try(var in=zip.getInputStream(e)){
     var crc=new CRC32();long size=0;
     for(int n;(n=in.read(buffer))!=-1;){
      require(!cancel.getAsBoolean()&&(size+=n)<=e.getSize(),"Invalid pack or transfer cancelled.");
      crc.update(buffer,0,n);
     }
     require(size==e.getSize()&&crc.getValue()==e.getCrc(),"Damaged data pack.");
     total+=size;
    }
   }
   var file=zip.getEntry("pack.mcmeta");
   require(data&&file!=null&&file.getSize()<=1048576,"ZIP needs pack.mcmeta and data/ at its root.");
   try(var in=zip.getInputStream(file)){
    var pack=JsonParser.parseReader(new InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("pack");
    require(pack!=null&&(pack.has("pack_format")||pack.has("min_format")&&pack.has("max_format")),"Missing pack format.");
    if(version.equals("26.3")){
     require(pack.has("min_format")&&pack.has("max_format")&&format(pack.get("min_format"),false)<=121000&&
       format(pack.get("max_format"),true)>=121000,"Pack does not declare Minecraft 26.3 data format 121.0.");
    }
   }
  }catch(ZipException|RuntimeException bad){throw new ProsperoWorlds.Problem("Invalid ZIP or pack.mcmeta.");}
 }
 void install(ProsperoWorlds.Entry entry,Path file,String name)throws IOException{
  require(ProsperoModrinth.validFilename(name,ProsperoModrinth.Kind.RESOURCE),"Choose a valid .zip filename.");
  validate(file);
  Path target=entry.path().resolve("datapacks").resolve(name);
  ProsperoDownloads.noLinks(target);
  require(!Files.exists(target),"A pack with this name already exists.");
  worlds.apply(entry,ProsperoWorlds.Action.BACKUP,null,null,cancel,()->{
   Files.createDirectories(target.getParent());
   Files.move(file,target);
   try{new ProsperoWorlds.Metadata(entry.path()).selection(entry.path(),"file/"+name,true);}
   catch(IOException|RuntimeException bad){Files.deleteIfExists(target);throw bad;}
  });
 }
 ProsperoModrinth.Results search(String query,int page)throws Exception{
  require(query.length()<=80&&page>=0&&page<=500,"Invalid search.");
  var facets=List.of(List.of("project_type:datapack"),List.of("versions:"+version));
  String url=ProsperoModrinth.API+"search?index=downloads&limit="+PAGE+"&offset="+page*PAGE+
   "&query="+ProsperoDownloads.encode(query)+"&facets="+ProsperoDownloads.encode(new Gson().toJson(facets));
  var json=downloads.json(url,cancel).getAsJsonObject();
  var hits=new ArrayList<ProsperoModrinth.Hit>();
  for(var item:json.getAsJsonArray("hits")){
   var h=item.getAsJsonObject();
   String id=h.get("project_id").getAsString();ProsperoModrinth.id(id);
   hits.add(new ProsperoModrinth.Hit(id,h.get("title").getAsString(),ProsperoDownloads.text(h,"description"),h.get("downloads").getAsLong()));
  }
  return new ProsperoModrinth.Results(hits,json.get("total_hits").getAsInt());
 }
 void download(ProsperoWorlds.Entry entry,String project,Path temp)throws Exception{
  ProsperoModrinth.id(project);
  String url=ProsperoModrinth.API+"project/"+project+"/version?include_changelog=false&loaders="+
   ProsperoDownloads.encode(ProsperoModrinth.array("datapack"))+"&game_versions="+ProsperoDownloads.encode(ProsperoModrinth.array(version));
  var modrinth=new ProsperoModrinth(downloads);
  for(var item:downloads.json(url,cancel).getAsJsonArray()){
   var v=item.getAsJsonObject();
   if(!project.equals(ProsperoDownloads.text(v,"project_id"))||!ProsperoDownloads.contains(v,"game_versions",version)||
      !ProsperoDownloads.contains(v,"loaders","datapack")||!"release".equals(ProsperoDownloads.text(v,"version_type")))continue;
   ProsperoModrinth.File f;
   try{f=modrinth.file(v,ProsperoModrinth.Kind.RESOURCE);}catch(IOException invalid){continue;}
   for(var dep:v.getAsJsonArray("dependencies"))
    require(!"required".equals(ProsperoDownloads.text(dep.getAsJsonObject(),"dependency_type")),"This pack requires other content. Check the project and upload the complete set manually.");
   require(f.pin().size()>0&&f.pin().size()<=LIMIT,"Data pack exceeds 256 MiB.");
   downloads.obtain(f.pin(),temp,cancel);
   install(entry,temp,f.filename());return;
  }
  throw new ProsperoWorlds.Problem("No standalone release ZIP for "+version+".");
 }
 static void tag(DataOutputStream out,int type,String name)throws IOException{out.writeByte(type);out.writeUTF(name);}
 static void strings(DataOutputStream out,String name,List<String> values)throws IOException{
  tag(out,9,name);out.writeByte(8);out.writeInt(values.size());for(String value:values)out.writeUTF(value);
 }
 static void string(DataOutputStream out,String name,String text)throws IOException{tag(out,8,name);out.writeUTF(text);}
 static void number(DataOutputStream out,String name,int n)throws IOException{tag(out,3,name);out.writeInt(n);}
 static DataOutputStream nbt(Path file)throws IOException{
  Files.createDirectories(file.getParent());
  return new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(file,StandardOpenOption.CREATE_NEW)));
 }
 // New saves use the 26.3 data layout. The game generates chunks and chooses spawn on first load.
 static void fresh(Path dir,String name)throws IOException{fresh(dir,name,"");}
 static void fresh(Path dir,String name,String seed)throws IOException{
  try(var out=nbt(dir.resolve("level.dat"))){
   tag(out,10,"");tag(out,10,"Data");
   number(out,"DataVersion",5023);number(out,"version",19133);
   tag(out,10,"Version");number(out,"Id",5023);string(out,"Name","26.3");string(out,"Series","main");out.writeByte(0);
   string(out,"LevelName",name);number(out,"GameType",0);
   tag(out,1,"initialized");out.writeByte(0);
   tag(out,1,"Difficulty");out.writeByte(2);
   tag(out,4,"LastPlayed");out.writeLong(System.currentTimeMillis());
   strings(out,"enabled_features",List.of("minecraft:vanilla"));
   out.writeShort(0);
  }
  try(var out=nbt(dir.resolve("data/minecraft/world_gen_settings.dat"))){
   tag(out,10,"");number(out,"DataVersion",5023);tag(out,10,"data");
   tag(out,4,"seed");out.writeLong(parseSeed(seed));
   tag(out,1,"generate_structures");out.writeByte(1);
   tag(out,10,"dimensions");
   for(String dim:List.of("overworld","the_nether","the_end")){
    tag(out,10,"minecraft:"+dim);string(out,"type","minecraft:"+dim);
    tag(out,10,"generator");string(out,"type","minecraft:noise");
    String preset="minecraft:"+dim.replace("the_","");
    string(out,"settings",preset);tag(out,10,"biome_source");
    if(dim.equals("the_end"))string(out,"type","minecraft:the_end");
    else{string(out,"type","minecraft:multi_noise");string(out,"preset",preset);}
    out.writeByte(0);out.writeShort(0);
   }
   out.writeByte(0);out.writeShort(0);
  }
 }
 private record Created(String name,String folder){}
 String createGameFolder(String id,boolean keep)throws Exception{return createSave(preset(id),null,keep).folder();}
 String create(String id,ProsperoWorlds.Entry map,boolean keep)throws Exception{return createSave(preset(id),map,keep).name();}
 String create(String id,ProsperoWorlds.Entry map)throws Exception{return create(preset(id),map);}
 private Preset preset(String id)throws Exception{
  var preset=GAMES.stream().filter(g->g.id.equals(id)&&g.version.equals(version)).findFirst()
    .orElseThrow(()->new ProsperoWorlds.Problem("Choose a compatible minigame."));
  return preset;
 }
 String create(Preset preset,ProsperoWorlds.Entry map)throws Exception{return createSave(preset,map,true).name();}
 private Created createSave(Preset preset,ProsperoWorlds.Entry map,boolean keep)throws Exception{
  return createSave(preset,map,keep,null,null);
 }
 private Created createSave(Preset preset,ProsperoWorlds.Entry map,boolean keep,String worldId,int[] settings)throws Exception{
  return createSave(preset,map,keep,worldId,settings,"");
 }
 private Created createSave(Preset preset,ProsperoWorlds.Entry map,boolean keep,String worldId,int[] settings,String seed)throws Exception{
  var options=maps(preset.id);
  World world=worldId==null?options.getFirst():options.stream().filter(w->w.id.equals(worldId)).findFirst().orElseThrow();
  if(map!=null)world=options.stream().filter(w->w.map==null).findFirst().orElseThrow(()->new IOException("Choose one of the included maps."));
  var pin=worldId==null?preset.map:world.map;
  require(preset.version.equals(version)&&version.equals("26.3"),"This preset requires Minecraft 26.3.");
  Path saves=game.resolve("saves");
  ProsperoDownloads.noLinks(saves);Files.createDirectories(saves);
  Path stage=Files.createTempDirectory(game.getParent(),".mcvr-game-");
  try{
   String name=preset.title;
   var names=new HashSet<String>();
   for(var e:worlds.list())names.add(e.name());
   for(int i=2;names.contains(name);i++)name=preset.title+" "+i;
   if(map==null&&pin!=null){
    require(Set.of("SHA-256","SHA-512").contains(pin.algorithm()),"Missing map checksum.");
    Path archive=Files.createTempFile(game.getParent(),".mcvr-map-",".zip");
    try{
     if(pin.url().startsWith("bundled:")){
      require(world.id.matches("[a-z][a-z0-9_]{0,31}")&&pin.url().equals("bundled:"+world.id)&&pin.size()>0&&pin.size()<=LIMIT,"Invalid bundled map.");
      try(var in=ProsperoPacks.class.getResourceAsStream("/"+world.id+"-map.zip")){
       require(in!=null,"Missing bundled map.");
       try(var output=Files.newOutputStream(archive)){
        byte[] buffer=new byte[65536];long left=pin.size();
        for(int n;(n=in.read(buffer))!=-1;){
         ProsperoInstall.active(cancel);
         require((left-=n)>=0,"Oversized bundled map.");output.write(buffer,0,n);
        }
        require(left==0,"Incomplete bundled map.");
       }
      }
      require(ProsperoDownloads.hash(archive,pin.algorithm()).equals(pin.hash()),"Invalid bundled map checksum.");
     }else downloads.obtain(pin,archive,cancel);
     var meta=ProsperoWorlds.extractZip(archive,stage,cancel);
     require(meta.version.equals(version),"Map version does not match the instance.");
     meta.rename(stage,name);
    }finally{Files.deleteIfExists(archive);}
   }else if(map==null)fresh(stage,name,seed);
   else{
    require(map.path().getParent().equals(saves)&&new ProsperoWorlds.Metadata(map.path()).version.equals(version),"Open and save the map in this Minecraft version first.");
    Path lock=map.path().resolve("session.lock");ProsperoDownloads.noLinks(lock);
    try(var channel=java.nio.channels.FileChannel.open(lock,StandardOpenOption.CREATE,StandardOpenOption.WRITE);
        var held=channel.tryLock()){
     require(held!=null,"Close the map first.");
     ProsperoWorlds.walk(map.path(),stage,cancel);
    }
    new ProsperoWorlds.Metadata(stage).rename(stage,name);
   }
   for(var other:GAMES)require(!Files.exists(stage.resolve("datapacks/"+other.id+".zip")),
     "This save already has a minigame. Choose a clean map.");
   Files.deleteIfExists(stage.resolve(".mcvr-round"));
   Path target=stage.resolve("datapacks/"+preset.id+".zip");
   Files.createDirectories(target.getParent());
   require(!Files.exists(target),"This map already contains the preset.");
   installGame(preset,world,settings,target);
   validate(target);
   new ProsperoWorlds.Metadata(stage).selection(stage,"file/"+preset.id+".zip",true);
   require(!cancel.getAsBoolean(),"Cancelled.");
   String folder="MCVR-"+UUID.randomUUID();
   // A copied/imported world alone cannot authorize deletion. Bind a fresh token to this folder outside saves.
   Path permit=game.resolve(".temporary-"+folder);
   if(!keep){
    String token=UUID.randomUUID().toString();
    Files.writeString(stage.resolve(".mcvr-round"),token,StandardOpenOption.CREATE_NEW);
    Files.writeString(permit,token,StandardOpenOption.CREATE_NEW);
   }
   try{Files.move(stage,saves.resolve(folder),StandardCopyOption.ATOMIC_MOVE);}
   catch(IOException failure){if(!keep)Files.deleteIfExists(permit);throw failure;}
   return new Created(name,folder);
  }finally{ProsperoWorlds.cleanup(stage);}
 }
}
