/* SPDX-License-Identifier: GPL-3.0-or-later */
#include <assert.h>
#include <stdio.h>
#include <unistd.h>
#include <errno.h>
#include <string.h>
int denied(const char *path, int mode) { (void)path; (void)mode; errno=EPERM; return -1; }
int mcvr_nio_access(const char*,int);
int main(int argc, char **argv) {
    assert(argc==3);
    const char *file=argv[1];
    assert(mcvr_nio_access(file,W_OK)==-1 && access(file,F_OK)!=0);
    FILE *f=fopen(file,"w"); assert(f);
    fputs("test",f); assert(fclose(f)==0);
    assert(mcvr_nio_access(file,F_OK)==0);
    int writable=mcvr_nio_access(file,W_OK)==0;
    printf("Fabric temporary JAR writable = %d\n",writable);
    f=fopen(file,"r"); assert(f);
    char data[5]={0}; assert(fread(data,1,4,f)==4 && !strcmp(data,"test")); fclose(f);
    assert(mcvr_nio_access(file,X_OK)==-1);
    assert(mcvr_nio_access(argv[2],W_OK)==-1);
    assert(unlink(file)==0);
    assert(symlink(argv[2],file)==0);
    assert(mcvr_nio_access(file,W_OK)==-1);
    assert(unlink(file)==0);
    return writable?0:1;
}
