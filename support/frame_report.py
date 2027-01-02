"""Summarize complete Test 19–32 and 34–36 and 38–52 and 54–160 PS VR2 timing windows without mixing modes."""
from collections import defaultdict
import re
import sys
from statistics import median

FIELDS = 'batch p50.us p95.us overBudget record.us queueSubmit.us idle.us hmd.us mirror.us mirrors'.split()
HEAP = 'heap.used.mib heap.committed.mib heap.max.mib'.split()
GPU = 'gpu.stereo.p50.us gpu.stereo.p95.us gpu.copy.mean.us'.split()
NEW = FIELDS + HEAP + ['target.hz','gpu.samples'] + GPU
TV = ('tvReduced acquire.us present.us limit.us poll.us vrPass.us '
      'tvSkipped presents limitCalls lastLimit interval.us acquires').split()
LINE = re.compile(r'^PSVR2 T(19|20|21|22|23|24|25|26|27|28|29|30|31|32|34|35|36|38|39|40|41|42|43|44|45|46|47|48|49|50|51|52|54|55|56|57|58|59|60|61|62|63|64|65|66|67|68|69|70|71|72|73|74|75|76|77|78|79|80|81|82|83|84|85|86|87|88|89|90|91|92|93|94|95|96|97|98|99|100|102|104|105|106|107|108|109|110|111|112|113|114|115|116|117|118|119|120|121|122|123|124|125|126|127|128|129|130|131|132|133|134|135|136|137|138|139|140|141|142|143|144|145|146|147|148|149|150|151|152|153|154|155|156|157|158|159|160) S00 ([\w.]+) (\d+) ')


def windows(lines):
    row = {}
    eye = 0
    build = None
    for line in lines:
        match = LINE.match(line)
        if not match:
            continue
        version, event, value = match.groups()
        if build != version or event == 'init.begin':
            row = {}
            eye = 0
            build = version
        if event == 'output.eye':
            eye = int(value)
        if not event.startswith('frame.'):
            continue
        key = event[6:]
        if key == 'over16ms67':
            key = 'overBudget'
        fields = NEW + TV if build in ('23','24','25','26','27','28','29','30','31','32','34','35','36','38','39','40','41','42','43','44','45','46','47','48','49','50','51','52','54','55','56','57','58','59','60','61','62','63','64','65','66','67','68','69','70','71','72','73','74','75','76','77','78','79','80','81','82','83','84','85','86','87','88','89','90','91','92','93','94','95','96','97','98','99','100','102','104','105','106','107','108','109','110','111','112','113','114','115','116','117','118','119','120','121','122','123','124','125','126','127','128','129','130','131','132','133','134','135','136','137','138','139','140','141','142','143','144','145','146','147','148','149','150','151','152','153','154','155','156','157','158','159','160') else NEW if build == '22' else FIELDS
        if key not in fields:
            continue
        if key != fields[len(row)]:
            row = {}
        if key == fields[len(row)]:
            row[key] = int(value)
        if len(row) == len(fields):
            row.setdefault('target.hz',60)
            if row['batch'] in (0,1) and row['overBudget'] <= 300 and row['target.hz'] in ((60,90,120) if build in ('24','25','26','27','28','29','30','31','32','34','35','36','38','39','40','41','42','43','44','45','46','47','48','49','50','51','52','54','55','56','57','58','59','60','61','62','63','64','65','66','67','68','69','70','71','72','73','74','75','76','77','78','79','80','81','82','83','84','85','86','87','88','89','90','91','92','93','94','95','96','97','98','99','100','102','104','105','106','107','108','109','110','111','112','113','114','115','116','117','118','119','120','121','122','123','124','125','126','127','128','129','130','131','132','133','134','135','136','137','138','139','140','141','142','143','144','145','146','147','148','149','150','151','152','153','154','155','156','157','158','159','160') else (60,90)):
                yield dict(row, build=build, eye=eye)
            row = {}


def summarize(rows):
    groups = defaultdict(list)
    for r in rows:
        groups[r['build'],r['eye'],r['target.hz'],r['batch'],r.get('heap.max.mib'),bool(r.get('gpu.samples')),r.get('tvReduced')].append(r)
    for (build, eye, hz, mode, heap, gpu, reduced), samples in groups.items():
        def ms(key):
            values = [r[key] for r in samples if key != 'mirror.us' or r['mirrors']]
            return f'{median(values)/1000:.3f}' if values else 'n/a'
        late = sum(r['overBudget'] for r in samples)
        print(f'T{build} | {"2000 × 2040" if eye == 2000 else eye or "?"} px | {hz} FPS target | batch {"on" if mode else "off"} |',
              f'{late}/{300*len(samples)} over {1000/hz:.2f} ms')
        print('Median of window values (ms)', '  '.join(
            k[:-3]+'='+ms(k) for k in FIELDS if k.endswith('.us')))
        if heap:
            print(f'Heap {heap} MiB, peak sampled use', max(r['heap.used.mib'] for r in samples),'MiB')
        if gpu:
            print('GPU timeline (ms)', '  '.join(k[:-3]+'='+ms(k) for k in GPU),
                  'samples', sum(r['gpu.samples'] for r in samples))
        elif build in ('22','23','24','25','26','27','28','29','30','31','32','34','35','36','38','39','40','41','42','43','44','45','46','47','48','49','50','51','52','54','55','56','57','58','59','60','61','62','63','64','65','66','67','68','69','70','71','72','73','74','75','76','77','78','79','80','81','82','83','84','85','86','87','88','89','90','91','92','93','94','95','96','97','98','99','100','102','104','105','106','107','108','109','110','111','112','113','114','115','116','117','118','119','120','121','122','123','124','125','126','127','128','129','130','131','132','133','134','135','136','137','138','139','140','141','142','143','144','145','146','147','148','149','150','151','152','153','154','155','156','157','158','159','160'):
            print('GPU timing off or unavailable')
        if reduced is not None:
            intervals = 300 * len(samples)
            elapsed = sum(r['interval.us'] for r in samples)*300
            fps = intervals*1e6/elapsed if elapsed else 0
            print('TV', 'reduced' if reduced else 'full', f'| {fps:.1f} submissions/s |',
                  ' '.join(k+'='+str(sum(r[k] for r in samples)) for k in ('acquires','presents','tvSkipped','limitCalls')))
            print('Timing per submitted frame (ms)', ' '.join(k[:-3]+'='+ms(k) for k in TV if k.endswith('.us')))
            limits = sorted({r['lastLimit'] for r in samples if r['limitCalls']})
            if limits:
                print('Last limiter arguments in sampled windows:', limits)


if __name__ == '__main__':
    with open(sys.argv[1], errors='replace') as log:
        lines = log.readlines()
    rows = list(windows(lines))
    if not rows:
        sys.exit('No complete Test 19–32 and 34–36 and 38–52 and 54–160 windows in this log.')
    summarize(rows)
    for key in HEAP:
        values = [int(m[1]) for line in lines if (m := re.match(
            rf'^PSVR2 T(?:20|21) S00 frame\.{re.escape(key)} (\d+) ',line))]
        if values:
            print(f'Legacy {key}: {min(values)} to {max(values)} across {len(values)} samples')
