// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once
#include <cstring>
#include <cstdint>
extern "C" int scePadGetHandle(int,int,int);
extern "C" int scePadOpen(int,int,int,const void*);
extern "C" int scePadClose(int);
extern "C" int scePadVrControllerReadState(int,void*);
extern "C" int sceUserServiceGetInitialUser(int*);
extern "C" int client_wsi_cursor(bool,float,float,int);
extern "C" void pc_vr_note(const char*,int);
namespace prospero_vr {
struct FlatPads {
    struct Hand {
        int id=-1;
        bool owned=false, trigger=false;
        uint64_t retry=0;
        void release() {
            if (owned) scePadClose(id);
            *this=Hand{};
        }
    } hands[2];
    int user=-1, connected=0;
    void close() {
        for(auto &hand:hands) hand.release();
        connected=0;
    }
    int sample(float *out,uint64_t now) {
        if(user<0 && sceUserServiceGetInitialUser(&user)<0) return -1;
        int mask=0, buttons=0, best=0;
        for(int i=0;i<2;i++){
            Hand &h=hands[i];
            if(h.id<0){
                if(now<h.retry) continue;
                h.retry=now+1000000;
                h.id=scePadGetHandle(user,3+i,0);
                if(h.id<0){
                    h.id=scePadOpen(user,3+i,0,nullptr);
                    h.owned=h.id>=0;
                }
                if(h.id<0) continue;
            }
            alignas(16) unsigned char raw[104]{};
            if(scePadVrControllerReadState(h.id,raw)!=0){
                h.release();
                h.retry=now+1000000;
                continue;
            }
            uint32_t b;
            std::memcpy(&b,raw,4);
            if(!(raw[64]&1) || (b&0x80000000u)){ h.trigger=false; continue; }
            mask|=1<<i;
            int x=raw[4]-128,y=raw[5]-128;
            if(x*x+y*y>best){
                best=x*x+y*y;
                out[0]=x/128.f;
                out[1]=y/128.f;
            }
            if(i){
                int pressure=raw[8]>raw[9]?raw[8]:raw[9];
                h.trigger=pressure?pressure>(h.trigger?102:140):(b&0x200)!=0;
                if(h.trigger || (b&0x4000)) buttons|=1;
                if(b&0x2000) buttons|=2;
            }
        }
        if(connected!=mask) pc_vr_note("flat.sense",mask);
        connected=mask;
        out[2]=static_cast<float>(buttons);
        return mask;
    }
};
}
