/* SPDX-License-Identifier: GPL-3.0-or-later */
final class ProsperoWebPage {
 static final String MARK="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";
 static final String HTML="""
<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>MCVR · Local manager</title>
<style>
:root{color-scheme:dark;--bg:#030714;--panel:#0b1b36;--accent:#69c1ff;--text:#eef6ff}*{box-sizing:border-box}body{margin:0;background:var(--bg);color:var(--text);font:16px/1.5 Inter,ui-sans-serif,system-ui,sans-serif;min-height:100vh}body:before{content:"";position:fixed;inset:0;pointer-events:none;background:radial-gradient(ellipse at 8% 90%,color-mix(in srgb,var(--accent) 11%,transparent),transparent 60%),radial-gradient(ellipse at 92% 4%,color-mix(in srgb,var(--accent) 8%,transparent),transparent 55%);z-index:-1}main{max-width:1140px;margin:auto;padding:32px 28px 60px}header{display:flex;gap:14px;align-items:center;flex-wrap:wrap;padding-bottom:22px;border-bottom:1px solid color-mix(in srgb,var(--accent) 16%,transparent)}header img{width:56px;height:56px;object-fit:contain}header .brand{font-size:26px;letter-spacing:-1px;font-weight:750}header .badge{margin-left:auto}h1,h2,h3{line-height:1.15;letter-spacing:-.035em}h1{font-size:clamp(34px,6vw,52px);margin:32px 0 12px}h2{font-size:26px}p{max-width:72ch}.subtle{color:color-mix(in srgb,var(--text) 68%,transparent)}.eyebrow{font-size:12px;letter-spacing:.025em;color:var(--accent);font-weight:650}.badge{font-size:12px;color:var(--accent);padding:7px 12px;border:1px solid color-mix(in srgb,var(--accent) 20%,transparent);border-radius:20px}button,input,select,a{font:inherit;min-height:46px}button,input,select{border:1px solid color-mix(in srgb,var(--accent) 25%,transparent);border-radius:12px;padding:11px 16px;background:color-mix(in srgb,var(--panel) 75%,var(--bg));color:var(--text)}button,a{cursor:pointer}button{font-weight:600;transition:background .15s,transform .15s}button:hover{background:color-mix(in srgb,var(--panel) 75%,var(--accent))}button:disabled{opacity:.5;cursor:wait}button.primary{background:var(--accent);color:var(--bg);border-color:var(--accent)}a{color:var(--accent);display:inline-flex;align-items:center;text-decoration:none}:focus-visible{outline:3px solid var(--accent);outline-offset:4px}.panel{background:color-mix(in srgb,var(--panel) 70%,var(--bg));padding:24px;margin:20px 0;border:1px solid color-mix(in srgb,var(--accent) 13%,transparent);border-radius:22px}.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(250px,1fr));gap:18px;margin-top:28px}.instance-card{position:relative;display:flex;flex-direction:column;align-items:flex-start;min-height:218px;padding:24px;border-radius:22px;background:color-mix(in srgb,var(--panel) 65%,var(--bg));border:1px solid color-mix(in srgb,var(--accent) 14%,transparent);color:var(--text);transition:transform .16s,border .16s}.instance-card:hover{transform:translateY(-3px);border-color:var(--accent)}.instance-card img{width:72px;height:72px;object-fit:contain;margin-bottom:18px}.instance-card strong{font-size:22px;letter-spacing:-.025em;overflow-wrap:anywhere;max-width:100%}.instance-card small{margin-top:8px;color:color-mix(in srgb,var(--text) 65%,transparent)}.instance-card .arrow{position:absolute;right:24px;top:30px;color:var(--accent);font-size:24px}.instance-heading{display:flex;align-items:center;gap:20px;margin:28px 0}.instance-heading img{width:88px;height:88px;object-fit:contain}.instance-heading h1{margin:4px 0 10px}.instance-heading p{margin:0}.categories{display:grid;grid-template-columns:repeat(auto-fit,minmax(200px,1fr));gap:12px;margin:26px 0}.category{padding:18px 14px;text-align:left;display:flex;align-items:center;gap:12px;background:color-mix(in srgb,var(--panel) 65%,var(--bg));font-weight:650}.category .symbol{flex:none;color:var(--accent)}.category[aria-pressed="true"]{border-color:var(--accent);background:color-mix(in srgb,var(--panel) 80%,var(--accent));box-shadow:0 0 0 1px var(--accent)}.category small{font-size:12px;font-weight:400;opacity:.7;margin-top:2px}.section-head,.upload-actions{display:flex;gap:14px;align-items:center;justify-content:space-between;flex-wrap:wrap}.section-head h2{margin:0}.upload-box{border:1px dashed color-mix(in srgb,var(--accent) 50%,transparent);border-radius:16px;padding:24px;margin:20px 0;background:color-mix(in srgb,var(--panel) 25%,var(--bg))}.upload-box label{font-weight:600;margin-top:0}.upload-box input{display:block;width:100%;border:0;background:transparent;padding:14px 0 0;font-size:14px}.upload-box small{margin-top:10px;opacity:.7}.upload-box.drag{border-color:var(--accent);border-style:solid;background:color-mix(in srgb,var(--accent) 12%,var(--bg))}.upload-box .drop-hint{font-size:20px;font-weight:650;margin:0}.queue{margin:6px 0 4px}.queue-row{display:grid;grid-template-columns:1fr auto;gap:4px 12px;align-items:center;padding:10px 0;border-top:1px solid color-mix(in srgb,var(--accent) 14%,transparent)}.queue-row:first-child{border-top:0}.queue-row .qname{overflow-wrap:anywhere;font-weight:600}.queue-row .qstate{font-size:13px;color:color-mix(in srgb,var(--text) 70%,transparent);text-align:right}.queue-row.done .qstate{color:var(--accent)}.queue-row.failed .qstate{color:#ffb4a8}.queue-row progress{grid-column:1/-1;margin:0;height:8px}.file{display:flex;gap:12px;align-items:center;justify-content:space-between;border-top:1px solid color-mix(in srgb,var(--accent) 17%,transparent);padding:16px 0}.file:first-child{border-top:0}.filename{overflow-wrap:anywhere;min-width:0}.file button{font-size:14px}.empty{padding:24px 0;text-align:center;opacity:.7}label{display:block;margin:12px 0}input,select{max-width:100%}progress{width:100%;height:12px;accent-color:var(--accent);margin-top:16px}#status{min-height:24px;font-size:14px;white-space:pre-wrap;color:var(--accent);margin:18px 0}small{display:block}nav{display:flex;gap:12px;align-items:center;flex-wrap:wrap}nav .spacer{flex:1}nav button{background:transparent;font-size:14px;padding:8px 14px}details{font-size:13px;margin:22px 0;color:color-mix(in srgb,var(--text) 70%,transparent)}summary{cursor:pointer;min-height:44px;display:flex;align-items:center}.pair-panel{max-width:500px;margin:35px auto}.pair-panel input{width:100%;font-family:ui-monospace,monospace}.pair-panel button{width:100%;margin-top:12px}.state{display:flex;align-items:center;gap:10px;font-weight:650}.dot{width:12px;height:12px;border-radius:6px;background:#92accf}.dot.on{background:var(--accent);box-shadow:0 0 12px var(--accent)}.address{font:600 24px ui-monospace,monospace;padding:16px 18px;border-radius:14px;background:color-mix(in srgb,var(--accent) 14%,var(--bg));overflow-wrap:anywhere}.address-row{display:flex;gap:10px;align-items:stretch}.address-row .address{flex:1;margin:0}.meta{display:flex;gap:18px;flex-wrap:wrap;margin:6px 0 18px}.console{background:#030714;color:#c8dffa;font:13px/1.5 ui-monospace,monospace;border-radius:14px;padding:14px;height:300px;overflow:auto;white-space:pre-wrap;overflow-wrap:anywhere;margin:12px 0}.console-input{display:flex;gap:10px}.console-input input{flex:1;font-family:ui-monospace,monospace}.chips{display:flex;gap:8px;flex-wrap:wrap;margin-top:10px}.chips button{font-size:13px;min-height:36px;padding:6px 12px}.settings-form{display:grid;grid-template-columns:repeat(auto-fit,minmax(200px,1fr));gap:4px 18px}.settings-form label{margin:6px 0}.settings-form input,.settings-form select{width:100%}.settings-form .wide{grid-column:1/-1}input:disabled,select:disabled{opacity:.55;cursor:not-allowed}.check{display:flex;gap:10px;align-items:flex-start}.check input{min-height:auto;width:20px;height:20px;margin-top:3px}[hidden]{display:none!important}@media(prefers-reduced-motion:reduce){*{transition:none!important}}@media(max-width:680px){main{padding:20px 16px 40px}header{gap:9px}header img{width:44px;height:44px}header .brand{font-size:23px}header .badge{font-size:11px}.categories{grid-template-columns:repeat(2,1fr);gap:10px}.category{padding:14px 12px}.instance-heading{gap:14px}.instance-heading img{width:64px;height:64px}.instance-heading h1{font-size:32px}.panel{padding:20px}.file{align-items:flex-start;flex-wrap:wrap}.grid{grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}.instance-card{padding:18px;min-height:200px}.instance-card strong{font-size:18px}.instance-card .arrow{right:15px;top:20px}.upload-actions .primary{flex:1}.section-head h2{font-size:23px}nav{gap:8px}}@media(max-width:360px){.grid{grid-template-columns:1fr}header .badge{display:none}}

#instances:empty{display:none}
#list article{overflow-wrap:anywhere;padding:16px 0}
#list article+article{border-top:1px solid #345074}
#list h3{margin:0}
.world-actions{display:flex;align-items:center;gap:10px;flex-wrap:wrap}
.world-actions a{color:var(--accent);font-weight:650;padding:10px 8px 10px 0}
.world-actions select{width:auto;max-width:100%}
#packs{width:min(700px,94vw);max-height:88vh;color:var(--text);background:var(--panel);overflow-wrap:anywhere;margin:auto}
#packs::backdrop{background:#020612c9}
#pack-controls{border:0;padding:0;min-width:0}
#pack-controls h3{margin:24px 0 10px}
#pack-message,#packs a{color:var(--accent)}
#pack-file,#pack-query{min-width:0;flex:1 1 210px}
.pack-row,#pack-results article{padding:14px 0;border-bottom:1px solid #345074}
.pack-row{display:flex;flex-wrap:wrap;align-items:center;gap:10px}
.pack-row span{flex:1;min-width:110px}
.game-card{background:linear-gradient(120deg,#133665,#0b1b36);border-radius:14px;color:#eef6ff}
#list .game-card{padding:20px;margin-bottom:14px}
.game-card select{min-width:0}
.icon-actions{display:flex;gap:10px;align-items:center;flex-wrap:wrap;margin-top:12px}
.icon-actions button{display:inline-flex;align-items:center;gap:8px;padding:8px 14px;font-size:15px}
.icon-actions button[hidden]{display:none}
#instance-icon{border-radius:16px}
.instance-heading>div{min-width:0}
@media(max-width:520px){.instance-heading{align-items:flex-start}.icon-actions{gap:6px}}
</style><main><header><img src="/icon/32" alt=""><span class="brand">MCVR</span><span class="badge">Local manager</span></header>
<a id="mcvr-support" target="_blank" rel="noopener noreferrer" style="display:block;background:#1457bf;color:white;padding:14px 18px;border-radius:14px;font-weight:600">Report a bug or share a working mod ↗</a>
<p id="status" role="status" aria-live="polite">Checking your PS5 connection…</p><button hidden id="retry">Retry connection</button>
<section id="pair" hidden class="panel pair-panel"><div class="eyebrow">Browser management</div><h1>Connect to MCVR</h1><p class="subtle">Enter the pairing code on your PS5. Keep the matching management screen open on your PS5.</p><form id="pairForm"><label>Pairing code <input id="code" type="text" autocomplete="one-time-code" autocapitalize="characters" maxlength="7" required spellcheck="false" placeholder="A2E-34E"></label><button class="primary">Connect to PS5</button></form><small class="subtle">Use a trusted local network. Local HTTP is not encrypted.</small></section>
<section id="manager" hidden><nav><a id="all-link" href="/">← All instances</a><span class="spacer"></span><button id="refresh">↻ Refresh</button><button id="revoke">Disconnect</button></nav><div id="home-heading"><div class="eyebrow" style="margin-top:32px">Library</div><h1>Instances</h1><p class="subtle">Choose an instance. Add something new.</p></div><div id="instances" class="grid"></div>
<section id="detail" hidden><div class="instance-heading"><img id="instance-icon" alt=""><div><div class="eyebrow">Your instance</div><h1 id="name"></h1><p id="version" class="subtle"></p>
<div class="icon-actions"><input type="file" id="icon-file" accept="image/png,image/jpeg,image/webp" hidden>
<button id="change-icon"><svg aria-hidden="true"
  class="lucide lucide-image"
  xmlns="http://www.w3.org/2000/svg"
  width="18"
  height="18"
  viewBox="0 0 24 24"
  fill="none"
  stroke="currentColor"
  stroke-width="2"
  stroke-linecap="round"
  stroke-linejoin="round"
>
  <rect width="18" height="18" x="3" y="3" rx="2" ry="2" />
  <circle cx="9" cy="9" r="2" />
  <path d="m21 15-3.086-3.086a2 2 0 0 0-2.828 0L6 21" />
</svg>
 Change icon</button><button id="reset-icon" hidden>Reset icon</button></div></div></div>
<div class="categories" role="group" aria-label="Content categories"><button class="category" data-kind="worlds" aria-pressed="false"><svg aria-hidden="true" class="symbol lucide lucide-globe"
  xmlns="http://www.w3.org/2000/svg"
  width="26"
  height="26"
  viewBox="0 0 24 24"
  fill="none"
  stroke="currentColor"
  stroke-width="2"
  stroke-linecap="round"
  stroke-linejoin="round"
>
  <circle cx="12" cy="12" r="10" />
  <path d="M12 2a14.5 14.5 0 0 0 0 20 14.5 14.5 0 0 0 0-20" />
  <path d="M2 12h20" />
</svg><span>Worlds<small>Transfer and manage saves</small></span></button><button class="category" data-kind="mods" aria-pressed="true"><svg aria-hidden="true" class="symbol lucide lucide-package"
  xmlns="http://www.w3.org/2000/svg"
  width="26"
  height="26"
  viewBox="0 0 24 24"
  fill="none"
  stroke="currentColor"
  stroke-width="2"
  stroke-linecap="round"
  stroke-linejoin="round"
>
  <path d="M11 21.73a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73z" />
  <path d="M12 22V12" />
  <path d="m3.3 7 7.703 4.734a2 2 0 0 0 1.994 0L20.7 7" />
  <path d="m7.5 4.27 9 5.15" />
</svg><span>Mods<small>Add new possibilities</small></span></button><button class="category" data-kind="resources" aria-pressed="false"><svg aria-hidden="true" class="symbol lucide lucide-layers"
  xmlns="http://www.w3.org/2000/svg"
  width="26"
  height="26"
  viewBox="0 0 24 24"
  fill="none"
  stroke="currentColor"
  stroke-width="2"
  stroke-linecap="round"
  stroke-linejoin="round"
>
  <path d="M12.83 2.18a2 2 0 0 0-1.66 0L2.6 6.08a1 1 0 0 0 0 1.83l8.58 3.91a2 2 0 0 0 1.66 0l8.58-3.9a1 1 0 0 0 0-1.83z" />
  <path d="M2 12a1 1 0 0 0 .58.91l8.6 3.91a2 2 0 0 0 1.65 0l8.58-3.9A1 1 0 0 0 22 12" />
  <path d="M2 17a1 1 0 0 0 .58.91l8.6 3.91a2 2 0 0 0 1.65 0l8.58-3.9A1 1 0 0 0 22 17" />
</svg><span>Resource packs<small>A different look</small></span></button><button class="category" data-kind="shaders" aria-pressed="false"><svg aria-hidden="true" class="symbol lucide lucide-sparkles"
  xmlns="http://www.w3.org/2000/svg"
  width="26"
  height="26"
  viewBox="0 0 24 24"
  fill="none"
  stroke="currentColor"
  stroke-width="2"
  stroke-linecap="round"
  stroke-linejoin="round"
>
  <path d="M9.937 15.5A2 2 0 0 0 8.5 14.063l-6.135-1.582a.5.5 0 0 1 0-.962L8.5 9.936A2 2 0 0 0 9.937 8.5l1.582-6.135a.5.5 0 0 1 .963 0L14.063 8.5A2 2 0 0 0 15.5 9.937l6.135 1.581a.5.5 0 0 1 0 .964L15.5 14.063a2 2 0 0 0-1.437 1.437l-1.582 6.135a.5.5 0 0 1-.963 0z" />
  <path d="M20 3v4" />
  <path d="M22 5h-4" />
  <path d="M4 17v2" />
  <path d="M5 18H3" />
</svg><span>Shaders<small>Light up your world</small></span></button><button class="category" data-kind="litematica" aria-pressed="false"><svg aria-hidden="true" class="symbol lucide lucide-panels-top-left"
  xmlns="http://www.w3.org/2000/svg"
  width="26"
  height="26"
  viewBox="0 0 24 24"
  fill="none"
  stroke="currentColor"
  stroke-width="2"
  stroke-linecap="round"
  stroke-linejoin="round"
>
  <rect width="18" height="18" x="3" y="3" rx="2" />
  <path d="M3 9h18" />
  <path d="M9 21V9" />
</svg><span>Schematics<small>Your next build</small></span></button></div>
<details id="modpack-panel" class="panel" hidden><summary>Import a Modrinth modpack (.mrpack)</summary>
<p id="modpack-version"></p>
<p class="subtle">Only import packs you trust. Mods run code. MCVR downloads required client files from Modrinth and skips optional files. Maximum archive size is 256 MiB.</p>
<div class="world-actions"><input id="modpack-file" aria-label="Modrinth modpack" type="file" accept=".mrpack"><button id="modpack-import">Create new instance</button></div>
<p id="modpack-status" role="status"></p></details>
<section class="panel"><div class="section-head"><div><div class="eyebrow">Add to this instance</div><h2 id="category-title">Mods</h2></div><span id="file-count" class="badge">0 installed</span></div>
<label id="schematic-choice" hidden>Schematic mod <select id="schematic-mod"><option value="litematica">Litematica · .litematic</option><option value="worldedit">WorldEdit · .schem / .schematic</option></select></label>
<p id="destination" class="subtle"></p><div id="drop" class="upload-box"><p class="drop-hint">Drop files here</p><label for="files">or choose files to upload</label><input id="files" type="file" multiple><small>Up to @@UPLOAD_LABEL@@ per file. Existing files are kept.</small></div><div class="upload-actions"><button id="upload" class="primary">↑ Upload files</button><button id="cancel" hidden>Cancel upload</button></div><div id="queue" class="queue" aria-live="polite"></div></section>
<div class="section-head"><h2 id="list-title">Installed files</h2><button id="refresh-list">↻ Refresh list</button></div><div id="list" class="panel"></div>
<details id="file-help"><summary>Compatibility &amp; upload details</summary><p>Mods need Fabric and matching dependencies. Shaders need matching Iris (OpenGL) or Vitrail (Vulkan). Schematics need the selected mod and its default folder. Uploading a file does not establish compatibility or install dependencies.</p><p>Modrinth-managed files keep their launcher metadata and must be uninstalled in the launcher. User uploads remain separate. Existing filenames are never replaced: remove the old user file explicitly, or rename your upload.</p></details></section>
<details><summary>Connection &amp; privacy</summary><p>This service is available only while the browser management screen is open on your PS5. Leaving it revokes browser access. Sessions expire after 15 minutes. HTTP does not encrypt codes or files; use a trusted local network.</p><p>Instance icons: Prism Launcher and MultiMC contributors, CC-BY-SA-4.0. ProsperoCraft artwork belongs to the project. Original notices and attribution are included with the application.</p></details></section></main>
<dialog id="packs" class="panel" aria-labelledby="pack-title">
 <div class="section-head"><div class="eyebrow">World settings</div><button id="pack-close">Done</button></div>
 <h2 id="pack-title">Data packs</h2>
 <p class="subtle" id="pack-note"></p>
 <div id="pack-message" role="status"></div>
 <fieldset id="pack-controls">
  <h3>Installed in this world</h3><div id="installed-packs"></div>
  <h3>Custom data pack</h3>
  <p class="subtle">Use a trusted ZIP with pack.mcmeta and data/ at the top level. Up to 256 MiB. Check compatibility before uploading.</p>
  <div class="world-actions"><input id="pack-file" aria-label="Custom data pack ZIP" type="file" accept=".zip"><button id="pack-upload">Upload ZIP</button></div>
  <h3 id="browse-title">Browse Modrinth</h3>
  <form id="pack-search" class="world-actions"><input id="pack-query" maxlength="80" type="search" placeholder="Search data packs" aria-label="Search data packs"><button class="primary">Search</button></form>
  <div id="pack-results"></div>
  <div class="world-actions"><button id="pack-prev" hidden>Previous</button><button id="pack-next" hidden>Next</button></div>
 </fieldset>
</dialog>
<script>
'use strict';
const $=id=>document.getElementById(id);let instance='',snapshot,upload=null,working=false,selectedKind='mods',listGeneration=0;
$('mcvr-support').href='http://'+location.hostname+':8765/support';
const categories={worlds:{title:'Worlds',accept:'.zip',hint:'Upload one Minecraft Java world per ZIP with level.dat at the top or inside one folder. Each import creates a new save. Keep this screen open while transferring.'},mods:{title:'Mods',accept:'.jar',hint:'Fabric mod JARs. Choose versions and dependencies that match your instance.'},resources:{title:'Resource packs',accept:'.zip',hint:'Resource-pack ZIPs. Select your uploaded pack in Minecraft.'},shaders:{title:'Shaders',accept:'.zip',hint:'Shader-pack ZIPs. Requires matching Iris (OpenGL) or Vitrail (Vulkan).'},litematica:{title:'Schematics',accept:'.litematic',hint:'Litematica files → schematics/. Requires a compatible Litematica installation.'},worldedit:{title:'Schematics',accept:'.schem,.schematic',hint:'WorldEdit files → config/worldedit/schematics/. Requires compatible WorldEdit and world permissions.'}};
function chooseKind(kind){if(working)return;selectedKind=kind;
$('list-title').textContent=kind==='worlds'?'Saved worlds':'Installed files';
$('file-help').hidden=kind==='worlds';
for(let button of document.querySelectorAll('[data-kind]'))button.setAttribute('aria-pressed',String(button.dataset.kind===kind||(kind==='worldedit'&&button.dataset.kind==='litematica')));$('category-title').textContent=categories[kind].title;$('files').accept=categories[kind].accept;$('files').value='';queueRows=[];$('upload').textContent='↑ Upload files';$('queue').replaceChildren();$('schematic-choice').hidden=!['litematica','worldedit'].includes(kind);$('destination').textContent=categories[kind].hint;list()}
for(let button of document.querySelectorAll('[data-kind]'))button.onclick=()=>chooseKind(button.dataset.kind);$('schematic-mod').onchange=()=>chooseKind($('schematic-mod').value);
function status(text){$('status').textContent=text}
async function api(path,method='GET',headers={},body){let r=await fetch(path,{method,body,headers:{'X-Prospero-Request':'1',...headers},credentials:'same-origin',cache:'no-store'});let data=await r.json();if(!r.ok){if(r.status===401){$('packs').close();$('pair').hidden=false;$('manager').hidden=true}throw Error(data.error||'Request failed')}return data}
function theme(tokens){for(let [k,v] of Object.entries(tokens))document.documentElement.style.setProperty('--'+k,v)}
let refreshing=false,pendingNavigation=false,focusHandled=false,focusPack=null;
async function refresh(){
 if(working||refreshing){pendingNavigation=true;return}
 refreshing=true;
 try{await loadPage()}finally{
  refreshing=false;
  $('retry').hidden=!$('pair').hidden||!$('manager').hidden;
  if(pendingNavigation){pendingNavigation=false;refresh()}
 }
}
$('modpack-import').onclick=async()=>{
 if(working||refreshing)return;
 const input=$('modpack-file'),file=input.files[0],note=$('modpack-status');
 if(!file||!file.name.toLowerCase().endsWith('.mrpack')||!file.size||file.size>268435456){note.textContent='Choose a .mrpack up to 256 MiB.';return}
 working=true;input.disabled=$('modpack-import').disabled=true;
 note.textContent='Importing and downloading mods… Keep the PS5 manager open.';
 try{
  const pack=await api('/content/'+instance+'/modpacks/import','PUT',{},file);
  input.value='';note.textContent='';$('modpack-panel').open=false;
  history.pushState(null,'','/instance/'+pack.id);pendingNavigation=true;
 }catch(e){note.textContent=e.message}
 finally{
  working=false;input.disabled=$('modpack-import').disabled=false;
  if(pendingNavigation){pendingNavigation=false;refresh()}
 }
};
$('retry').onclick=refresh;
$('manager').addEventListener('click',event=>{
 let link=event.target.closest('a.instance-card,#all-link');
 if(!link||event.ctrlKey||event.metaKey||event.shiftKey||event.altKey||event.button!==0)return;
 event.preventDefault();
 if(working){status('Wait for the current transfer to finish.');return}
 history.pushState(null,'',link.href);refresh();
});
window.addEventListener('popstate',()=>{if(working)pendingNavigation=true;else{packDialog.close();refresh()}});
function element(tag,text,cls){
 let e=document.createElement(tag);e.textContent=text;if(cls)e.className=cls;return e
}
function actionButton(title,fn){
 let b=element('button',title);b.type='button';b.onclick=fn;return b
}
function iconUrl(i){return i.customIcon?'/content/'+i.id+'/icon/custom':'/icon/'+(i.icon||0)}
$('change-icon').onclick=()=>{if(!working)$('icon-file').click()};
$('reset-icon').onclick=()=>saveIcon(null);
$('icon-file').onchange=event=>{
 let file=event.target.files[0];event.target.value='';if(file)saveIcon(file)
};
async function saveIcon(file){
 if(working||refreshing)return;
 const id=instance;
 working=true;
 $('change-icon').disabled=$('reset-icon').disabled=true;
 try{
  let png;
  if(file){
   if(!['image/jpeg','image/png','image/webp'].includes(file.type)||file.size>12*1024*1024)throw Error('Choose a PNG, JPEG or WebP under 12 MB.');
   let image=await createImageBitmap(file);
   let canvas=document.createElement('canvas');canvas.width=canvas.height=128;
   try{
    let ctx=canvas.getContext('2d'),side=Math.min(image.width,image.height);
    ctx.fillStyle='#08152c';ctx.fillRect(0,0,128,128);
    ctx.imageSmoothingQuality='high';
    ctx.drawImage(image,(image.width-side)/2,(image.height-side)/2,side,side,0,0,128,128);
   }finally{image.close()}
   png=await new Promise(resolve=>canvas.toBlob(resolve,'image/png'));
   if(!png)throw Error('Could not resize that image.');
  }
  await api('/content/'+id+'/icon/custom',file?'PUT':'DELETE',{},png);
  let i=snapshot.instances.find(i=>i.id===id);i.customIcon=!!file;
  $('instance-icon').src=iconUrl(i);$('reset-icon').hidden=!file;
  status(file?'Instance icon saved.':'Default icon restored.');
 }catch(error){status(error.message)}
 finally{$('change-icon').disabled=$('reset-icon').disabled=false;finishWork()}
}
function finishWork(){
 working=false;
 if(pendingNavigation){pendingNavigation=false;$('packs').close();refresh()}
}
async function renderGames(files,base,generation){
 const games=await api(base+'games');
 if(generation!==listGeneration)return;
 for(let g of games){
  let panel=element('article','','game-card'),controls=element('div','','world-actions');
  let map=document.createElement('select');map.setAttribute('aria-label','Starting map');
  for(let w of g.worlds)map.add(new Option(w.title+(w.map?.url?.startsWith('bundled:')?' (included)':w.map?' (download)':''),'map:'+w.id));
  if(g.worlds.some(w=>!w.map))for(let w of files)map.add(new Option('Copy of '+w.name,w.id));
  let preview=element('p','','subtle');
  map.onchange=()=>{
   let world=g.worlds.find(w=>'map:'+w.id===map.value);
   preview.textContent=world?.points.map(p=>p.kind+' '+p.id+' ('+[p.x,p.y,p.z].join(', ')+')').join(' · ')||'';
   preview.hidden=!preview.textContent
  };map.onchange();
  const message=element('p',g.instructions+(g.temporary?' Save is off. This world will be deleted after the match.':''),'subtle');
  let create=actionButton('Create world',async()=>{
   if(working||refreshing||!panel.isConnected)return;
   working=true;map.disabled=true;create.disabled=true;message.textContent='Preparing a separate save…';
   try{
    let result=await api(base+'create.'+g.id,'POST',{},map.value);
    status('Created '+result.name+'. Open it in Singleplayer.');await list();
   }catch(e){message.textContent=e.message}
   finally{map.disabled=false;create.disabled=false;finishWork()}
  });
  create.className='primary';controls.append(map,create);
  panel.append(element('div','Minigames · '+g.version,'eyebrow'),element('h3',g.title),message,controls,preview);
  $('list').insertBefore(panel,$('list').querySelector('article:not(.game-card)'))
 }
}
let packWorld,packUrl,packBase,packPage,packQuery,packDirty;
const packDialog=$('packs');
function packMessage(text){$('pack-message').textContent=text}
async function packTask(fn){
 if(working)return;
 working=true;$('pack-controls').disabled=true;$('pack-close').disabled=true;
 try{await fn()}catch(e){packMessage(e.message);packDialog.scrollTop=0}
 finally{$('pack-controls').disabled=false;$('pack-close').disabled=false;finishWork()}
}
async function installedPacks(){
 let packs=await api(packUrl+'packs');
 let list=$('installed-packs');list.replaceChildren();
 if(!packs.length)list.textContent='No local data packs yet.';
 for(let pack of packs){
  let row=element('div','','pack-row');
  row.append(element('span',pack.name),element('small',pack.enabled?'Enabled':'Disabled'),
   actionButton(pack.enabled?'Disable':'Enable',()=>changePack(pack.enabled?'disable':'enable',pack.id,pack.name)));
  list.append(row)
 }
}
function changePack(op,id,title){
 if(working||!confirm('Back up '+packWorld.name+' and '+op+' '+title+'?'))return;
 packTask(async()=>{
  packDialog.scrollTop=0;packMessage('Preparing the pack and backing up the world…');
  if(op==='upload')await api(packUrl+'upload','PUT',{'X-Pack-Name':encodeURIComponent(id.name)},id);
  else await api(packUrl+op,'POST',{},id);
  packDirty=true;$('pack-file').value='';
  await installedPacks();packMessage('Backup saved. Changes apply when you next open the world.')
 })
}
async function searchPacks(page){
 const result=$('pack-results');
 $('pack-prev').hidden=$('pack-next').hidden=true;
 result.textContent='Searching Modrinth…';
 try{
  let data=await api(packBase+'search.'+page,'POST',{},packQuery);
  packPage=page;result.replaceChildren();
  if(!data.hits.length)result.textContent='No matching packs for this Minecraft version.';
  for(let hit of data.hits){
   let item=element('article'),link=element('a',hit.title);
   link.href='https://modrinth.com/datapack/'+hit.id;link.target='_blank';link.rel='noopener noreferrer';
   item.append(link,element('p',hit.description,'subtle'),actionButton('Install',()=>changePack('install',hit.id,hit.title)));
   result.append(item)
  }
  $('pack-prev').hidden=page===0;$('pack-next').hidden=(page+1)*12>=data.total
 }catch(e){result.textContent=e.message}
}
function openPacks(world,base){
 if(working||refreshing)return;
 packWorld=world;packUrl=base+world.id+'.';packBase=base;packDirty=false;
 packQuery=$('pack-query').value=$('pack-file').value='';
 $('pack-title').textContent=world.name+' · Data packs';
 $('pack-note').textContent='MCVR backs up this save before each change. Restore a copy from Worlds if needed.';
 $('browse-title').textContent='Modrinth · Minecraft '+snapshot.instances.find(i=>i.id===instance).version;
 $('installed-packs').replaceChildren();$('pack-results').replaceChildren();packMessage('');
 packDialog.showModal();packDialog.scrollTop=0;
 packTask(async()=>{await installedPacks();await searchPacks(0)})
}
$('pack-upload').onclick=()=>{
 const f=$('pack-file').files[0];
 if(!f||!f.name.endsWith('.zip')||f.size>268435456){packMessage('Choose a .zip up to 256 MiB.');packDialog.scrollTop=0;return}
 changePack('upload',f,f.name)
};
$('pack-search').onsubmit=e=>{e.preventDefault();packQuery=$('pack-query').value.trim();packTask(()=>searchPacks(0))};
$('pack-prev').onclick=()=>packTask(()=>searchPacks(packPage-1));
$('pack-next').onclick=()=>packTask(()=>searchPacks(packPage+1));
$('pack-close').onclick=()=>packDialog.close();
packDialog.oncancel=e=>{if(working)e.preventDefault()};
packDialog.onclose=()=>{if(packDirty&&selectedKind==='worlds'&&instance&&!refreshing)list()};
function renderWorld(world,base){
 const row=document.createElement('article'),title=document.createElement('h3'),info=document.createElement('p'),actions=document.createElement('div');
 title.textContent=world.name;
 info.className='subtle';info.textContent=world.info;
 actions.className='world-actions';
 const url=base+world.id+'.';
 const download=document.createElement('a');
 download.href=url+'zip';download.textContent='Download ZIP';download.download='';
 actions.append(download,actionButton('Data packs',()=>openPacks(world,base)));
 function action(label,op,value){
  let button=document.createElement('button');button.textContent=label;
  button.onclick=async()=>{
   if(working||refreshing||!row.isConnected)return;
   let body=value?value():'';
   if(body===null)return;
   working=true;row.setAttribute('aria-busy','true');button.disabled=true;
   info.textContent='Saving changes…';
   try{
    await api(url+op,'POST',{},body);status(label+' complete.');await list();
   }catch(e){status(e.message);info.textContent=e.message}
   finally{working=false;button.disabled=false;row.removeAttribute('aria-busy');if(pendingNavigation){pendingNavigation=false;refresh()}}
  };
  actions.append(button);
 }
 action('Rename','rename',()=>prompt('World name',world.name));
 action('Duplicate','duplicate');
 action('Back up','backup');
 if(world.backups.length){
  let select=document.createElement('select');select.setAttribute('aria-label','Backups for '+world.name);
  world.backups.forEach((b,i)=>select.add(new Option(b.date+(i===0?' · latest':''),b.id)));
  actions.append(select);
  action('Restore copy','restore',()=>confirm('Restore a separate copy of '+world.name+'? The current save will be kept.')?select.value:null);
 }
 row.append(title,info,actions);$('list').append(row);
}
async function loadPage(){try{snapshot=await api('/api');theme(snapshot.theme);$('pair').hidden=true;$('manager').hidden=false;if(!focusHandled&&snapshot.worldFocus){
 focusHandled=true;
 const path='/instance/'+snapshot.worldInstance;
 if(location.pathname==='/')history.replaceState(null,'',path);
 if(location.pathname===path){selectedKind='worlds';focusPack=snapshot.worldFocus}
}
listGeneration++;$('list').replaceChildren();instance=location.pathname.startsWith('/instance/')?location.pathname.split('/')[2]:'';$('instances').replaceChildren();$('detail').hidden=!instance;$('home-heading').hidden=!!instance;
if(!instance){for(let i of snapshot.instances){let card=document.createElement('a');card.className='instance-card';card.href='/instance/'+i.id;let icon=document.createElement('img');icon.src=iconUrl(i);icon.alt='';let name=document.createElement('strong');name.textContent=i.name;let meta=document.createElement('small');meta.textContent=i.version+' · '+(i.profile||(i.loader==='fabric'?'Fabric':i.loader==='neoforge'?'NeoForge':'Vanilla'));let arrow=document.createElement('span');arrow.className='arrow';arrow.textContent='↗';arrow.setAttribute('aria-hidden','true');card.append(icon,name,meta,arrow);$('instances').append(card)}if(!snapshot.instances.length)$('instances').textContent='No instances yet. Create one in the launcher.'}
else{let i=snapshot.instances.find(i=>i.id===instance);if(!i){$('detail').hidden=true;throw Error('Instance unavailable. Return to All instances.')} $('modpack-panel').hidden=i.loader!=='fabric';
$('modpack-version').textContent='Creates a separate instance using '+(i.profile||'Fabric')+' for Minecraft '+i.version+'. Your existing files stay in place.';
$('name').textContent=i.name;$('version').textContent=i.version+' · '+(i.profile||(i.loader==='fabric'?'Fabric':i.loader==='neoforge'?'NeoForge':'Vanilla'));$('instance-icon').src=iconUrl(i);$('reset-icon').hidden=!i.customIcon;document.querySelector('[data-kind="mods"]').hidden=!['fabric','neoforge'].includes(i.loader);chooseKind(!['fabric','neoforge'].includes(i.loader)&&selectedKind==='mods'?'resources':selectedKind)}status('Connected to your PS5')}catch(e){status(e.message||'Disconnected. Reopen the management screen on your PS5.')}}
async function list(){let kind=selectedKind,requestedInstance=instance,generation=++listGeneration;$('list').textContent='Loading installed files…';$('destination').textContent=categories[kind].hint;try{let files=await api('/content/'+requestedInstance+'/'+kind+'/list');if(generation!==listGeneration)return;$('list').replaceChildren();$('file-count').textContent=files.length+' installed';if(kind==='worlds'){
 if(!files.length)$('list').textContent='No worlds yet. Create a minigame or upload a Java save.';
 const base='/content/'+requestedInstance+'/worlds/';
 for(let world of files)renderWorld(world,base);
 try{await renderGames(files,base,generation)}catch(e){status(e.message)}
 if(generation===listGeneration&&focusPack){
  const selected=files.find(w=>w.id===focusPack);focusPack=null;
  if(selected)openPacks(selected,base)
 }
 return
}
if(!files.length){let empty=document.createElement('p');empty.className='empty';empty.textContent='Nothing here yet. Upload your first file above.';$('list').append(empty)};for(let f of files){let row=document.createElement('div');row.className='file';let text=document.createElement('span');text.className='filename';text.textContent=f.name;let size=document.createElement('small');size.textContent=(f.size/1048576).toFixed(2)+' MiB';text.append(size);let remove=document.createElement('button');remove.textContent='Remove';remove.setAttribute('aria-label','Remove '+f.name);remove.onclick=async()=>{if(working||refreshing||kind!==selectedKind||requestedInstance!==instance||!confirm('Permanently remove '+f.name+'?'))return;try{await api('/content/'+instance+'/'+kind+'/'+encodeURIComponent(f.name),'DELETE',{'X-Confirm-Delete':'yes'});status('Removed '+f.name);await list()}catch(e){status(e.message)}};row.append(text,remove);$('list').append(row)}}catch(e){if(generation===listGeneration)$('list').textContent=e.message}}
$('code').addEventListener('input',()=>{let field=$('code'),raw=field.value.replace(/[^a-z0-9]/gi,'').toUpperCase().slice(0,6);field.value=raw.length>3?raw.slice(0,3)+'-'+raw.slice(3):raw;});
$('pairForm').onsubmit=async e=>{e.preventDefault();try{await api('/pair','POST',{'X-Pair-Code':$('code').value.trim()});$('code').value='';await refresh()}catch(e){status(e.message)}};
$('refresh').onclick=refresh;$('refresh-list').onclick=()=>{if(!working)list()};$('revoke').onclick=async()=>{try{await api('/revoke','POST');$('manager').hidden=true;$('pair').hidden=false;status('Browser disconnected.')}catch(e){status(e.message)}};
$('cancel').onclick=()=>upload?.abort();
let queueRows=[];
function fmtSize(b){return b>=1073741824?(b/1073741824).toFixed(2)+' GiB':(b/1048576).toFixed(1)+' MiB'}
function renderQueue(){$('upload').textContent='↑ Upload files';let files=Array.from($('files').files);queueRows=files.map(f=>{let row=document.createElement('div');row.className='queue-row';let name=document.createElement('span');name.className='qname';name.textContent=f.name;let state=document.createElement('span');state.className='qstate';state.textContent=fmtSize(f.size)+' · ready';let bar=document.createElement('progress');bar.max=100;bar.value=0;bar.setAttribute('aria-label','Upload progress for '+f.name);row.append(name,state,bar);return {file:f,row,state,bar}});$('queue').replaceChildren(...queueRows.map(q=>q.row))}
$('files').addEventListener('change',renderQueue);
let dragDepth=0;const drop=$('drop');
drop.addEventListener('dragenter',e=>{e.preventDefault();if(working)return;dragDepth++;drop.classList.add('drag')});
drop.addEventListener('dragover',e=>{e.preventDefault();e.dataTransfer.dropEffect=working?'none':'copy'});
drop.addEventListener('dragleave',()=>{if(--dragDepth<=0){dragDepth=0;drop.classList.remove('drag')}});
drop.addEventListener('drop',e=>{e.preventDefault();dragDepth=0;drop.classList.remove('drag');if(working||!e.dataTransfer.files.length)return;let transfer=new DataTransfer();for(let f of e.dataTransfer.files)transfer.items.add(f);$('files').files=transfer.files;renderQueue();status(e.dataTransfer.files.length+' file(s) ready. Choose Upload files.')});
for(let ev of ['dragover','drop'])window.addEventListener(ev,e=>{if(!drop.contains(e.target))e.preventDefault()});
$('upload').onclick=async()=>{if(working||refreshing)return;if(!queueRows.length)renderQueue();let rows=queueRows,kind=selectedKind;if(!rows.length){status('Choose or drop at least one file.');return}working=true;$('upload').disabled=true;for(let b of document.querySelectorAll('[data-kind],#schematic-mod,#files'))b.disabled=true;$('cancel').hidden=false;let ok=0,cancelled=false,retry=[];
for(let q of rows){if(cancelled){q.state.textContent='Skipped';retry.push(q);continue}let f=q.file;q.row.className='queue-row';q.bar.value=0;try{if(f.size>@@UPLOAD_BYTES@@)throw Error('Exceeds @@UPLOAD_LABEL@@');q.state.textContent='Uploading…';await new Promise((resolve,reject)=>{let x=upload=new XMLHttpRequest();if(kind==='worlds'&&!f.name.toLowerCase().endsWith('.zip'))throw Error('Choose a ZIP file.');
x.open('PUT','/content/'+instance+'/'+kind+'/'+(kind==='worlds'?'import':encodeURIComponent(f.name)));x.setRequestHeader('X-Prospero-Request','1');x.timeout=Math.max(@@UPLOAD_MIN@@,Math.ceil(f.size/@@UPLOAD_RATE@@)*1000+@@UPLOAD_GRACE@@)+60000;x.upload.onprogress=e=>{if(e.lengthComputable){q.bar.value=e.loaded/e.total*100;q.state.textContent=Math.floor(e.loaded/e.total*100)+'% of '+fmtSize(e.total)}};x.onload=()=>{if(x.status===401){$('pair').hidden=false;$('manager').hidden=true}let data;try{data=JSON.parse(x.responseText)}catch(e){reject(Error('Invalid server response'));return}x.status===200?resolve():reject(Error(data.error||'Upload failed'))};x.onerror=()=>reject(Error('Disconnected. Check the PS5 management screen.'));x.ontimeout=()=>reject(Error('Upload timed out'));x.onabort=()=>{cancelled=true;reject(Error('Cancelled. Refresh the list to check this file.'))};x.send(f)});q.bar.value=100;q.state.textContent='Uploaded';q.row.classList.add('done');ok++}catch(e){q.state.textContent=e.message;q.row.classList.add('failed');retry.push(q)}}
queueRows=retry;
status((cancelled?'Upload cancelled. ':'')+ok+' uploaded.'+(retry.length?' '+retry.length+' file(s) ready to retry.':''));
working=false;upload=null;$('upload').disabled=false;$('upload').textContent=retry.length?'Retry remaining files':'↑ Upload files';
for(let b of document.querySelectorAll('[data-kind],#schematic-mod,#files'))b.disabled=false;
$('cancel').hidden=true;if(!retry.length)$('files').value='';if(pendingNavigation){pendingNavigation=false;await refresh()}else await list()};
setInterval(async()=>{if(document.hidden||working||$('manager').hidden)return;try{let next=await api('/api');theme(next.theme)}catch(e){status(e.message||'Disconnected')}},5000);refresh();
</script></html>
""".replace("@@UPLOAD_LABEL@@",ProsperoWeb.UPLOAD_LABEL).replace("@@UPLOAD_BYTES@@",Long.toString(ProsperoWeb.MAX_UPLOAD)).replace("@@UPLOAD_MIN@@",Long.toString(ProsperoWeb.UPLOAD_MS)).replace("@@UPLOAD_RATE@@",Long.toString(ProsperoWeb.UPLOAD_RATE)).replace("@@UPLOAD_GRACE@@",Long.toString(ProsperoWeb.UPLOAD_GRACE_MS));
}
