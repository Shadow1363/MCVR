// SPDX-License-Identifier: GPL-3.0-or-later
import com.google.gson.Gson;
import java.lang.classfile.ClassFile;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.classfile.attribute.ModuleAttribute;
import java.lang.classfile.attribute.ModuleRequireInfo;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.jar.JarFile;
import java.util.zip.GZIPInputStream;

/** Pinned official client processors. No external JVM or publisher game files in MCVR. */
final class ProsperoNeoForge {
 // FML 12 closes its game loader before Client.main returns. Keep its startup
 // result alive through the same shutdown audit used by the other loaders.
 static void runClient(Class<?> client,String[] args,ProsperoSession session,
                       java.util.function.Consumer<String> checkpoint)throws Throwable{
  Class<?> entry=client.getSuperclass();
  Class<?> dist=client.getClassLoader().loadClass("net.neoforged.api.distmarker.Dist");
  var start=entry.getDeclaredMethod("startup",String[].class,boolean.class,dist,boolean.class);
  var bind=entry.getDeclaredMethod("createMainMethodCallable",start.getReturnType(),String.class);
  start.setAccessible(true);
  bind.setAccessible(true);
  try(var result=(AutoCloseable)start.invoke(null,args,false,dist.getField("CLIENT").get(null),true)){
   var main=(java.lang.invoke.MethodHandle)bind.invoke(null,result,"net.minecraft.client.main.Main");
   Object fml=result.getClass().getMethod("loader").invoke(result);
   // Exact lookups avoid resolving FML's optional java.instrument signatures on PS5.
   var lookup=MethodHandles.publicLookup();
   Class<?> programArgs=client.getClassLoader().loadClass("net.neoforged.fml.loading.ProgramArgs");
   Object program=lookup.findVirtual(fml.getClass(),"getProgramArgs",MethodType.methodType(programArgs)).invoke(fml);
   String[] filtered=(String[])program.getClass().getMethod("getArguments").invoke(program);
   ClassLoader game=(ClassLoader)lookup.findVirtual(fml.getClass(),"getCurrentClassLoader",MethodType.methodType(ClassLoader.class)).invoke(fml);
   main.invokeExact(filtered);
   checkpoint.accept("NeoForge client returned; checking shutdown before FML closes");
   session.awaitCleanReturn(game,2000,checkpoint);
  }
 }
 record Step(String[] cp,String[] args){}
 record Profile(String version,String main,String[] args,Map<String,String> data,String[] cp,Step[] steps,String[][] files){}
 static boolean supports(String game){return "26.3".equals(game)||"1.21.1".equals(game);}
 final Path root,client,libs;
 final String game;
 final Profile p;
 ProsperoNeoForge(Path cache,String game)throws IOException{
  this.game=game;
  try(var in=new GZIPInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(ProsperoNeoPins.data(game))))){
   p=new Gson().fromJson(new InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8),Profile.class);
  }
  root=cache.toAbsolutePath().resolve("neoforge/"+p.version);
  client=cache.toAbsolutePath().resolve("versions/"+game+"/client.jar");
  libs=root.resolve("libraries");
 }
 Path data(String key){return root.resolve(p.data.get(key));}
 List<Path> outputs(){
  return game.equals("26.3")?List.of(data("PATCHED")):List.of(data("PATCHED"),data("MC_EXTRA"),data("MC_SRG"));
 }
 String signature()throws Exception{
  StringBuilder s=new StringBuilder(ProsperoDownloads.hash(client,"SHA-256"));
  for(Path f:outputs()){
   ProsperoDownloads.noLinks(f);
   s.append(' ').append(ProsperoDownloads.hash(f,"SHA-256"));
  }
  return s.toString();
 }
 void prepare(ProsperoDownloads dl,ProsperoInstall.Progress report,BooleanSupplier cancel,boolean offline)throws Exception{
  ProsperoDownloads.noLinks(root);
  var ready=root.resolve("complete.sha256");
  boolean cached=false;
  try{cached=Files.isRegularFile(ready)&&Files.size(ready)<512&&Files.readString(ready).equals(signature());}
  catch(IOException missing){}
  Set<String> runtime=new HashSet<>();
  for(String name:p.cp)runtime.add("libraries/"+name);
  int n=0;
  for(String[] x:p.files){
   ProsperoInstall.active(cancel);
   Path path=root.resolve(x[0]);
   if(cached && !runtime.contains(x[0]))continue;
   report.update("NeoForge "+p.version+" libraries",++n,p.files.length);
   ProsperoDownloads.noLinks(path);
   if(offline){
    if(!Files.isRegularFile(path)||!ProsperoDownloads.hash(path,"SHA-256").equals(x[2]))throw new IOException("Repair NeoForge online first");
   }else dl.obtain(new ProsperoDownloads.Pin(x[1],"SHA-256",x[2],Long.parseLong(x[3])),path,cancel);
  }
  if(cached)return;
  if(offline)throw new IOException("Install NeoForge online first");
  Files.deleteIfExists(ready);
  for(String path:p.data.values()){
   Path target=root.resolve(path);ProsperoDownloads.noLinks(target);Files.createDirectories(target.getParent());
  }
  try(var jar=new JarFile(root.resolve("installer.jar").toFile());var in=jar.getInputStream(jar.getJarEntry("data/client.lzma"))){
   Files.copy(in,data("BINPATCH"),StandardCopyOption.REPLACE_EXISTING);
  }
  n=0;
  for(Step step:p.steps){
   ProsperoInstall.active(cancel);
   report.update("Preparing NeoForge "+(++n)+"/"+p.steps.length,n-1,p.steps.length);
   process(step);
  }
  for(Path file:outputs())try(var check=new JarFile(file.toFile())){
   if(check.size()==0)throw new IOException("Empty NeoForge output");
  }
  Files.writeString(ready,signature(),StandardOpenOption.CREATE_NEW);
 }
 void process(Step step)throws Exception{
  URL[] urls=new URL[step.cp.length];
  for(int i=0;i<urls.length;i++)urls[i]=libs.resolve(step.cp[i]).toUri().toURL();
  String main;
  try(var jar=new JarFile(libs.resolve(step.cp[0]).toFile())){main=jar.getManifest().getMainAttributes().getValue("Main-Class");}
  String[] args=step.args.clone();
  for(int i=0;i<args.length;i++){
   String a=args[i].replace("{ROOT}",root.toString()).replace("{MINECRAFT_JAR}",client.toString());
   for(String key:p.data.keySet())a=a.replace("{"+key+"}",data(key).toString());
   args[i]=a;
  }
  var thread=Thread.currentThread();var before=thread.getContextClassLoader();
  try(var tools=new URLClassLoader(urls,ClassLoader.getPlatformClassLoader())){
   thread.setContextClassLoader(tools);
   Class.forName(main,true,tools).getMethod("main",String[].class).invoke(null,(Object)args);
  }catch(java.lang.reflect.InvocationTargetException error){throw new IOException("NeoForge "+main+": "+error.getCause(),error.getCause());}
  finally{thread.setContextClassLoader(before);}
 }

 // BootstrapLauncher 2 requires named modules in the boot layer. Stage
 // just the pinned module files and request a single NeoForge JVM boot.
 static boolean bootJar(String name){
  return name.startsWith("cpw/mods/bootstraplauncher/")||name.startsWith("cpw/mods/securejarhandler/")||
         name.startsWith("org/ow2/asm/")||name.startsWith("net/neoforged/JarJarFileSystems/");
 }
 void stageModules(Path dir)throws Exception{
  ProsperoDownloads.noLinks(dir);
  Files.createDirectories(dir);
  for(String name:p.cp)if(bootJar(name)){
   Path from=libs.resolve(name),dest=dir.resolve(from.getFileName());
   ProsperoDownloads.noLinks(dest);
   Path tmp=Files.createTempFile(dir,"module-",".tmp");
   try{
    Files.copy(from,tmp,StandardCopyOption.REPLACE_EXISTING);
    if(!ProsperoDownloads.hash(tmp,"SHA-256").equals(ProsperoDownloads.hash(from,"SHA-256")))throw new IOException("Incomplete NeoForge module");
    Files.move(tmp,dest,StandardCopyOption.REPLACE_EXISTING);
   }finally{Files.deleteIfExists(tmp);}
  }
  Path request=dir.resolve("next");
  ProsperoDownloads.noLinks(request);
  Files.writeString(request,p.version);
 }
 void requireModules()throws Exception{
  if(game.equals("1.21.1")&&ModuleLayer.boot().findModule("cpw.mods.securejarhandler").isEmpty()){
   stageModules(Path.of("/download0/mcvr-neo211"));
   throw new IOException("NeoForge ready. Close MCVR, reopen and press Play again.");
  }
 }
 // Mixin's optional Java agent isn't used by ModLauncher. The PS5
 // runtime omits java.instrument. Keep the original verified JAR intact
 // and mark just this dependency static in a private runtime copy.
 Path mixin(Path original)throws Exception{
  Path out=root.resolve("runtime").resolve(original.getFileName());
  ProsperoDownloads.noLinks(out);
  Files.createDirectories(out.getParent());
  try(var jar=new JarFile(original.toFile());
      var dest=new java.util.jar.JarOutputStream(Files.newOutputStream(out))){
   for(var item:Collections.list(jar.entries())){
    dest.putNextEntry(new java.util.jar.JarEntry(item.getName()));
    try(var in=jar.getInputStream(item)){
     if(!item.getName().equals("module-info.class"))in.transferTo(dest);
     else{
      var cf=ClassFile.of();
      dest.write(cf.transformClass(cf.parse(in.readAllBytes()),(builder,element)->{
       if(element instanceof ModuleAttribute m){
        var requires=m.requires().stream().map(r->r.requires().name().equalsString("java.instrument")
         ?ModuleRequireInfo.of(r.requires(),r.requiresFlagsMask()|ClassFile.ACC_STATIC_PHASE,r.requiresVersion().orElse(null)):r).toList();
        builder.with(ModuleAttribute.of(m.moduleName(),m.moduleFlagsMask(),m.moduleVersion().orElse(null),
           requires,m.exports(),m.opens(),m.uses(),m.provides()));
       }else builder.with(element);
      }));
     }
    }
    dest.closeEntry();
   }
  }
  return out;
 }
 URLClassLoader loader(URLClassLoader vanilla)throws Exception{
  var urls=new ArrayList<URL>();
  var replaced=new HashSet<String>();
  for(String name:p.cp){
   Path path=libs.resolve(name);
   replaced.add(path.getParent().getParent().getFileName().toString());
   // 1.21.1 loads these from the staged JVM module path. BootstrapLauncher
   // rejects a second path for a boot module, even for identical bytes.
   // Keep the replacement above so Vanilla cannot add its copy back.
   if(game.equals("1.21.1")&&bootJar(name))continue;
   if(game.equals("1.21.1")&&name.startsWith("net/fabricmc/sponge-mixin/")&&ModuleLayer.boot().findModule("java.instrument").isEmpty())path=mixin(path);
   if(!name.endsWith("-universal.jar"))urls.add(path.toUri().toURL());
  }
  for(URL url:vanilla.getURLs()){
   Path file=Path.of(url.toURI());
   if(file.equals(client)||replaced.contains(file.getParent().getParent().getFileName().toString()))continue;
   urls.add(url);
  }
  return new ProsperoGameLoader(urls.toArray(URL[]::new),vanilla.getParent(),game.equals("1.21.1"));
 }
 // Named modules cannot share packages. Combine only the pinned 1.21.1
 // bindings for ModLauncher, keeping the PS5 implementations first.
 Path bindings(List<Path> inputs)throws IOException{
  Path target=root.resolve("mcvr-bindings.jar");
  ProsperoDownloads.noLinks(target);
  Path tmp=Files.createTempFile(root,"bindings-",".tmp");
  try{
   try(var out=new java.util.jar.JarOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))){
    var seen=new HashSet<String>();
    for(String type:List.of("Bootstrap","RuntimeAbi")){
     String entry="prosperocraft/lwjgl333/"+type+".class";
     seen.add(entry);
     out.putNextEntry(new java.util.jar.JarEntry(entry));
     Files.copy(Path.of("/app0/assets/java25/ports/neo211/"+type+".class"),out);
     out.closeEntry();
    }
    for(Path path:inputs)try(var jar=new JarFile(path.toFile())){
     if(path.getFileName().toString().equals("lwjgl-3.3.3.jar")){
      out.putNextEntry(new java.util.jar.JarEntry("prosperocraft/lwjgl333/lwjgl-core.mf"));
      jar.getManifest().write(out);
      out.closeEntry();
     }
     for(var entry:Collections.list(jar.entries())){
      String name=entry.getName();
      if(entry.isDirectory()||name.startsWith("META-INF/")||name.equals("module-info.class")||!seen.add(name))continue;
      out.putNextEntry(new java.util.jar.JarEntry(name));
      try(var in=jar.getInputStream(entry)){in.transferTo(out);}
      out.closeEntry();
     }
    }
    if(!seen.containsAll(List.of("prosperocraft/lwjgl333/Bootstrap.class","org/lwjgl/glfw/GLFW.class","oshi/ps5/Ps5Hardware.class")))
     throw new IOException("Incomplete NeoForge PS5 platform bindings");
    out.putNextEntry(new java.util.jar.JarEntry("mcvr/NeoBindings.class"));
    Files.copy(Path.of("/app0/assets/java25/ports/NeoBindings.class"),out);
    out.closeEntry();
    out.putNextEntry(new java.util.jar.JarEntry("META-INF/services/cpw.mods.modlauncher.serviceapi.ILaunchPluginService"));
    out.write("mcvr.NeoBindings\n".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
    out.closeEntry();
   }
   Files.move(tmp,target,StandardCopyOption.REPLACE_EXISTING);
   return target;
  }finally{Files.deleteIfExists(tmp);}
 }
 void configure(URLClassLoader loader)throws Exception{
  var paths=new StringJoiner(File.pathSeparator);
  var ports=new ArrayList<Path>();
  for(URL u:loader.getURLs()){
   Path file=Path.of(u.toURI());
   String name=file.getFileName().toString();
   if(game.equals("1.21.1")&&(name.startsWith("lwjgl-")||name.startsWith("oshi-")))ports.add(file);
   else paths.add(file.toString());
  }
  if(game.equals("1.21.1"))paths.add(bindings(ports).toString());
  System.setProperty("java.class.path",paths.toString());
  System.setProperty("libraryDirectory",libs.toString());
  if(game.equals("1.21.1")){
   System.setProperty("legacyClassPath",paths.toString());
   System.setProperty("ignoreList","client-extra,1.21.1.jar");
  }
 }
 static void defaults(Path game)throws IOException{
  Path f=game.resolve("config/fml.toml");
  ProsperoDownloads.noLinks(f);
  Files.createDirectories(f.getParent());
  if(!Files.exists(f))Files.writeString(f,"earlyWindowControl = false\n",StandardOpenOption.CREATE_NEW);
 }
}
