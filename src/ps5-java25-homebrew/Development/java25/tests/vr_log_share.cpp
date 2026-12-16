// SPDX-License-Identifier: GPL-3.0-or-later
#include "log_share.hpp"
#include <cassert>
#include <string>
int main(int argc,char **argv) {
    assert(argc==2 && ps5::log_share::configure_root(argv[1]));
    int fd[2];
    assert(socketpair(AF_UNIX,SOCK_STREAM,0,fd)==0);
    const char req[]="GET /psvr2.log HTTP/1.1\r\n\r\n";
    assert(write(fd[0],req,sizeof(req)-1)==sizeof(req)-1);
    ps5::log_share::serve(fd[1]);
    close(fd[1]);
    std::string out;
    char buf[512];
    ssize_t n;
    while ((n=read(fd[0],buf,sizeof buf))>0) out.append(buf,n);
    close(fd[0]);
#ifdef PROSPERO_PSVR2
    assert(out.find("200 OK")!=std::string::npos && out.ends_with("PSVR2 T04\n"));
#else
    assert(out.find("404 Not Found")!=std::string::npos);
#endif
}
