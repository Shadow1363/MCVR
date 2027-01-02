"""Reconstruct pinned project sources in a fresh checkout or verify existing local bases."""
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile

root = Path(__file__).resolve().parent
sources = json.loads((root / 'sources.json').read_text())
verify = sys.argv[1:] == ['--verify']
if sys.argv[1:] and not verify:
    raise SystemExit('Usage: python3 restore.py [--verify]')

if (root / '.git').exists():
    if not verify:
        subprocess.run(['git', '-C', root, 'submodule', 'update', '--init', '--recursive'], check=True)
    pins = subprocess.check_output(['git', '-C', root, 'ls-files', '--stage', 'mods/'], text=True)
    for entry in pins.splitlines():
        mode, sha, _, path = entry.split(maxsplit=3)
        if mode != '160000':
            continue
        actual = subprocess.check_output(['git', '-C', root / path, 'rev-parse', 'HEAD'], text=True).strip()
        if actual != sha:
            raise SystemExit(f'{path} is missing or differs from {sha}. Run git submodule update --init --recursive.')
        print(path, sha, 'verified')

for name, info in sources.items():
    project = root / name
    patch = root / 'patches' / (name + '.patch')
    def git(*args, env=None):
        return subprocess.check_output(['git', '-C', project, *args], env=env, text=True).strip()

    if not verify:
        if project.exists():
            raise SystemExit(f'{name} already exists. Restore in a fresh checkout.')
        project.mkdir()
        git('init', '-q')
        git('remote', 'add', 'origin', info['url'])
        git('fetch', '--depth=1', 'origin', info['base'])
        git('checkout', '--detach', info['base'])
        git('apply', '--index', patch)
        tree = git('write-tree')
    else:
        with tempfile.TemporaryDirectory() as tmp:
            env = dict(os.environ, GIT_INDEX_FILE=str(Path(tmp) / 'index'))
            git('read-tree', info['base'], env=env)
            git('apply', '--cached', patch, env=env)
            tree = git('write-tree', env=env)
    if tree != info['tree']:
        raise SystemExit(f'{name} tree mismatch: {tree}')
    files = {line.split('\t',1)[1]: line.split()[2] for line in git('ls-tree','-r',tree).splitlines()}
    for path in (root / 'src' / name).rglob('*'):
        if path.is_file():
            rel = path.relative_to(root / 'src' / name)
            data = path.read_bytes()
            if hashlib.sha1(f'blob {len(data)}\0'.encode()+data).hexdigest() != files[str(rel)]:
                raise SystemExit(f'Inconsistent source file {path}')
    print(name, tree, 'verified')
