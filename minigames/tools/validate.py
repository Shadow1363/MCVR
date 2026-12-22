"""Validate inputs without downloading maps or running contributed code."""
import hashlib, json, re, sys, zipfile
from pathlib import Path
from urllib.parse import urlsplit
ROOT = Path(__file__).resolve().parents[1]

def check(ok, message):
    if not ok:
        raise ValueError(message)

def valid(value):
    return isinstance(value,str) and re.fullmatch('[a-z][a-z0-9_]{0,31}',value)

def label(value,limit):
    return isinstance(value,str) and 0<len(value)<=limit and value.isprintable()

def load(path):
    return json.loads(path.read_text(encoding='utf8'))

def world(w):
    check(valid(w['id']) and label(w['title'],40),'Invalid map identifier or title')
    if 'map' in w:
        pin=w['map']
        u=urlsplit(pin['url'])
        check(pin['url']=='bundled:'+w['id'] or (u.scheme=='https' and u.netloc=='cdn.modrinth.com' and not u.fragment),'Expected a bundled map or Modrinth CDN URL')
        length={'SHA-256':64,'SHA-512':128}[pin['algorithm']]
        check(re.fullmatch('[0-9a-f]{%d}'%length,pin['hash']) and type(pin['size']) is int and 0<pin['size']<=512*1024*1024,'Missing map digest or size')
    else:
        check(w['id']=='generated' and not w['points'],'Only generated terrain may omit a map')
    ids=set()
    for p in w['points']:
        check(set(p)=={'kind','id','dimension','x','y','z'} and valid(p['id']) and p['id'] not in ids and valid(p['kind']),'Invalid point')
        ids.add(p['id'])
        check(p['dimension'] in ('overworld','the_nether','the_end'),'Invalid dimension')
        check(all(type(p[k]) is int and abs(p[k])<30000000 for k in 'xyz') and -64<=p['y']<=319,'Invalid coordinates')
    check(len(json.dumps(w['points']))<16000,'Point list too large')

def validate():
    games=load(ROOT/'catalog.json')
    check(games and len(games)==len(set(games)) and set(games)=={f.parent.name for f in ROOT.glob('*/game.json')},'Add each game to catalog.json exactly once')
    found=set()
    for game in games:
        check(valid(game),'Invalid game folder')
        folder=ROOT/game
        check(not folder.is_symlink(),'No linked games')
        for f in folder.rglob('*'):
            check(not f.is_symlink(),'No links')
            if f.is_dir():continue
            rel=f.relative_to(folder)
            check(str(rel) in {'game.json','pack.mcmeta','pack.png','LICENSE','README.md'} or
                  (len(rel.parts)==2 and rel.parts[0]=='previews' and f.suffix=='.png' and valid(f.stem) and f.stat().st_size<2*1024*1024) or
                  (rel.parts[0]=='data' and f.suffix in {'.json','.mcfunction','.nbt'}),f'Unexpected file {rel}')
            if f.suffix in {'.json','.mcmeta'}:load(f)
        for name in ['LICENSE','README.md','pack.mcmeta','data/minecraft/tags/function/load.json','data/minecraft/tags/function/tick.json']:
            check((folder/name).is_file(),f'{game} missing {name}')
        d=load(folder/'game.json')
        check(d['schema']==1 and d['id']==game and d['version']=='26.3' and label(d['title'],40) and label(d['hint'],145),'Invalid metadata')
        check(d['detect'] not in found and re.fullmatch('[a-z0-9_]+:[a-z0-9_/]+',d['detect']),'Invalid or duplicate start function')
        found.add(d['detect'])
        ns,fn=d['detect'].split(':')
        check((folder/'data'/ns/'function'/(fn+'.mcfunction')).is_file() and type(d['trigger']) is int and 0<d['trigger']<2147483647,'Invalid start trigger')
        opts=d['settings']
        check(len(opts)<=8 and len({(s['objective'],s['key']) for s in opts})==len(opts),'Duplicate or excessive settings')
        for s in opts:
            check(valid(s['key']) and s['key'] not in {'period','defaults','setup'} and s['objective'] in ('global','internal') and label(s['label'],32),'Invalid scoreboard setting')
            check(0<len(s['values'])==len(s['labels']) and all(type(n) is int and abs(n)<2147483647 for n in s['values']) and all(label(n,20) for n in s['labels']),'Invalid options')
        check(d['presets'],'Provide a default preset')
        for name,values in d['presets'].items():
            check(label(name,30) and len(values)==len(opts) and all(type(v) is int and v in s['values'] for s,v in zip(opts,values)),'Invalid preset '+name)
        check(d['worlds'] and len({w['id'] for w in d['worlds']})==len(d['worlds']),'Missing or duplicate world')
        for w in d['worlds']:world(w)
        print('OK',game,len(opts),'settings,',len(d['worlds']),'worlds')
    return games

def build(out):
    games=validate()
    out.mkdir(exist_ok=True,parents=True)
    (out/'minigames.json').write_text(json.dumps([load(ROOT/game/'game.json') for game in games]))
    for game in games:
        path=out/(game+'.zip')
        with zipfile.ZipFile(path,'w') as archive:
            for f in sorted((ROOT/game).rglob('*')):
                if f.is_file() and f.relative_to(ROOT/game).parts[0]!='previews':archive.writestr(zipfile.ZipInfo(f.relative_to(ROOT/game).as_posix()),f.read_bytes(),compress_type=zipfile.ZIP_DEFLATED)
        print(hashlib.sha256(path.read_bytes()).hexdigest(),path.name)
if __name__=='__main__':
    if len(sys.argv)>1:build(Path(sys.argv[1]))
    else:validate()
