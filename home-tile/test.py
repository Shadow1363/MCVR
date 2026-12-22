"""Run the MCVR client against a loopback-only fake service, never the console launcher."""
import socket, struct, subprocess, tempfile, os, uuid
from pathlib import Path
with tempfile.TemporaryDirectory() as folder, socket.socket() as server:
    server.bind(('127.0.0.1',0))
    server.listen()
    server.settimeout(3)
    app=Path(folder)/'client'
    data=Path(folder)/'instance'
    subprocess.run(['cc','-Wall','-Werror','-DTILE_TEST','-DHANDOFF_DIR="'+folder+'"','-DINSTANCE_FILE="'+str(data)+'"','-DLAUNCH_PORT='+str(server.getsockname()[1]),'home-tile/main.c','-o',app],check=True)
    for invalid in ('','../other', 'f'*36, str(uuid.uuid4())+'extra'):
        data.write_text(invalid)
        assert subprocess.run([app],capture_output=True,timeout=3).returncode==1
    key=str(uuid.uuid4())
    data.write_text(key)
    for stage,code,expected in [(0,0,0),(3,0x80940010,0),(3,1,1),(2,0,1)]:
        with subprocess.Popen([app],stderr=subprocess.PIPE) as client,server.accept()[0] as peer:
            peer.settimeout(3)
            raw=peer.recv(0x1020,socket.MSG_WAITALL)
            magic,version,target,count,n,args=struct.unpack('<II16sII4096s',raw)
            assert magic==0x4c574650 and version==1 and target.rstrip(b'\0')==b'PPSA73642' and count==2
            assert args[:n]==b'--mcvr-instance\0'+key.encode()+b'\0' and not any(args[n:])
            reply=struct.pack('<IIIIII',magic,version,stage,code,code,1)
            peer.sendall(reply[:7])
            peer.sendall(reply[7:])
            assert client.wait(timeout=3)==expected
            assert b'direct ' not in client.stderr.read()
    marker=Path(folder)/('.mcvr-next-'+key)
    assert marker.read_bytes()==b'MCVR'
    marker.unlink()
    with subprocess.Popen([app],stderr=subprocess.PIPE) as client,server.accept()[0] as peer:
        peer.recv(0x1020,socket.MSG_WAITALL)
        peer.close()
        assert client.wait(timeout=3)==1
        log=client.stderr.read()
        assert b'receive' in log and b'direct ' not in log
    server.close()
    log=subprocess.run([app],capture_output=True,timeout=3)
    assert log.returncode==1 and b'connect' in log.stderr and key.encode() in log.stderr
    assert marker.read_bytes()==b'MCVR'
    marker.unlink()
    ok=subprocess.run([app],capture_output=True,timeout=3,env=dict(os.environ,ACCEPT='1'))
    assert ok.returncode==0 and key.encode() in ok.stderr and not marker.exists()
    marker.symlink_to(data)
    assert b'Save error' in subprocess.run([app],capture_output=True,timeout=3).stderr
    assert data.read_text()==key and marker.is_symlink()
print('PASS loopback, queued launch, refusal, sign-in, invalid IDs, lost reply, direct mock and pending handoff')
