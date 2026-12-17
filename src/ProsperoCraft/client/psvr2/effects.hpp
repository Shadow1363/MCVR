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
    bool running = false;
    uint64_t headEnd = 0, triggerEnd = 0;
    int strength[2]{};
    int samples = 0, valid = 0;
    bool gaze = false, moved = false;
    float first[4]{};
    uint64_t testAfter = 0;

    static uint64_t now() {
        timespec t{};
        clock_gettime(CLOCK_MONOTONIC, &t);
        return uint64_t(t.tv_sec) * 1000000 + t.tv_nsec / 1000;
    }

    int set(int side, int value) {
        if (value == strength[side]) return 0;
        // Mode 3 vibrates the trigger. Its first three bytes are position, strength and frequency.
        bool buzz = value < 0;
        uint8_t data[4]{uint8_t(buzz ? 0 : 1), uint8_t(buzz ? -value : value), uint8_t(buzz ? 40 : 0), 0};
        int rc = psvr2_set_trigger(side, buzz ? 3 : value ? 1 : 0, data);
        if (buzz) pc_vr_note(side ? "trigger.buzz.right" : "trigger.buzz.left", rc);
        strength[side] = value;
        return rc;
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
            if (psvr2_gaze(&direction) == 1) {
                float dot = 0;
                for (int i = 0; i < 4; ++i) {
                    if (!valid) first[i] = direction.quat[i];
                    dot += first[i] * direction.quat[i];
                }
                // Report only whether orientation changed by about five degrees.
                moved |= valid && dot > -.999048f && dot < .999048f;
                ++valid;
            }
            ++samples;
        } else if (gaze) psvr2_stop_gaze();
        gaze = enabled;
        if (samples && (!enabled || samples >= 300)) {
            pc_vr_note("gaze.valid.percent", 100 * valid / samples);
            pc_vr_note("gaze.changed", moved);
            samples = valid = 0;
            moved = false;
            for (float &v : first) v = 0;
        }
    }

    void start() {
        if (!running) {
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
            }
            pc_vr_note("feedback.thread", rc);
        }
    }

    int test(float percent) {
        if (!running) return -3;
        pthread_mutex_lock(&mutex);
        const uint64_t t = now();
        int rc = -2;
        if (t >= testAfter && !headEnd) {
            testAfter = t + 1000000;
            headEnd = t + 160000;
            rc = psvr2_headset_haptic(.25f + .0035f * percent);
        }
        pthread_mutex_unlock(&mutex);
        pc_vr_note("headset.test", rc);
        return rc;
    }

    int testLeft() {
        if (!running) return -3;
        pthread_mutex_lock(&mutex);
        int rc = -2;
        if (!triggerEnd) {
            triggerEnd = now() + 2000000;
            rc = set(0, 5);
            if (rc) expire(UINT64_MAX);
        }
        pthread_mutex_unlock(&mutex);
        pc_vr_note("trigger.test.left", rc);
        return rc;
    }

    void cancel() {
        if (!running) return;
        pthread_mutex_lock(&mutex);
        expire(UINT64_MAX);
        pthread_mutex_unlock(&mutex);
    }

    void update(const float* cmd) {
        sample(cmd[3] == 1);
        if (!running) return;
        pthread_mutex_lock(&mutex);
        const uint64_t t = now();
        if (cmd[4] == 0) expire(UINT64_MAX);
        else {
            if (cmd[0] > 0 && !headEnd) {
                headEnd = t + 160000;
                psvr2_headset_haptic(cmd[0]);
            }
            for (int i = 0; i < 2; ++i) {
                float value = cmd[i+1];
                int level = 1 + int((value < 0 ? -value : value) * .05f);
                set(i, value < 0 ? -level : value > 0 ? level : 0);
            }
            triggerEnd = strength[0] || strength[1] ? t + 200000 : 0;
        }
        pthread_mutex_unlock(&mutex);
    }

    void close() {
        sample(false);
        testAfter = 0;
        if (!running) return;
        pthread_mutex_lock(&mutex);
        running = false;
        expire(UINT64_MAX);
        pthread_mutex_unlock(&mutex);
        pthread_join(thread, nullptr);
    }
};
}
