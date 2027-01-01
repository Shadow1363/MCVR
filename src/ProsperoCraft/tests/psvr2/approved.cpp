#include "../../client/launcher/desktop_input.hpp"
#include <cassert>
int main(){
 using namespace prospero_menu;
 assert(desktop_hit(5,765,730,0,0).target==9);
 assert(desktop_hit(5,1400,730,0,0).target==8);
 assert(desktop_hit(19,90,810,0,7).target==6);
 assert(desktop_hit(19,90,810,0,6).kind==-1);
 for(int i=0;i<6;i++)assert(desktop_hit(19,1160,310+i*96,0,1).target==22+i);
 assert(desktop_hit(19,1160,310,0,0).target==26);
 assert(desktop_hit(19,1160,598,1,2).target==25);
 for(int i=0;i<16;i++){
  int x=90+220*(i%8),y=370+276*(i/8);
  assert(content_hit(x,y,16,true,false,true,true,true).target==4+i);
  assert(content_hit(x,y+205,16,true,false,true,true,true).target==20+i);
 }
 for(bool local:{true,false})for(bool grid:{true,false})for(bool preset:{true,false}){
  for(auto t:mod_tabs){
   for(int x:{t.x,t.x+t.width-1})assert(content_hit(x,205,4,local,grid,true,preset).target==t.row);
   assert(content_hit(t.x+t.width,205,4,local,grid,true,preset).kind==-1);
  }
  for(auto t:mod_tools){
   auto hit=content_hit(t.x+20,273,4,local,grid,true,preset);
   if((t.row==2&&!local)||(t.row==39&&!preset))assert(hit.kind==-1);
   else assert(hit.kind==3&&hit.target==t.row);
  }
  assert(content_hit(1650,380,4,local,grid,true,preset).target==(grid?7:4));
  assert(content_hit(1650,380,0,local,grid,true,preset).kind==-1);
 }
 assert(content_hit(1200,275,0,false,false,false,true).target==16);
 assert(content_hit(1600,275,0,false,false,false,true).target==17);
 assert(content_hit(1650,380,1,true,false,false,false).target==20);
}
