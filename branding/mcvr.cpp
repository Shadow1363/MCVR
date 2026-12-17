// Original MCVR launcher identity. Render with Cairo at the target resolutions.
#include <cairo.h>
#include <algorithm>
#include <cmath>
#include <cstdint>
#include <cstdio>
#include <initializer_list>
#include <random>
using namespace std;
using U=uint32_t;
cairo_t* c;
void rgb(U n,double a=1){cairo_set_source_rgba(c,(n>>16)/255.,(n>>8&255)/255.,(n&255)/255.,a);}
void stop(cairo_pattern_t* p,double t,U n,double a=1){
 cairo_pattern_add_color_stop_rgba(p,t,(n>>16)/255.,(n>>8&255)/255.,(n&255)/255.,a);
}
void paint(cairo_pattern_t* p){cairo_set_source(c,p);cairo_paint(c);cairo_pattern_destroy(p);}
void glow(double x,double y,double r,U col,double opacity){
 auto p=cairo_pattern_create_radial(x,y,0,x,y,r);
 stop(p,0,col,opacity);stop(p,.5,col,opacity*.31);stop(p,1,col,0);paint(p);
}
void poly(U col,initializer_list<double> points){
 rgb(col);auto a=points.begin();
 while(a<points.end()){cairo_line_to(c,a[0],a[1]);a+=2;}cairo_close_path(c);cairo_fill(c);
}
void mark(double x,double y,double size){
 cairo_save(c);cairo_translate(c,x,y);cairo_scale(c,size/512,size/512);
 // A floating cube, split along a luminous visor with a stepped nose cutout.
 poly(0xf2fbff,{256,38,461,140,256,242,51,140});
 poly(0x95dbff,{51,157,247,255,247,312,123,250,123,298,51,262});
 poly(0x379aff,{265,255,461,157,461,262,389,298,389,250,265,312});
 poly(0x258bff,{51,278,123,314,123,344,207,386,207,356,247,376,247,472,51,374});
 poly(0x1156ee,{265,376,305,356,305,386,389,344,389,314,461,278,461,374,265,472});
 poly(0x4aeaff,{140,284,222,325,222,342,140,301});
 poly(0x4aeaff,{290,325,372,284,372,301,290,342});
 cairo_restore(c);
}
void word(double x,double y,double scale){
 cairo_save(c);cairo_translate(c,x,y);cairo_scale(c,scale,scale);
 U white=0xf6fbff,blue=0x5eb9ff;
 poly(white,{0,100,0,0,24,0,60,50,96,0,120,0,120,100,96,100,96,36,60,84,24,36,24,100});
 poly(white,{248,0,248,22,171,22,164,29,164,71,171,78,248,78,248,100,161,100,140,79,140,21,161,0});
 poly(blue,{260,0,287,0,324,72,361,0,388,0,336,100,312,100});
 poly(blue,{404,100,404,0,496,0,515,19,515,49,495,68,524,100,492,100,458,60,458,49,485,49,491,43,491,28,485,22,428,22,428,100});
 cairo_restore(c);
}
void scene(){
 rgb(0x02050e);cairo_paint(c);
 glow(2080,1550,1630,0x063bcc,.82);glow(2060,1650,820,0x009aff,.8);
 mt19937 rng(1515);
 for(int i=0;i<1200;i++){
  int x=rng()%3840,y=rng()%1640;
  double s=(rng()%9==0?4:2);
  rgb(0x98daff,(rng()%80+10)*.006);cairo_rectangle(c,x,y,s,s);cairo_fill(c);
 }
 // Three flowing bands of fine light sweep behind the voxel skyline.
 for(int j=0;j<3;j++)for(int i=0;i<66;i++){
  double f=i/65.;
  cairo_move_to(c,-10,690+j*290+f*340);
  cairo_curve_to(c,1480,2280-f*440,2540,1790+j*80+f*240,3850,300+j*360+f*520);
  rgb(j==0?0x227bff:j==1?0x54dfff:0x3a52ff,i==0?.7:.09*(1-f)+.015);
  cairo_set_line_width(c,i==0?3:1.7);cairo_stroke(c);
 }
 for(int layer=0;layer<3;layer++){
  int w=52+layer*48;
  for(int x=-w;x<3900;x+=w){
   double k=abs(x-1920)/1920.;
   int y=1750+layer*220-k*k*(680+layer*65)-int(rng()%(w*3));
   U front=layer==0?0x092270:layer==1?0x061342:0x03091c;
   U side=layer==0?0x10379b:layer==1?0x0a236b:0x071741;
   U top=layer==0?0x2875f8:layer==1?0x1752c9:0x0e369a;
   double a=x,b=y,d=w*.5,h=d*.48;
   poly(x<1920?front:side,{a,b,a+d,b+h,a+d,2200,a,2200});
   poly(x<1920?side:front,{a+d,b+h,a+w,b,a+w,2200,a+d,2200});
   poly(top,{a,b,a+d,b-h,a+w,b,a+d,b+h});
   poly(0x5cadff,{a,b,a+d,b+h,a+w,b,a+d,b+h+3});
  }
 }
 auto shade=cairo_pattern_create_linear(0,1370,0,2160);
 stop(shade,0,0x010413,0);stop(shade,1,0x010413,.88);paint(shade);
 glow(1920,780,760,0x0a47bd,.33);
 mark(1620,357,600);word(1291,1030,2.4);
}
void draw(int size,const char* name){
 auto surface=cairo_image_surface_create(CAIRO_FORMAT_ARGB32,size,size);
 c=cairo_create(surface);
 rgb(0x020817);cairo_paint(c);glow(size*.46,size*.52,size*.69,0x063baf,.93);
 glow(size*.48,size*.3,size*.42,0x006aff,.42);mark(0,0,size);
 cairo_surface_write_to_png(surface,name);
 cairo_destroy(c);cairo_surface_destroy(surface);
}
int main(){
 draw(512,"branding/icon.png");draw(72,"branding/mark.png");
 auto s=cairo_image_surface_create(CAIRO_FORMAT_ARGB32,3840,2160);c=cairo_create(s);
 scene();cairo_surface_write_to_png(s,"build-display/mcvr-4k.png");
 cairo_destroy(c);cairo_surface_destroy(s);
}
