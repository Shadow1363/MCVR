"""Select the backend once at Play, after launcher timer calls."""
from pathlib import Path
p=Path('build-display/quest/dispatch/psvr2_dispatch.c')
s=p.read_text()
p.write_text(s[:s.index('static int psvr2_remote_mode')] + '''
#include <stdatomic.h>
static atomic_int wireless;
static int psvr2_remote_mode(void) { return atomic_load(&wireless); }
extern int mcvr_start_wireless(void);
int mcvr_select_quest(void) {
    if (atomic_load(&wireless)) return 0;
    int rc = mcvr_start_wireless();
    if (!rc) atomic_store(&wireless, 1);
    return rc;
}
''' + s[s.index('int psvr2_is_remote'):])
