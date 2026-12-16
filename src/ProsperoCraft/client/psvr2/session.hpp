// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once
#include <cmath>
#include "psvr2.h"

namespace prospero_vr {
constexpr unsigned eye = 1024;
constexpr unsigned bytes = eye * eye * 8;
struct Session {
    bool active = false, pending = false;
    // Rotate only after a successful submission. A repeated frame still owns its image.
    int slot = 0;
    uint64_t frame = 0, display = 0;
    psvr2_pose pose{};
    float left[4]{}, right[4]{};

    void skip() {
        if (pending) psvr2_repeat_frame(frame);
        pending = false;
    }

    void close() {
        skip();
        if (active) psvr2_shutdown();
        active = false;
        frame = 0;
        slot = 0;
    }

    int open(void *buffers[3], float *data) {
        if (active) return -1;
        for (int i = 0; i < 3; ++i) {
            if (!buffers[i] || (reinterpret_cast<uintptr_t>(buffers[i]) & 255)) return -2;
            for (int j = 0; j < i; ++j)
                if (buffers[i] == buffers[j]) return -2;
        }
        if (psvr2_init_output()) {
            psvr2_shutdown();
            return -3;
        }
        psvr2_info info{};
        psvr2_get_info(&info);
        active = true;
        if (!(info.ipd >= .04f && info.ipd <= .09f)) { close(); return -4; }
        for (int i = 0; i < 4; ++i) {
            if (!(info.fov[i] > 0 && info.fov[i] < 10)) { close(); return -4; }
            left[i] = data[i] = info.fov[i];
            right[i] = info.fov[i < 2 ? 1-i : i];
        }
        data[4] = info.ipd;
        if (psvr2_output_start(eye, eye, buffers, 3, PSVR2_MODE_120_HALF)) {
            close();
            return -5;
        }
        return 0;
    }

    int begin(float *data) {
        if (!active) return -1;
        skip(); // a game frame can end without a stereo pass
        if (psvr2_begin_frame(++frame, &display)) return -6;
        pending = true;
        if (!psvr2_head(display, &pose, nullptr, nullptr, nullptr)) {
            skip();
            return 3; // no new image
        }
        float norm = 0;
        for (int i = 0; i < 3; ++i) data[i] = pose.pos[i];
        for (int i = 0; i < 4; ++i) {
            data[3+i] = pose.quat[i];
            norm += pose.quat[i] * pose.quat[i];
        }
        for (int i = 0; i < 7; ++i)
            if (!std::isfinite(data[i])) { skip(); return 3; }
        if (!(norm > .99f && norm < 1.01f)) { skip(); return 3; }
        return slot;
    }

    int submit() {
        if (!pending) return -1;
        pending = false;
        if (psvr2_submit(slot, frame, display, &pose, left, right)) return -7;
        slot = (slot + 1) % 3;
        return 0;
    }
};
}
