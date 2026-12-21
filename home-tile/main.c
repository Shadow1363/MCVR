// SPDX-License-Identifier: GPL-3.0-or-later
// MCVR-only client of the public PS5 Forwarder launch protocol, v1.
// https://github.com/heydemoura/ps5-forwarder-format/blob/main/SPEC.md
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <unistd.h>
#include <fcntl.h>
#include <sys/socket.h>
#include <sys/time.h>
#include <netinet/in.h>
#include <arpa/inet.h>
#ifndef TILE_TEST
extern int sceKernelSendNotificationRequest(uint32_t,void*,size_t,int);
#define INSTANCE_FILE "/app0/mcvr-instance"
#define LAUNCH_PORT 10199
#endif

struct request {
 uint32_t magic,version;
 char target[16];
 uint32_t argc,used;
 char args[4096];
};
struct reply { uint32_t magic,version,stage,first,second,user; };
_Static_assert(sizeof(struct request)==0x1020 && sizeof(struct reply)==24,"launcher protocol");
static void notice(const char *text){
#ifdef TILE_TEST
 fprintf(stderr,"%s\n",text);
#else
 struct { uint8_t reserved[45];char message[3075]; } note={0};
 snprintf(note.message,sizeof note.message,"MCVR Home: %s",text);
 sceKernelSendNotificationRequest(0,&note,sizeof note,0);
#endif
}
static int fail(const char *text){
 notice(text);
 return 1;
}
static int transfer(int fd,void *buffer,size_t size,int writing){
 char *p=buffer;
 while(size){
  ssize_t n=writing?send(fd,p,size,0):recv(fd,p,size,0);
  if(n<=0)return 0;
  p+=n;size-=(size_t)n;
 }
 return 1;
}
int main(void){
 notice("Tile started. Contacting the local launcher.");
 char id[37]={0};
 int file=open(INSTANCE_FILE,O_RDONLY);
 if(file<0)return fail("Missing instance. Export this tile again.");
 ssize_t length=read(file,id,sizeof id);
 close(file);
 if(length!=36)return fail("Invalid instance.");
 for(int i=0;i<36;i++){
  int dash=i==8||i==13||i==18||i==23;
  if(dash?id[i]!='-':!((id[i]>='a'&&id[i]<='f')||(id[i]>='0'&&id[i]<='9')))
   return fail("Invalid instance.");
 }
 static const char option[]="--mcvr-instance";
 struct request req={0x4C574650,1,"PPSA73642",2,sizeof option+sizeof id,{0}};
 memcpy(req.args,option,sizeof option);
 memcpy(req.args+sizeof option,id,sizeof id);
 int fd=socket(AF_INET,SOCK_STREAM,0);
 if(fd<0)return fail("Cannot open the local launcher connection.");
 struct timeval timeout={5,0};
 setsockopt(fd,SOL_SOCKET,SO_RCVTIMEO,&timeout,sizeof timeout);
 setsockopt(fd,SOL_SOCKET,SO_SNDTIMEO,&timeout,sizeof timeout);
#ifdef SO_NOSIGPIPE
 int yes=1;setsockopt(fd,SOL_SOCKET,SO_NOSIGPIPE,&yes,sizeof yes);
#endif
 struct sockaddr_in addr={0};
 addr.sin_len=sizeof addr;
 addr.sin_family=AF_INET;addr.sin_port=htons(LAUNCH_PORT);
 addr.sin_addr.s_addr=htonl(INADDR_LOOPBACK);
 struct reply response={0};
 int ok=connect(fd,(struct sockaddr*)&addr,sizeof addr)==0&&transfer(fd,&req,sizeof req,1)
      &&transfer(fd,&response,sizeof response,0);
 close(fd);
 if(!ok)return fail("Launcher service unavailable. Open MCVR and use Test saved launch.");
 if(response.magic!=req.magic||response.version!=1)return fail("Incompatible launcher service.");
 if(response.stage==0||(response.stage==3&&response.first==0x80940010u&&response.second==0x80940010u))return 0;
 if(response.stage==2)return fail("Sign in to a PS5 user first.");
 return fail("Could not open MCVR. Check that PPSA73642 is installed.");
}
