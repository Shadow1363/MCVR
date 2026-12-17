import java.nio.file.*;
import java.util.*;
import java.io.*;
import com.google.gson.*;

public class PresetTest {
 public static void main(String[] args)throws Exception {
  assert ProsperoModrinth.approved("").total()==3;
  assert ProsperoModrinth.approved("SODIUM").total()==2;
  assert ProsperoModrinth.approved("Vitrail").total()==0;
  assert ProsperoModrinth.defaultMods("fabric").getFirst().title().equals("Controlify");
  if(args.length==0)return;
  Path cache=Path.of(args[0]),root=Files.createTempDirectory("mcvr-preset").toRealPath();
  Map<String,Path> assets=new HashMap<>();
  Map<String,String> metadata=new HashMap<>();
  for(String slug:List.of("fabric-api","sodium","sodium-extra","immediatelyfast","vitrail-shaders")){
   String data=Files.readString(cache.resolve(slug+".json"));
   for(var el:JsonParser.parseString(data).getAsJsonArray()){
    var v=el.getAsJsonObject();
    metadata.put("version/"+v.get("id").getAsString(),v.toString());
    metadata.put("project/"+v.get("project_id").getAsString()+"/version",data);
    for(var item:v.getAsJsonArray("files")){
     var f=item.getAsJsonObject();
     assets.put(f.get("url").getAsString(),cache.resolve(f.get("filename").getAsString()));
    }
   }
  }
  var client=new ProsperoModrinth(new ProsperoDownloads(url->{
   if(assets.containsKey(url))return Files.newInputStream(assets.get(url));
   String key=url.substring(ProsperoModrinth.API.length()).split("[?]")[0];
   return new ByteArrayInputStream(Objects.requireNonNull(metadata.get(key),key).getBytes());
  }));
  try(var checker=new ProsperoDependencies.Versions(cache.resolve("loader.jar"),"0.20.1")){
   var game=Files.createDirectories(root.resolve("fresh/game"));
   client.installVR(game,"26.3","fabric",checker,(s,n,m)->{},()->false,false);
   assert client.installed(game).files.size()==5;
   var paths=new ArrayList<Path>();
   for(var f:client.installed(game).files){
    assert ProsperoModrinth.VR_PINS.get(f.project()).equals(f.version());
    paths.add(game.resolve("mods").resolve(f.filename()));
   }
   if(args.length>1)paths.add(Path.of(args[1]));
   assert ProsperoDependencies.requiredUpdates(paths,"26.3",checker).isEmpty();
   var manual=Files.createDirectories(root.resolve("manual/game"));
   Files.createDirectories(manual.resolve("mods"));
   var renamed=manual.resolve("mods/my-sodium.jar");
   Files.copy(cache.resolve("sodium-fabric-0.9.4+mc26.3.jar"),renamed);
   try{client.installVR(manual,"26.3","fabric",checker,(s,n,m)->{},()->false,true);throw new AssertionError();}
   catch(IOException e){assert e.getMessage().contains("Manual sodium"):e;}
   assert Files.mismatch(renamed,cache.resolve("sodium-fabric-0.9.4+mc26.3.jar"))==-1;
   assert client.installed(manual).files.isEmpty();
   var disabled=client.local(game,ProsperoModrinth.Kind.MOD).getFirst();
   client.toggleEnabled(game,disabled);
   try{client.installVR(game,"26.3","fabric",checker,(s,n,m)->{},()->false,true);throw new AssertionError();}
   catch(IOException e){assert e.getMessage().contains("disabled"):e;}
   assert Files.exists(game.resolve("mods").resolve(disabled.filename()+".disabled"));
   var interrupted=Files.createDirectories(root.resolve("interrupted/game"));
   boolean[] cancel={false};
   try{client.installVR(interrupted,"26.3","fabric",checker,(s,n,m)->{if(n>0)cancel[0]=true;},()->cancel[0],false);throw new AssertionError();}
   catch(Exception expected){assert cancel[0];}
   assert client.installed(interrupted).files.isEmpty()&&!Files.exists(interrupted.resolve("mods"));
   System.out.println("PASS manual and disabled mods preserved, cancellation before publish");
   var old=Files.createDirectories(root.resolve("old/game"));
   var mod=ProsperoModrinth.Kind.MOD;
   for(var id:List.of("P7dR8mSH","AANobbMI","PtjYWJkn"))
    client.toggle(old,new ProsperoModrinth.Selection(id,id,mod));
   client.downloadAll(old,"26.3","fabric",(s,n,m)->{},()->false,f->{},checker);
   client.toggle(old,new ProsperoModrinth.Selection("oSIKhgz3","Vitrail",mod));
   try{client.forVR().downloadAll(old,"26.3","fabric",(s,n,m)->{},()->false,f->{},checker);throw new AssertionError();}
   catch(IOException e){assert e.getMessage().contains("Approved"):e;}
   assert client.queue(old).size()==1;
   client.installVR(old,"26.3","fabric",checker,(s,n,m)->{},()->false,true);
   assert client.queue(old).isEmpty();
   assert client.installed(old).files.size()==5;
   try(var saved=Files.walk(old.getParent().resolve("content-updates"))){
    assert saved.filter(Files::isRegularFile).count()==2;
   }
   try(var jars=Files.list(old.resolve("mods"))){assert jars.count()==5;}
   System.out.println("PASS fresh preset, Fabric dependencies, managed pair rollback copies and stale queue cleanup");
  }finally{
   try(var files=Files.walk(root)){for(var p:files.sorted(Comparator.reverseOrder()).toList())Files.delete(p);}
  }
 }
}
