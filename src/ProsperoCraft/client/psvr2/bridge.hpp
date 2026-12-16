// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once
#include <jni.h>
#include "session.hpp"

namespace prospero_vr {
// ClientStartup25 serializes calls. The provider owns the mappings through close.
static jint JNICALL dispatch(JNIEnv *env, jclass, jint op, jfloatArray values,
                             jobject a, jobject b, jobject c) {
    static Session session;
    if (op == 3) { session.close(); return 0; }
    if (op == 2) return session.submit();
    if (!values || env->GetArrayLength(values) < 7) return -8;
    float data[7]{};
    int result;
    if (op == 0) {
        jobject refs[] = {a,b,c};
        void *buffers[3];
        for (int i = 0; i < 3; ++i) {
            if (!refs[i] || env->GetDirectBufferCapacity(refs[i]) != bytes) return -2;
            buffers[i] = env->GetDirectBufferAddress(refs[i]);
        }
        result = session.open(buffers, data);
    } else if (op == 1) {
        result = session.begin(data);
    } else return -8;
    if (result >= 0 && result < 3) env->SetFloatArrayRegion(values, 0, 7, data);
    return result;
}
}
