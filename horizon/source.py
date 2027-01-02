"""Export only the pinned project's Git sources plus the MCVR changes."""
from pathlib import Path
import subprocess
import tarfile
import sys

root = Path(sys.argv[1]).resolve()
out = Path(sys.argv[2])
here = Path(__file__).resolve().parent
subprocess.run([sys.executable, here / 'apply.py', root], check=True)
changes = ['crates/horizon-client/src/console_launcher/mcvr.rs',
           'crates/horizon-client/src/console_launcher/mod.rs',
           'crates/horizon-client/src/game/runtime/launcher_ps5.rs',
           'tools/ps5/title/start.c','tools/ps5/cargo.py']
with subprocess.Popen(['git','-C',root,'archive','HEAD'],stdout=subprocess.PIPE) as process:
    with tarfile.open(fileobj=process.stdout,mode='r|') as src, tarfile.open(out,'w:gz') as target:
        for member in src:
            if member.name in changes:
                continue
            data = src.extractfile(member) if member.isfile() else None
            member.name = 'prospero-horizon/' + member.name
            target.addfile(member, data)
        for name in changes:
            target.add(root/name,'prospero-horizon/'+name)
        for name in ('apply.py','mcvr.rs','README.md','source.py','low-memory.sh'):
            target.add(here/name,'horizon/'+name)
    if process.wait():
        raise SystemExit('git archive failed')
