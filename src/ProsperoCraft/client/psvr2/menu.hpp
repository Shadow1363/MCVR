// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once
#include "../launcher/navigation.hpp"
#include <cstring>
#include "early.hpp"
extern "C" int scePadGetHandle(int,int,int);
extern "C" int scePadVrControllerReadState(int,void*);
extern "C" void pc_vr_note(const char*,int);

namespace prospero_menu {
// Sense ports are independent of the tracker. Match the raw layout in
// Ghost-VR sense_read, without initializing Hmd2 or sharing its tracker state.
struct SenseMenu {
    struct Hand {
        int handle=-1, openError=0;
        bool owned=false, connected=false, trigger=false;
        std::uint64_t retry=0;
        Navigation nav{};
    } hands[2];
    int user=-1;

    void start(int id) { user=id; }
    bool sticks_clicked() const {
        return hands[0].nav.actions_armed && hands[1].nav.actions_armed &&
               (hands[0].nav.previous & 2u) && (hands[1].nav.previous & 4u);
    }
    bool confirm() const {
        const auto& nav=hands[1].nav;
        return nav.actions_armed && (nav.previous & 0x4000u);
    }
    void close() {
        for (auto& hand:hands) {
            if (hand.owned) scePadClose(hand.handle);
            hand=Hand{};
        }
    }
    unsigned poll(std::uint64_t now,bool scrolling,bool repeat) {
        unsigned edges=0;
        for (int side=0;side<2;++side) {
            auto& hand=hands[side];
            if (hand.handle<0) {
                if (now<hand.retry) continue;
                hand.retry=now+2000;
                hand.handle=scePadGetHandle(user,3+side,0);
                if (hand.handle<0) {
                    hand.handle=scePadOpen(user,3+side,0,nullptr);
                    hand.owned=hand.handle>=0;
                }
                if (hand.handle<0) {
                    if (hand.openError!=hand.handle)
                        pc_vr_note(side?"menu.right.open":"menu.left.open",hand.handle);
                    hand.openError=hand.handle;
                    continue;
                }
                hand.openError=0;
            }
            alignas(16) unsigned char raw[0x68]{};
            int rc=scePadVrControllerReadState(hand.handle,raw);
            unsigned b=0;
            std::memcpy(&b,raw,sizeof b);
            bool connected=rc==0 && (raw[0x40]&1);
            if (connected!=hand.connected) {
                pc_vr_note(side?"menu.right.connected":"menu.left.connected",connected);
                hand.connected=connected;
            }
            if (!connected || (b&0x80000000u)) {
                hand.nav.clear();
                hand.trigger=false;
                if (rc<0) {
                    if (hand.owned) scePadClose(hand.handle);
                    hand=Hand{};
                    hand.retry=now+2000;
                    pc_vr_note(side?"menu.right.read":"menu.left.read",rc);
                }
                continue;
            }
            unsigned buttons=b & (side?0x600cu:0x9003u);
            if (b&0xc00u) buttons|=side?0x800u:0x400u;
            int pressure=raw[8]>raw[9]?raw[8]:raw[9];
            hand.trigger=pressure ? pressure>(hand.trigger?102:140) : (b&0x300u)!=0;
            if (hand.trigger) buttons|=side?0x200u:0x100u;
            edges|=hand.nav.sample(buttons,side&&scrolling?128:raw[4],raw[5],true,now);
            if (repeat) edges|=hand.nav.repeat(now);
        }
        if ((edges&0xa0)==0xa0) edges&=~0xa0u;
        if ((edges&0x50)==0x50) edges&=~0x50u;
        return edges;
    }
};
}
