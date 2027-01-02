#define MCVR_LSFG 1
#include "../../client/psvr2/bridge.hpp"
extern "C" int mcvr_lsfg_probe(int flow,const unsigned char* bytes,int size){
 return flow==75 && size==3 && bytes[0]==42 && bytes[2]==84 ? 0 : -3;
}
#include <cassert>
#include <cstring>

static int starts, closes, repeats, warm, outputs;
extern "C" int mcvr_lsfg_start(int flow,const unsigned char*,int size,unsigned eye,unsigned count){
 outputs=count;
 return flow==50 && size==3 && eye==1600 ? 0 : -3;
}
extern "C" void mcvr_lsfg_reset(){warm=0;}
extern "C" void mcvr_lsfg_stop(){warm=0;}
extern "C" int mcvr_lsfg_make(void* image,unsigned count){
 assert(int(count)==outputs);
 assert(image);
 return ++warm<=2 ? 0 : warm==3 ? outputs : -9;
}
extern "C" void mcvr_lsfg_copy(void* image,unsigned index){
 *static_cast<unsigned char*>(image)=index==unsigned(outputs)?47:index;
}
uint64_t psvr2_now_us(){static uint64_t now;return now+=(starts==6?8000:6000000);}
extern "C" int sceUserServiceGetInitialUser(int *id){*id=5;return 0;}
extern "C" int sceUserServiceGetLoginUserIdList(void *list){
 auto ids=static_cast<int*>(list);ids[0]=6;ids[1]=5;return 0;
}
extern "C" int scePadReadState(int h,void *p){
 auto bytes=static_cast<unsigned char*>(p);
 bytes[76]=1;bytes[52]=1;bytes[60]=h;bytes[61]=1;bytes[62]=42;bytes[64]=3;
 return 0;
}
extern "C" int scePadGetHandle(int user,int port,int){if(!port)return user;assert(user==5);return port==4?4:-1;}
extern "C" int scePadOpen(int,int port,int,const void*){return port;}
extern "C" int scePadClose(int h){assert(h==3);return 0;}
extern "C" int client_wsi_cursor(bool show,float x,float y,int){assert(show && x==.5f && y==.25f);return 0;}
extern "C" int scePadVrControllerReadState(int h,void* p){
    static int read;
    auto r=static_cast<unsigned char*>(p);
    r[64]=1; r[4]=128; r[5]=128;
    if(h==3){r[4]=192;return 0;}
    switch(++read){
        case 1: r[1]=0x40; break;
        case 2: r[1]=0x20; r[5]=0; break;
        case 3: r[9]=190; break;
        case 4: r[3]=128; r[1]=0x40; break;
        default:r[64]=0;
    }
    return 0;
}
extern "C" JNIEXPORT void JNICALL Java_ClientStartup25_request(JNIEnv *,jclass) {
    assert(prospero_vr::request_early(6));
}
static uint64_t current;
static int polls, samples, pulses;
int psvr2_haptic(int side, float strength, float seconds) {
    if (side == 0) return PSVR2_NO_CONTROLLER;
    assert(side == 1);
    if (pulses++ == 0) { assert(strength == .4f && seconds == .1f); }
    else { assert(strength == 0 && seconds == 0); }
    return 0;
}
void psvr2_set_dualsense(int use) { assert(use == 0); }
void psvr2_poll() { ++polls; }
void psvr2_get_controller(int side, uint64_t time, psvr2_controller *c) {
    assert(time == current * 100 && side == samples % 2);
    ++samples;
    assert(polls == (samples + 1) / 2);
    c->source = (current == 2 && side == 0) ? 2 : 1;
    c->connected = !(current == 5 && side == 1);
    c->tracked = !(current == 6 && side == 0);
    c->pose = {{side ? .3f : -.3f,1,-.5f},{0,0,0,1}};
    if (current == 6 && side == 1) c->pose.quat[2] = NAN;
    c->buttons = side ? PSVR2_BTN_TRIGGER : PSVR2_BTN_GRIP;
    c->stick[1] = .75f;
}
extern "C" void pc_vr_step(int,const char*,int);
struct Version { uint64_t size; char text[28]; uint32_t version; };
extern "C" int sceKernelGetSystemSwVersion(Version *v) {
    assert(v->size==sizeof *v); v->version=0x13600000; return 0;
}
static bool clean;
void psvr2_set_clean_init_thread(int on) { clean = on; }
int psvr2_init_output() {
    if (starts == 0) {
        ++starts;
        pc_vr_step(8,"Hmd2.open",static_cast<int>(0x8a720007u));
        return -1;
    }
    ++starts;
    return clean ? 0 : -1;
}
void psvr2_shutdown() { ++closes; }
void psvr2_get_info(psvr2_info *info) {
    *info = {};
    info->ipd = .064f;
    info->fov[0] = 1.2f;
    info->fov[1] = 1.1f;
    info->fov[2] = info->fov[3] = 1.f;
}
static int mirror = 1;
void psvr2_set_mirror(int on) {
    if (!on) assert(starts == 6 && current == 1 && mirror == 1);
    mirror = on;
}
static int rate;
static bool interpolating;
void psvr2_frame_generation(bool active) { interpolating=active; }
void psvr2_take_pace(float out[4]) { std::memset(out,0,4*sizeof(float)); }
float psvr2_frame_hz(){return float(rate);}
float psvr2_refresh_hz(){return rate==90?90.f:120.f;}
int psvr2_vblank(uint64_t *count,uint64_t *time){
    static uint64_t ticks=0, us=0;
    *count=(ticks+=rate); *time=(us+=1000000);
    return 0;
}
int psvr2_output_start(uint32_t w,uint32_t h,void *const *,int count,int mode) {
    assert(mirror == 1);
    if(starts==7) assert(w==2000 && h==2040 && count==3);
    else assert(w == h && w == (starts<=3 ? 1024u : starts==4 ? 1280u : starts==5 ? 1440u : 1600u) && count == 3);
    assert(mode == ((starts==2 || starts==5) ? PSVR2_MODE_90 : starts==6 ? PSVR2_MODE_120 : PSVR2_MODE_120_HALF));
    rate = mode == PSVR2_MODE_120 ? 120 : mode == PSVR2_MODE_90 ? 90 : 60;
    if(starts==2) pc_vr_step(19,"video.enable",static_cast<int>(0x80290019u));
    return starts == 2 ? -1 : 0;
}
int psvr2_begin_frame(uint64_t frame,uint64_t *display) {
    current = frame;
    *display = frame * 100;
    return 0;
}
int psvr2_head(uint64_t time,psvr2_pose *pose,psvr2_pose *,float *,float *) {
    assert(time == current * 100);
    *pose = {{0,1.6f,0},{0,0,0,1}};
    if(starts==6){if(current==11)pose->pos[0]=.08f;return 1;}
    if (current == 4) pose->pos[2] = NAN;
    return current != 3;
}
void psvr2_repeat_frame(uint64_t frame) { assert(frame == current); ++repeats; }
int psvr2_submit(int slot,uint64_t frame,uint64_t display,const psvr2_pose *pose,
                 const float *left,const float *right) {
    if (frame == 9999) return -1;
    assert(frame == current && display == current * 100 && slot == (starts==6 ? (current-1)%3 : (current == 2 ? 0 : 1)));
    if(starts==6 && current>=11 && current<=14) assert(interpolating);
    if(starts==6 && current>=11 && current<=14)
        assert(std::abs(pose->pos[0]-.02f*(current-10))<.0001f);
    assert(pose->pos[1] == 1.6f && right[0] == left[1] && right[1] == left[0]);
    return 0;
}
extern "C" JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM *vm,void *) {
    prospero_vr::Session missed{};
    missed.active = missed.pending = missed.tracked[0] = true;
    missed.frame = 9999;
    assert(missed.submit() == -7 && !missed.pending && missed.slot == 1);
    assert(missed.submit() == -1 && missed.slot == 1);
    assert(missed.pulse(0, .4f, .1f) == PSVR2_NO_CONTROLLER && !missed.pulsing[0]);
    uint64_t base=100, begun=1;
    // One spare display slot. Further begins wait only for the remaining
    // part of the refresh, even when a Minecraft frame took multiple periods.
    assert(psvr2_fg_wait_us(&base,&begun,100,10000,16000,8333)==0);
    assert(psvr2_fg_wait_us(&base,&begun,100,10000,16000,8333)==2533);
    assert(psvr2_fg_wait_us(&base,&begun,100,10000,16000,8333)==-1);
    assert(psvr2_fg_wait_us(&base,&begun,101,18333,19000,8333)==7866);
    assert(psvr2_fg_wait_us(&base,&begun,120,100000,101000,8333)==0);
    assert(base==120 && begun==1);
    assert(psvr2_fg_wait_us(&base,&begun,119,100000,101000,8333)==-1);
    assert(psvr2_fg_wait_us(&base,&begun,120,100000,109000,8333)==-1);
    assert(psvr2_fg_wait_us(&base,&begun,120,110000,109000,8333)==-1);
    assert(begun==1);
    // Replay uneven rendering with 4x output for 10,000 acquisitions.
    // A stall must not create display credits. Only two frames may be
    // reserved in the same refresh and the next must wait.
    base=begun=0;
    uint64_t clock=833300, lastTick=0, inTick=0;
    for(int i=0;i<10000;i++){
        clock += i%127==0 ? 55000 : i%4==0 ? 15700 : 700;
        uint64_t tick=clock/8333;
        int wait=psvr2_fg_wait_us(&base,&begun,tick,tick*8333,clock,8333);
        assert(wait>=0 && wait<=8533);
        clock+=wait;
        tick=clock/8333;
        inTick=tick==lastTick ? inTick+1 : 1;
        assert(inTick<=2 && base+begun<=tick+2);
        lastTick=tick;
    }
    prospero_vr::AdaptiveRate rate;
    for(int i=0;i<11;i++)rate.sample(40500);
    assert(rate.count==3);
    rate.sample(40500);
    assert(rate.count==1);
    for(int i=0;i<48;i++)rate.sample(32000);
    assert(rate.count==1);
    for(int i=0;i<48;i++)rate.sample(19000);
    assert(rate.count==3);
    JNIEnv *env = nullptr;
    assert(vm->GetEnv(reinterpret_cast<void **>(&env), JNI_VERSION_1_8) == JNI_OK);
    JNINativeMethod method = {const_cast<char *>("psvr2"),
        const_cast<char *>("(I[FLjava/nio/ByteBuffer;Ljava/nio/ByteBuffer;Ljava/nio/ByteBuffer;)I"),
        reinterpret_cast<void *>(&prospero_vr::dispatch)};
    assert(env->RegisterNatives(env->FindClass("ClientStartup25"), &method, 1) == JNI_OK);
    return JNI_VERSION_1_8;
}
extern "C" JNIEXPORT void JNICALL Java_ClientStartup25_verify(JNIEnv *,jclass) {
    assert(pulses == 2);
    assert(samples == 8 && polls == 4);
    assert(starts == 3 && closes == 3 && repeats == 4);
}

#include <atomic>
static std::atomic<int> motor, resistance[2];
static int gazeReads, gazeStops;
int psvr2_headset_haptic(float value) {
    assert(value == 0 || value == .25f);
    motor = value > 0;
    return 0;
}
int psvr2_set_trigger(int side, uint32_t mode, const uint8_t data[4]) {
    assert((mode <= 1 || mode == 3) && data[1] <= 6);
    if (mode == 3) assert(data[2] == 40 && data[1] != 0);
    resistance[side] = mode == 3 ? -data[1] : mode ? data[1] : 0;
    return 0;
}
int psvr2_gaze(psvr2_pose*) { ++gazeReads; return 1; }
void psvr2_stop_gaze() { ++gazeStops; }
extern "C" JNIEXPORT jint JNICALL Java_ClientStartup25_effectState(JNIEnv*,jclass) {
    return motor + 10 * resistance[0] + 100 * resistance[1] + 1000 * (gazeReads - gazeStops);
}
