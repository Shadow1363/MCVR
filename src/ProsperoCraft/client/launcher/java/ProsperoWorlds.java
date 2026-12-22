import java.io.*;
import java.nio.channels.*;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.zip.*;

final class ProsperoWorlds {
 record Entry(Path path,String name,String info,List<Path> backups) {}
 static class Problem extends IOException {Problem(String message){super(message);}}
 private final Path saves,root;
 ProsperoWorlds(Path game){saves=game.resolve("saves");root=game.resolveSibling("world-backups");}
 private Path backups(Path world){
  return root.resolve(UUID.nameUUIDFromBytes(world.getFileName().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString());
 }
 static String date(long time){return String.format(Locale.ROOT,"%tF %<tR",time);}
 static String stamp(Path path){return date(Long.parseLong(path.getFileName().toString().split("-")[0]));}
 private static List<Path> folders(Path dir)throws IOException{
  ProsperoDownloads.noLinks(dir);
  if(Files.notExists(dir))return List.of();
  try(var stream=Files.list(dir)){
   return stream.filter(p->Files.isDirectory(p,LinkOption.NOFOLLOW_LINKS)&&Files.isRegularFile(p.resolve("level.dat"),LinkOption.NOFOLLOW_LINKS))
    .sorted(Comparator.reverseOrder()).toList();
  }
 }
 List<Entry> list()throws IOException{
  var result=new ArrayList<Entry>();
  for(Path p:folders(saves)){
   var copies=folders(backups(p)).stream().filter(b->b.getFileName().toString().matches("[0-9]{13}-[a-f0-9-]{36}")).toList();
   try{
    var m=new Metadata(p);
    result.add(new Entry(p,m.name,date(m.time)+"    "+m.mode+"    "+m.version,copies));
   }catch(IOException bad){result.add(new Entry(p,p.getFileName().toString(),"Unreadable metadata. Backup only",copies));}
  }
  result.sort(Comparator.comparing(Entry::name,String.CASE_INSENSITIVE_ORDER));
  return result;
 }
 // Locate the modified UTF string in Data. Preserve every other byte, including mod tags.
 static final class Metadata{
  int dataEnd=-1,packEnd=-1;
  final Map<String,int[]> ranges=new HashMap<>();
  final List<String> enabled=new ArrayList<>(),disabled=new ArrayList<>();
  void selection(Path folder,String id,boolean active)throws IOException{
   if(dataEnd<0)throw new Problem("No world data found.");
   if(!ranges.containsKey("Enabled"))enabled.add("vanilla");
   enabled.removeIf(id::equals);disabled.removeIf(id::equals);
   (active?enabled:disabled).add(id);
   var bytes=new ByteArrayOutputStream();
   var out=new DataOutputStream(bytes);
   int at=0;
   for(var range:ranges.values().stream().sorted(Comparator.comparingInt(a->a[0])).toList()){
    out.write(data,at,range[0]-at);at=range[1];
   }
   int insert=packEnd<0?dataEnd:packEnd;
   out.write(data,at,insert-at);
   if(packEnd<0){out.writeByte(10);out.writeUTF("DataPacks");}
   ProsperoPacks.strings(out,"Enabled",enabled);
   ProsperoPacks.strings(out,"Disabled",disabled);
   if(packEnd<0)out.writeByte(0);
   out.write(data,insert,data.length-insert);
   Path tmp=Files.createTempDirectory(folder,".pack-");
   Path file=tmp.resolve("level.dat");
   try{
    try(var gzip=new GZIPOutputStream(Files.newOutputStream(file))){bytes.writeTo(gzip);}
    var check=new Metadata(tmp);
    if(!check.enabled.equals(enabled)||!check.disabled.equals(disabled))throw new Problem("Could not verify pack selection.");
    Files.move(file,folder.resolve("level.dat"),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
   }finally{Files.deleteIfExists(file);Files.deleteIfExists(tmp);}
  }
  static final int LIMIT=16<<20;
  final byte[] data;
  final DataInputStream in;
  int start,end,budget=2_000_000;
  long time;
  String name,mode="",version="";
  Metadata(Path folder)throws IOException{
   Path file=folder.resolve("level.dat");
   ProsperoDownloads.noLinks(file);
   time=Files.getLastModifiedTime(file).toMillis();
   try(var gzip=new GZIPInputStream(Files.newInputStream(file))){data=gzip.readNBytes(LIMIT+1);}
   in=new DataInputStream(new ByteArrayInputStream(data));
   if(data.length>LIMIT||in.readUnsignedByte()!=10)throw new IOException();
   in.readUTF();read(10,0,1);
   if(name==null||in.available()!=0)throw new IOException();
  }
  int count()throws IOException{
   int n=in.readInt();
   if(n<0||n>LIMIT)throw new IOException();
   return n;
  }
  void read(int tag,int depth,int scope)throws IOException{
   if(depth>128||--budget<0)throw new IOException();
   switch(tag){
    case 1,2,3,4,5,6->in.skipNBytes(new int[]{0,1,2,4,8,4,8}[tag]);
    case 7,11,12->in.skipNBytes((long)count()*(tag==7?1:tag==11?4:8));
    case 8->in.skipNBytes(in.readUnsignedShort());
    case 9->{int type=in.readUnsignedByte();for(int i=count();i>0;i--)read(type,depth+1,0);}
    case 10->{
     for(int t;(t=in.readUnsignedByte())!=0;){
      int tagStart=data.length-in.available()-1;
      String k=in.readUTF();
      if(scope==2&&k.equals("DataPacks")){
       if(packEnd>=0||t!=10)throw new IOException();
       read(t,depth+1,4);continue;
      }
      if(scope==4&&(k.equals("Enabled")||k.equals("Disabled"))){
       if(t!=9||ranges.containsKey(k))throw new IOException();
       int type=in.readUnsignedByte(),n=count();
       if((n>0&&type!=8)||n>65536)throw new IOException();
       for(int i=0;i<n;i++)(k.equals("Enabled")?enabled:disabled).add(in.readUTF());
       ranges.put(k,new int[]{tagStart,data.length-in.available()});continue;
      }
      if(scope==2&&t==8&&k.equals("LevelName")){
       if(name!=null)throw new IOException();
       start=data.length-in.available();name=in.readUTF();end=data.length-in.available();
      }else if(scope==2&&t==4&&k.equals("LastPlayed"))time=in.readLong();
      else if(scope==2&&t==3&&k.equals("GameType"))mode=switch(in.readInt()){
       case 0->"Survival";case 1->"Creative";case 2->"Adventure";case 3->"Spectator";default->"";};
      else if(scope==3&&t==8&&k.equals("Name"))version=in.readUTF();
      else read(t,depth+1,t==10&&scope==1&&k.equals("Data")?2:t==10&&scope==2&&k.equals("Version")?3:0);
     }
     if(scope==2)dataEnd=data.length-in.available()-1;
     if(scope==4)packEnd=data.length-in.available()-1;
    }
    default->throw new IOException();
   }
  }
  void rename(Path folder,String label)throws IOException{
   if(label.isBlank()||label.length()>128||label.chars().anyMatch(Character::isISOControl))throw new Problem("Choose a valid world name.");
   Path temp=Files.createTempDirectory(folder,".rename-");
   Path file=temp.resolve("level.dat");
   try{
    try(var out=new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(file)))){
     out.write(data,0,start);out.writeUTF(label);out.write(data,end,data.length-end);
    }
    if(!new Metadata(temp).name.equals(label))throw new IOException();
    Files.move(file,folder.resolve("level.dat"),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
   }finally{Files.deleteIfExists(file);Files.deleteIfExists(temp);}
  }
 }
 private static void check(BooleanSupplier cancel)throws IOException{
  if(cancel.getAsBoolean())throw new Problem("Cancelled. No changes saved.");
 }
 static long walk(Path source,Path dest,BooleanSupplier cancel)throws IOException{
  long[] bytes={0};
  byte[] buffer=new byte[131072];
  Files.walkFileTree(source,new SimpleFileVisitor<>(){
   public FileVisitResult preVisitDirectory(Path dir,BasicFileAttributes a)throws IOException{
    check(cancel);
    if(dest!=null&&!dir.equals(source))Files.createDirectory(dest.resolve(source.relativize(dir)));
    return FileVisitResult.CONTINUE;
   }
   public FileVisitResult visitFile(Path file,BasicFileAttributes a)throws IOException{
    check(cancel);
    if(!a.isRegularFile())throw new Problem("World contains linked or unsupported files.");
    if(file.equals(source.resolve("session.lock")))return FileVisitResult.CONTINUE;
    bytes[0]+=a.size();
    if(dest!=null){
     Path target=dest.resolve(source.relativize(file));
     try(var in=Files.newInputStream(file);var out=Files.newOutputStream(target,StandardOpenOption.CREATE_NEW)){
      for(int n;(n=in.read(buffer))!=-1;){check(cancel);out.write(buffer,0,n);}
     }
     if(Files.mismatch(file,target)!=-1)throw new Problem("Copy verification failed.");
    }
    return FileVisitResult.CONTINUE;
   }
  });
  return bytes[0];
 }
 static String size(Path p,BooleanSupplier cancel)throws IOException{
  ProsperoDownloads.noLinks(p);
  return String.format(Locale.ROOT,"%.1f MB",walk(p,null,cancel)/1048576.0);
 }
 enum Action {RENAME,DUPLICATE,BACKUP,RESTORE}
 Path apply(Entry entry,Action action,String label,Path backup,BooleanSupplier cancel)throws IOException{
  return apply(entry,action,label,backup,cancel,null);
 }
 interface AfterBackup {void run()throws IOException;}
 Path apply(Entry entry,Action action,String label,Path backup,BooleanSupplier cancel,AfterBackup after)throws IOException{
  Path world=entry.path();
  if(!saves.equals(world.getParent())||!world.equals(world.normalize()))throw new IOException();
  boolean restore=action==Action.RESTORE;
  Path source=restore?backup:world;
  if(restore&&(!backups(world).equals(source.getParent())||!source.equals(source.normalize())||!entry.backups.contains(source)))throw new IOException();
  ProsperoDownloads.noLinks(world.resolve("session.lock"));
  ProsperoDownloads.noLinks(source.resolve("level.dat"));
  if(!Files.isRegularFile(source.resolve("level.dat"))||!Files.isDirectory(world))throw new IOException();
  try(var channel=FileChannel.open(world.resolve("session.lock"),StandardOpenOption.CREATE,StandardOpenOption.WRITE);
      var lock=channel.tryLock()){
   if(lock==null)throw new Problem("Close this world first.");
   check(cancel);
   if(action==Action.RENAME){new Metadata(world).rename(world,label.strip());return world;}
   boolean snapshot=action==Action.BACKUP;
   Path parent=snapshot?backups(world):saves;
   ProsperoDownloads.noLinks(parent);Files.createDirectories(parent);
   Path target=parent.resolve((snapshot?System.currentTimeMillis()+"-":"MCVR-")+UUID.randomUUID());
   long bytes=walk(source,null,cancel),free=parent.toFile().getUsableSpace();
   if(free>0&&free<bytes+1048576)throw new Problem("Free up storage before copying this world.");
   Path stage=Files.createTempDirectory(saves.getParent().getParent(),".mcvr-stage-");
   try{
    if(walk(source,stage,cancel)!=bytes)throw new Problem("World changed while copying.");
    if(!snapshot){
     var meta=new Metadata(stage);
     String base=meta.name+(restore?" (Restored)":" (Copy)");
     var names=new HashSet<String>();
     for(var item:list())names.add(item.name);
     String next=base;
     for(int i=2;names.contains(next);i++)next=base+" "+i;
     meta.rename(stage,next);
    }
    check(cancel);Files.move(stage,target,StandardCopyOption.ATOMIC_MOVE);if(snapshot&&after!=null){check(cancel);after.run();}
    return snapshot?world:target;
   }finally{
    cleanup(stage);
   }
  }catch(OverlappingFileLockException busy){throw new Problem("Close this world first.");}
 }
 private static final long MAX_WORLD=16L<<30;
 static void validEntry(String name)throws Problem{
  if(name.isEmpty()||name.length()>1024||name.contains("\\")||name.contains(":")||
     name.chars().anyMatch(Character::isISOControl)||name.split("/",-1).length>64)
   throw new Problem("Unsupported world ZIP path.");
  for(String part:name.split("/",-1))if(part.isEmpty()||part.equals(".")||part.equals(".."))
   throw new Problem("Invalid world ZIP path.");
 }
 Path importZip(Path archive,BooleanSupplier cancel)throws IOException{
  ProsperoDownloads.noLinks(saves);
  Files.createDirectories(saves);
  Path stage=Files.createTempDirectory(saves.getParent().getParent(),".mcvr-import-");
  try{
   var meta=extractZip(archive,stage,cancel);
   var names=new HashSet<String>();
   for(var item:list())names.add(item.name);
   if(names.contains(meta.name)){
    String base=meta.name.substring(0,Math.min(100,meta.name.length()))+" (Imported)",label=base;
    for(int i=2;names.contains(label);i++)label=base+" "+i;
    meta.rename(stage,label);
   }
   Path target=saves.resolve("MCVR-"+UUID.randomUUID());
   check(cancel);return Files.move(stage,target,StandardCopyOption.ATOMIC_MOVE);
  }finally{cleanup(stage);}
 }
 static Metadata extractZip(Path archive,Path stage,BooleanSupplier cancel)throws IOException{
  try(var zip=new ZipFile(archive.toFile())){
   if(zip.size()>100000)throw new Problem("Too many files in this world.");
   String prefix=null;
   for(var entries=zip.entries();entries.hasMoreElements();){
    check(cancel);
    var e=entries.nextElement();
    String n=e.getName();
    validEntry(e.isDirectory()?n.substring(0,n.length()-1):n);
    if(n.matches("([^/]+/)?level[.]dat")){
     if(prefix!=null)throw new Problem("Upload one world per ZIP.");
     prefix=n.substring(0,n.length()-9);
    }
   }
   if(prefix==null)throw new Problem("Missing level.dat at the ZIP root or one folder inside.");
   long remaining=MAX_WORLD;
   byte[] buffer=new byte[131072];
   for(var entries=zip.entries();entries.hasMoreElements();){
    check(cancel);
    var e=entries.nextElement();
    String n=e.getName();
    if(!n.startsWith(prefix)||e.isDirectory()||n.startsWith("__MACOSX/"))continue;
    n=n.substring(prefix.length());
    if(n.equals("session.lock"))continue;
    Path target=stage.resolve(n);
    if(!target.normalize().startsWith(stage)||e.getSize()<0||e.getSize()>remaining)
     throw new Problem("Invalid ZIP or expanded world exceeds 16 GiB.");
    Files.createDirectories(target.getParent());
    var crc=new CRC32();
    long written=0;
    try(var in=zip.getInputStream(e);var out=Files.newOutputStream(target,StandardOpenOption.CREATE_NEW)){
     for(int count;(count=in.read(buffer))!=-1;){
      check(cancel);
      if((written+=count)>e.getSize())throw new Problem("Invalid ZIP entry size.");
      crc.update(buffer,0,count);out.write(buffer,0,count);
     }
    }
    if(written!=e.getSize()||crc.getValue()!=e.getCrc())throw new Problem("Damaged world ZIP.");
    remaining-=written;
   }
   Metadata meta;
   try{meta=new Metadata(stage);}catch(IOException bad){throw new Problem("Invalid Minecraft Java level.dat.");}
   return meta;
  }catch(ZipException|IllegalArgumentException bad){throw new Problem("Invalid world ZIP. Use an unencrypted Java world archive.");}
 }
 void exportZip(Entry entry,Path archive,BooleanSupplier cancel)throws IOException{
  Path world=entry.path(),session=world.resolve("session.lock");
  if(!saves.equals(world.getParent())||!world.equals(world.normalize()))throw new IOException();
  ProsperoDownloads.noLinks(session);
  ProsperoDownloads.noLinks(world.resolve("level.dat"));
  try(var channel=FileChannel.open(session,StandardOpenOption.CREATE,StandardOpenOption.WRITE);
      var lock=channel.tryLock()){
   if(lock==null)throw new Problem("Close this world first.");
   try(var zip=new ZipOutputStream(new BufferedOutputStream(Files.newOutputStream(archive)));
       var files=Files.walk(world)){
    zip.setLevel(1);
    byte[] bytes=new byte[131072];
    long remaining=MAX_WORLD;
    int total=0;
    for(var it=files.iterator();it.hasNext();){
     check(cancel);
     Path p=it.next();
     if(Files.isDirectory(p,LinkOption.NOFOLLOW_LINKS)||p.equals(session))continue;
     if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS))throw new Problem("Unsupported world file.");
     if(++total>100000)throw new Problem("Too many files in this world.");
     String name=world.relativize(p).toString();
     validEntry(name);
     zip.putNextEntry(new ZipEntry(name));
     try(var in=Files.newInputStream(p)){
      for(int n;(n=in.read(bytes))!=-1;){
       check(cancel);
       if((remaining-=n)<0)throw new Problem("World exceeds 16 GiB.");
       zip.write(bytes,0,n);
      }
     }
     zip.closeEntry();
    }
   }
  }catch(OverlappingFileLockException busy){throw new Problem("Close this world first.");}
 }
 static void cleanup(Path stage)throws IOException{
  if(Files.exists(stage))try(var files=Files.walk(stage)){
   for(Path path:files.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(path);
  }
 }
}
