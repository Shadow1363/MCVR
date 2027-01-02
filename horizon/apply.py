"""Apply MCVR's PS5 front-end integration to Prospero Horizon alpha.4."""
from pathlib import Path
import subprocess,sys
root=Path(sys.argv[1]).resolve()
if subprocess.check_output(['git','-C',root,'rev-parse','HEAD'],text=True).strip()!='864e5e9377458c10844354a6ec5fdb4dd8d0f416':
 raise SystemExit('Expected Prospero Horizon v0.1.0-alpha.4')
def patch(file,before,after):
 text=file.read_text()
 if after in text:return
 if text.count(before)!=1:raise ValueError(file)
 file.write_text(text.replace(before,after))
client=root/'crates/horizon-client/src'
folder=client/'console_launcher'
(folder/'mcvr.rs').write_bytes(Path(__file__).with_name('mcvr.rs').read_bytes())
patch(folder/'mod.rs','mod microsoft;', 'mod mcvr;\nmod microsoft;')
patch(client/'game/runtime/launcher_ps5.rs','    let mut start = Start {','''    let mut launcher = Launcher::new(home.to_path_buf(), Some(source.clone()))?.without_game(missing);
    if let Some(profile) = launcher.mcvr_open() {
        return Ok((profile, launcher.goal().cloned()));
    }
    let mut start = Start {''')
patch(client/'game/runtime/launcher_ps5.rs','        launcher: Launcher::new(home.to_path_buf(), Some(source))?.without_game(missing),','        launcher,')
# Use the MCVR-owned session. Independent builds can provide their own registered ID.
patch(root/'tools/ps5/cargo.py','CLIENT_ID = "43fe1ec3-a185-4190-83ec-f9017698f8b7"','CLIENT_ID = ""')
patch(root/'tools/ps5/title/start.c','    sceSystemServiceLoadExec("exit", NULL);','''    if (status == 0) {
        const char *args[] = {"--prospero-library", NULL};
        int rc = sceSystemServiceLoadExec("/app0/eboot.bin", args);
        if (rc >= 0) for (;;) sceKernelUsleep(100000);
        notify("MCVR could not restart. Open MCVR from Home.");
    }
    sceSystemServiceLoadExec("exit", NULL);''')
patch(client/'game/runtime/launcher_ps5.rs','(None, None) => Err("it was closed".into()),','(None, None) => std::process::exit(0),')
patch(folder/'mod.rs','            Page::Home => {}','            Page::Home => std::process::exit(0),')
patch(root/'tools/ps5/title/start.c','    open_log();',r'''    open_log();
    int request = open("/download0/mcvr-horizon.request", O_RDONLY);
    if (request >= 0) {
        char action[17] = {0};
        ssize_t length = read(request, action, sizeof action - 1);
        close(request);
        if (length > 0) {
            action[strcspn(action, "\n")] = 0;
            if (!strcmp(action, "mods") || !strcmp(action, "shaders") || !strcmp(action, "packs"))
                notify("MCVR is refreshing the Horizon catalog. The instance menu will reopen.");
            else if (!strcmp(action, "sync"))
                notify("MCVR is syncing your Horizon profile. The instance menu will reopen.");
        }
    }''')
