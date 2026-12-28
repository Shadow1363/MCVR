#pragma once
#include <cstdio>
#include <initializer_list>
#include <cstring>
#include <sys/stat.h>

// The separate Java 17 executable always writes to download0, even with shared storage.
// Never share the launch ticket, raw VM output, console messages or player arguments.
namespace mcvr_java17 {
inline void summarize(FILE* out, const char* path, const char* kind) {
 struct stat st{};
 if(stat(path,&st)!=0){std::fprintf(out,"JAVA17 REPORT %s missing\n",kind);return;}
 std::fprintf(out,"JAVA17 REPORT %s bytes=%lld modified=%lld\n",kind,(long long)st.st_size,(long long)st.st_mtime);
 FILE* in=std::fopen(path,"rb");
 if(!in)return;
 if(st.st_size>262144)std::fseek(in,-262144,SEEK_END);
 const char* const markers[]={"JAVA: entered run", "JAVA: before Path.of", "JAVA: before writer open", "JAVA: writer opened", "JAVA: basics passed", "JAVA: before RuntimeMXBean", "JAVA: RuntimeMXBean passed", "JAVA: before LWJGL", "JAVA: LWJGL passed", "JAVA: before original Main", "JAVA: before classpath manifest", "JAVA: verified manifest parsed", "JAVA: before game classloader", "JAVA: game classloader ready", "JAVA: original Main class initialized", "JAVA: starting worker", "JAVA: joining worker", "JAVA: writing first stage", "JAVA: first stage buffered", "JAVA: first stage flushed"};
 const char* const native[]={
  "Stack retry size or unavailable","Stack retry budget","Stack retry attributes",
  "Stack retry allocation","Stack retry mapping","Stack retry setstack",
  "Stack retry pthread EAGAIN","Stack retry pthread error",
  "Stack fallback ready","Stack fallback unavailable","Stack fallback started","Stack fallback failed",
  "Java 17 direct heap reserved","Java 17 direct heap unavailable, trying ordinary reservation",
  "-Xmx3072m","-Xmx5120m","-Xmx6144m","-Xmx7168m","-Xmx8192m","-Xmx10240m","Fabric ZipFS read only","Fabric ZipFS writable","Fabric ZipFS round trip passed","Fabric ZipFS check failed","Fabric ZipFS cleanup failed","Fabric cache visible","Fabric cache missing","Fabric client visible","Fabric client missing","Fabric classpath visible","Fabric classpath incomplete","Fabric KnotClient selected","Fabric KnotClient initialized","Serial GC, 3 processors, 2 background workers","OpenAL checking driver","OpenAL starting constructors","JNI consumer fault scope ready",
  "JNI: find ClassLoader","JNI: get system loader method","JNI: obtain system loader","JNI: define consumer probe class","JNI: register original multiply","JNI: resolve consumer run method","JNI: register consumer diagnostic native","JNI: invoke consumer run","JNI: consumer run returned",
  "OpenAL PS5 ready","OpenAL JNI version mismatch","OpenAL PS5 driver unavailable","Pre-JVM GLFW initialized","Entry class open failed","Entry class incomplete or invalid",
  "Java 17 worker entry class buffered before VM creation","Entering genuine Java 17 JNI_CreateJavaVM",
  "Installing row3 fault scope and entering JNI consumer checks","VM abort hook","Original Minecraft Main returned"};
 char line[512]; long start=std::ftell(in);
 while(std::fgets(line,sizeof(line),in))
  if(!std::strncmp(line,"ProsperoCraft Java 17 bootstrap",31))start=std::ftell(in);
 std::fseek(in,start,SEEK_SET);
 unsigned last_window=0,submissions=0;
 long long interval=0;
 int remaining=80;
 while(remaining>0&&std::fgets(line,sizeof(line),in)){
  line[std::strcspn(line,"\r\n")]=0;
  unsigned mib=0;
  if(std::sscanf(line,"Java 17 max MiB %5u",&mib)==1 && mib<=10240)
   std::fprintf(out,"JAVA17 max MiB=%u\n",mib);
  const char* label=nullptr;
  for(auto s:markers)if(!std::strcmp(s,line))label=s;
  for(auto s:native)if(!std::strcmp(s,line))label=s;
  if(!std::strncmp(line,"Invoking original Minecraft ",28)){
   char version[16]={};
   if(std::sscanf(line+28,"%15[0-9.]",version)==1)
    std::fprintf(out,"JAVA17 Minecraft version=%s\n",version);
   label="Minecraft main invoked";
  }
  unsigned index,frames;
  long long ms;
  if(std::sscanf(line,"Frame window %u: %u submissions in %lld ms",&index,&frames,&ms)==3){
   last_window=index;submissions=frames;interval=ms;
  }
  if(!std::strncmp(line,"Memory failure:",15)){
   label="Memory failure";
   // Keep raw VM text and player arguments out of the LAN report.
   const char* sizes=std::strstr(line,"; Java heap used=");
   unsigned long long used,committed,maximum;
   if(sizes&&std::sscanf(sizes,"; Java heap used=%llu committed=%llu max=%llu",&used,&committed,&maximum)==3){
    const char* reasons[]={"Native thread allocation","Java heap space","C heap space","Metaspace",
       "GC overhead limit","Direct buffer memory","Array size limit","Compressed class space"};
    const char* reason="Other";
    for(auto r:reasons)if(sizes-line==16+(int)std::strlen(r)&&!std::strncmp(line+16,r,std::strlen(r)))reason=r;
    std::fprintf(out,"JAVA17 OOM %s heap_used=%llu committed=%llu max=%llu\n",reason,used,committed,maximum);
    --remaining;continue;
   }
  }
  if(std::strstr(line,"Failed to start the native thread")||
     (std::strstr(line,"Failed to start thread")&&!std::strstr(line,"pthread_create failed"))){
   const char* category="other";
   for(auto prefix:{"IO-Worker","Worker-Main","Worker-","Netty Local Client IO","Netty Server IO","Netty Client IO","Netty","ForkJoinPool","Chunk Render","DefaultDispatcher",
                    "Server thread","Server Watchdog","Render thread","Thread-","pool-","Sound engine","Timer-"}){
    if(std::strstr(line,prefix)){category=prefix;break;}
   }
   std::fprintf(out,"JAVA17 failed thread family=%s\n",category);
  }
  if(std::strstr(line,"pthread_create failed")||std::strstr(line,"Failed to start thread")){
   label=std::strstr(line,"EAGAIN")?"Thread creation EAGAIN":
    std::strstr(line,"ENOMEM")?"Thread creation ENOMEM":"Thread creation failed";
  }
  int check,rc;
  if(std::sscanf(line,"CHECK %d result %d:",&check,&rc)==2){
   std::fprintf(out,"JAVA17 CHECK %d result %d\n",check,rc);--remaining;
  }else if(label){
   std::fprintf(out,"JAVA17 %s\n",label);--remaining;
  }else if((!std::strncmp(line,"JAVA exception class depth",26)||std::strstr(line," failure depth "))
     &&std::strlen(line)<280&&std::strspn(line,"0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz_.$: <>")==std::strlen(line)){
   std::fprintf(out,"JAVA17 %s\n",line);--remaining;
  }
 }
 if(last_window)std::fprintf(out,"JAVA17 last frame window=%u submissions=%u interval_ms=%lld\n",last_window,submissions,interval);
 std::fclose(in);
}
// Only retain class/method identifiers from the last render-thread sample.
// Drop source locations, user paths and names of all unrelated threads.
inline void render_summary(FILE* out,const char* path){
 struct stat st{};
 if(stat(path,&st)!=0||st.st_size==0)return;
 FILE* in=std::fopen(path,"rb");if(!in)return;
 if(st.st_size>262144)std::fseek(in,-262144,SEEK_END);
 char line[512],frames[16][193]={},state[32]={};
 unsigned mainWait=0,ioWait=0,server=0,sound=0;
 unsigned total=0,io=0,workers=0,netty=0,fork=0,chunk=0,kotlin=0;
 int count=0;bool active=false;long long sample=0,latest=0;
 while(std::fgets(line,sizeof(line),in)){
  if(std::sscanf(line,"Waits %5u %5u %5u %5u",&mainWait,&ioWait,&server,&sound)==4)continue;
  if(std::sscanf(line,"Pools %5u %5u %5u %5u %5u %5u %5u",&total,&io,&workers,&netty,&fork,&chunk,&kotlin)==7)continue;
  if(std::sscanf(line,"Snapshot ms=%lld",&sample)==1){active=false;continue;}
  if(std::sscanf(line,"Render thread %31[A-Z_]",state)==1){
   latest=sample;count=0;active=true;continue;
  }
  if(!active||count==16)continue;
  if(std::strncmp(line,"  ",2)){active=false;continue;}
  char* symbol=line+2;
  char* open=std::strchr(symbol,'(');if(!open)continue;
  *open=0;
  if(char* slash=std::strrchr(symbol,'/'))symbol=slash+1;
  const auto len=std::strlen(symbol);
  if(len&&len<=192&&std::strspn(symbol,"0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz_.$<>")==len)
   std::memcpy(frames[count++],symbol,len+1);
 }
 std::fclose(in);
 const char* states[]={"absent","new","runnable","blocked","waiting","timed_waiting","terminated"};
 if(total&&server<7)std::fprintf(out,"JAVA17 future waits main=%u io=%u server=%s sound=%u\n",mainWait,ioWait,states[server],sound);
 if(total)std::fprintf(out,"JAVA17 threads total=%u io=%u workers=%u netty=%u fork=%u chunk=%u kotlin=%u\n",total,io,workers,netty,fork,chunk,kotlin);
 if(!latest)return;
 std::fprintf(out,"JAVA17 render modified=%lld sample_ms=%lld state=%s\n",(long long)st.st_mtime,latest,state);
 for(int i=0;i<count;++i)std::fprintf(out,"JAVA17 render frame %d %s\n",i,frames[i]);
}
// The worker appends native faults across runs. Report only the last
// signal and code with a timestamp, never stack words or memory addresses.
inline void fault_summary(FILE* out,const char* path){
 struct stat st{};
 if(stat(path,&st)!=0||st.st_size==0)return;
 FILE* in=std::fopen(path,"rb");
 if(!in)return;
 if(st.st_size>65536)std::fseek(in,-65536,SEEK_END);
 char line[160];unsigned long long sig=0,code=0,value;
 while(std::fgets(line,sizeof(line),in)){
  if(std::sscanf(line,"SHADERC FAULT signal=0x%16llx",&value)==1){sig=value;code=0;}
  else if(std::sscanf(line,"SHADERC FAULT code=0x%16llx",&value)==1)code=value;
 }
 std::fclose(in);
 if(sig)std::fprintf(out,"JAVA17 last fault modified=%lld signal=%llu code=%llu\n",(long long)st.st_mtime,sig,code);
}
// Match only constant tokens. Do not copy user-controlled log lines, paths,
// server chat, player names, or VM arguments into the LAN report.
inline void game_summary(FILE* out,const char* path,const char* kind){
 struct stat st{};
 if(stat(path,&st)!=0||st.st_size==0)return;
 FILE* in=std::fopen(path,"rb");
 if(!in)return;
 if(st.st_size>262144)std::fseek(in,-262144,SEEK_END);
 const char* markers[]={"VS PHYSICS THREAD CRASHED","KrunchNativePhysicsThreadPoolReference","FN$d.invokeSuspend","unable to create native thread","Java heap space","GC overhead limit exceeded","Direct buffer memory","Krunch libraries are not loaded","NotImplementedError","PipelinePlugin","VSCoreImpl.newPipeline","ShipSavedData","MixinApplyError","SodiumWorldRenderer","MCVR VS2 remote physics only","mcvr_vs2","KrunchJni","KrunchDebug","valkyrienskies","mcvr_java17_compat","ModrinthUtil","java/net/http/HttpClient","java.net.http.HttpClient","Loading Minecraft","Fabric Loader","Incompatible mods found",
  "fabric-api ","ferritecore ","modmenu ","sodium ","sodium-extra ",
  "SpongePowered MIXIN","Loaded configuration file for Sodium:",
  "Loaded configuration file for Sodium Extra:","Searching for graphics cards",
  "Initializing MixinExtras","Backend library","OpenGL Vendor","OpenGL Renderer",
  "Reloading ResourceManager","Sound engine started","Created:","Stopping!",
  "Mixin apply failed","Mixin transformation of","InvalidMixinException","InjectionError",
  "NoClassDefFoundError","ClassNotFoundException","NoSuchMethodError","NoSuchFieldError",
  "UnsatisfiedLinkError","ExceptionInInitializerError","ServiceConfigurationError",
  "OutOfMemoryError","StackOverflowError","FileSystemException","AccessDeniedException",
  "UnsupportedOperationException","IllegalStateException","NullPointerException",
  "pthread_create failed","Too many open files",
  "No space left on device","Operation not permitted","Read-only file system",
  "Failed to start thread","Failed to load a library","Minecraft has crashed",
  "org.lwjgl.","com.sun.jna.","me.jellysquid.mods.sodium.","net.caffeinemc.",
  "me.flashyreese.mods.sodiumextra.","net.fabricmc.fabric.","com.terraformersmc.","malte0811.ferritecore."};
 int fileReports=0;
 bool seen[sizeof(markers)/sizeof(*markers)]={};
 char line[1024];
 std::fprintf(out,"JAVA17 %s modified=%lld bytes=%lld\n",kind,(long long)st.st_mtime,(long long)st.st_size);
 while(std::fgets(line,sizeof line,in)){
  if(std::strstr(line,"[CHAT]"))continue;
  if(std::strstr(line,"Too many open files") && fileReports<3){
   const char* group="other";
   for(auto token:{".mca",".mcr",".jar",".zip",".dat",".json",".log",".class","/region/","/poi/","/entities/"}){
    if(std::strstr(line,token)){group=token;break;}
   }
   std::fprintf(out,"JAVA17 descriptor exhaustion group=%s\n",group);
   ++fileReports;
  }
  for(unsigned i=0;i<sizeof(markers)/sizeof(*markers);++i){
   if(!seen[i]&&std::strstr(line,markers[i])){
    seen[i]=true;
    std::fprintf(out,"JAVA17 %s marker %s\n",kind,markers[i]);
   }
  }
 }
 std::fclose(in);
}
inline void report(FILE* out){
 game_summary(out,"/download0/mc120-java17-game.log","game");
 game_summary(out,"/download0/mc120-java17-console.log","console");
 render_summary(out,"/download0/mc120-java17-threads.log");
 fault_summary(out,"/download0/mc120-java17-fault.log");
 summarize(out,"/download0/mc120-java17-bootstrap.log","bootstrap");
 summarize(out,"/download0/mc120-java17-stages.log","stages");
 summarize(out,"/download0/mcvr-java17-thread-warnings.log","thread-warnings");
 std::fflush(out);
}
}
