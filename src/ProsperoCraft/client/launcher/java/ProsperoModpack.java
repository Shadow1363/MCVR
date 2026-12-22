/* SPDX-License-Identifier: GPL-3.0-or-later */
import com.google.gson.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.zip.*;

final class ProsperoModpack {
 static final long LIMIT=256L<<20;
 private static final String INDEX="modrinth.index.json";
 private record Item(String path,ProsperoDownloads.Pin pin,ZipEntry entry,int layer){}
 private final Map<String,Item> files=new LinkedHashMap<>();
 private long bytes;
 private static void check(boolean ok,String reason)throws IOException{
  if(!ok)throw new IOException(reason);
 }
 private static ProsperoDownloads.Pin pin(JsonObject file,String url,String size)throws IOException{
  check(url.startsWith("https://cdn.modrinth.com/"),"Pack requires a download outside Modrinth");
  ProsperoDownloads.safe(url);
  String hash=file.getAsJsonObject("hashes").get("sha512").getAsString().toLowerCase(Locale.ROOT);
  check(hash.matches("[a-f0-9]{128}"),"Missing SHA-512 checksum");
  return new ProsperoDownloads.Pin(url,"SHA-512",hash,file.get(size).getAsLong());
 }
 static ProsperoDownloads.Pin archive(JsonObject version)throws IOException{
  JsonObject best=null;
  for(var element:version.getAsJsonArray("files")){
   var f=element.getAsJsonObject();
   if(!ProsperoDownloads.text(f,"filename").endsWith(".mrpack"))continue;
   if(best==null||"true".equals(ProsperoDownloads.text(f,"primary")))best=f;
  }
  check(best!=null,"No Modrinth pack file available");
  var result=pin(best,best.get("url").getAsString(),"size");
  check(result.size()>0&&result.size()<=LIMIT,"Modpack exceeds 256 MiB");
  return result;
 }
 private void add(Item file)throws IOException{
  String path=file.path,key=path.toLowerCase(Locale.ROOT);
  check(path.length()<=360&&!path.contains("\\")&&!path.contains(":")&&path.chars().noneMatch(Character::isISOControl),"Unsafe pack path");
  String[] parts=path.split("/",-1);
  check(parts.length<=20,"Pack path too deep");
  for(String part:parts)check(!part.isBlank()&&!part.startsWith(".")&&part.length()<=200&&!part.endsWith(" "),"Unsafe pack path");
  boolean allowed=switch(parts[0]){
   case "mods"->parts.length==2&&key.endsWith(".jar");
   case "resourcepacks","shaderpacks"->parts.length>1;
   case "config","defaultconfigs"->parts.length>1&&!key.equals("config/fabric_loader_dependencies.json");
   case "options.txt"->parts.length==1;
   default->false;
  };
  check(allowed&&!key.endsWith(".part")&&(parts[0].equals("mods")||!key.endsWith(".jar")),"Unsupported modpack file: "+path);
  long size=file.pin==null?file.entry.getSize():file.pin.size();
  check(size>=0&&size<=LIMIT&&(bytes+=size)<=(2L<<30)&&files.size()<8192,"Pack exceeds file or storage limits");
  var old=files.get(key);
  check(old==null||old.path.equals(path)&&old.layer!=file.layer,"Duplicate pack path: "+path);
  if(old==null||file.layer>old.layer)files.put(key,file);
 }
 private String read(ZipFile zip,String game)throws IOException{
  check(zip.size()<=10000,"Too many modpack entries");
  var index=zip.getEntry(INDEX);
  check(index!=null&&index.getSize()>0&&index.getSize()<=(4<<20),"Expected modrinth.index.json");
  JsonObject data;
  try(var input=zip.getInputStream(index)){
   byte[] raw=input.readNBytes((4<<20)+1);
   check(raw.length==index.getSize(),"Invalid pack index size");
   data=JsonParser.parseString(new String(raw,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
  }
  check("1".equals(ProsperoDownloads.text(data,"formatVersion"))&&"minecraft".equals(ProsperoDownloads.text(data,"game")),"Expected a Minecraft Modrinth pack");
  var deps=data.getAsJsonObject("dependencies");
  check(game.equals(ProsperoDownloads.text(deps,"minecraft")),"Select a Minecraft "+ProsperoDownloads.text(deps,"minecraft")+" instance first");
  check(deps.keySet().equals(Set.of("minecraft","fabric-loader"))&&!ProsperoDownloads.text(deps,"fabric-loader").isBlank(),"Only Fabric modpacks are supported");
  for(var e:data.getAsJsonArray("files")){
   var file=e.getAsJsonObject();
   if(file.has("env")){
    String side=ProsperoDownloads.text(file.getAsJsonObject("env"),"client");
    if(side.equals("optional")||side.equals("unsupported"))continue;
    check(side.equals("required"),"Invalid pack client requirement");
   }
   String url="";
   for(var link:file.getAsJsonArray("downloads"))if(link.getAsString().startsWith("https://cdn.modrinth.com/")){url=link.getAsString();break;}
   add(new Item(file.get("path").getAsString(),pin(file,url,"fileSize"),null,0));
  }
  int indices=0;
  for(var entries=zip.entries();entries.hasMoreElements();){
   var entry=entries.nextElement();String name=entry.getName();
   if(name.equals(INDEX))indices++;
   if(entry.isDirectory())continue;
   int layer=name.startsWith("client-overrides/")?2:name.startsWith("overrides/")?1:0;
   if(layer>0)add(new Item(name.substring(name.indexOf('/')+1),null,entry,layer));
  }
  check(indices==1&&!files.isEmpty(),"Empty or ambiguous modpack");
  String title=ProsperoDownloads.text(data,"name").replaceAll("[^A-Za-z0-9 ._()!+-]"," ").strip();
  return title.isEmpty()?"Modpack":title.substring(0,Math.min(40,title.length())).strip();
 }
 static String install(Path archive,Path target,ProsperoLibrary.Instance template,ProsperoDownloads downloads,ProsperoInstall.Progress progress,BooleanSupplier cancel)throws Exception{
  check(Files.size(archive)<=LIMIT,"Choose a .mrpack up to 256 MiB");
  try(var zip=new ZipFile(archive.toFile())){
   var pack=new ProsperoModpack();
   String name;
   try{name=pack.read(zip,template.version);}
   catch(RuntimeException bad){throw new IOException("Malformed Modrinth pack index",bad);}
   Set<String> ids=new HashSet<>();
   int done=0;
   for(var item:pack.files.values()){
    ProsperoInstall.active(cancel);
    Path dest=target.resolve(item.path);
    progress.update("Installing "+dest.getFileName(),done++,pack.files.size());
    if(item.pin!=null)downloads.obtain(item.pin,dest,cancel);
    else{
     Files.createDirectories(dest.getParent());
     try(var in=zip.getInputStream(item.entry);var out=Files.newOutputStream(dest,StandardOpenOption.CREATE_NEW)){
      var crc=new CRC32();long left=item.entry.getSize();byte[] buf=new byte[65536];
      for(int n;(n=in.read(buf))!=-1;){
       ProsperoInstall.active(cancel);check((left-=n)>=0,"Oversized pack entry");crc.update(buf,0,n);out.write(buf,0,n);
      }
      check(left==0&&crc.getValue()==item.entry.getCrc(),"Damaged pack entry");
     }
    }
    if(item.path.startsWith("mods/")){
     String id=ProsperoDependencies.rootModule(dest).id();
     check(ids.add(id),"Duplicate mod: "+id);
     check(!template.mcvr()||!Set.of("controlify","vivecraft","couchcraft").contains(id),"Use plain Fabric for packs containing "+id);
    }
   }
   progress.update("Saving "+name,done,done);return name;
  }
 }
}
