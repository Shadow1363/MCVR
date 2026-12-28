// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once
#include "../launcher/mcvr_heap.hpp"
#include <cstring>

namespace java17_heap {
inline const char* selected(int argc, char** argv) {
 using namespace mcvr_heap;
 constexpr Profile choices[]={compact,size5,size6,size7,standard,test10};
 for(int i=0;i+1<argc;i++){
  if(!argv[i]||!argv[i+1]||std::strcmp(argv[i],"--mcvr-heap"))continue;
  for(auto p:choices)if(!std::strcmp(argv[i+1],p.maximum))return p.maximum;
  break;
 }
 return fallback.maximum;
}
}

// Runtime 339, HotSpot 17 virtualspace.cpp. Extend the PS5 direct-heap
// path only for these workers (Serial, uncompressed, NMT off). Keep the
// VM's own backing store, release path and ReservedSpace field layout.
extern "C" {
extern bool UseSerialGC, UseCompressedOops;
int mcvr_page_size() asm("_ZN2os12vm_page_sizeEv");
void mcvr_members(void*,char*,size_t,size_t,size_t,bool,bool)
 asm("_ZN13ReservedSpace18initialize_membersEPcmmmbb");
void __real__ZN17ReservedHeapSpaceC1EmmmPKc(void*,size_t,size_t,size_t,const char*);
}
char* ps5_reserve_direct_heap(size_t,size_t);
static void heap_stage(const char*);
extern "C" void __wrap__ZN17ReservedHeapSpaceC1EmmmPKc(
 void* self,size_t bytes,size_t alignment,size_t page,const char* file){
 constexpr size_t gib=1ULL<<30;
 if(bytes>2*gib && bytes<=10*gib && !file && UseSerialGC && !UseCompressedOops &&
    page==static_cast<size_t>(mcvr_page_size())){
  if(char* base=ps5_reserve_direct_heap(bytes,alignment)){
   // Zero-size construction initializes the empty reservation and file descriptor.
   __real__ZN17ReservedHeapSpaceC1EmmmPKc(self,0,alignment,page,nullptr);
   mcvr_members(self,base,bytes,alignment,page,true,false);
   heap_stage("Java 17 direct heap reserved");
   return;
  }
  heap_stage("Java 17 direct heap unavailable, trying ordinary reservation");
 }
 __real__ZN17ReservedHeapSpaceC1EmmmPKc(self,bytes,alignment,page,file);
}
