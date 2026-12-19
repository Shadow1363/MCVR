// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once
#include <jni.h>
#include "session.hpp"
#include "effects.hpp"
#include "early.hpp"
#include "flat.hpp"
#include "dual_mic.hpp"
extern "C" {
int sceAudioInOpen(int,unsigned,unsigned,unsigned,unsigned,unsigned);
int sceAudioInInput(int,void*);
int sceAudioInGetSilentState(int);
int sceAudioInGetRerouteCount(int);
int sceAudioInClose(int);
}
extern "C" void pc_vr_note(const char*,int);

extern "C" void pc_vr_begin();
extern "C" void pc_vr_timings(const float*);
extern "C" void pc_vr_result(int,float*);
#ifdef MCVR_LSFG
extern "C" int mcvr_lsfg_start(int,const unsigned char*,int,unsigned,unsigned);
extern "C" void mcvr_lsfg_stop();
extern "C" void mcvr_lsfg_reset();
extern "C" int mcvr_lsfg_make(void*,unsigned);
extern "C" void mcvr_lsfg_copy(void*,unsigned);
extern "C" int mcvr_lsfg_probe(int,const unsigned char*,int);
#endif
extern "C" int scePadReadState(int,void*);
extern "C" int sceUserServiceGetLoginUserIdList(void*);
#include <atomic>
namespace prospero_vr {
// One selected system input per launch. Only redirect the primary user's
// OpenAL capture. The two-user diagnostic always calls the original API.
static std::atomic<int> alternateInput{-1};
static int otherUser(int first){
    int guest=-1,list[4]={-1,-1,-1,-1};
    if(sceUserServiceGetLoginUserIdList(list)<0)return -9;
    for(int user:list){
        if(user<0 || user==first || user==guest)continue;
        if(guest>=0)return -10;
        guest=user;
    }
    return guest;
}
#ifdef MCVR_MIC_ROUTE
extern "C" int __real_sceAudioInOpen(int,unsigned,unsigned,unsigned,unsigned,unsigned);
extern "C" int __wrap_sceAudioInOpen(int user,unsigned type,unsigned index,unsigned grain,unsigned rate,unsigned format){
    int selected=alternateInput.load();
    if(selected>=0){
        if(otherUser(user)!=selected)return -1;
        user=selected;
    }
    return __real_sceAudioInOpen(user,type,index,grain,rate,format);
}
#endif
// Match platform-input.c seat assignment. Reuse the open handles and sample
// cached state only, leaving all queued pad events for SDL.
struct CouchPads {
    int users[4]={-1,-1,-1,-1}, handles[4]={-1,-1,-1,-1};
    uint64_t refresh=0;
    void scan() {
        int initial=-1, list[4]={-1,-1,-1,-1};
        if(sceUserServiceGetInitialUser(&initial)<0 || initial<0) return;
        users[0]=initial;
        if(sceUserServiceGetLoginUserIdList(list)>=0) {
            for(int i=1;i<4;i++) {
                bool present=false;
                for(int u:list) if(u==users[i]) present=true;
                if(!present) users[i]=-1;
            }
            for(int u:list) {
                bool known=u<0;
                for(int current:users) if(u==current) known=true;
                if(!known) for(int i=1;i<4;i++) if(users[i]<0){users[i]=u;break;}
            }
        }
        for(int i=0;i<4;i++) handles[i]=users[i]<0?-1:scePadGetHandle(users[i],0,0);
    }
    int sample(float *out) {
        uint64_t now=psvr2_now_us();
        if(now>=refresh){scan();refresh=now+1000000;}
        int mask=0;
        for(int i=0;i<4;i++) {
            alignas(16) unsigned char data[256]={};
            if(handles[i]<0 || scePadReadState(handles[i],data)<0 || !data[76] || (data[3]&128)) continue;
            mask|=1<<i;
            float *p=out+10*i;
            p[0]=data[0]|(data[1]<<8)|(data[2]<<16);
            for(int j=0;j<6;j++) p[1+j]=data[4+j];
            if(data[52]==1) {
                int x=data[60]|(data[61]<<8),y=data[62]|(data[63]<<8);
                if(x<1920 && y<1080){p[7]=1+data[64];p[8]=x;p[9]=y;}
            }
        }
        return mask;
    }
};
#ifdef MCVR_LSFG
// Sample whole rendered-frame intervals including compute and HMD pacing.
// Separate thresholds and a longer recovery window prevent rapid mode changes.
struct AdaptiveRate {
    unsigned count = 3, samples = 0;
    uint64_t elapsed = 0;
    void sample(uint64_t interval) {
        elapsed += interval;
        if (++samples < (count==3 ? 12u : 48u)) return;
        if (count==3 && elapsed>40000ull*samples) count=1;
        else if (count==1 && elapsed<21000ull*samples) count=3;
        elapsed = samples = 0;
    }
};
struct Interpolation {
    AdaptiveRate rate{};
    unsigned capacity = 1;
    bool enabled = false;
    psvr2_pose previous{};
    uint64_t lastTime = 0, lastFrame = 0, maxGap = 50000;

