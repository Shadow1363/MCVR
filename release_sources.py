"""Export the MCVR source release from pinned Git trees without desktop binaries."""
import json
import subprocess
import sys
import tarfile
from pathlib import Path

def excluded(name):
    name = name.lower()
    return name.endswith(('.dll', '.exe')) or any(
        part in name for part in ('/natives/katvr/', '/natives/infinadeck/'))

def export(tag, target):
    prefix = 'MCVR-' + tag + '/'
    manifest = json.loads(subprocess.check_output(['git', 'show', tag + ':sources.json']))
    trees = {'.': tag, **{project: data['tree'] for project, data in manifest.items()}}
    # Export the tag's exact submodule revisions, regardless of each working branch.
    for entry in subprocess.check_output(['git', 'ls-tree', '-r', tag], text=True).splitlines():
        mode, kind, sha, path = entry.split(maxsplit=3)
        if kind == 'commit' and path.startswith('mods/'):
            trees[path] = sha
    with tarfile.open(target, 'x:gz', compresslevel=3) as output:
        for repo, tree in trees.items():
            root = prefix if repo == '.' else prefix + repo + '/'
            cmd = ['git', '-C', repo, 'archive', '--prefix=' + root, tree]
            with subprocess.Popen(cmd, stdout=subprocess.PIPE) as proc:
                with tarfile.open(fileobj=proc.stdout, mode='r|') as source:
                    for item in source:
                        if not excluded(item.name):
                            output.addfile(item, source.extractfile(item) if item.isfile() else None)
                if proc.wait():
                    raise RuntimeError('Git export failed for ' + repo)
    with tarfile.open(target) as archive:
        for name in archive.getnames():
            if excluded(name):
                raise ValueError(name)
        for name in archive.getnames():
            if name.startswith(prefix + 'src/') and archive.getmember(name).isfile():
                full = prefix + name[len(prefix + 'src/'):]
                if archive.extractfile(name).read() != archive.extractfile(full).read():
                    raise ValueError('Source mismatch in ' + full)
    print('Verified', target)

if __name__ == '__main__':
    export(sys.argv[1], Path(sys.argv[2]))
