// SPDX-License-Identifier: GPL-3.0-or-later
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include "xr_log.h"

// Store only fixed event names, return codes and sizes, never arbitrary XR logs,
// addresses, raw controller samples or poses. Init worker is joined before JNI returns.
static int stage, last_rc, allocation_rc;
static uint32_t firmware;
static int resolve_stage, resolve_rc;
typedef struct { uint64_t size; char text[0x1c]; uint32_t version; } pc_sw_version;
extern int sceKernelGetSystemSwVersion(pc_sw_version *);

static void append_log(const char *line) {
    char path[256];
    fputs(line,stderr);
    const char *root=getenv("PROSPERO_DIAGNOSTIC_ROOT");
    if (!root || !*root) return;
    int n=snprintf(path,sizeof path,"%s/psvr2.log",root);
    if (n<0 || (size_t)n>=sizeof path) return;
    struct stat info;
    const char *mode=stat(path,&info)==0 && info.st_size>65536 ? "w" : "a";
    FILE *file=fopen(path,mode);
    if (file) { fputs(line,file); fclose(file); }
}
static void record(const char *name, int step, int value) {
    char line[160];
    snprintf(line,sizeof line,"PSVR2 T154 S%02d %s %d (0x%08X)\n",step,name,value,(unsigned)value);
    append_log(line);
}
// Write each 300-frame summary together to avoid repeated file opens.
void pc_vr_timings(const float *values) {
    static const char *keys[] = {"batch","p50.us","p95.us","overBudget",
        "record.us","queueSubmit.us","idle.us","hmd.us","mirror.us","mirrors",
        "heap.used.mib","heap.committed.mib","heap.max.mib","target.hz",
        "gpu.samples","gpu.stereo.p50.us","gpu.stereo.p95.us","gpu.copy.mean.us",
        "tvReduced","acquire.us","present.us","limit.us","poll.us","vrPass.us",
        "tvSkipped","presents","limitCalls","lastLimit","interval.us","acquires"};
    char lines[3072];
    size_t used = 0;
    for (unsigned i = 0; i < sizeof(keys)/sizeof(keys[0]); i++) {
        unsigned value = (unsigned)values[i];
        int n = snprintf(lines+used,sizeof(lines)-used,
            "PSVR2 T154 S00 frame.%s %u (0x%08X)\n",keys[i],value,value);
        if (n < 0 || (size_t)n >= sizeof(lines)-used) return;
        used += (size_t)n;
    }
    append_log(lines);
}
void pc_vr_note(const char *name,int value) {
    if (!strcmp(name,"direct.memory.error")) allocation_rc=value;
    record(name,0,value);
}
void pc_vr_begin(void) {
    stage=last_rc=allocation_rc=0;
    pc_sw_version v={0};
    v.size=sizeof v;
    int rc=sceKernelGetSystemSwVersion(&v);
    firmware=rc==0 ? v.version>>16 : 0;
    record("init.begin",0,rc);
    record("firmware",0,(int)v.version);
}
void pc_vr_step(int step,const char *name,int value) {
    stage=step;
    if ((step==10 || step==13 || step==14) && value && allocation_rc) value=allocation_rc;
    last_rc=value;
    record(name,step,value);
}
void pc_vr_result(int result,float *data) {
    record("init.result",stage,result);
    // A failed worker creation never ran the resolver. Keep the original
    // failure visible until a new attempt actually runs or succeeds.
    if (result == -3 && (stage == 3 || stage == 5) && last_rc) {
        resolve_stage = stage;
        resolve_rc = last_rc;
    } else if (stage != 18 || result != -3) {
        resolve_stage = resolve_rc = 0;
    }
    if (result==-3 || result==-5) {
        if (stage == 18 && resolve_stage) {
            stage = resolve_stage;
            last_rc = resolve_rc;
            record("init.previous.resolve", stage, last_rc);
        }
        data[0]=(float)stage;
        data[1]=(float)((uint32_t)last_rc>>16);
        data[2]=(float)((uint32_t)last_rc&65535);
        data[3]=(float)firmware;
    }
}
void ps5xr_log(const char *format, ...) {
    // Upstream trace includes sensitive state. Use explicit events above.
    (void)format;
}
