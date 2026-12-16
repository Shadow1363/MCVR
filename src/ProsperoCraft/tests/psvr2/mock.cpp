#include "../../client/psvr2/bridge.hpp"
#include <cassert>
#include <cstring>

static int starts, closes, repeats;
static uint64_t current;
int psvr2_init_output() { ++starts; return 0; }
void psvr2_shutdown() { ++closes; }
void psvr2_get_info(psvr2_info *info) {
    *info = {};
    info->ipd = .064f;
    info->fov[0] = 1.2f;
    info->fov[1] = 1.1f;
    info->fov[2] = info->fov[3] = 1.f;
}
int psvr2_output_start(uint32_t w,uint32_t h,void *const *,int count,int mode) {
    assert(w == 1024 && h == 1024 && count == 3 && mode == PSVR2_MODE_120_HALF);
    return starts == 1 ? -1 : 0;
}
int psvr2_begin_frame(uint64_t frame,uint64_t *display) {
    current = frame;
    *display = frame * 100;
    return 0;
}
int psvr2_head(uint64_t time,psvr2_pose *pose,psvr2_pose *,float *,float *) {
    assert(time == current * 100);
    *pose = {{0,1.6f,0},{0,0,0,1}};
    if (current == 4) pose->pos[2] = NAN;
    return current != 3;
}
void psvr2_repeat_frame(uint64_t frame) { assert(frame == current); ++repeats; }
int psvr2_submit(int slot,uint64_t frame,uint64_t display,const psvr2_pose *pose,
                 const float *left,const float *right) {
    assert(frame == current && display == current * 100 && slot == (current == 2 ? 0 : 1));
    assert(pose->pos[1] == 1.6f && right[0] == left[1] && right[1] == left[0]);
    return 0;
}
extern "C" JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM *vm,void *) {
    JNIEnv *env = nullptr;
    assert(vm->GetEnv(reinterpret_cast<void **>(&env), JNI_VERSION_1_8) == JNI_OK);
    JNINativeMethod method = {const_cast<char *>("psvr2"),
        const_cast<char *>("(I[FLjava/nio/ByteBuffer;Ljava/nio/ByteBuffer;Ljava/nio/ByteBuffer;)I"),
        reinterpret_cast<void *>(&prospero_vr::dispatch)};
    assert(env->RegisterNatives(env->FindClass("ClientStartup25"), &method, 1) == JNI_OK);
    return JNI_VERSION_1_8;
}
extern "C" JNIEXPORT void JNICALL Java_ClientStartup25_verify(JNIEnv *,jclass) {
    assert(starts == 2 && closes == 2 && repeats == 4);
}
