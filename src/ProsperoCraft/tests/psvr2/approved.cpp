#include "../../client/launcher/desktop_input.hpp"
#include <cassert>
int main(){
 using namespace prospero_menu;
 assert(content_hit(1200,275,0,false,false,false,true).target==16);
 assert(content_hit(650,275,0,true,false,true,true).target==16);
 assert(content_hit(650,275,0,true,false,true,false).target==0);
 assert(content_hit(650,275,0,true,false,false,true).target==0);
 assert(content_hit(1600,275,0,false,false,false,true).target==17);
}