    void stop() {
        if (enabled) mcvr_lsfg_stop();
        enabled = false;
        lastTime = 0;
    }

    // Return 1 or 3 submitted intermediates, 2 on recoverable compute
    // failure. Leave the caller with the real image in the pending slot.
    int interpolate(Session& s, bool eligible, bool adaptive) {
        if (!enabled) return eligible ? 2 : 0;
        if (!eligible || !s.pending) {
            if (lastTime) mcvr_lsfg_reset();
            lastTime = 0;
            rate = {};
            return 0;
        }
        auto now = psvr2_now_us();
        auto real = s.pose;
        float dot = 0, distance = 0;
        for (int i=0;i<4;i++) dot += real.quat[i]*previous.quat[i];
        for (int i=0;i<3;i++) {
            float delta = real.pos[i]-previous.pos[i];
            distance += delta*delta;
        }
        unsigned before = rate.count;
        if (!adaptive || capacity!=3) rate = {};
        bool gap = !lastTime || now-lastTime>maxGap || s.frame!=lastFrame+1;
        if (gap || std::abs(dot)<.985f || distance>.01f) mcvr_lsfg_reset();
        if (adaptive && capacity==3 && !gap) rate.sample(now-lastTime);
        if (before!=rate.count) pc_vr_note("lsfg.adaptive.multiplier",rate.count+1);
        lastTime = now;
        lastFrame = s.frame;
        auto prior = previous;
        previous = real;
        int made = mcvr_lsfg_make(s.images[s.slot],capacity==3 ? rate.count : 1);
        if (!made) return 0;
        if (made<0) {
            pc_vr_note("lsfg.live.error",made);
            stop();
            return 2;
        }
        // Match each submitted pose to its optical-flow timestamp. Acquire
        // the next slot before writing, including the wrap on a 4x burst.
        for (int index=1; index<=made; ++index) {
            float t = float(index)/(made+1);
            float norm = 0;
            for (int i=0;i<3;i++) s.pose.pos[i] = prior.pos[i]*(1-t)+real.pos[i]*t;
            for (int i=0;i<4;i++) {
                float q = real.quat[i]*t + (dot<0 ? -prior.quat[i] : prior.quat[i])*(1-t);
                s.pose.quat[i] = q;
                norm += q*q;
            }
            for (auto& q:s.pose.quat) q /= std::sqrt(norm);
            int rc = s.submit();
            s.pose = real;
            if (rc) return rc;
            if (psvr2_begin_frame(++s.frame,&s.display)) return -6;
            lastFrame = s.frame;
            s.pending = true;
            mcvr_lsfg_copy(s.images[s.slot],index);
        }
        return made;
    }
};
#endif
// ClientStartup25 serializes calls. The provider owns the mappings through close.
static jint JNICALL dispatch(JNIEnv *env, jclass, jint op, jfloatArray values,
                             jobject a, jobject b, jobject c) {
    if(op==50){
        if(!values || env->GetArrayLength(values)!=1)return -4;
        float seat=0;
        env->GetFloatArrayRegion(values,0,1,&seat);
        if(seat==1){alternateInput.store(-1);return 0;}
        if(seat!=2)return -4;
        int first=-1;
        if(sceUserServiceGetInitialUser(&first)<0 || first<0)return -8;
        int guest=otherUser(first);
        if(guest<0)return guest;
        alternateInput.store(guest);
        return 0;
    }
    if(op>=47 && op<=49){
#ifdef MCVR_MIC_ROUTE
        static DualMic test{{__real_sceAudioInOpen,sceAudioInInput,sceAudioInGetSilentState,
#else
        static DualMic test{{sceAudioInOpen,sceAudioInInput,sceAudioInGetSilentState,
#endif
                             sceAudioInGetRerouteCount,sceAudioInClose}};
        if(op==47){
            // SDL opens guest pads only after Minecraft starts. AudioIn takes
            // logged-in users directly. Never guess between multiple guests.
            if(!values || env->GetArrayLength(values)<1)return -4;
            int first=-1;
            if(sceUserServiceGetInitialUser(&first)<0 || first<0)return -8;
            int second=otherUser(first);
            if(second<0)return second;
            int result=test.start(first,second);
            float stage=float(test.stage);
            env->SetFloatArrayRegion(values,0,1,&stage);
            return result;
        }
        if(op==49)return test.stop();
        if(!values || env->GetArrayLength(values)!=4)return -4;
        float levels[4]={};
        int rc=test.levels(levels);
        if(!rc)env->SetFloatArrayRegion(values,0,4,levels);
        return rc;
    }
    if(op==45) {
        if(!values || env->GetArrayLength(values)!=40) return -1;
        static CouchPads couch;
        float data[40]={};
        int mask=couch.sample(data);
        env->SetFloatArrayRegion(values,0,40,data);
        return mask;
    }
    static Session session;
    // One Minecraft launch per process. Preserve the selected route across VR restarts.
    static bool hybridTV = false, releaseMirror = false;
    if (op == 46) {
        if (session.active) return -1;
        hybridTV = true;
        return 0;
    }
    static uint64_t start, last, worst, blankCount, blankTime;
    static unsigned submitted, generated, slow;
#ifdef MCVR_LSFG
    static Interpolation fg;
    if (op == 3) fg.stop();
#endif
    static FlatPads pads;
    if (op == 30 || op == 34 || op == 36) {
        if (op != 30 ? (!session.active || session.pending || psvr2_frame_hz()!=120) : session.active) return -11;
        if ( !values || env->GetArrayLength(values) != 1) return -11;
        float flow;
        env->GetFloatArrayRegion(values, 0, 1, &flow);
        if (flow != 50 && flow != 75 && flow != 100) return -11;
#ifdef MCVR_LSFG
        if(!a){pc_vr_note("lsfg.read.error",-2);return -2;}
        jlong size=env->GetDirectBufferCapacity(a);
        if(size<=0 || size>512LL*1024*1024) return -2;
        auto bytes=static_cast<const unsigned char*>(env->GetDirectBufferAddress(a));
        if(!bytes) return -2;
        if (op != 30) {
            if (fg.enabled || flow!=50) return -11;
            unsigned count = op == 36 ? 3 : 1;
            pc_vr_note("lsfg.live.multiplier",count+1);
            int result = mcvr_lsfg_start(50,bytes,int(size),session.side,count);
            pc_vr_note("lsfg.live.start",result);
            // At 4x the render thread waits two additional 120 Hz periods
            // between inputs. Keep the same allowance for actual game work.
            fg.maxGap = 50000 + (count-1)*1000000/120;
            fg.rate = {};
            fg.capacity = count;
            fg.enabled = result == 0;
            return result;
        }
        return mcvr_lsfg_probe(int(flow),bytes,int(size));
#else
        return -11;
#endif
    }
    if (op == 10) return requested.load() ? 1 : 0;
    if (op == 0 || op == 22 || op == 24 || op == 3 || op == 7) pads.close();
    static Effects effects;
    if (op == 3) { effects.close(); session.close(); return 0; }
    if (op == 15) {
        if (!session.active) return -1;
        if (!values || env->GetArrayLength(values) < 1) return -8;
        float pct;
        env->GetFloatArrayRegion(values, 0, 1, &pct);
        return pct >= 0 && pct <= 100 ? effects.test(pct) : -8;
    }
    if (op == 16) return session.active && session.tracked[0] && session.tracked[1] ?
        effects.testLeft() : -1;
    if (op == 17) { effects.cancel(); return 0; }
    if (op == 13 || op == 14) {
        if (!session.active) return -1;
        const int n = op == 13 ? 5 : 2;
        if (!values || env->GetArrayLength(values) < n) return -8;
        float cmd[5]{};
        env->GetFloatArrayRegion(values, 0, n, cmd);
        if (op == 14) {
            if (!(cmd[0] >= 0 && cmd[0] <= 15 && cmd[1] >= 0 && cmd[1] <= 65535)) return -8;
            pc_vr_note("vulkan.extensions.count", int(cmd[1]));
            pc_vr_note("vulkan.foveation.extensions", int(cmd[0]));
            return 0;
        }
        if (!(cmd[0] >= 0 && cmd[0] <= .601f && cmd[1] >= -100 && cmd[1] <= 100 &&
              cmd[2] >= -100 && cmd[2] <= 100 && (cmd[3] == 0 || cmd[3] == 1) &&
              (cmd[4] == 0 || cmd[4] == 1))) return -8;
        if (!session.tracked[0] || !session.tracked[1] || !cmd[4]) cmd[3] = cmd[4] = 0;
        effects.update(cmd);
        return 0;
    }
    if (op == 28) {
        if (!session.active) return -1;
        if (!values || env->GetArrayLength(values) != 3) return -8;
        float v[3];
        env->GetFloatArrayRegion(values, 0, 3, v);
        for (int i = 0; i < 3; ++i)
            if (!(v[i] >= 0 && v[i] <= (i == 2 ? 32768 : 3)) || int(v[i]) != v[i]) return -8;
        if (int(v[1]) & ~int(v[0])) return -8;
        pc_vr_note("frame.ui.lateEyes", int(v[0]));
        pc_vr_note("frame.ui.guiEyes", int(v[1]));
        pc_vr_note("frame.ui.width", int(v[2]));
        return 0;
    }
    if (op == 19) {
        if (!session.active) return -1;
        if (!values || env->GetArrayLength(values) != 30) return -8;
        float stats[30];
        env->GetFloatArrayRegion(values, 0, 30, stats);
        for (float v : stats) if (!(v >= 0 && v <= 60000000)) return -8;
        if (stats[0] > 1 || stats[3] > 300 || stats[14] > 300 ||
            stats[18] > 1 || (stats[18] && stats[13] == 60) || stats[13] != psvr2_frame_hz()) return -8;
        uint64_t count = 0, time = 0;
        if (psvr2_vblank(&count, &time) == 0) {
            if (blankTime && time > blankTime && count > blankCount && count-blankCount < 100000)
                pc_vr_note("video.vblank.hz.x10", int((count-blankCount)*10000000ull/(time-blankTime)));
            blankCount = count;
            blankTime = time;
        }
        pc_vr_timings(stats);
        return 0;
    }
    if (op == 2 || op == 35 || op == 37) {
        int extra = 0;
#ifdef MCVR_LSFG
        extra = fg.interpolate(session,op!=2,op==37);
        if (extra<0) return extra;
#else
        if (op!=2) extra=2;
#endif
        int rc = session.submit();
        if (!rc) {
            if (releaseMirror) {
                releaseMirror = false;
                pc_vr_note("output.firstStereo", 1);
                psvr2_set_mirror(0);
            }
            uint64_t now = psvr2_now_us();
            if (!last) start = now;
            else {
                uint64_t interval = now - last;
                if (interval > worst) worst = interval;
                if (interval > 20000) ++slow;
                ++submitted;
                if (extra==1 || extra==3) generated+=extra;
            }
            last = now;
            if (now - start >= 5000000) {
                pc_vr_note("submit.render.x10", int(submitted * 10000000ull / (now - start)));
                pc_vr_note("submit.generated.x10", int(generated * 10000000ull / (now - start)));
                pc_vr_note("submit.fps.x10", int((submitted+generated) * 10000000ull / (now - start)));
                pc_vr_note("submit.worst.us", int(worst > 2147483647 ? 2147483647 : worst));
                pc_vr_note("submit.over20ms", slow);
                start = now;
                worst = submitted = generated = slow = 0;
            }
        }
        if (session.frame == 1 || session.frame == 60 || rc<0) pc_vr_note("frame.submit",rc);
        return rc ? rc : extra;
    }
    if (op == 5 || op == 6) {
        if (!values || env->GetArrayLength(values) < 2) return -8;
        float pulse[2]{};
        env->GetFloatArrayRegion(values, 0, 2, pulse);
        return session.pulse(op - 5, pulse[0], pulse[1]);
    }
    const int count = op == 4 ? frame_size : 7;
    if (!values || env->GetArrayLength(values) < count) return -8;
    float data[frame_size]{};
    int result;
    if (op == 8) {
        if (session.active) return -1;
        result = pads.sample(data,psvr2_now_us());
    } else if (op == 9) {
        env->GetFloatArrayRegion(values,0,3,data);
        if (!(data[1]>=0 && data[1]<=1 && data[2]>=0 && data[2]<=1) && data[0]!=0) return -8;
        return client_wsi_cursor(data[0]!=0,data[1],data[2],0);
    } else if (op == 7) {
        env->GetFloatArrayRegion(values,0,1,data);
        if (!requested.exchange(false) && data[0]!=1) return 0;
        pc_vr_begin();
        pc_vr_note("early.begin",1);
        result = session.prepare();
        // Reserve the timer thread after tracker initialization, before game startup.
        if (!result) effects.start();
        pc_vr_note("early.result",result);
        pc_vr_result(result,data);
    } else if (op == 0 || op == 22 || op == 24) {
        jobject refs[] = {a,b,c};
        if (!a) return -2;
        unsigned eye = eyeSize(env->GetDirectBufferCapacity(a));
        if (!eye) return -2;
        unsigned bytes = eye * eye * 8;
        void *buffers[3];
        for (int i = 0; i < 3; ++i) {
            if (!refs[i] || env->GetDirectBufferCapacity(refs[i]) != bytes) return -2;
            buffers[i] = env->GetDirectBufferAddress(refs[i]);
        }
        pc_vr_begin();
        pc_vr_note("output.eye", eye);
        pc_vr_note("output.stereo.bytes", bytes * 3);
        start = last = worst = submitted = generated = slow = 0;
        blankCount = blankTime = 0;
        const int target = op == 24 ? 120 : op == 22 ? 90 : 60;
        pc_vr_note("output.request.hz", target);
        // Keep the normal Hmd2 mirror through S19 and scanout, including on VR re-entry.
        if (hybridTV && !session.active) psvr2_set_mirror(1);
        pc_vr_note("output.hybridTV", hybridTV ? 1 : 0);
        result = session.open(buffers, data, eye, target);
        if (!result) {
            releaseMirror = hybridTV;
            pc_vr_note("output.render.hz", int(psvr2_frame_hz()));
            pc_vr_note("output.panel.hz", int(psvr2_refresh_hz()));
            psvr2_vblank(&blankCount, &blankTime);
        }
        if (!result) effects.start();
        else if (!session.active) effects.close();
        pc_vr_result(result, data);
    } else if (op == 1 || op == 4 || op == 12) {
        result = session.begin(data, op == 4);
        static int previous=-1;
        int mask = op == 12 ? 5 : op == 1 ? 4 : (data[7] ? 1 : 0) | (data[18] ? 2 : 0);
        if (mask != 3) effects.cancel();
        if (session.active && (session.frame==1 || (mask!=previous && session.frame%30==0))) {
            pc_vr_note("frame.sense", mask);
            previous=mask;
        }
        for (int side = 0; side < 2; ++side)
            session.tracking(side, data[7 + side * hand_size] == 1);
    } else return -8;
    if ((result >= 0 && result <= 3) || result == -3 || result == -5) env->SetFloatArrayRegion(values, 0, count, data);
    return result;
}
}
