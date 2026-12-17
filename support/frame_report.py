"""Summarize complete Test 19 windows from one local PS VR2 log."""
import re
import sys
from statistics import median

FIELDS = 'batch p50.us p95.us over16ms67 record.us queueSubmit.us idle.us hmd.us mirror.us mirrors'.split()


def windows(lines):
    row = {}
    for line in lines:
        match = re.match(r'^PSVR2 T19 S00 frame\.([\w.]+) (\d+) ', line)
        if not match or match[1] not in FIELDS:
            continue
        key = match[1]
        if key == 'batch' or key != FIELDS[len(row)]:
            row = {}
        if key == FIELDS[len(row)]:
            row[key] = int(match[2])
        if len(row) == len(FIELDS):
            if row['batch'] in (0, 1) and row['over16ms67'] <= 300:
                yield row
            row = {}


def summarize(rows):
    for mode in (0, 1):
        samples = [row for row in rows if row['batch'] == mode]
        if not samples:
            continue
        def ms(key):
            values = [r[key] for r in samples if key != 'mirror.us' or r['mirrors']]
            return f'{median(values)/1000:.3f}' if values else 'n/a'
        late = sum(r['over16ms67'] for r in samples)
        print('ON' if mode else 'OFF', len(samples), f'windows, {late}/{300*len(samples)} over budget')
        print('Median of window values (ms)', '  '.join(
            k[:-3]+'='+ms(k) for k in FIELDS if k.endswith('.us')))


if __name__ == '__main__':
    with open(sys.argv[1], errors='replace') as log:
        rows = list(windows(log))
    if not rows:
        sys.exit('No complete Test 19 windows in this log.')
    summarize(rows)
