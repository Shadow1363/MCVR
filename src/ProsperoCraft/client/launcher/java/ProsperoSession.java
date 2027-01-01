import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Evidence for a single original Main call. Never mutates game classes/threads. */
public final class ProsperoSession {
 private final Path neoConsole;
 private final Path logs;private final String marker;private final String[] accessors;private final boolean fabricMappings;
 public ProsperoSession(Path logs)throws IOException {
  this(logs,null);
 }
 public ProsperoSession(Path logs,String[] accessors)throws IOException {
  this(logs,accessors,false);
 }
 public ProsperoSession(Path logs,String[] accessors,boolean fabricMappings)throws IOException {
  this(logs,accessors,fabricMappings,null);
 }
 public ProsperoSession(Path logs,String[] accessors,boolean fabricMappings,Path neoConsole)throws IOException {
  this.neoConsole=neoConsole;
  if(accessors!=null&&(accessors.length!=3||Arrays.stream(accessors).anyMatch(s->s==null||!s.matches("[A-Za-z][A-Za-z0-9_.]{0,95}"))))throw new IllegalArgumentException("Invalid shutdown contract");
  if(fabricMappings&&accessors==null)throw new IllegalArgumentException("Missing official shutdown contract");
  this.fabricMappings=fabricMappings;this.logs=logs;this.accessors=accessors==null?null:accessors.clone();marker="PS5_MAIN_SESSION "+UUID.randomUUID();
  Files.createDirectories(logs);
  Files.writeString(logs.resolve("latest.log"),"\n"+marker+"\n",StandardCharsets.UTF_8,StandardOpenOption.CREATE,StandardOpenOption.APPEND);
 }
 String sessionMarker(){return marker;}
 static final class Evidence {
  boolean current=false,stopping=false,failed=false;
  void line(String line,String marker){
   if(line.equals(marker)){current=true;stopping=false;failed=false;return;}
   if(!current)return;
   if(line.endsWith("/INFO]: Stopping!"))stopping=true;
   if(line.contains("/FATAL]")||line.contains("Reported exception thrown!")||line.contains("Unreported exception thrown!")||line.contains("Shutdown failure!")||line.contains("Failed to create window:")||line.contains("#@?@#"))failed=true;
  }
  boolean clean(boolean instanceStopped,boolean sdlStopped){return current&&stopping&&!failed&&instanceStopped&&sdlStopped;}
 }
 static final class NotClean extends IllegalStateException {
  final boolean failed;
  final String state;
  NotClean(Evidence e,boolean stopped,int mask){super("Original Main returned without verified clean shutdown");failed=e.failed;state="PS5_SESSION AUDIT current="+e.current+" stopping="+e.stopping+" failure="+e.failed+" instanceStopped="+stopped+" sdlMask="+Integer.toUnsignedString(mask,16);}
 }
 public void awaitCleanReturn(ClassLoader loader,long timeoutMillis,java.util.function.Consumer<String> checkpoint)throws ReflectiveOperationException,IOException,InterruptedException {
  if(timeoutMillis<0||timeoutMillis>5000)throw new IllegalArgumentException("Invalid shutdown audit deadline");
  long deadline=System.nanoTime()+timeoutMillis*1_000_000L;
  for(;;){
   try{verifyCleanReturn(loader);checkpoint.accept("PS5_SESSION AUDIT all clean");return;}
   catch(NotClean pending){
    long left=deadline-System.nanoTime();
    if(pending.failed||left<=0){checkpoint.accept(pending.state);throw pending;}
    Thread.sleep(Math.min(100,Math.max(1,left/1_000_000L)));
   }
  }
 }
 static String[] mapShutdownAccessors(ClassLoader gameLoader,String[] official)throws ReflectiveOperationException {
  Class<?> fabric=Class.forName("net.fabricmc.loader.api.FabricLoader",false,gameLoader);
  Object loader=fabric.getMethod("getInstance").invoke(null);
  Object resolver=fabric.getMethod("getMappingResolver").invoke(loader);
  Class<?> mapping=Class.forName("net.fabricmc.loader.api.MappingResolver",false,gameLoader);
  String owner=official[0];
  var method=mapping.getMethod("mapMethodName",String.class,String.class,String.class,String.class);
  return new String[]{
   (String)mapping.getMethod("mapClassName",String.class,String.class).invoke(resolver,"official",owner),
   (String)method.invoke(resolver,"official",owner,official[1],"()L"+owner.replace('.','/')+";"),
   (String)method.invoke(resolver,"official",owner,official[2],"()Z")
  };
 }
 public void verifyCleanReturn(ClassLoader loader)throws ReflectiveOperationException,IOException {
  Evidence evidence=new Evidence();
  for(String name:List.of("previous-1.log","previous-2.log","latest.log")){
   Path file=logs.resolve(name);if(!Files.exists(file))continue;
   if(Files.size(file)>8*1024*1024)throw new IOException("Session log exceeds bounded shutdown audit");
   try(var lines=Files.newBufferedReader(file,StandardCharsets.UTF_8)){
    for(String line;(line=lines.readLine())!=null;)evidence.line(line,marker);
   }
  }
  if(neoConsole!=null&&Files.isRegularFile(neoConsole)&&evidence.current){
   // FML reconfigures Log4j. Its console keeps the component name and
   // may receive the final Render thread event instead of latest.log.
   Evidence console=new Evidence();
   try(var stream=Files.newInputStream(neoConsole)){
    stream.skipNBytes(Math.max(0,Files.size(neoConsole)-8L*1024*1024));
    try(var lines=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))){
     for(String line;(line=lines.readLine())!=null;){
      console.line(line,marker);
      if(console.current&&line.endsWith("]: Stopping!")&&
         line.matches("\\[[0-9]{2}:[0-9]{2}:[0-9]{2}\\] \\[Render thread/INFO\\] \\[minecraft/Minecraft\\]: Stopping!"))console.stopping=true;
     }
    }
   }
   evidence.failed|=console.failed;
   evidence.stopping|=console.current&&console.stopping;
  }
  String[] names=fabricMappings?mapShutdownAccessors(loader,accessors):accessors;
  Class<?> minecraft=Class.forName(names==null?"net.minecraft.client.Minecraft":names[0],false,loader);
  boolean stopped;
  if(names!=null&&!fabricMappings&&names[0].equals("net.minecraft.client.Minecraft")){
   // Do not resolve every public Minecraft method and its mod types during VM shutdown.
   var lookup=java.lang.invoke.MethodHandles.publicLookup();
   var getter=lookup.findStatic(minecraft,names[1],java.lang.invoke.MethodType.methodType(minecraft));
   var running=lookup.findVirtual(minecraft,names[2],java.lang.invoke.MethodType.methodType(boolean.class));
   try{
    Object instance=getter.invoke();
    stopped=instance!=null&&!(boolean)running.invoke(instance);
   }catch(Throwable failure){throw new java.lang.reflect.InvocationTargetException(failure);}
  }else{
  var getter=minecraft.getMethod(names==null?"getInstance":names[1]);
  var running=minecraft.getMethod(names==null?"isRunning":names[2]);
  if(accessors!=null&&(getter.getReturnType()!=minecraft||!java.lang.reflect.Modifier.isStatic(getter.getModifiers())||running.getReturnType()!=boolean.class||java.lang.reflect.Modifier.isStatic(running.getModifiers())))throw new ReflectiveOperationException("Shutdown contract signature mismatch");
  Object instance=getter.invoke(null);
  stopped=instance!=null&&Boolean.FALSE.equals(running.invoke(instance));
  }
  Class<?> sdl=Class.forName("org.lwjgl.sdl.SDLInit",false,accessors==null?loader:ProsperoSession.class.getClassLoader());
  int mask=((Number)sdl.getMethod("SDL_WasInit",int.class).invoke(null,0)).intValue();
  boolean sdlStopped=mask==0;
  if(!evidence.clean(stopped,sdlStopped))throw new NotClean(evidence,stopped,mask);
 }
}
