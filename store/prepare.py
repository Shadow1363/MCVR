"""Check the local candidate and create a listing without contacting the store."""
import hashlib,json,zipfile
from pathlib import Path
root=Path(__file__).resolve().parents[1]
source='Shadow1363/MCVR'
tag='v1.23'
meta=json.loads((root/'sce_sys/param.json').read_text())
title=meta['titleId']
folder=root/'PSVR2-test-158'
archive=folder/(title+'.zip')
with archive.open('rb') as f:
    digest=hashlib.file_digest(f,'sha256').hexdigest()
assert [line for line in (folder/'SHA256SUMS').read_text().splitlines() if line.endswith('  '+archive.name)] == [digest+'  '+archive.name]
with zipfile.ZipFile(archive) as package:
    assert all(n.startswith(title+'/') for n in package.namelist())
    assert package.getinfo(title+'/eboot.bin').file_size>0
    for name in ('param.json','icon0.png'):
        assert (root/'sce_sys'/name).read_bytes()==package.read(title+'/sce_sys/'+name)
record=dict(titleid=title,name='MCVR',kind='game',category='pc-ports',
    description='Minecraft Java on PS5 with up to four players in local or online split screen, PS VR2 with Sense, VR + TV co-op and optional playit.gg hosting. Requires Java Edition.',
    license='GPL-3.0-or-later',author='Shadow1363',version=tag,
    source_repo='https://github.com/'+source,
    artifact_url=f'https://github.com/{source}/releases/download/{tag}/{archive.name}',
    sha256=digest,icon_url=f'https://raw.githubusercontent.com/{source}/{tag}/sce_sys/icon0.png')
(root/'store/apps').mkdir(exist_ok=True)
(root/'store/apps'/(title+'.json')).write_text(json.dumps(record,indent=2)+'\n')
print('Prepared',title,meta['contentVersion'],digest)
