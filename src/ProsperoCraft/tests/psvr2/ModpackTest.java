import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import java.security.MessageDigest;
import java.net.*;
import java.net.http.*;

public class ModpackTest {
 static byte[] zip(Map<String,String> entries)throws Exception{
  var bytes=new ByteArrayOutputStream();
  try(var out=new ZipOutputStream(bytes)){
   for(var entry:entries.entrySet()){
    out.putNextEntry(new ZipEntry(entry.getKey()));
    out.write(entry.getValue().getBytes());out.closeEntry();
   }
  }
  return bytes.toByteArray();
 }
 public static void main(String[] args)throws Exception{
  var dir=Files.createTempDirectory("mcvr-modpacks").toRealPath();
  try{
   var lib=new ProsperoLibrary(dir);
   var original=lib.add("Demo","26.3",32,"fabric",true);
   Files.writeString(lib.game(original).resolve("options.txt"),"keep");
   var jar=zip(Map.of("fabric.mod.json","{\"schemaVersion\":1,\"id\":\"demo\",\"version\":\"1.0.0\"}"));
   String hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-512").digest(jar));
   String index="""
    {"formatVersion":1,"game":"minecraft","name":"Demo","dependencies":{"minecraft":"26.3","fabric-loader":"0.20.1"},
    "files":[{"path":"mods/demo.jar","fileSize":%d,"hashes":{"sha512":"%s"},"downloads":["https://cdn.modrinth.com/demo.jar"]},
    {"env":{"client":"unsupported"}},{"env":{"client":"optional"}}]}
    """.formatted(jar.length,hash);
   var file=dir.resolve("demo.mrpack");
   var downloads=new ProsperoDownloads(url->{assert url.equals("https://cdn.modrinth.com/demo.jar");return new ByteArrayInputStream(jar);});
   var entries=new LinkedHashMap<String,String>();
   entries.put("client-overrides/config/test.json","client");
   entries.put("overrides/config/test.json","common");
   entries.put("server-overrides/config/drop.json","server");
   entries.put("modrinth.index.json",index);
   Files.write(file,zip(entries));
   var copy=lib.importPack(original,file,downloads,(t,n,m)->{},()->false);
   assert copy.name.equals("Demo (2)")&&copy.psvr2&&!copy.defaultContentPending;
   assert Files.readString(lib.game(copy).resolve("config/test.json")).equals("client");
   assert !Files.exists(lib.game(copy).resolve("config/drop.json"));
   assert Arrays.equals(Files.readAllBytes(lib.game(copy).resolve("mods/demo.jar")),jar);
   for(String bad:List.of(index.replace("26.3","1.21.1"),index.replace("fabric-loader","neoforge"),index.replace(hash,"0".repeat(128)),index.replace("cdn.modrinth.com","example.com"),index.replace("mods/demo","../demo"),index)){
    entries.put("modrinth.index.json",bad);Files.write(file,zip(entries));
    try{lib.importPack(original,file,downloads,(t,n,m)->{},()->bad.equals(index));throw new AssertionError("Imported bad pack");}
    catch(IOException expected){}
    assert lib.instances().size()==2;
    try(var pending=Files.list(dir.resolve("pending-copy"))){assert pending.count()==0;}
   }
   assert new ProsperoLibrary(dir).instances().size()==2;
   assert Files.readString(lib.game(original).resolve("options.txt")).equals("keep");
   var search=new ProsperoModrinth(new ProsperoDownloads(url->{
    assert url.contains("modpack")&&url.contains("fabric")&&url.contains("26.3");
    return new ByteArrayInputStream("{\"hits\":[],\"total_hits\":0}".getBytes());
   }));
   search.search(ProsperoModrinth.Kind.MOD,"26.3","fabric","",0,()->false,true);
   if(Arrays.asList(args).contains("--web")){
   var owner=new ProsperoWeb.Owner(){
    public Object snapshot(){return Map.of();}
    public void begin(){}
    public void end(boolean changed){assert changed;}
   };
   try(var web=new ProsperoWeb(lib,owner,0,()->List.of("127.0.0.1"),System::currentTimeMillis);
       var http=HttpClient.newHttpClient()){
    String host="http://127.0.0.1:"+web.port();
    var auth=HttpRequest.newBuilder(URI.create(host+"/pair")).header("Origin",host)
     .header("X-Prospero-Request","1").header("X-Pair-Code",web.pairing()).POST(HttpRequest.BodyPublishers.noBody()).build();
    var reply=http.send(auth,HttpResponse.BodyHandlers.ofString());
    assert reply.statusCode()==200:reply.body();
    String cookie=reply.headers().firstValue("set-cookie").orElseThrow().split(";")[0];
    byte[] local=zip(Map.of("modrinth.index.json",index.substring(0,index.indexOf('['))+"[]}", "overrides/options.txt","from browser"));
    var upload=HttpRequest.newBuilder(URI.create(host+"/content/"+original.id+"/modpacks/import")).header("Origin",host)
     .header("X-Prospero-Request","1").header("Cookie",cookie).PUT(HttpRequest.BodyPublishers.ofByteArray(local)).build();
    reply=http.send(upload,HttpResponse.BodyHandlers.ofString());
    assert reply.statusCode()==200:reply.body();
    assert lib.instances().size()==3;
    assert Files.readString(lib.game(lib.instances().get(2)).resolve("options.txt")).equals("from browser");
   }
   System.out.println("Paired browser upload passed");
   }
   System.out.println("Modpack search, install, isolation, rollback and reload passed");
  }finally{
   try(var tree=Files.walk(dir)){for(var p:tree.sorted(Comparator.reverseOrder()).toList())Files.delete(p);}
  }
 }
}
