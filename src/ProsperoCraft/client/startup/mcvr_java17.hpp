#pragma once
#include <cstdio>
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
 const char* const native[]={"Serial GC, 3 processors, 2 background workers","OpenAL checking driver","OpenAL starting constructors","JNI consumer fault scope ready",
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
 char line[512],frames[6][193]={},state[32]={};
 int count=0;bool active=false;long long sample=0,latest=0;
 while(std::fgets(line,sizeof(line),in)){
  if(std::sscanf(line,"Snapshot ms=%lld",&sample)==1){active=false;continue;}
  if(std::sscanf(line,"Render thread %31[A-Z_]",state)==1){
   latest=sample;count=0;active=true;continue;
  }
  if(!active||count==6)continue;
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
inline void report(FILE* out){
 render_summary(out,"/download0/mc120-java17-threads.log");
 fault_summary(out,"/download0/mc120-java17-fault.log");
 summarize(out,"/download0/mc120-java17-bootstrap.log","bootstrap");
 summarize(out,"/download0/mc120-java17-stages.log","stages");
 summarize(out,"/download0/mcvr-java17-thread-warnings.log","thread-warnings");
 std::fflush(out);
}
}
