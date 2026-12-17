// Single-surface opaque BC7 mode 6 encoder for MCVR's 4K launcher art.
#include <algorithm>
#include <cstdint>
#include <cstdio>
#include <cassert>
#include <cairo.h>
using namespace std;
struct Bits {
 uint8_t data[16]{};
 int offset=0;
 void write(int v,int length){
  for(int i=0;i<length;i++,offset++)data[offset/8]|=((v>>i)&1)<<(offset%8);
 }
};
int main(){
 auto image=cairo_image_surface_create_from_png("build-display/mcvr-4k.png");
 assert(cairo_image_surface_get_width(image)==3840 && cairo_image_surface_get_height(image)==2160);
 auto pixels=(uint32_t*)cairo_image_surface_get_data(image);
 FILE* f=fopen("build-display/mcvr.dds","wb");assert(f);
 uint32_t h[37]{0x20534444,124,0x81007,2160,3840,3840*2160,0,1};
 h[19]=32;h[20]=4;h[21]=0x30315844;h[27]=0x1000;h[32]=98;h[33]=3;h[35]=1;
 fwrite(h,sizeof(h),1,f);
 for(int y=0;y<2160;y+=4)for(int x=0;x<3840;x+=4){
  int a[16][3],lo=0,hi=0,sum[16]{},idx[16];
  for(int i=0;i<16;i++){
   auto px=pixels[(y+i/4)*3840+x+i%4];
   for(int j=0;j<3;j++)sum[i]+=a[i][j]=(px>>(16-8*j))&255;
   if(sum[i]<sum[lo])lo=i;
   if(sum[i]>sum[hi])hi=i;
  }
  int endpoints[2][4];
  for(int k=0;k<2;k++){
   for(int j=0;j<3;j++)endpoints[k][j]=a[k?hi:lo][j]|1;
   endpoints[k][3]=255;
  }
  constexpr int weights[]={0,4,9,13,17,21,26,30,34,38,43,47,51,55,60,64};
  for(int i=0;i<16;i++){
   int best=1000000;
   for(int t=0;t<16;t++){
    int e=0;
    for(int j=0;j<3;j++){
     int delta=a[i][j]-((endpoints[0][j]*(64-weights[t])+endpoints[1][j]*weights[t]+32)>>6);
     e+=delta*delta;
    }
    if(e<best){best=e;idx[i]=t;}
   }
  }
  if(idx[0]>=8){swap(endpoints[0],endpoints[1]);for(auto& v:idx)v=15-v;}
  Bits bits;bits.write(64,7);
  for(int j=0;j<4;j++)for(int k=0;k<2;k++)bits.write(endpoints[k][j]>>1,7);
  bits.write(3,2);
  for(int i=0;i<16;i++)bits.write(idx[i],i?4:3);
  assert(bits.offset==128);fwrite(bits.data,16,1,f);
 }
 fclose(f);cairo_surface_destroy(image);
}
