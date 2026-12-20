import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

public class WorldTest {
 static void fixture(Path p,String name)throws IOException{
  try(var d=new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(p)))){
   d.writeByte(10);d.writeUTF("");d.writeByte(10);d.writeUTF("Data");
   d.writeByte(9);d.writeUTF("mod");d.writeByte(10);d.writeInt(1);
   d.writeByte(8);d.writeUTF("LevelName");d.writeUTF("Nested");d.writeByte(0);
   d.writeByte(8);d.writeUTF("LevelName");d.writeUTF(name);
   d.writeByte(3);d.writeUTF("GameType");d.writeInt(1);
   d.writeByte(10);d.writeUTF("Version");d.writeByte(8);d.writeUTF("Name");d.writeUTF("26.3");
   d.writeByte(0);d.writeByte(0);d.writeByte(0);
  }
 }
 public static void main(String[] args)throws Exception{
  Path root=Files.createTempDirectory("test60").toRealPath();
  try{
   var lib=new ProsperoLibrary(root);
   var instance=lib.add("Test","26.3",32,"fabric",true);
   var game=lib.game(instance);
   var manager=new ProsperoWorlds(game);
   Path world=Files.createDirectories(game.resolve("saves/Original"));
   fixture(world.resolve("level.dat"),"Alpha");
   Files.createDirectories(world.resolve("datapacks"));
   Path block=Files.writeString(world.resolve("datapacks/data"),"before");
   var entry=manager.list().getFirst();
   assert entry.info().contains("Creative")&&entry.info().contains("26.3");
   var action=ProsperoWorlds.Action.DUPLICATE;
   try(var file=FileChannel.open(world.resolve("session.lock"),StandardOpenOption.CREATE,StandardOpenOption.WRITE);var lock=file.lock()){
    try{manager.apply(entry,action,null,null,()->false);throw new AssertionError();}catch(ProsperoWorlds.Problem expected){}
   }
   Files.createSymbolicLink(world.resolve("link"),block);
   try{manager.apply(entry,action,null,null,()->false);throw new AssertionError();}catch(ProsperoWorlds.Problem expected){}
   Files.delete(world.resolve("link"));
   int[] checks={0};
   try{manager.apply(entry,action,null,null,()->++checks[0]>8);throw new AssertionError();}catch(ProsperoWorlds.Problem expected){}
   assert manager.list().size()==1;
   manager.apply(entry,ProsperoWorlds.Action.RENAME,"Beta",null,()->false);
   fixture(root.resolve("expected"),"Beta");
   assert Files.mismatch(root.resolve("expected"),world.resolve("level.dat"))==-1;
   var app=new ProsperoLauncher(null,root,null);
   ApprovedMenuTest.set(app,"page",5);ApprovedMenuTest.set(app,"row",4);ApprovedMenuTest.set(app,"detail",instance);
   assert app.tick(0x40)[15].equals("9");app.tick(0x4000);
   var f=ApprovedMenuTest.waitIdle(app);
   assert f[11].equals("19")&&f[32].equals("Beta"):Arrays.toString(f);
   app.tick(0x20);app.tick(0x40);app.tick(0x40);app.tick(0x4000);
   f=ApprovedMenuTest.waitIdle(app);assert f[86].startsWith("Latest"):Arrays.toString(f);
   Files.writeString(block,"after");
   app.tick(0x20);for(int i=0;i<3;i++)app.tick(0x40);
   assert app.tick(0x4000)[11].equals("10");
   app.tick(0x4000);f=ApprovedMenuTest.waitIdle(app);
   assert f[85].equals("Beta (Restored)"):Arrays.toString(f);
   assert Files.readString(manager.list().getLast().path().resolve("datapacks/data")).equals("before");
   assert Files.readString(block).equals("after");
   for(int i=0;i<2;i++)manager.apply(entry,action,null,null,()->false);
   assert manager.list().stream().anyMatch(e->e.name().equals("Beta (Copy) 2"));
   Path archive=root.resolve("world.zip");
   manager.exportZip(manager.list().stream().filter(e->e.name().equals("Beta")).findFirst().orElseThrow(),archive,()->false);
   try(var zip=new ZipFile(archive.toFile())){
    assert zip.getEntry("session.lock")==null;
    assert zip.getEntry("level.dat")!=null;
   }
   Path imported=manager.importZip(archive,()->false);
   assert Files.readString(imported.resolve("datapacks/data")).equals("after");
   assert manager.list().stream().anyMatch(e->e.name().equals("Beta (Imported)"));
   int count=manager.list().size();
   for(String extra:List.of("wrapped/data","../outside","another/level.dat","wrapped/../bad")){
    try(var zip=new ZipOutputStream(Files.newOutputStream(archive))){
     zip.putNextEntry(new ZipEntry("wrapped/level.dat"));
     Files.copy(world.resolve("level.dat"),zip);
     zip.putNextEntry(new ZipEntry(extra));zip.write(7);
    }
    if(extra.equals("wrapped/data")){
     assert Files.size(manager.importZip(archive,()->false).resolve("data"))==1;count++;
    }else try{manager.importZip(archive,()->false);throw new AssertionError();}catch(ProsperoWorlds.Problem expected){}
    assert manager.list().size()==count;
   }
   var packs=new ProsperoPacks(game,"26.3",()->false,new ProsperoDownloads());
   assert packs.create("lava",null).equals("Lava Rises");
   var lava=manager.list().stream().filter(e->e.name().equals("Lava Rises")).findFirst().orElseThrow();
   var metadata=new ProsperoWorlds.Metadata(lava.path());
   assert metadata.enabled.equals(List.of("vanilla","file/lava.zip"));
   assert metadata.version.equals("26.3");
   var pack=packs.list(lava).getFirst();
   assert pack.enabled()&&packs.list(entry).isEmpty();
   packs.toggle(lava,pack.id(),false);
   assert !packs.list(lava).getFirst().enabled();
   metadata=new ProsperoWorlds.Metadata(lava.path());
   assert metadata.disabled.equals(List.of("file/lava.zip"))&&metadata.enabled.equals(List.of("vanilla"));
   packs.toggle(lava,pack.id(),true);
   assert packs.list(lava).getFirst().enabled();
   var saved=manager.list().stream().filter(e->e.path().equals(lava.path())).findFirst().orElseThrow();
   assert saved.backups().size()==2;
   assert new ProsperoWorlds.Metadata(saved.backups().getFirst()).disabled.contains("file/lava.zip");
   assert packs.create("lava",entry).equals("Lava Rises 2");
   assert Files.readString(block).equals("after")&&packs.list(entry).isEmpty();
   try{packs.install(entry,archive,"bad.zip");throw new AssertionError();}catch(ProsperoWorlds.Problem expected){}
   Path sample=Files.copy(lava.path().resolve("datapacks/lava.zip"),root.resolve("test.zip"));
   packs.install(entry,sample,"test.zip");
   assert packs.list(entry).getFirst().enabled()&&packs.list(lava).size()==1;
   assert new ProsperoWorlds.Metadata(world).name.equals("Beta");
   System.out.println("PASS fresh and custom-map presets, isolated packs, backup and selection");
   System.out.println("World Manager checks passed");
  }finally{try(var files=Files.walk(root)){for(var p:files.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
 }
}
