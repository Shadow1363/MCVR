// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once
#include <pthread.h>
#include <time.h>
#include "psvr2.h"
extern "C" void pc_vr_note(const char*, int);

namespace prospero_vr {
// JNI is serialized, but the render loop may stall with a motor still on.
struct Effects {
    pthread_mutex_t mutex = PTHREAD_MUTEX_INITIALIZER;
    pthread_t thread{};
    bool running = false, failed = false;
    uint64_t headEnd = 0, triggerEnd = 0;
    int strength[2]{};
    int samples = 0, valid = 0;
    bool gaze = false;

    static uint64_t now() {
        timespec t{};
        clock_gettime(CLOCK_MONOTONIC, &t);
        return uint64_t(t.tv_sec) * 1000000 + t.tv_nsec / 1000;
    }

    void set(int side, int value) {
        if (value == strength[side]) return;
        uint8_t data[4]{1, uint8_t(value), 0, 0};
        psvr2_set_trigger(side, value ? 1 : 0, data);
        strength[side] = value;
    }

    void expire(uint64_t t) {
        if (headEnd && t >= headEnd) {
            psvr2_headset_haptic(0);
            headEnd = 0;
        }
        if (triggerEnd && t >= triggerEnd) {
            set(0, 0);
            set(1, 0);
            triggerEnd = 0;
        }
    }

    static void* watch(void* context) {
        auto& self = *static_cast<Effects*>(context);
        const timespec delay{0, 8000000};
        for (;;) {
            pthread_mutex_lock(&self.mutex);
            bool live = self.running;
            if (live) self.expire(now());
            pthread_mutex_unlock(&self.mutex);
            if (!live) return nullptr;
            nanosleep(&delay, nullptr);
        }
    }

    void sample(bool enabled) {
        if (enabled) {
            psvr2_pose direction{};
            valid += psvr2_gaze(&direction) == 1;
            ++samples;
        } else if (gaze) psvr2_stop_gaze();
        gaze = enabled;
        if (samples && (!enabled || samples >= 300)) {
            pc_vr_note("gaze.valid.percent", 100 * valid / samples);
            samples = valid = 0;
        }
    }

    void update(const float* cmd) {
        sample(cmd[3] == 1);
        if (!running && !failed && (cmd[0] || cmd[1] || cmd[2])) {
            pthread_attr_t attr;
            int rc = pthread_attr_init(&attr);
            if (!rc) {
                rc = pthread_attr_setstacksize(&attr, 256 * 1024);
                running = !rc;
                if (!rc) rc = pthread_create(&thread, &attr, watch, this);
                pthread_attr_destroy(&attr);
            }
            if (rc) {
                running = false;
                failed = true;
            }
            pc_vr_note("feedback.thread", rc);
        }
        if (!running) return;
        pthread_mutex_lock(&mutex);
        const uint64_t t = now();
        if (cmd[4] == 0) expire(UINT64_MAX);
        else {
            if (cmd[0] > 0 && !headEnd) {
                headEnd = t + 60000;
                psvr2_headset_haptic(cmd[0]);
            }
            for (int i = 0; i < 2; ++i) {
                float value = cmd[i+1];
                set(i, value > 0 ? 1 + int(value * .05f) : 0);
            }
            triggerEnd = strength[0] || strength[1] ? t + 200000 : 0;
        }
        pthread_mutex_unlock(&mutex);
    }

    void close() {
        sample(false);
        failed = false;
        if (!running) return;
        pthread_mutex_lock(&mutex);
        running = false;
        expire(UINT64_MAX);
        pthread_mutex_unlock(&mutex);
        pthread_join(thread, nullptr);
    }
};
}
