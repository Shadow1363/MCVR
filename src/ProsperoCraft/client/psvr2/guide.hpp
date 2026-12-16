// SPDX-License-Identifier: GPL-3.0-or-later
// Included inside prospero_menu. All geometry uses the launcher's 1920x1080 canvas.
inline void sense_guide(Canvas& c) {
    using prospero_ui::themed;
    auto& draw=prospero_ui::surface->list;
    label(c,74,173,"PS VR2 Sense controls",54);
    label(c,1230,197,"Default controls     /     Options to pause",24,0xa9c6b2);
    for(int side=0;side<2;++side){
        const bool right=side!=0;
        const int sign=right?-1:1;
        auto X=[&](int x){return right?1920-x:x;};
        const unsigned accent=right?0x9cd7ff:0x81e6af;
        const unsigned shell=0xe9eff0, edge=0xa5b6be, dark=0x19232c;
        c.rounded(right?976:74,260,870,452,28,ink(0x10251d));
        auto circle=[&](int x,int y,int r,unsigned col){draw.circle(X(x),y,r,themed(col));};
        auto line=[&](int x,int y,int u,int v,int w,unsigned col){draw.line(X(x),y,X(u),v,w,themed(col));};
        auto pill=[&](int x,int y,int w,int h,float a,unsigned col){
            draw.rotated_rect({float(X(x)-w/2),float(y-h/2),float(w),float(h)},w/2.f,sign*a,themed(col));
        };
        int tx=right?1484:108;
        label(c,tx,284,right?"RIGHT HAND":"LEFT HAND",24,accent);
        // Tracking halo, contoured handle, inner grip, trigger and thumb deck.
        draw.ring(X(709),507,169,38,themed(edge));
        draw.ring(X(709),501,168,31,themed(shell));
        draw.ring(X(709),501,154,4,themed(0xcbd7db));
        pill(700,533,108,290,.28f,edge);
        pill(704,527,100,288,.28f,shell);
        pill(661,546,30,85,.28f,dark);
        pill(661,541,20,66,.28f,0x475662);
        pill(662,346,64,111,-.32f,dark);
        pill(660,343,49,92,-.32f,0x45535d);
        circle(719,430,109,edge);
        circle(719,425,108,shell);
        circle(719,425,99,dark);
        circle(719,422,94,0x26323c);
        circle(761,399,40,0x0c141b);
        circle(761,396,32,0x596975);
        circle(761,396,27,0x17212b);
        circle(761,396,21,0x36434f);
        circle(763,473,14,dark);
        line(757,473,769,473,3,edge);
        if(right){for(int k=-1;k<=1;++k)line(752,473+5*k,774,473+5*k,2,shell);}
        for(int k=0;k<2;++k){
            int bx=k?696:662,by=k?465:407;
            circle(bx,by+2,25,0x0a1118);
            circle(bx,by,22,0x45515c);
            circle(bx,by,19,0x27313a);
            if(right && !k)draw.ring(X(bx),by,11,3,themed(0xffaaa1));
            if(right && k){
                line(bx-8,by-8,bx+8,by+8,3,accent);
                line(bx+8,by-8,bx-8,by+8,3,accent);
            }
            if(!right && k)draw.bordered_rect({float(bx-10),float(by-10),20,20},2,themed(0x27313a),3,themed(0xffb9de));
            if(!right && !k){
                line(bx,by-12,bx-12,by+9,3,accent);
                line(bx,by-12,bx+12,by+9,3,accent);
                line(bx-12,by+9,bx+12,by+9,3,accent);
            }
        }
        auto key=[&](int y,int bx,int by,const char* name,const char* action){
            constexpr int start=460;
            line(start,y,527,y,2,accent);
            line(527,y,bx,by,2,accent);
            circle(bx,by,6,accent);
            label(c,tx,y-16,name,25,accent);
            label(c,tx+117,y-17,action,26);
        };
        key(350,654,320,right?"R2":"L2",right?"Mine / attack":"Use / place");
        key(413,635,407,right?"Circle":"Triangle",right?"Crouch":"Swap hands");
        key(476,668,465,right?"Cross":"Square",right?"Jump":"Inventory");
        key(539,650,540,right?"R1":"L1",right?"Interact / grab":"Interact / grab");
        // Route stick leader around the controls, ending at the outer thumb cap.
        line(460,620,533,620,2,accent);
        line(533,620,574,680,2,accent);
        line(574,680,865,680,2,accent);
        line(865,680,899,636,2,accent);
        line(899,636,899,399,2,accent);
        line(899,399,796,399,2,accent);
        circle(796,399,6,accent);
        label(c,tx,591,right?"R stick":"L stick",25,accent);
        label(c,tx+117,590,right?"Turn  ·  R3 teleport":"Move",26);
        label(c,tx,634,right?"Up / down cycles slots":"Press L3 to sprint",23,0xc1d3ce);

    }
    label(c,80,736,"WRIST HOTBAR",23,0x81e6af);
    label(c,80,771,"Raise your left wrist. Touch a slot with your right hand and squeeze R1.",23);
    label(c,982,736,"VR MENUS",23,0x9cd7ff);
    label(c,982,771,"Point with your right hand. R2 or Cross selects. Circle goes back.",23);
}
