//! MCVR owns the UI. Resolve all selections against Horizon's current profile,
//! real save list and verified catalog. Requests never contain tokens or paths.
use super::{Goal, Kind, Launcher, Profile, looks, profiles, shelf};
use serde_json::{Value, json};
use std::{collections::BTreeMap, fs, io, path::Path};

const REQUEST: &str = "/download0/mcvr-horizon.request";
const RESULT: &str = "/download0/mcvr-horizon.result";
const KINDS: [(&str, Kind); 3] = [
    ("mods", Kind::Mods),
    ("shaders", Kind::Shaders),
    ("packs", Kind::Packs),
];

fn key(name: &str) -> Option<String> {
    if name.is_empty()
        || name.len() > 16
        || !name.bytes().all(|b| b.is_ascii_alphanumeric() || b == b'_')
    {
        return None;
    }
    Some(format!(
        "/download0/mcvr-content-{}",
        name.to_ascii_lowercase()
    ))
}

fn read(file: &str, limit: u64) -> io::Result<String> {
    let meta = fs::symlink_metadata(file)?;
    if !meta.is_file() || meta.len() > limit {
        return Err(io::ErrorKind::InvalidData.into());
    }
    fs::read_to_string(file)
}

fn save(path: &str, bytes: &[u8]) -> io::Result<()> {
    use std::io::Write;
    let temp = format!("{path}.new");
    let _ = fs::remove_file(&temp);
    let mut file = fs::File::create_new(&temp)?;
    file.write_all(bytes)?;
    file.sync_all()?;
    drop(file);
    fs::rename(temp, path)
}

fn back(message: &str) -> ! {
    eprintln!("MCVR: {message}");
    let _ = save(RESULT, message.as_bytes());
    std::process::exit(0)
}

impl Launcher {
    pub fn mcvr_open(&mut self) -> Option<Profile> {
        let data = read(REQUEST, 2048).ok()?;
        fs::remove_file(REQUEST).ok()?;
        let mut fields = data.splitn(3, '\n');
        let action = fields.next()?;
        let name = fields.next()?;
        let choice = fields.next().unwrap_or_default();
        if !matches!(
            action,
            "play" | "world" | "server" | "sync" | "mods" | "shaders" | "packs"
        ) {
            return None;
        }
        let configuring = matches!(action, "sync" | "mods" | "shaders" | "packs");
        if configuring && self.missing.is_some() {
            back("Use Play once to download the game, then refresh this list.");
        }
        let selected = if name.is_empty() {
            let previous = profiles::last(&self.home);
            if configuring && previous.is_none() {
                back("Link an MCVR account or use Play to choose a profile first.");
            }
            previous?
        } else {
            name.to_owned()
        };
        let Some(index) = self
            .profiles
            .iter()
            .position(|p| p.name.eq_ignore_ascii_case(&selected))
        else {
            if configuring || !name.is_empty() {
                back("Select the linked Minecraft profile in MCVR.")
            }
            return None;
        };
        let profile = self.profiles[index].clone();
        self.place = index;
        if !name.is_empty() && self.account(&profile).is_none() {
            back("Refresh your MCVR login and try again.")
        }
        if self.missing.is_some() {
            if self.account(&profile).is_some() {
                self.get_game();
            }
            return None;
        }
        let Some(base) = key(&profile.name) else {
            back("Choose a valid Minecraft profile.")
        };
        if let Err(err) = self.manage(&profile, &base, action) {
            eprintln!("MCVR content: {err}");
            back("Sync failed. Check storage and network, then retry or clear queued changes.");
        }
        let goal = match action {
            "play" => None,
            "world" => match self.worlds(&profile).iter().find(|w| w.folder == choice) {
                Some(w) => Some(Goal::World(w.folder.clone())),
                None => back("World unavailable. Refresh the world list."),
            },
            "server" => match self.servers(&profile).iter().find(|s| s.ip == choice) {
                Some(s) => Some(Goal::Server(s.ip.clone())),
                None => back("Server unavailable. Refresh the server list."),
            },
            _ => back("Horizon profile synced."),
        };
        if self.account(&profile).is_some_and(|a| a.due()) {
            return self.start(profile, goal);
        }
        self.goal = goal;
        Some(self.play(profile))
    }

