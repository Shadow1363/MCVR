#include "log_share.hpp"
#include <cassert>
#include <string>
#include <fstream>
#include <iterator>
int main(){
 int f[2];
 assert(socketpair(AF_UNIX, SOCK_STREAM,0,f)==0);
 const char req[]="GET /support HTTP/1.1\r\nHost: localhost\r\n\r\n";
 assert(write(f[0],req,sizeof(req)-1)==sizeof(req)-1);
 ps5::log_share::serve(f[1]);
 close(f[1]);
 std::string output;
 char buf[512];
 ssize_t n;
 while((n=read(f[0],buf,sizeof buf))>0)output.append(buf,n);
 close(f[0]);
 std::ifstream input("support/index.html");
 std::string page{std::istreambuf_iterator<char>(input),{}};
 assert(!page.empty());
 assert(output.find("HTTP/1.1 200 OK")==0 && output.find("Content-Type: text/html")!=std::string::npos);
 assert(output.substr(output.find("\r\n\r\n")+4)==page);
}
