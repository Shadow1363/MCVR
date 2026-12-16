// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once
#include <jni.h>
#include "session.hpp"
#include "early.hpp"
extern "C" void pc_vr_note(const char*,int);

extern "C" void pc_vr_begin();
extern "C" void pc_vr_result(int,float*);
namespace prospero_vr {
// ClientStartup25 serializes calls. The provider owns the mappings through close.
static jint JNICALL dispatch(JNIEnv *env, jclass, jint op, jfloatArray values,
                             jobject a, jobject b, jobject c) {
    static Session session;
    if (op == 3) { session.close(); return 0; }
    if (op == 2) return session.submit();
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
    if (op == 7) {
        if (!requested.exchange(false)) return 0;
        pc_vr_begin();
        pc_vr_note("early.begin",1);
        result = session.prepare();
        pc_vr_note("early.result",result);
        pc_vr_result(result,data);
    } else if (op == 0) {
        jobject refs[] = {a,b,c};
        void *buffers[3];
        for (int i = 0; i < 3; ++i) {
            if (!refs[i] || env->GetDirectBufferCapacity(refs[i]) != bytes) return -2;
            buffers[i] = env->GetDirectBufferAddress(refs[i]);
        }
        pc_vr_begin();
        result = session.open(buffers, data);
        pc_vr_result(result, data);
    } else if (op == 1 || op == 4) {
        result = session.begin(data, op == 4);
        for (int side = 0; side < 2; ++side)
            session.tracking(side, data[7 + side * hand_size] == 1);
    } else return -8;
    if ((result >= 0 && result <= 3) || result == -3 || result == -5) env->SetFloatArrayRegion(values, 0, count, data);
    return result;
}
}
