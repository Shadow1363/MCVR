// SPDX-License-Identifier: GPL-3.0-or-later
// MCVR-only client of the public PS5 Forwarder launch protocol, v1.
// https://github.com/heydemoura/ps5-forwarder-format/blob/main/SPEC.md
#include <stdint.h>
#include <errno.h>
#include <stdlib.h>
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
#define HANDOFF_DIR "/data/homebrew"
extern int sceKernelUsleep(unsigned);
extern int sceUserServiceInitialize(void *);
extern int sceUserServiceGetForegroundUser(int32_t *);
struct launch_param { uint32_t size; int32_t user; uint8_t reserved[24]; };
extern int sceSystemServiceLaunchApp(const char *,char *const [],struct launch_param *);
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
  if(n<0&&errno==EINTR)continue;
  if(n<=0){if(!n)errno=0;return 0;}
  p+=n;size-=(size_t)n;
 }
 return 1;
}
// Only ask for confirmation. The saved account choices remain in MCVR.
static int pending(const char *id,const char *reason){
 char path[256],message[320];
 snprintf(path,sizeof path,HANDOFF_DIR "/.mcvr-next-%s",id);
 int fd=open(path,O_CREAT|O_EXCL|O_WRONLY|O_NOFOLLOW,0600);
 if(fd<0&&errno==EEXIST){
  char old[5];
  fd=open(path,O_RDONLY|O_NOFOLLOW|O_NONBLOCK);
  if(fd>=0){
   int own=read(fd,old,sizeof old)==4&&!memcmp(old,"MCVR",4);
   close(fd);
   if(own&&unlink(path)==0)fd=open(path,O_CREAT|O_EXCL|O_WRONLY|O_NOFOLLOW,0600);
   else {fd=-1;errno=EEXIST;}
  }
 }
 int error=fd<0?errno:0;
 if(fd>=0){
  if(write(fd,"MCVR",4)!=4)error=errno?errno:EIO;
  if(close(fd)<0)error=errno;
  if(error)unlink(path);
 }
 if(error)snprintf(message,sizeof message,"%s. Save error %d. Open MCVR > Triangle > Test saved launch.",reason,error);
 else snprintf(message,sizeof message,"%s. Open MCVR within 2 minutes and press X.",reason);
 return fail(message);
}
static int direct(char *id,const char *stage,int error){
 char reason[160];
#ifdef TILE_TEST
 int result=getenv("ACCEPT")?0:-1;
 fprintf(stderr,"direct %s\n",id);
#else
 struct launch_param param={.size=sizeof param};
 sceUserServiceInitialize(NULL);
 int user=sceUserServiceGetForegroundUser(&param.user);
 if(user<0){
  snprintf(reason,sizeof reason,"PS5 user error 0x%08x",(unsigned)user);
  return pending(id,reason);
 }
 char *args[]={"--mcvr-instance",id,NULL};
 notice("Test 83. Trying PS5 launch.");
 int result=sceSystemServiceLaunchApp("PPSA73642",args,&param);
#endif
 if(result>=0)return 0;
 snprintf(reason,sizeof reason,"%s %d, PS5 0x%08x",stage,error,(unsigned)result);
 return pending(id,reason);
}
static int run_tile(void){
 notice("Tile started (83). Contacting the local launcher.");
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
 if(fd<0)return direct(id,"socket",errno);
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
 if(connect(fd,(struct sockaddr*)&addr,sizeof addr)<0){
  int error=errno;close(fd);
  return direct(id,"connect",error);
 }
 // Once connected, never issue a second launch on a lost reply.
 int sent=transfer(fd,&req,sizeof req,1);
 int received=sent&&transfer(fd,&response,sizeof response,0);
 int error=errno;
 close(fd);
 char reason[128];
 if(!received){
  snprintf(reason,sizeof reason,"Launcher %s %d",sent?"receive":"send",error);
  return pending(id,reason);
 }
 if(response.magic!=req.magic||response.version!=1)return pending(id,"Incompatible launcher service");
 if(response.stage==0||(response.stage==3&&response.first==0x80940010u&&response.second==0x80940010u))return 0;
 if(response.stage==2)return fail("Sign in to a PS5 user first. Close this tile from PS Home.");
 snprintf(reason,sizeof reason,"Launcher stage %u, 0x%08x / 0x%08x",response.stage,response.first,response.second);
 return pending(id,reason);
}
int main(void){
#ifdef TILE_TEST
 return run_tile();
#else
 // Test 82 crashed in CRT exit after returning from main. Let PS Home
 // close this process when the user or the launcher switches titles.
 if(!run_tile())notice("Launch requested. If MCVR stays closed, use Test saved launch.");
 for(;;)sceKernelUsleep(1000000);
#endif
}
