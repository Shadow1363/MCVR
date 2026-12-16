#include <cassert>
#include <cstring>
#include <cstdint>
static unsigned char raw[2][104];
static int closed;
extern "C" int scePadGetHandle(int,int port,int) { return port == 4 ? 4 : -1; }
extern "C" int scePadOpen(int,int port,int,const void*) { return port; }
extern "C" int scePadClose(int h) { assert(h == 3); ++closed; return 0; }
extern "C" int scePadVrControllerReadState(int h,void* data) {
    memcpy(data,raw[h-3],104);
    return 0;
}
extern "C" void pc_vr_note(const char*,int) {}
#include "../../client/psvr2/menu.hpp"
int main() {
    prospero_menu::SenseMenu menu;
    for(auto& hand:raw) {hand[4]=hand[5]=128;hand[64]=1;}
    menu.start(1);
    assert(menu.poll(0,false,true)==0);
    raw[1][1]=0x40;
    assert(menu.poll(10,false,true)==0x4000 && menu.confirm());
    assert(menu.poll(20,false,true)==0 && menu.confirm());
    raw[0][5]=255;
    assert(menu.poll(30,false,true)==0x40);
    assert(menu.poll(210,false,true)==0);
    assert(menu.poll(440,false,true)==0x40);
    raw[1][64]=0;
    raw[0][5]=128;
    assert(menu.poll(450,false,true)==0 && !menu.confirm());
    raw[1][64]=1;
    assert(menu.poll(460,false,true)==0 && !menu.confirm());
    raw[1][1]=0;
    assert(menu.poll(470,false,true)==0);
    raw[1][1]=0x20;
    assert(menu.poll(480,false,true)==0x2000);
    raw[1][3]=128;
    raw[1][1]=0x40;
    assert(menu.poll(490,false,true)==0 && !menu.confirm());
    raw[0][8]=230;
    assert(menu.poll(500,false,true)==0x100);
    raw[0][8]=0;
    raw[0][1]=0x80;
    assert(menu.poll(510,false,true)==0x8000);
    raw[1][3]=0;
    raw[1][1]=raw[0][1]=0;
    menu.poll(520,false,true);
    raw[0][0]=2;
    menu.poll(530,false,true);
    assert(!menu.sticks_clicked() && !prospero_vr::request_early(2));
    raw[1][0]=4;
    menu.poll(540,false,true);
    assert(menu.sticks_clicked() && prospero_vr::request_early(6));
    assert(!prospero_vr::request_early(6));
    raw[1][64]=0;
    menu.poll(550,false,true);
    assert(!menu.sticks_clicked());
    menu.close();
    assert(closed==1);
}
