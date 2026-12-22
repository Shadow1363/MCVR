// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once
#include <cmath>
#include <initializer_list>
#include "psvr2.h"

#ifdef MCVR_QUEST
extern "C" int psvr2_is_remote();
extern "C" int mcvr_select_quest();
extern "C" int mcvr_quest_connected();
#endif
namespace prospero_vr {
inline bool wireless() {
#ifdef MCVR_QUEST
    return psvr2_is_remote()!=0;
#else
    return false;
#endif
}
// Derive the eye size from exact stereo RGBA capacities, never a client-supplied stride.
constexpr unsigned eyeSize(int64_t capacity) {
    for (unsigned size : {1024u,1280u,1440u,1600u})
        if (capacity == size * size * 8) return size;
    return 0;
}
// Op 4 returns the HMD plus two physical hands (left first). Ghost-VR
// supplies its debounced trigger bit and Y-up stick values.
constexpr int hand_size = 11;
constexpr int frame_size = 7 + 2 * hand_size;
static_assert(PSVR2_BTN_TRIGGER == 1 && PSVR2_BTN_GRIP == 2 && PSVR2_BTN_A == 4 &&
              PSVR2_BTN_B == 8 && PSVR2_BTN_X == 16 && PSVR2_BTN_Y == 32 &&
              PSVR2_BTN_MENU == 64 && PSVR2_BTN_STICK == 128);

inline void read_hand(int side, uint64_t display, float *out) {
    psvr2_controller c{};
    psvr2_get_controller(side, display, &c);
    if (c.source != (wireless() ? 4 : 1) || !c.connected || !c.tracked) return;
    float norm = 0;
    for (float q : c.pose.quat) norm += q*q;
    if (!(norm > .99f && norm < 1.01f)) return;
    for (float x : c.pose.pos) if (!std::isfinite(x)) return;
    for (float x : c.stick) if (!std::isfinite(x) || std::abs(x) > 1.01f) return;
    out[0] = 1;
    for (int i = 0; i < 3; ++i) out[1+i] = c.pose.pos[i];
    // Touch reports a separate OpenXR pointing ray. Fall back to grip for missing aim.
    float aimNorm = 0;
    if (wireless()) for (float q : c.aim.quat) aimNorm += q*q;
    const float *rotation = aimNorm > .99f && aimNorm < 1.01f ? c.aim.quat : c.pose.quat;
    for (int i = 0; i < 4; ++i) out[4+i] = rotation[i];
    out[8] = static_cast<float>(c.buttons & 255);
    out[9] = c.stick[0];
    out[10] = c.stick[1];
}

struct Session {
    bool active = false, pending = false, prepared = false;
    // Rotate only after a successful submission. A repeated frame still owns its image.
    void *images[3]{};
    unsigned side = 0;
    int slot = 0;
    uint64_t frame = 0, display = 0;
    psvr2_pose pose{};
    float left[4]{}, right[4]{};

    bool tracked[2]{}, pulsing[2]{};

    void tracking(int side, bool valid) {
        tracked[side] = valid;
        if (!valid && pulsing[side]) {
            psvr2_haptic(side, 0, 0);
            pulsing[side] = false;
        }
    }

    int pulse(int side, float strength, float seconds) {
        if (!active || !tracked[side]) return -1;
        if (!(strength > 0 && strength <= 1 && seconds > 0 && seconds <= .25f)) return -8;
        psvr2_haptic(side, strength, seconds);
        pulsing[side] = true;
        return 0;
    }

    void skip() {
        if (pending) psvr2_repeat_frame(frame);
        pending = false;
    }

    void close() {
        skip();
        for (int side = 0; side < 2; ++side) tracking(side, false);
        if (active || prepared) psvr2_shutdown();
        prepared = false;
        active = false;
        side = 0;
        for (auto &image : images) image = nullptr;
        frame = 0;
        slot = 0;
    }

    int prepare() {
        if (active) return -1;
        if (prepared) return 0;
        // Leave the ordinary gamepad with ProsperoCraft and Controlify.
        psvr2_set_dualsense(0);
        // Avoid inheriting HotSpot signal masks in the tracker and compositor.
        psvr2_set_clean_init_thread(1);
        if (psvr2_init_output()) {
            psvr2_shutdown();
            return -3;
        }
        prepared = true;
        return 0;
    }

    int open(void *buffers[3], float *data, unsigned eye, int target) {
        if (active) return -1;
        for (int i = 0; i < 3; ++i) {
            if (!buffers[i] || (reinterpret_cast<uintptr_t>(buffers[i]) & 255)) return -2;
            for (int j = 0; j < i; ++j)
                if (buffers[i] == buffers[j]) return -2;
        }
        int result = prepare();
        if (result) return result;
        prepared = false;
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
        // The capture helper reads the TV, never the square PS VR2 surfaces.
        unsigned w = wireless() ? info.output_w : eye;
        unsigned h = wireless() ? info.output_h : eye;
        if (!w || !h || (wireless() && (w>960 || h>1080))) { close(); return -5; }
        if (psvr2_output_start(w, h, buffers, 3,
                target == 120 ? PSVR2_MODE_120 : target == 90 ? PSVR2_MODE_90 : PSVR2_MODE_120_HALF)) {
            close();
            return -5;
        }
        side = eye;
        for (int i=0; i<3; ++i) images[i] = buffers[i];
        return 0;
    }

    int begin(float *data, bool sense) {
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
        if (sense) {
            psvr2_poll();
            for (int side = 0; side < 2; ++side)
                read_hand(side, display, data + 7 + side * hand_size);
#ifdef MCVR_QUEST
            // Bit 8 above the left button mask is consumed before SenseHand sees it.
            if (wireless() && psvr2_take_recenter()) data[15] += 256;
#endif
        }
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
