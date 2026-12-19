#include "../../client/launcher/desktop_input.hpp"
#include <cassert>
int main(){
 using namespace prospero_menu;
 for(bool local:{true,false})for(bool grid:{true,false})for(bool preset:{true,false}){
  for(auto t:mod_tabs){
   for(int x:{t.x,t.x+t.width-1})assert(content_hit(x,205,4,local,grid,true,preset).target==t.row);
   assert(content_hit(t.x+t.width,205,4,local,grid,true,preset).kind==-1);
  }
  for(auto t:mod_tools){
   auto hit=content_hit(t.x+20,273,4,local,grid,true,preset);
   if((t.row==2&&!local)||(t.row==19&&!preset))assert(hit.kind==-1);
   else assert(hit.kind==3&&hit.target==t.row);
  }
  assert(content_hit(1650,380,4,local,grid,true,preset).target==(grid?7:4));
  assert(content_hit(1650,380,0,local,grid,true,preset).kind==-1);
 }
 assert(content_hit(1200,275,0,false,false,false,true).target==16);
 assert(content_hit(1600,275,0,false,false,false,true).target==17);
 assert(content_hit(1650,380,1,true,false,false,false).target==20);
}
