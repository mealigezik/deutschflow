import fs from 'node:fs';import assert from 'node:assert/strict';import {webcrypto} from 'node:crypto';
class E {
 constructor(tag='div',id=''){this.tag=tag;this.id=id;this.children=[];this.dataset={};this.style={};this.attributes={};this.value='';this.hidden=false;this.disabled=false;this.checked=false;this._text='';this.classList={toggle:()=>{},add:()=>{},remove:()=>{}}}
 set textContent(v){this._text=String(v);this.children=[]}get textContent(){return this._text+this.children.map(x=>x.textContent).join('')}
 append(...items){this.children.push(...items);if(this.tag==='select'&&!this.value)this.value=items[0]?.value||''}
 replaceChildren(...items){this.children=[];this._text='';this.append(...items)}
 get options(){return this.children}get selectedOptions(){return this.children.filter(x=>x.value===this.value)}
 setAttribute(k,v){this.attributes[k]=v}removeAttribute(k){delete this.attributes[k]}
 querySelector(q){return (this._queried??={})[q]??=((this._queried[q]=new E(q)))}
 setPointerCapture(){} showModal(){this.open=true}close(){this.open=false}
}
const html=fs.readFileSync('index.html','utf8'),ids={};for(const m of html.matchAll(/<([a-z0-9-]+)[^>]*\sid="([^"]+)"[^>]*>/g)){ids[m[2]]=new E(m[1],m[2]);ids[m[2]].hidden=m[0].includes(' hidden')}
const rates=['again','hard','good','easy'].map(x=>{let b=new E('button');b.dataset.rate=x;return b})
const navs=['study','library','progress','coach','path'].map(x=>{let b=new E('button');b.dataset.tab=x;return b})
globalThis.Option=class extends E{constructor(t,v){super('option');this.textContent=t;this.value=v}};
for(const name of ['mode','test-kind']){const part=html.match(new RegExp('<select id="'+name+'"[^>]*>(.*?)</select>'))[1];for(const m of part.matchAll(/<option value="([^"]+)">([^<]+)<\/option>/g))ids[name].append(new Option(m[2],m[1]))}
const meta=new E('meta');globalThis.document={documentElement:new E('html'),body:new E('body'),getElementById:id=>{assert(ids[id],id);return ids[id]},createElement:t=>new E(t),querySelector:q=>meta,querySelectorAll:q=>q.includes('nav')?navs:q==='[data-rate]'?rates:q==='.screen'?navs.map(x=>ids[x.dataset.tab]):[],addEventListener(){}}
globalThis.window={addEventListener(){},scrollTo(){}};globalThis.location={origin:'http://localhost',pathname:'/',search:''};globalThis.history={replaceState(){}};const mq={matches:false,addEventListener(_,cb){this.cb=cb}};globalThis.matchMedia=q=>q.startsWith('(min-width:1000px)')?mq:({matches:false,addEventListener(){}});Object.defineProperty(globalThis,'navigator',{value:{onLine:true}});Object.defineProperty(globalThis,"crypto",{value:webcrypto});
const data=new Map();globalThis.localStorage={getItem:k=>data.get(k)||null,setItem:(k,v)=>data.set(k,v),removeItem:k=>data.delete(k)};globalThis.sessionStorage=localStorage;
globalThis.setInterval=()=>{};
globalThis.fetch=async u=>({ok:true,json:async()=>(u.startsWith('vocabulary-')||u.startsWith('enrichment'))?JSON.parse(fs.readFileSync(u.split('?')[0],'utf8')):[]});
await import('./app.js');await new Promise(r=>setTimeout(r,25));assert.match(ids.status.textContent,/Deneme/);assert.equal(ids.path.hidden,false);assert(ids['flow-profile'].open);ids['flow-profile-save'].onclick();await new Promise(r=>setTimeout(r,10));navs[0].onclick();assert.equal(ids.position.textContent,'1 / 519');assert.equal(ids.word.textContent,'dennoch');
ids.reveal.onclick();assert.equal(ids.details.hidden,false);assert(ids.details.textContent.includes('yine de'));const tabs=ids.details.children[1].children, panels=ids.details.children[2].children;assert.equal(panels.length,3);assert.equal(panels[0].hidden,false);assert.equal(panels[1].hidden,true);tabs[1].onclick();assert.equal(panels[1].hidden,false);assert.equal(panels[0].hidden,true);tabs[2].onclick();assert.equal(panels[2].hidden,false);assert.equal(tabs[2].attributes['aria-pressed'],'true');assert.equal(panels[2].children[0].children.length,3);for(const p of panels[2].children[0].children.slice(1)){assert.equal(p.children.length,3);assert.equal(p.children[1].className,'example-tr');}
mq.matches=true;mq.cb();assert(ids.details.children[1].hidden);assert(ids.details.children[2].children.every(x=>!x.hidden));mq.matches=false;mq.cb();assert(!ids.details.children[1].hidden);assert(ids.details.children[2].children[2].hidden===false);ids.next.onclick();assert.notEqual(ids.word.textContent,'dennoch');ids.prev.onclick();assert.equal(ids.word.textContent,'dennoch');
ids.reveal.onclick();assert.equal(ids.details.children[2].children[0].hidden,false);await rates[2].onclick();assert.equal(ids.position.textContent,'1 / 518');
ids['test-toggle'].onclick();for(const kind of ['choice','write','listen','article','cloze','collocation']){ids['test-kind'].value=kind;ids['test-kind'].onchange();assert.equal(ids.card.hidden,false);if(['choice','article'].includes(kind))ids.choices.children[0].onclick();else{ids['answer-input'].value='x';ids['answer-form'].onsubmit({preventDefault(){}})}assert.equal(ids['test-next'].hidden,false);await ids['test-next'].onclick();}
navs[1].onclick();assert.match(ids.matches.textContent,/519 sonuç/);ids['personal-only'].checked=true;ids['personal-only'].onchange();assert.match(ids.matches.textContent,/0 sonuç/);
navs[2].onclick();assert.match(ids.stats.textContent,/Toplam kelime519/);navs[3].onclick();assert.match(ids['coach-plan'].textContent,/Bugünkü çalışma planı/);
ids['theme-toggle'].onclick();assert.equal(document.documentElement.dataset.theme,'dark');assert.equal(localStorage.getItem('deutschakademie-theme'),'dark');ids['theme-toggle'].onclick();assert.equal(document.documentElement.dataset.theme,'light');
console.log('PASS: boot, 519 cards, reveal, navigation, rating, all 6 tests, shared/personal filter, progress, coach, theme');

// Deep learning and academic modes, with mocked browser speech.
const descend=(node,fn)=>fn(node)?node:node.children.map(x=>descend(x,fn)).find(Boolean);
const get=(cl)=>descend(ids['imm-body'],x=>x.className===cl);
navs[0].onclick();ids['method-deep'].onclick();assert.equal(ids.immersive.hidden,false);assert.equal(ids['study-stage'].hidden,true);
let correct=get('imm-choices').children.find(b=>b.textContent===JSON.parse(fs.readFileSync('vocabulary-1.json','utf8')).find(w=>w.id===218)?.meaning);
if(!correct)correct=get('imm-choices').children[0];correct.onclick();
assert(get('memory-scene'));assert(get('memory-note'));assert(get('imm-family'));ids['imm-footer'].children[0].onclick();
assert.match(ids['imm-label'].textContent,/2 \/ 6/);ids['imm-footer'].children[0].onclick();assert.match(ids['imm-label'].textContent,/3 \/ 6/);
let self=get('imm-self');assert(self);self.children.find(x=>x.textContent==='Söyleyebildim').onclick();ids['imm-footer'].children[0].onclick();
let input=descend(ids['imm-body'],e=>e.tag==='input');input.value='x';ids['imm-footer'].children[0].onclick();assert(get('memory-scene'));ids['imm-footer'].children[0].onclick();
let area=descend(ids['imm-body'],e=>e.tag==='textarea');area.value='Ich lerne Deutsch.';ids['imm-footer'].children[0].onclick();assert(get('compare-box'));ids['imm-footer'].children[1].onclick();
input=descend(ids['imm-body'],e=>e.tag==='input');input.value='x';ids['imm-footer'].children[0].onclick();ids['imm-footer'].children[0].onclick();
assert.match(ids['imm-label'].textContent,/7 \/ 7|Beceri profil/);
if(ids['imm-label'].textContent.includes('7 / 7')){let opts=get('imm-choices');if(opts){opts.children[0].onclick();ids['imm-footer'].children[0].onclick()}else{let inp=descend(ids['imm-body'],e=>e.tag==='input');if(inp){inp.value='x';ids['imm-footer'].children[0].onclick();ids['imm-footer'].children[0].onclick()}else ids['imm-footer'].children[0].onclick()}}
assert.match(ids['imm-label'].textContent,/Beceri profili/);assert(get('skill-metrics'));await ids['imm-footer'].children[2].onclick();assert.match(ids['imm-label'].textContent,/1 \/ 6/);
ids['method-c1'].onclick();assert.match(ids['imm-label'].textContent,/C1/);assert(get('imm-choices')||get('imm-prompt'));ids['method-quick'].onclick();assert.equal(ids.immersive.hidden,true);
navs[2].onclick();assert(ids['skill-profile'].textContent.includes('Okuduğunu anlama'));assert(!ids['skill-profile'].textContent.includes('NaN'));
console.log('PASS: deep flow, scene, mnemonic, family, speech fallback, typing, production, adaptive retry, C1, profile and normal return');
// Academic track: original exercises and per-guest profile/attempt storage.
navs[4].onclick();
const plat=ids['flow-home'];
let tiles=descend(plat,x=>x.className==='flow-grid').children;
assert.equal(tiles.length,6);tiles[0].onclick();
let qpanel=descend(plat,x=>x.className==='flow-panel');let q=descend(qpanel,x=>x.className==='flow-choice');assert(q);q.onclick();
qpanel.children.at(-1).onclick();assert(descend(plat,x=>x.className==='flow-result'));assert.match(localStorage.getItem('deutschflow-v12-guest-attempts'),/objective/);
descend(plat,x=>x.className==='flow-result').children.at(-1).onclick();
tiles=descend(plat,x=>x.className==='flow-grid').children;tiles[2].onclick();qpanel=descend(plat,x=>x.className==='flow-panel');
const response=descend(qpanel,x=>x.tag==='textarea');response.value='Ich lerne Deutsch.';qpanel.children.at(-2).onclick();
const rubric=descend(plat,x=>x.className==='flow-rubric');assert(!rubric.hidden);rubric.children.at(-1).onclick();assert.match(localStorage.getItem('deutschflow-v12-guest-attempts'),/self/);
descend(plat,x=>x.className==='flow-result').children.at(-1).onclick();descend(plat,x=>x.className==='flow-guide-button').onclick();assert.match(plat.textContent,/Üniversite rehberi/);
console.log('PASS: academic practice, objective + self records, university guide');

// Isolated cloud profile and exercise records across two synthetic accounts.
const {createPlatform}=await import('./platform.js');
let account='test-account-a';const cloudProfiles={},cloudAttempts={};
const mockApi=async(path,opt={})=>{
 if(path.startsWith('deutschflow_profiles')){
  if(opt.method==='POST'){assert.equal(opt.body.user_id,account);cloudProfiles[account]={...opt.body};return null}
  return cloudProfiles[account]?[cloudProfiles[account]]:[];
 }
 if(path.startsWith('deutschflow_practice_attempts')){
  if(opt.method==='POST'){for(const row of opt.body){assert.equal(row.user_id,account);(cloudAttempts[account]??=[]).push(row)}return null}
  return cloudAttempts[account]||[];
 }
 throw Error(path);
};
const academy=createPlatform({user:()=>account,api:mockApi,onLanguage:async()=>{},goCards:()=>{},goToday:()=>{},goWord:()=>{},relatedWords:()=>[],stats:()=>({shared:556,personal:0,translated:556,due:0}),speak:()=>true});
await academy.load();academy.enter();
const selects=ids['flow-profile-fields'].children.map(l=>l.children[0]);selects[1].value='C1';selects[2].value='testdaf';await ids['flow-profile-save'].onclick();await new Promise(r=>setTimeout(r,5));assert.equal(cloudProfiles[account].level,'C1');assert.equal(cloudProfiles[account].goal,'testdaf');
descend(plat,x=>x.className==='flow-grid').children[0].onclick();qpanel=descend(plat,x=>x.className==='flow-panel');descend(qpanel,x=>x.className==='flow-choice').onclick();qpanel.children.at(-1).onclick();await new Promise(r=>setTimeout(r,5));assert.equal(cloudAttempts[account].length,1);
account='test-account-b';await academy.load(true);assert.equal(academy.exportData().attempts.length,0);assert.equal(academy.exportData().profile.level,'B2');
account='test-account-a';await academy.load(true);assert.equal(academy.exportData().attempts.length,1);assert.equal(academy.exportData().profile.level,'C1');
console.log('PASS: synthetic two-account cloud isolation, profile and exercise synchronization');
