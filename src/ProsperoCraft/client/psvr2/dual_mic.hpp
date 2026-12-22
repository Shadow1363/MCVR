// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once
#include <cstdint>
namespace prospero_vr {
// Launcher only. ClientStartup25 serializes calls. AudioIn is initialized pre-JVM.
struct MicApi {
    int (*open)(int,unsigned,unsigned,unsigned,unsigned,unsigned);
    int (*input)(int,void*);
    int (*silent)(int);
    int (*route)(int);
    int (*close)(int);
};
struct DualMic {
    MicApi api;
    int ports[2]={-1,-1},routes[2]={-1,-1};
    int stage=0;
    bool pinned=false;
    int stop(){
        for(int &port:ports){
            if(port>=0 && api.close(port)<0)pinned=true;
            port=-1;
        }
        return pinned?-6:0;
    }
    int start(int first,int second){
        stage=0;
        if(pinned)return -6;
        if(ports[0]>=0)return -7;
        if(first<0||second<0||first==second)return -1;
        int users[2]={first,second};
        for(int i=0;i<2;i++){
            stage=1+i;
            ports[i]=api.open(users[i],1,0,256,16000,1);
            if(ports[i]<0){
                int result=ports[i];
                return stop()<0?-6:result;
            }
            if(i && ports[0]==ports[1]){
                ports[1]=-1;
                return stop()<0?-6:-2;
            }
            stage=3+i;
            routes[i]=api.route(ports[i]);
            if(routes[i]<0)return stop()<0?-6:-3;
        }
        stage=0;
        return 0;
    }
    // Return level and mute flags only. PCM stays on this stack.
    int levels(float *out){
        if(ports[1]<0)return -4;
        for(int i=0;i<2;i++){
            int port=ports[i],before=api.silent(port);
            alignas(64) std::int16_t block[256]={};
            int n=api.input(port,block),after=api.silent(port);
            if(n!=256||before<0||after<0||api.route(port)!=routes[i])return -5;
            int sum=0;
            bool muted=before||after;
            if(!muted)for(int v:block)sum+=v<0?-v:v;
            out[i]=float(sum)/256;
            out[i+2]=muted?1:0;
        }
        return 0;
    }
};
}
