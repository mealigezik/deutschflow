import {URL as SB,KEY} from './config.js';
const $=id=>document.getElementById(id);
const fields={word:'Almanca kelime',meaning:'Türkçe anlamı',explanation:'Basit Almanca açıklama',syn:'Eş / yakın anlamlılar',coll:'Kolokasyonlar',example:'Örnek cümle'};
const sessionKey='deutschakademie-supabase-session-v1';
const oauthVerifierKey='deutschakademie-google-verifier-v1';
const redirectUrl=location.origin+location.pathname;
let catalogSyncing=false, catalogReady=false;
let session=null,words=[],map=new Map(),progress={},edits={},events=[],queue=[],current=0,revealed=false,reverse=false,tab='study',libPage=1,editing=null,working=false,seen=new Set(),pending=null,test=false,chosen=null,choiceCard=null,choices=[];
const day=t=>new Intl.DateTimeFormat('sv-SE',{timeZone:'Europe/Berlin',year:'numeric',month:'2-digit',day:'2-digit'}).format(new Date(t));
const text=(el,t)=>el.textContent=t;
const make=(tag,t,cl)=>{const e=document.createElement(tag);if(t!==undefined)e.textContent=t;if(cl)e.className=cl;return e};
function report(t,err=false){text($('status'),t);$('status').classList.toggle('err',err)}
function saveSession(s){session=s;if(s){localStorage.setItem(sessionKey,JSON.stringify(s));text($('account-btn'),'Hesabım')}else{localStorage.removeItem(sessionKey);text($('account-btn'),'Giriş yap')}}
async function req(path,{method='GET',body,auth=true,prefer}={}){
 const h={'apikey':KEY,'Content-Type':'application/json'};if(auth&&session?.access_token)h.Authorization='Bearer '+session.access_token;else if(KEY.startsWith('eyJ'))h.Authorization='Bearer '+KEY;if(prefer)h.Prefer=prefer;
 let res=await fetch(SB+path,{method,headers:h,body:body===undefined?undefined:JSON.stringify(body)});
 let v=await res.json().catch(()=>null);
 if(!res.ok)throw Error(v?.msg||v?.message||v?.error_description||v?.error||('Bağlantı hatası '+res.status));return v
}
async function refresh(){if(!session?.refresh_token)throw Error('Giriş yapmalısın.');const data=await req('/auth/v1/token?grant_type=refresh_token',{method:'POST',auth:false,body:{refresh_token:session.refresh_token}});saveSession({...data,expires_at:Math.floor(Date.now()/1000)+(data.expires_in||3600)})}
async function api(path,options){if(!session)throw Error('Özel kayıt için giriş yap.');if(session.expires_at<Date.now()/1000+60)await refresh();return req('/rest/v1/'+path,options)}
async function loadCloud(){
 await api('rpc/deutschakademie_claim_migration',{method:'POST',body:{}});
 const [p,e,r]=await Promise.all([api('deutschakademie_progress?select=*'),api('deutschakademie_edits?select=card_id,data'),api('deutschakademie_reviews?select=review_id,card_id,rating,reviewed_at&order=reviewed_at.desc&limit=1000')]);
 progress=Object.fromEntries(p.map(x=>[x.card_id,x]));edits=Object.fromEntries(e.map(x=>[x.card_id,x.data]));events=r;seen=new Set();pending=null;report('Bulut kaydı aktif · Öğrenme verilerin gizli');rebuild();
}
function ensureCategories(){const select=$('category');if(!select.options.length)select.append(new Option('Tüm konular','all'));const known=new Set(Array.from(select.options,o=>o.value));for(const cat of [...new Set(words.map(w=>w.category))].sort())if(!known.has(cat))select.append(new Option(cat,cat));}
async function syncCatalog(initial=false){
 if(catalogSyncing||(!initial&&(!catalogReady||working||pending||$('edit-dialog').open)))return;
 catalogSyncing=true;
 try{
  let after=519;const additions=[];
  while(true){const rows=await req('/rest/v1/deutschakademie_cards?select=id,word,meaning,explanation,syn,coll,example,category,priority&id=gt.'+after+'&order=id.asc&limit=500',{auth:false});if(!Array.isArray(rows))throw Error('Kart kataloğu okunamadı');additions.push(...rows);if(rows.length<500)break;after=rows[rows.length-1].id;}
  if(!initial&&(working||pending||revealed||test||$('edit-dialog').open))return;
  const existing=new Set(words.map(w=>w.id));const fresh=additions.filter(w=>!existing.has(w.id));
  if(fresh.length){const previous=queue[current],wasOpen=revealed,oldChoice=chosen;words=[...words,...fresh];map=new Map(words.map(w=>[w.id,w]));ensureCategories();
   if(!initial){rebuild(previous);if(queue[current]===previous){revealed=wasOpen;chosen=oldChoice;render()}if(tab==='library')renderLibrary();if(tab==='progress')renderProgress();}
  }
  text($('catalog-status'),words.length+' kelime · '+words.filter(w=>w.id>519).length+' yeni ChatGPT kartı');catalogReady=true;
 }catch(e){text($('catalog-status'),words.length+' kelime · Yeni kartlar henüz eşitlenemedi');catalogReady=true;}
 finally{catalogSyncing=false;}
}
function resetPrivate(){progress={};edits={};events=[];seen=new Set();pending=null;rebuild()}
function actual(id){return {...map.get(id),...edits[id]}}
function rebuild(first){let mode=$('mode').value,cat=$('category').value,now=Date.now();let pool=words.filter(w=>cat==='all'||w.category===cat);
 if(mode==='new')pool=pool.filter(w=>w.id>519&&!progress[w.id]).sort((a,b)=>b.id-a.id);
 if(mode==='weak')pool=pool.filter(w=>progress[w.id]&&(progress[w.id].lapses>0||progress[w.id].last_rating==='hard')).sort((a,b)=>progress[b.id].lapses-progress[a.id].lapses);
 if(mode==='due')pool=pool.filter(w=>progress[w.id]&&Number(progress[w.id].due_at)<=now).sort((a,b)=>Number(progress[a.id].due_at)-Number(progress[b.id].due_at));
 if(mode==='today'){let todayIds=new Set(events.filter(e=>day(e.reviewed_at)===day(now)).map(e=>e.card_id));let fresh=words.filter(w=>progress[w.id]&&progress[w.id].attempts===1&&todayIds.has(w.id)).length;const due=pool.filter(w=>progress[w.id]&&Number(progress[w.id].due_at)<=now);pool=[...due,...pool.filter(w=>!progress[w.id]).sort((a,b)=>(b.id>519)-(a.id>519)||(a.id>519&&b.id>519?b.id-a.id:0)).slice(0,Math.max(0,20-fresh))]}
 queue=pool.map(w=>w.id).filter(id=>!seen.has(id));current=first&&queue.includes(first)?queue.indexOf(first):0;revealed=false;chosen=null;choiceCard=null;render();
}
function render(){
 let id=queue[current],w=actual(id),p=progress[id],empty=!id;
 for(const node of ['card','reveal','prev','next','edit','reverse'])$(node).hidden=empty;
 $('empty').hidden=!empty;$('grades').hidden=empty||!revealed||tab!=='study'||test;$('choices').hidden=empty||!test;$('test-next').hidden=empty||!test||chosen===null;
 $('prev').disabled=current<=0||working||!!pending;$('next').disabled=current>=queue.length-1||working||!!pending;
 if(empty){text($('position'),'0 / 0');$('position-bar').style.width='0%';return}
 text($('position'),(current+1)+' / '+queue.length);$('position-bar').style.width=(current+1)/queue.length*100+'%';text($('tag'),w.category);
 text($('word'),reverse&&!revealed?w.meaning:w.word);text($('side-label'),revealed?'CEVAP':reverse?'TÜRKÇE':'DEUTSCH · ALMANCA');text($('card-number'),'#'+id);text($('level'),p?p.stage>=3?'Öğrenildi':p.last_rating==='again'?'Tekrar gerekli':'Öğreniliyor':'Yeni');
 $('card').classList.toggle('open',revealed);$('details').hidden=!revealed;$('reveal').hidden=revealed||test;text($('reverse'),reverse?'TR → DE':'DE → TR');text($('gesture-hint'),revealed?'Dokun veya aşağı kaydır: gizle':'Dokun veya yukarı kaydır: cevabı aç');
 if(test){if(choiceCard!==id){choiceCard=id;chosen=null;const pool=words.filter(x=>x.id!==id&&actual(x.id).meaning!==w.meaning&&actual(x.id).word!==w.word);choices=[id];while(choices.length<4&&pool.length){let item=pool.splice(Math.floor(Math.random()*pool.length),1)[0];choices.push(item.id)}choices.sort(()=>Math.random()-.5)}$('choices').replaceChildren();for(const cid of choices){let item=actual(cid),b=make('button',reverse?item.word:item.meaning,'choice');b.disabled=chosen!==null;if(chosen!==null){if(cid===id)b.classList.add('correct');else if(cid===chosen)b.classList.add('wrong')}b.onclick=()=>{chosen=cid;revealed=true;render()};$('choices').append(b)}$('test-next').hidden=chosen===null;$('test-next').textContent=chosen===id?'Doğru · Sonraki soru':'Yanlış · Sonraki soru';text($('gesture-hint'),'Doğru seçeneği işaretle.')}
 if(revealed){let d=$('details');d.replaceChildren(make('p',w.meaning,'meaning'));for(const [k,l] of [['explanation','Einfach erklärt · Basit Almanca'],['syn','Synonyme · Eş / yakın anlamlılar'],['coll','Kollokationen · Kelime birliktelikleri'],['example','Beispielsatz · Örnek cümle']]){let box=make('div',undefined,'detail');box.append(make('b',l),make('p',w[k]||'—'));d.append(box)}}
}
function move(delta){if(working||pending)return;let i=current+delta;if(i>=0&&i<queue.length){current=i;revealed=false;chosen=null;choiceCard=null;render();window.scrollTo({top:0,behavior:'instant'})}}
function reveal(open=!revealed){if(!queue.length||working||test)return;revealed=open;render()}
function setTab(t){tab=t;for(const e of document.querySelectorAll('.screen'))e.hidden=e.id!==t;for(const b of document.querySelectorAll('nav button'))b.classList.toggle('selected',b.dataset.tab===t);if(t==='library')renderLibrary();if(t==='progress')renderProgress();render();window.scrollTo(0,0)}
function localRate(old,rating){let stage=old?.stage||0,next=rating==='again'?Math.max(0,stage-1):rating==='hard'?Math.max(1,stage):Math.min(7,stage+(rating==='easy'?2:1));return {attempts:(old?.attempts||0)+1,correct:(old?.correct||0)+(['good','easy'].includes(rating)?1:0),lapses:(old?.lapses||0)+(rating==='again'?1:0),stage:next,due_at:Date.now()+(rating==='again'?600000:rating==='hard'?86400000:[0,1,3,7,14,30,60,90][next]*86400000),last_rating:rating}}
async function grade(rating){if(working||!revealed||!queue.length)return;const id=queue[current];if(pending&&(pending.card!==id||pending.rating!==rating)){report('Önce kaydedilemeyen değerlendirmeyi yeniden dene.',true);return}working=true;document.querySelectorAll('[data-rate]').forEach(x=>x.disabled=true);
 try{if(session){pending??={card:id,rating,eventId:crypto.randomUUID()};const value=await api('rpc/deutschakademie_review',{method:'POST',body:{p_card:id,p_rating:rating,p_event:pending.eventId}});progress[id]=value;events.unshift({review_id:pending.eventId,card_id:id,rating,reviewed_at:new Date().toISOString()});pending=null;report('Bulut kaydı aktif · Değerlendirme kaydedildi.')}else{progress[id]=localRate(progress[id],rating);events.unshift({card_id:id,rating,reviewed_at:new Date().toISOString()});report('Deneme modu · Kalıcı takip için giriş yap.')}
 seen.add(id);queue.splice(current,1);if(current>=queue.length)current=Math.max(0,queue.length-1);revealed=false;chosen=null;choiceCard=null;window.scrollTo(0,0)
 }catch(e){report('Kaydedilemedi: '+e.message,true)}finally{working=false;document.querySelectorAll('[data-rate]').forEach(x=>x.disabled=false);render()}
}
function renderLibrary(){let query=$('search').value.toLocaleLowerCase('de-DE');let list=words.filter(w=>Object.values(actual(w.id)).join(' ').toLocaleLowerCase('de-DE').includes(query));let pages=Math.max(1,Math.ceil(list.length/25));libPage=Math.min(libPage,pages);let wrap=$('word-list');wrap.replaceChildren();for(const obj of list.slice((libPage-1)*25,libPage*25)){const w=actual(obj.id),row=make('div',undefined,'row'),open=make('button',undefined,'open-word'),edit=make('button','✎','edit-word');open.append(make('b',w.word),make('small',w.meaning));open.onclick=()=>{$('mode').value='all';$('category').value='all';seen=new Set();rebuild(w.id);setTab('study')};edit.setAttribute('aria-label',w.word+' düzenle');edit.onclick=()=>openEdit(w.id);row.append(open,edit);wrap.append(row)}text($('matches'),list.length+' sonuç');text($('lib-page'),libPage+' / '+pages);$('lib-prev').disabled=libPage===1;$('lib-next').disabled=libPage===pages}
function renderProgress(){const vals=Object.values(progress).filter(p=>map.has(p.card_id)),total=vals.reduce((s,p)=>s+Number(p.attempts),0),correct=vals.reduce((s,p)=>s+Number(p.correct),0),stats=$('stats');stats.replaceChildren();for(const [l,n] of [['Toplam kelime',words.length],['Çalışılan',vals.length],['Öğrenildi',vals.filter(p=>p.stage>=3).length],['Tekrar zamanı',vals.filter(p=>p.due_at<=Date.now()).length],['Doğruluk',total?Math.round(correct/total*100)+'%':'0%'],['Toplam değerlendirme',total]]){let b=make('div',undefined,'stat');b.append(make('small',l),make('strong',n));stats.append(b)}const dates=Array.from({length:7},(_,i)=>new Date(Date.now()-(6-i)*864e5));let counts=dates.map(t=>events.filter(e=>day(e.reviewed_at)===day(t)).length),max=Math.max(1,...counts);$('chart').replaceChildren();dates.forEach((t,i)=>{let b=make('div');let bar=make('i');bar.style.height=Math.round(counts[i]/max*85)+'%';b.append(make('span',counts[i]),bar,make('small',t.toLocaleDateString('tr-TR',{weekday:'short',timeZone:'Europe/Berlin'})));$('chart').append(b)});$('weak-list').replaceChildren();let weak=vals.filter(p=>p.lapses>0||p.last_rating==='hard').sort((a,b)=>b.lapses-a.lapses).slice(0,12);if(!weak.length)$('weak-list').append(make('p','Henüz zor kelime kaydı yok.','muted'));for(const p of weak){let w=actual(p.card_id),b=make('button',undefined,'open-word');b.append(make('b',w.word),make('small',w.meaning));b.onclick=()=>{$('mode').value='all';$('category').value='all';seen=new Set();rebuild(w.id);setTab('study')};let row=make('div',undefined,'row');row.append(b,make('span',p.lapses+' yanlış'));$('weak-list').append(row)}}
function openEdit(id){editing=id;let box=$('edit-fields');box.replaceChildren();let w=actual(id);for(const [k,label] of Object.entries(fields)){let l=make('label',label),f=make(k==='word'?'input':'textarea');f.name=k;f.value=w[k]||'';f.required=['word','meaning','explanation','coll'].includes(k);f.maxLength=4000;if(k!=='word')f.rows=2;l.append(f);box.append(l)}text($('edit-error'),'');$('edit-dialog').showModal()}
$('edit-form').onsubmit=async e=>{e.preventDefault();const btn=e.submitter;btn.disabled=true;let data=Object.fromEntries(new FormData(e.target));try{if(session){await api('deutschakademie_edits?on_conflict=user_id,card_id',{method:'POST',prefer:'resolution=merge-duplicates,return=minimal',body:{user_id:session.user.id,card_id:editing,data}});report('Kelime değişikliği buluta kaydedildi.')}else report('Deneme modu · Değişiklik kalıcı değildir.');edits[editing]=data;$('edit-dialog').close();render();if(tab==='library')renderLibrary()}catch(e){text($('edit-error'),'Kaydedilemedi: '+e.message)}finally{btn.disabled=false}};
$('original').onclick=()=>{let w=map.get(editing);for(let k of Object.keys(fields))$('edit-form').elements[k].value=w[k]};
for(const b of document.querySelectorAll('dialog .close'))b.onclick=()=>b.closest('dialog').close();
async function checkGoogle(){
 const b=$('google-login');b.disabled=true;text($('google-status'),'Google bağlantısı kontrol ediliyor…');
 try{const settings=await req('/auth/v1/settings',{auth:false});b.disabled=!settings?.external?.google;text($('google-status'),b.disabled?'Google bağlantısı henüz etkinleştirilmedi.':'Google hesabınla giriş yap. Şifren bu uygulamaya girilmez.')}
 catch{ text($('google-status'),'Google bağlantısı şu anda doğrulanamadı. Bağlantını kontrol edip tekrar dene.')}
}
const base64url=bytes=>btoa(String.fromCharCode(...bytes)).replace(/\+/g,'-').replace(/\//g,'_').replace(/=+$/,'');
$('google-login').onclick=async()=>{
 const b=$('google-login');b.disabled=true;
 try{
  const verifier=base64url(crypto.getRandomValues(new Uint8Array(32)));
  const challenge=base64url(new Uint8Array(await crypto.subtle.digest('SHA-256',new TextEncoder().encode(verifier))));
  sessionStorage.setItem(oauthVerifierKey,verifier);
  const u=new URL(SB+'/auth/v1/authorize');
  u.search=new URLSearchParams({provider:'google',redirect_to:redirectUrl,code_challenge:challenge,code_challenge_method:'s256',scopes:'openid email profile'}).toString();
  location.replace(u.toString());
 }catch(e){b.disabled=false;text($('google-status'),'Google girişi başlatılamadı: '+e.message)}
};
async function finishGoogle(){
 const p=new URLSearchParams(location.search),code=p.get('code'),error=p.get('error_description')||p.get('error');
 if(!code&&!error)return false;
 history.replaceState(null,'',redirectUrl);
 const verifier=sessionStorage.getItem(oauthVerifierKey);sessionStorage.removeItem(oauthVerifierKey);
 if(error)throw Error('Google girişi tamamlanamadı: '+error);
 if(!verifier)throw Error('Google giriş oturumu süresi doldu. Tekrar giriş yap.');
 const data=await req('/auth/v1/token?grant_type=pkce',{method:'POST',auth:false,body:{auth_code:code,code_verifier:verifier}});
 if(!data?.access_token||!data?.refresh_token)throw Error('Google giriş oturumu alınamadı.');
 saveSession({...data,expires_at:Math.floor(Date.now()/1000)+(data.expires_in||3600)});
 return true;
}
function accountDialog(){let active=!!session;$('login-fields').hidden=active;$('logout').hidden=!active;text($('auth-message'),active?'Giriş yapıldı: '+(session.user?.email||''):'');$('account').showModal();if(!active)checkGoogle()}
$('account-btn').onclick=accountDialog;
$('logout').onclick=async()=>{try{await req('/auth/v1/logout',{method:'POST'})}catch{}saveSession(null);resetPrivate();$('account').close();report('Deneme modu · Kalıcı takip için giriş yap.')};
$('test-toggle').onclick=()=>{if(working||pending)return;test=!test;revealed=false;chosen=null;choiceCard=null;$('test-toggle').textContent=test?'Kart':'Test';$('test-toggle').setAttribute('aria-pressed',String(test));render()};$('test-next').onclick=()=>{if(chosen!==null)grade(chosen===queue[current]?'good':'again')};$('prev').onclick=()=>move(-1);$('next').onclick=()=>move(1);$('reveal').onclick=()=>reveal(true);$('reverse').onclick=()=>{reverse=!reverse;revealed=false;chosen=null;choiceCard=null;render()};$('edit').onclick=()=>openEdit(queue[current]);$('all').onclick=()=>{$('mode').value='all';$('category').value='all';seen=new Set();rebuild()};$('shuffle').onclick=()=>{if(!working&&!pending&&queue.length){current=Math.floor(Math.random()*queue.length);revealed=false;chosen=null;choiceCard=null;render()}};
$('mode').onchange=$('category').onchange=()=>{if(!pending){seen=new Set();rebuild()}};$('speak').onclick=e=>{e.stopPropagation();if('speechSynthesis' in window){speechSynthesis.cancel();let u=new SpeechSynthesisUtterance(actual(queue[current]).word);u.lang='de-DE';speechSynthesis.speak(u)}};
let start=null,skip=false;const zone=$('swipe-zone');zone.onpointerdown=e=>{if(e.target.closest('button')||e.button!==0||working)return;start={x:e.clientX,y:e.clientY,id:e.pointerId};skip=false;zone.setPointerCapture(e.pointerId)};zone.onpointermove=e=>{if(!start||e.pointerId!==start.id)return;let x=e.clientX-start.x,y=e.clientY-start.y;if(Math.max(Math.abs(x),Math.abs(y))>12)skip=true;zone.style.transform='translate('+Math.max(-55,Math.min(55,x*.3))+'px,'+Math.max(-28,Math.min(28,y*.2))+'px)'};zone.onpointerup=e=>{if(!start)return;let x=e.clientX-start.x,y=e.clientY-start.y;start=null;zone.style.transform='';if(Math.max(Math.abs(x),Math.abs(y))<42)return;skip=true;if(Math.abs(x)>Math.abs(y))move(x>0?-1:1);else reveal(y<0)};zone.onpointercancel=()=>{start=null;skip=true;zone.style.transform=''};zone.onclick=e=>{if(skip){skip=false;return}if(!e.target.closest('button'))reveal()};zone.onkeydown=e=>{if(e.target!==zone)return;switch(e.key){case 'ArrowLeft':move(-1);break;case 'ArrowRight':move(1);break;case 'ArrowUp':reveal(true);break;case 'ArrowDown':reveal(false);break;case ' ':case 'Enter':reveal();break;default:return}e.preventDefault()};
document.querySelectorAll('[data-rate]').forEach(b=>b.onclick=()=>grade(b.dataset.rate));document.querySelectorAll('nav [data-tab]').forEach(b=>b.onclick=()=>setTab(b.dataset.tab));$('search').oninput=()=>{libPage=1;renderLibrary()};$('lib-prev').onclick=()=>{libPage--;renderLibrary()};$('lib-next').onclick=()=>{libPage++;renderLibrary()};$('export').onclick=()=>{let a=make('a');let blob=new Blob([JSON.stringify({progress,edits,events,exportedAt:new Date().toISOString()},null,2)],{type:'application/json'});a.href=URL.createObjectURL(blob);a.download='deutschakademie-progress.json';a.click();setTimeout(()=>URL.revokeObjectURL(a.href),1000)};
function readSavedSession(){try{return JSON.parse(localStorage.getItem(sessionKey))}catch{return null}}
async function restoreGoogleOrSavedSession(){
 let callbackError=null;
 try{await finishGoogle()}catch(e){callbackError=e}
 // OAuth callbacks are single-use: a duplicate callback must not discard an existing session.
 const saved=session||readSavedSession();
 if(saved?.refresh_token){
  saveSession(saved);
  try{await loadCloud();return}catch(firstError){
   try{await refresh();await loadCloud();return}catch(e){
    // If a concurrent tab refreshed the session, keep the newer credentials.
    const latest=readSavedSession();
    if(latest?.refresh_token&&latest.refresh_token!==saved.refresh_token&&latest.refresh_token!==session?.refresh_token){
     saveSession(latest);
     try{await loadCloud();return}catch{}
    }
    saveSession(null);resetPrivate();report('Bulut bağlantısı kurulamadı. Tekrar giriş yap.',true);return;
   }
  }
 }
 if(callbackError){report('Google giriş bağlantısı kullanılmış veya süresi dolmuş. Giriş yap > Google ile giriş yap seçeneğine tekrar bas.',true);return}
 report('Deneme modu · Kalıcı ilerleme için giriş yap.')
}
async function boot(){
 try{
  const sets=await Promise.all(Array.from({length:6},(_,i)=>fetch('vocabulary-'+(i+1)+'.json?v=1').then(r=>{if(!r.ok)throw Error('Kelime listesi yüklenemedi');return r.json()})));
  words=sets.flat();map=new Map(words.map(w=>[w.id,w]));
  ensureCategories();await syncCatalog(true);rebuild();await restoreGoogleOrSavedSession();
  window.addEventListener('focus',()=>syncCatalog());document.addEventListener('visibilitychange',()=>{if(!document.hidden)syncCatalog()});setInterval(()=>{if(!document.hidden)syncCatalog()},60000);
 }catch(e){report(e.message,true)}
}
boot();
