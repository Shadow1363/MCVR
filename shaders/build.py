"""Create standalone shader ZIPs without any third-party mod files."""
from pathlib import Path
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

src = Path(__file__).resolve().parent
out = src.parent / 'build-display' / 'shaders'
out.mkdir(exist_ok=True, parents=True)
for name in ('Clear', 'Daylight'):
    path = out / f'MCVR-{name}.zip'
    with ZipFile(path, 'w') as pack:
        for stage, source in [('vsh', 'final.vsh'), ('fsh', name + '.fsh')]:
            pack.writestr(ZipInfo('shaders/final.' + stage), (src / source).read_bytes(), ZIP_DEFLATED)
    print(path.name)
