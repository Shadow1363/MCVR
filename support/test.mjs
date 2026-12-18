// Offline smoke tests of the actual embedded form. No requests leave the test process.
import {readFileSync} from 'node:fs';
import {runInNewContext} from 'node:vm';
import assert from 'node:assert/strict';
const html=readFileSync(new URL('index.html',import.meta.url),'utf8');
const nodes=Object.fromEntries([...html.matchAll(/id="([\w-]+)"/g)].map(([,id])=>
 [id,{value:'',setAttribute(){},checkValidity:()=>true}]));
let opened, saved;
const document={getElementById:id=>nodes[id],createElement:()=>({click(){saved=this.href}})};
const lines=Array.from({length:44},(_,i)=>'PSVR2 T47 S00 trigger.apply '+i+' (0x00000000)');
const context={URL,Blob,document,window:{open:(link)=>{opened=new URL(link)}},setTimeout:()=>{},
 fetch:async path=>{assert.equal(path,'/psvr2.log');return {ok:true,text:async()=>[...lines,'PSVR2 T15 S00 firmware 7 (0x00000007)','username: Secret','token=12345'].join('\n')}}};
runInNewContext(html.split('<script>')[1].split('</script>')[0],context);
assert(!opened);
nodes.title.value='R2 & L2';nodes.details.value='After launch';
await nodes.load.onclick();
assert.equal(nodes.logs.value,lines.slice(-40).join('\n'));
nodes.save.onclick();
assert((await (await fetch(saved)).text()).includes('trigger.apply 43'));
nodes.open.onclick();
assert.equal(opened.searchParams.get('title'),'[Bug] R2 & L2');
assert(!opened.href.includes('trigger.apply'));
assert.equal(opened.pathname,'/Shadow1363/MCVR/issues/new');
assert(opened.searchParams.get('body').startsWith('MCVR v0.7 /'));
nodes.mod.onclick();
assert.equal(nodes.logs.value,'');assert.equal(nodes.details.value,'');
nodes.title.value='Example';nodes.version.value='3';nodes.url.value='https://example.org/mod';
nodes.details.value='Works with both eyes';nodes.open.onclick();
assert.equal(opened.searchParams.get('title'),'[Mod] Example');
assert(opened.searchParams.get('body').includes('https://example.org/mod'));
assert(!opened.href.includes('launch'));
nodes.bug.onclick();
const pending=nodes.load.onclick();nodes.mod.onclick();await pending;
assert.equal(nodes.logs.value,'');
nodes.bug.onclick();context.fetch=async()=>({ok:false});await nodes.load.onclick();
assert.match(nodes.error.textContent,/No matching log/);
console.log('PASS bug and mod drafts, filtered export, log isolation, delayed and missing logs');
