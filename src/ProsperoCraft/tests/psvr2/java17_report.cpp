#include "../../client/startup/mcvr_java17.hpp"
#include <cassert>
int main(int argc,char** argv){
 assert(argc==2);
 FILE* f=std::fopen(argv[1],"w");assert(f);
 std::fputs("ProsperoCraft Java 17 bootstrap070\nCHECK 0 result -1: old\n"
            "ProsperoCraft Java 17 bootstrap070\nCHECK 0 result 0: ready\n"
            "OpenAL checking driver\nOpenAL starting constructors\nOpenAL PS5 ready\nJNI: find ClassLoader\n"
            "SHADERC FAULT signal=0x000000000000000b\nSHADERC FAULT code=0x0000000000000001\n"
            "SHADERC FAULT address=0xdeadbeef\n"
            "Memory failure: Native thread allocation; Java heap used=123 committed=456 max=789\n"
            "Failed to start thread Private data - pthread_create failed (EAGAIN)\n"
            "Frame window 2: 110 submissions in 5001 ms\nFrame window 3: 220 submissions in 5050 ms\n"
            "Snapshot ms=60000\nRender thread BLOCKED\n  example.Old.frame(Private data)\n"
            "Snapshot ms=75000\nRender thread WAITING\n  java.base@17/java.lang.Thread.join(Private data)\n"
            "Server thread RUNNABLE\n  example.Hidden.secret(Private data)\n"
            "JAVA: entered run\nJAVA: before LWJGL\nPrivate data\n"
            "JAVA exception class depth0: java.lang.IllegalStateException\n"
            "Main failure depth 0 type: java.lang.IllegalStateException\n"
            "Invoking original Minecraft 1.18 Vanilla instance\n",f);
 std::fclose(f);
 FILE* out=std::tmpfile();assert(out);
 mcvr_java17::summarize(out,argv[1],"bootstrap");
 mcvr_java17::render_summary(out,argv[1]);
 mcvr_java17::fault_summary(out,argv[1]);
 std::rewind(out);char buf[2048]={};std::fread(buf,1,sizeof(buf)-1,out);std::fclose(out);
 assert(std::strstr(buf,"CHECK 0 result 0")&&!std::strstr(buf,"result -1"));
 assert(std::strstr(buf,"before LWJGL")&&!std::strstr(buf,"Private data"));
 assert(std::strstr(buf,"java.lang.IllegalStateException")&&std::strstr(buf,"Minecraft main invoked"));
 assert(std::strstr(buf,"signal=11 code=1")&&!std::strstr(buf,"deadbeef"));
 assert(std::strstr(buf,"OpenAL PS5 ready")&&std::strstr(buf,"JNI: find ClassLoader"));
 assert(std::strstr(buf,"Native thread allocation heap_used=123 committed=456 max=789"));
 assert(std::strstr(buf,"Thread creation EAGAIN"));
 assert(std::strstr(buf,"version=1.18")&&std::strstr(buf,"window=3 submissions=220"));
 assert(std::strstr(buf,"sample_ms=75000 state=WAITING")&&std::strstr(buf,"java.lang.Thread.join"));
 assert(!std::strstr(buf,"example.Hidden")&&!std::strstr(buf,"example.Old"));
 puts("PASS latest Java 17 worker diagnostics and private output filtering");
}