    fn manage(&self, p: &Profile, base: &str, action: &str) -> io::Result<()> {
        let file = format!("{base}.pending");
        let changes: BTreeMap<String, bool> = match read(&file, 262144) {
            Ok(s) => serde_json::from_str(&s)?,
            Err(e) if e.kind() == io::ErrorKind::NotFound => BTreeMap::new(),
            Err(e) => return Err(e),
        };
        let mut rows = Vec::<Value>::new();
        for (cat, kind) in KINDS {
            let prefix = format!("get/{cat}/");
            let wanted: Vec<_> = changes
                .iter()
                .filter_map(|(key, on)| if *on { key.strip_prefix(&prefix) } else { None })
                .collect();
            if cat == action || !wanted.is_empty() {
                let offers = shelf::offers(&self.home, &p.folder, kind, "", &|_| true)
                    .map_err(io::Error::other)?;
                let mut available = Vec::new();
                for offer in &offers {
                    if wanted.contains(&offer.id.as_str()) {
                        shelf::get(&self.home, p, kind, offer, &|_| true)
                            .map_err(io::Error::other)?;
                    } else if !offer.installed {
                        available.push(json!({"name":offer.name,"id":offer.id}));
                    }
                }
                if wanted.iter().any(|id| !offers.iter().any(|o| o.id == *id)) {
                    return Err(io::ErrorKind::NotFound.into());
                }
                save(
                    &format!("{base}.{cat}.catalog"),
                    &serde_json::to_vec(&available)?,
                )?;
            }
            let mut items = shelf::items(&self.home, p, kind)?;
            for on in [false, true] {
                let mut updated = false;
                for item in &items {
                    if item.on != on && changes.get(&format!("{cat}/{}", item.id)) == Some(&on) {
                        shelf::switch(p, kind, item)?;
                        updated = true;
                    }
                }
                if updated {
                    items = shelf::items(&self.home, p, kind)?;
                }
            }
            for item in items {
                rows.push(json!({"category":cat,"id":item.id,"name":item.name,"on":item.on}));
            }
        }
        for w in self.worlds(p) {
            rows.push(json!({"category":"worlds","name":w.name,"id":w.folder,"on":false}));
        }
        for s in self.servers(p) {
            rows.push(json!({"category":"servers","name":s.name,"id":s.ip,"on":false}));
        }
        let skins = looks::all(&self.home, self.game.as_ref());
        let chosen = skins
            .iter()
            .find(|s| changes.get(&format!("skins/{}", s.name)) == Some(&true));
        if let Some(s) = chosen {
            looks::choose(p, s)?;
        }
        let active = chosen.or_else(|| self.has(p).and_then(|h| h.look.as_ref()));
        for skin in &skins {
            let on = active.is_some_and(|s| s.skin == skin.skin && s.slim == skin.slim);
            rows.push(json!({"category":"skins","id":skin.name,"name":skin.name,"on":on}));
        }
        settings(p, &changes, &mut rows)?;
        save(&format!("{base}.json"), &serde_json::to_vec(&rows)?)?;
        if Path::new(&file).is_file() {
            fs::remove_file(file)?;
        }
        Ok(())
    }
}

fn settings(
    p: &Profile,
    changes: &BTreeMap<String, bool>,
    rows: &mut Vec<Value>,
) -> io::Result<()> {
    let mut pad = super::pad_settings(p);
    // Reading a menu must not consume the game's HDR startup watchdog marker.
    let mut graphics = match fs::read_to_string(p.folder.join(crate::graphics::FILE)) {
        Ok(text) => crate::graphics::Graphics::parse(&text),
        Err(e) if e.kind() == io::ErrorKind::NotFound => crate::graphics::Graphics::default(),
        Err(e) => return Err(e),
    };
    let mut pad_dirty = false;
    let mut video_dirty = false;
    macro_rules! setting{
        ($id:literal,$name:literal,$field:expr,$dirty:ident)=>{
            if let Some(v)=changes.get(concat!("settings/",$id)){$field=*v;$dirty=true;}
            rows.push(json!({"category":"settings","id":$id,"name":$name,"on":$field}));
        };
    }
    setting!(
        "vibration",
        "Controller vibration",
        pad.vibration,
        pad_dirty
    );
    setting!(
        "trigger",
        "Adaptive triggers",
        pad.adaptive_triggers,
        pad_dirty
    );
    setting!("invert", "Invert vertical look", pad.invert_y, pad_dirty);
    setting!("sneak", "Toggle sneak", pad.toggle_sneak, pad_dirty);
    setting!("block", "Block vibration", pad.block_vibration, pad_dirty);
    setting!("flick", "Flick stick", pad.flick_stick, pad_dirty);
    setting!("caves", "Cave culling", graphics.cave_culling, video_dirty);
    setting!(
        "dynamic",
        "Dynamic resolution",
        graphics.dynamic_resolution,
        video_dirty
    );
    // Only the listed presets can be applied. Keep a player's custom value until changed.
    let mut number = |id: &str, name: &str, current: u32, choices: &[u32], dirty: &mut bool| {
        let chosen = choices
            .iter()
            .copied()
            .find(|n| changes.get(&format!("settings/{id}={n}")) == Some(&true));
        let value = chosen.unwrap_or(current);
        rows.push(json!({"category":"settings","id":id,"name":name,"on":false,"value":value,"choices":choices}));
        *dirty |= chosen.is_some();
        value
    };
    graphics.resolution_scale = number(
        "scale",
        "Render scale (%)",
        graphics.resolution_scale,
        &[50, 65, 75, 85, 100, 125, 150],
        &mut video_dirty,
    );
    graphics.target_fps = number(
        "target",
        "Dynamic resolution target (FPS)",
        graphics.target_fps,
        &[30, 40, 60, 90, 120],
        &mut video_dirty,
    );
    let look = (pad.look_sensitivity * 100.).round() as u32;
    let power = (pad.vibration_strength * 100.).round() as u32;
    let sensitivity = number(
        "look",
        "Look sensitivity (%)",
        look,
        &[10, 20, 30, 40, 50, 60, 70, 80, 90, 100],
        &mut pad_dirty,
    );
    let strength = number(
        "power",
        "Rumble strength (%)",
        power,
        &[0, 25, 50, 75, 100],
        &mut pad_dirty,
    );
    if sensitivity != look {
        pad.look_sensitivity = sensitivity as f32 / 100.;
    }
    if strength != power {
        pad.vibration_strength = strength as f32 / 100.;
    }
    if pad_dirty {
        save_text(&p.folder.join(crate::gamepad::FILE), &pad.serialize())?;
    }
    if video_dirty {
        save_text(&p.folder.join(crate::graphics::FILE), &graphics.serialize())?;
    }
    Ok(())
}
fn save_text(file: &Path, text: &str) -> io::Result<()> {
    save(
        file.to_str().ok_or(io::ErrorKind::InvalidData)?,
        text.as_bytes(),
    )
}
