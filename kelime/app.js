import {uiText as U, setUiLanguage, applyStaticUI, setUiBundle} from './localization.js';
import {createPlatform} from './platform.js?v=14';
import {tr as translate,LANGS} from './locale.js';
import {rate,exercise,matches} from './learning.js';
import {createImmersive,metrics,renderMetrics,SKILLS,cleanWord} from './immersive.js?v=13';
import {URL as SB,KEY} from './config.js';
const $=id=>document.getElementById(id);
let language='tr', translations={},languageEpoch=0;
const L=k=>translate(language,k);
const fields={word:'Almanca kelime',meaning:'Türkçe anlamı',explanation:'Basit Almanca açıklama',syn:'Eş / yakın anlamlılar',coll:'Kolokasyonlar',example:'2 örnek cümle (Almanca = Türkçe; araya boş satır)'};
const sessionKey='deutschakademie-supabase-session-v1';
const oauthVerifierKey='deutschakademie-google-verifier-v1';
const redirectUrl=location.origin+location.pathname;
let catalogSyncing=false, catalogReady=false, adding=false, quiz=null, syncing=false, ready=false, selectedOption=null;
const snapshotKey=()=>session?.user?.id?'deutschakademie-v6-'+session.user.id:null;
const read=(k,f)=>{try{return JSON.parse(localStorage.getItem(k))??f}catch{return f}};
const put=(k,v)=>{if(k)localStorage.setItem(k,JSON.stringify(v))};
const retiredCardIds=new Set([54,541]);
const outbox=()=>read(snapshotKey()+'-outbox',[]).filter(item=>!retiredCardIds.has(Number(item.p_card)));
let studyMethod='quick',returnToQuick=false,skillEvents=[],enrichment={},skillSyncs=new Map();
const adaptiveKey=()=>session?.user?.id?'deutschakademie-adaptive-'+session.user.id:'deutschakademie-adaptive-guest';
const skillKey=(user)=>'deutschakademie-skills-'+user;
const skillOutbox=(user)=>read(skillKey(user)+'-outbox',[]);
function mergeSkills(...groups){return [...new Map(groups.flat().filter(x=>x&&x.attempt_id).map(e=>[e.attempt_id,e])).values()]}
function cacheSkills(user){if(session?.user?.id===user)put(skillKey(user),skillEvents)}
function restoreSkills(user){skillEvents=user?mergeSkills(read(skillKey(user),[]),skillOutbox(user)):[];$('adaptive-toggle').checked=read(adaptiveKey(),true)}
async function flushSkills(user=session?.user?.id){
 if(!user||session?.user?.id!==user)return;
 if(skillSyncs.has(user))return skillSyncs.get(user);
 const promise=(async()=>{
  while(session?.user?.id===user){const rows=skillOutbox(user).slice(0,100);if(!rows.length)break;
   await api('deutschakademie_skill_attempts?on_conflict=user_id,attempt_id',{method:'POST',prefer:'resolution=ignore-duplicates,return=minimal',body:rows});
   const ids=new Set(rows.map(r=>r.attempt_id));put(skillKey(user)+'-outbox',skillOutbox(user).filter(r=>!ids.has(r.attempt_id)));
  }
 })();
 skillSyncs.set(user,promise);try{await promise}finally{skillSyncs.delete(user)}
}
async function loadSkills(){
 const user=session?.user?.id;if(!user)return;restoreSkills(user);
 try{await flushSkills(user);const rows=[];let offset=0;
  while(session?.user?.id===user){const page=await api('deutschakademie_skill_attempts?select=attempt_id,card_id,skill,success,evidence,mode,attempted_at,user_id&order=attempt_id.asc&limit=1000&offset='+offset);if(!Array.isArray(page))throw Error(U('Beceri kayıtları alınamadı'));rows.push(...page);if(page.length<1000)break;offset+=page.length}
  if(session?.user?.id===user){skillEvents=mergeSkills(rows,skillOutbox(user),skillEvents);cacheSkills(user)}
 }catch(e){if(session?.user?.id===user)report(U('Beceri kayıtları cihazda saklanıyor; bulut eşitlemesi bekliyor.'),true)}
}
function recordSkill(card,skill,success,evidence,mode){
 const user=session?.user?.id;const row={attempt_id:crypto.randomUUID(),card_id:card,skill,success:!!success,evidence,mode,attempted_at:new Date().toISOString()};
 if(user)row.user_id=user;skillEvents.push(row);
 if(user){put(skillKey(user)+'-outbox',[...skillOutbox(user),row]);cacheSkills(user);flushSkills(user).catch(()=>{if(session?.user?.id===user)report(U('Beceri kaydı cihazda; bulut eşitlemesi bekliyor.'),true)})}
}
async function saveMnemonic(id,note){
 if(!map.has(id))throw Error(U('Kart bulunamadı'));
 const data={...(edits[id]||{}),mnemonic:note};
 const user=session?.user?.id;if(user)await api('deutschakademie_edits?on_conflict=user_id,card_id',{method:'POST',prefer:'resolution=merge-duplicates,return=minimal',body:{user_id:user,card_id:id,data}});
 if(user!==session?.user?.id)throw Error(U('Hesap değişti.'));edits[id]=data;snapshot();return session?U('Hafıza ipucun hesabına kaydedildi.'):U('Deneme modunda kaydedildi; kalıcılık için giriş yap.')
}
function speakGerman(value){
 if(!value||!('speechSynthesis' in window)||typeof SpeechSynthesisUtterance==='undefined')return false;
 window.speechSynthesis.cancel();const u=new SpeechSynthesisUtterance(value);u.lang='de-DE';const voices=window.speechSynthesis.getVoices();const v=voices.find(x=>x.lang.toLowerCase().startsWith('de-de')&&x.localService)||voices.find(x=>x.lang.toLowerCase().startsWith('de'));if(v)u.voice=v;u.rate=.9;window.speechSynthesis.speak(u);return true;
}

function snapshot(){if(session)put(snapshotKey(),{progress,edits,events,personal:words.filter(w=>w.owner_id)})}
function ownCards(rows){words=[...words.filter(w=>!w.owner_id),...rows];map=new Map(words.map(w=>[w.id,w]));ensureCategories();text($('catalog-status'),words.filter(w=>!w.owner_id).length+U(' ortak kelime')+(words.some(w=>w.owner_id)?' + '+words.filter(w=>w.owner_id).length+U(' kişisel'):''))}
function offlineRestore(){const snap=read(snapshotKey(),null);if(!snap)return false;restoreSkills(session.user.id);imm.reset();ownCards(snap.personal);({progress,edits,events}=snap);rebuild();report(U('Çevrimdışı · ')+outbox().length+U(' değerlendirme eşitlenmeyi bekliyor'));return true}
async function flushReviews(){if(!session)return;for(const item of outbox()){await api('rpc/deutschakademie_review_v2',{method:'POST',body:item});put(snapshotKey()+'-outbox',outbox().filter(x=>x.p_event!==item.p_event))}}
let session=null,words=[],map=new Map(),progress={},edits={},events=[],queue=[],current=0,revealed=false,reverse=false,tab='study',libPage=1,editing=null,working=false,seen=new Set(),pending=null,test=false,chosen=null,choiceCard=null,choices=[];
const day=t=>new Intl.DateTimeFormat('sv-SE',{timeZone:'Europe/Berlin',year:'numeric',month:'2-digit',day:'2-digit'}).format(new Date(t));
const text=(el,t)=>el.textContent=t;
const make=(tag,t,cl)=>{const e=document.createElement(tag);if(t!==undefined)e.textContent=t;if(cl)e.className=cl;return e};
function report(t,err=false){text($('status'),t);$('status').classList.toggle('err',err);text($('study-notice'),err?t:'');$('study-notice').hidden=!err}
function saveSession(s){session=s;if(s){localStorage.setItem(sessionKey,JSON.stringify(s));text($('account-btn'),translate(language,'account'))}else{localStorage.removeItem(sessionKey);text($('account-btn'),translate(language,'signIn'))}}
async function req(path,{method='GET',body,auth=true,prefer}={}){
 const h={'apikey':KEY,'Content-Type':'application/json'};if(auth&&session?.access_token)h.Authorization='Bearer '+session.access_token;else if(KEY.startsWith('eyJ'))h.Authorization='Bearer '+KEY;if(prefer)h.Prefer=prefer;
 let res;try{res=await fetch(SB+path,{method,headers:h,body:body===undefined?undefined:JSON.stringify(body)})}catch(e){const err=Error(U('İnternet bağlantısı yok'));err.network=true;throw err}
 let v=await res.json().catch(()=>null);
 if(!res.ok)throw Error(v?.msg||v?.message||v?.error_description||v?.error||(U('Bağlantı hatası ')+res.status));return v
}
async function refresh(){if(!session?.refresh_token)throw Error(U('Giriş yapmalısın.'));const data=await req('/auth/v1/token?grant_type=refresh_token',{method:'POST',auth:false,body:{refresh_token:session.refresh_token}});saveSession({...data,expires_at:Math.floor(Date.now()/1000)+(data.expires_in||3600)})}
async function api(path,options){if(!session)throw Error(U('Özel kayıt için giriş yap.'));if(session.expires_at<Date.now()/1000+60)await refresh();return req('/rest/v1/'+path,options)}
async function loadCloud(){
 await api('rpc/deutschakademie_claim_migration',{method:'POST',body:{}});await flushReviews();
 const own=await api('deutschakademie_cards?owner_id=eq.'+session.user.id+'&select=id,word,meaning,explanation,syn,coll,example,category,priority,owner_id&order=id.asc&limit=1000');ownCards(own);
 const [p,e,r]=await Promise.all([api('deutschakademie_progress?select=*'),api('deutschakademie_edits?select=card_id,data'),api('deutschakademie_reviews?select=review_id,card_id,rating,reviewed_at&order=reviewed_at.desc&limit=1000')]);
 progress=Object.fromEntries(p.map(x=>[x.card_id,x]));edits=Object.fromEntries(e.map(x=>[x.card_id,x.data]));events=r;seen=new Set();pending=null;snapshot();report(U('Bulut kaydı aktif · Öğrenme verilerin gizli'));await loadSkills();imm.reset();rebuild();if(ready)await platform.load(true);
}
function ensureCategories(){const select=$('category'),previous=select.value;select.replaceChildren(new Option(U('Tüm konular'),'all'));for(const cat of [...new Set(words.map(w=>w.category))].sort())select.append(new Option(cat==='ChatGPT · Yeni kelimeler'?U('Yeni kelimeler'):U(cat),cat));if([...select.options].some(o=>o.value===previous))select.value=previous;}
async function syncCatalog(initial=false){
 if(catalogSyncing||(!initial&&(!catalogReady||working||pending||studyMethod!=='quick'||$('edit-dialog').open)))return;
 catalogSyncing=true;
 try{
  let after=519;const additions=[];
  while(true){const rows=await req('/rest/v1/deutschakademie_cards?select=id,word,meaning,explanation,syn,coll,example,category,priority&owner_id=is.null&id=gt.'+after+'&order=id.asc&limit=500',{auth:false});if(!Array.isArray(rows))throw Error(U('Kart kataloğu okunamadı'));additions.push(...rows);if(rows.length<500)break;after=rows[rows.length-1].id;}
  if(!initial&&(working||pending||revealed||test||$('edit-dialog').open))return;
  const latestCards=additions.filter(w=>!retiredCardIds.has(w.id));put('deutschakademie-public-v6',latestCards);const existing=new Set(words.map(w=>w.id));const fresh=latestCards.filter(w=>!existing.has(w.id));const latest=new Map(latestCards.map(w=>[w.id,w]));const remaining=words.filter(w=>!retiredCardIds.has(w.id)&&(w.owner_id||w.id<=519||latest.has(w.id)));
  if(remaining.length!==words.length||fresh.length||latestCards.some(w=>JSON.stringify(map.get(w.id))!==JSON.stringify(w))){const previous=queue[current],wasOpen=revealed,oldChoice=chosen;words=[...remaining.map(w=>latest.get(w.id)||w),...fresh];map=new Map(words.map(w=>[w.id,w]));ensureCategories();
   if(!initial){rebuild(previous);if(queue[current]===previous){revealed=wasOpen;chosen=oldChoice;render()}if(tab==='library')renderLibrary();if(tab==='progress')renderProgress();if(tab==='path')platform.refresh();}
  }
  text($('catalog-status'),words.filter(w=>!w.owner_id).length+U(' ortak kelime')+(words.some(w=>w.owner_id)?' + '+words.filter(w=>w.owner_id).length+U(' kişisel'):''));catalogReady=true;
 }catch(e){text($('catalog-status'),words.length+U(' kelime · Yeni kartlar henüz eşitlenemedi'));catalogReady=true;}
 finally{catalogSyncing=false;}
}
function resetPrivate(){restoreSkills(null);returnToQuick=false;imm.reset();ownCards([]);progress={};edits={};events=[];seen=new Set();pending=null;rebuild()}
function actual(id){return {...map.get(id),...edits[id]}}
function displayed(id){
 const w=actual(id);if(!w.id)return w;const localized=edits[id]?.localized?.[language];if(localized)return {...w,...localized,_language:language};if(w.owner_id&&edits[id]?.meaningLanguage===language)return {...w,_language:language}; if(language==='tr'&&(!w.owner_id||!edits[id]?.meaningLanguage||edits[id].meaningLanguage==='tr'))return {...w,...(edits[id]?.localized?.tr||{}),_language:'tr'};
 const row=translations[id];const match=row&&!w.owner_id&&row.word===w.word&&row.source===w.meaning&&row.originalExample===w.example&&row.meaning;
 if(match)return {...w,meaning:row.meaning,example:row.example,syn:localSynonyms(w.syn),_language:language};
 return {...w,meaning:w.explanation||w.word,example:examplePairs(w.example).map(([de])=>de).join('\n\n'),syn:localSynonyms(w.syn),_language:'de',_pending:true};
}
function localSynonyms(s){return String(s||'').replace(/\((?:bağlama göre|dolaylı kanıt|kişi anlamında|eşdeğer terim|genel rahatsızlık|iptal edilmek|işlevini yitirmek|gerçekleşmemek|isabet bağlamında)\)/gi,'').replace(/ +;/g,';')}
async function setLanguage(lang){
 const seq=++languageEpoch;language=LANGS[lang]?lang:'tr';translations={};setUiLanguage(language);setUiBundle(language,{});applyStaticUI();
 if(language!=='tr'){try{const r=await fetch('translations/'+language+'.json?v=14',{cache:'no-cache'});if(r.ok){const v=await r.json();if(seq===languageEpoch&&v&&v.cards){translations=v.cards;setUiBundle(language,v.ui||{},v.family||{})}}}catch{}}
 if(seq!==languageEpoch)return;
 document.documentElement.lang=language;document.documentElement.dir=['ar','fa'].includes(language)?'rtl':'ltr';applyStaticUI(); ensureCategories(); applyTheme(document.documentElement.dataset.theme||'light');for(const e of document.querySelectorAll('[data-flow-i]'))text(e,L(e.dataset.flowI));
 text($('account-btn'),L(session?'account':'signIn'));text($('reveal'),L('answer'));text($('speak').querySelector('span'),L('listen'));
 for(const b of document.querySelectorAll('[data-rate]')){const sub=b.querySelector('small');b.textContent=L(b.dataset.rate);b.append(sub)}
 imm.reset();rebuild(queue[current]);if(tab==='library')renderLibrary();if(tab==='progress')renderProgress();if(tab==='coach')renderCoach();text($('catalog-status'),words.filter(w=>!w.owner_id).length+U(' ortak kelime')+(words.some(w=>w.owner_id)?' + '+words.filter(w=>w.owner_id).length+U(' kişisel'):'')); report(session?U('Bulut kaydı aktif · Öğrenme verilerin gizli'):U('Deneme modu · Kalıcı takip için giriş yap.'));
}
function rebuild(first){let mode=$('mode').value,cat=$('category').value,now=Date.now();let pool=words.filter(w=>cat==='all'||w.category===cat);
 if(mode==='personal')pool=pool.filter(w=>w.owner_id);
 if(test)pool=pool.filter(w=>{const d=displayed(w.id);return !d._pending&&exercise(d,$('test-kind').value,reverse)});
 if(mode==='new')pool=pool.filter(w=>w.id>519&&!progress[w.id]).sort((a,b)=>b.id-a.id);
 if(mode==='weak'){const missed=new Map();for(const e of skillEvents)if(!e.success)missed.set(e.card_id,(missed.get(e.card_id)||0)+1);pool=pool.filter(w=>(progress[w.id]&&(progress[w.id].lapses>0||progress[w.id].last_rating==='hard'))||missed.has(w.id)).sort((a,b)=>(Number(progress[b.id]?.lapses||0)+(missed.get(b.id)||0))-(Number(progress[a.id]?.lapses||0)+(missed.get(a.id)||0)))}
 if(mode==='due')pool=pool.filter(w=>progress[w.id]&&Number(progress[w.id].due_at)<=now).sort((a,b)=>Number(progress[a.id].due_at)-Number(progress[b.id].due_at));
 if(mode==='today'){let todayIds=new Set(events.filter(e=>day(e.reviewed_at)===day(now)).map(e=>e.card_id));let fresh=words.filter(w=>progress[w.id]&&progress[w.id].attempts===1&&todayIds.has(w.id)).length;const due=pool.filter(w=>progress[w.id]&&Number(progress[w.id].due_at)<=now);pool=[...due,...pool.filter(w=>!progress[w.id]).sort((a,b)=>(b.id>519)-(a.id>519)||(a.id>519&&b.id>519?b.id-a.id:0)).slice(0,Math.max(0,20-fresh))]}
 queue=pool.map(w=>w.id).filter(id=>!seen.has(id));current=first&&queue.includes(first)?queue.indexOf(first):0;revealed=false;chosen=null;choiceCard=null;render();
}
let renderedId=null,renderedRevealed=false,renderedTest=false,detailTab='explain',detailScroll=0;
const wideAnswer=matchMedia('(min-width:1000px) and (min-height:740px)');
wideAnswer.addEventListener('change',()=>{if(revealed&&studyMethod==='quick')render()});
function examplePairs(value){
 return String(value||'').trim().split(/\n\s*\n|\s+\/\s+/).filter(Boolean).map(block=>{
  const parts=block.split(/\s+=\s+|\s+-\s+|\n/);return [parts.shift().trim(),parts.join(' ').trim()];
 });
}
function renderExamples(value){
 const box=make('div',undefined,'detail examples');box.append(make('b','Beispielsätze · '+L('examples')));
 const pairs=examplePairs(value);
 if(!pairs.length)box.append(make('p','—'));
 for(const [i,[de,tr]] of pairs.entries()){const p=make('p',undefined,'example-pair');const deText=make('span',de,'example-de');deText.lang='de';p.append(deText);if(tr){const translation=make('span',tr,'example-tr');translation.lang=language;p.append(translation)};const audio=make('button',L('listen'),'example-audio quiet');audio.type='button';audio.setAttribute('aria-label',U('Örnek cümleyi dinle'));audio.onclick=()=>speakGerman(de);p.append(audio);box.append(p)}
 return box;
}
function render(){
 let id=queue[current],w=displayed(id),p=progress[id],empty=!id;
 const immersive=studyMethod!=='quick'&&!empty&&tab==='study'&&!w._pending;
 $('study-stage').hidden=immersive;$('study-actions').hidden=immersive;$('gesture-guide').hidden=immersive;
 $('test-toggle').hidden=studyMethod!=='quick';
 for(const name of ['quick','deep','c1']){const b=$('method-'+name);b.classList.toggle('selected',studyMethod===name);b.setAttribute('aria-pressed',String(studyMethod===name))}
 if(w._pending&&studyMethod!=='quick'){studyMethod='quick';returnToQuick=false;imm.reset()}
 if(immersive){
  $('study').classList.remove('testing');$('test-panel').hidden=true;$('prev').hidden=false;$('next').hidden=false;$('prev').disabled=current<=0||working||!!pending;$('next').disabled=current>=queue.length-1||working||!!pending;
  text($('position'),(current+1)+' / '+queue.length);$('position-bar').style.width=(current+1)/queue.length*100+'%';imm.show(w,studyMethod);return;
 }
 if(!$('immersive').hidden)imm.hide();

 $('study').classList.toggle('testing',test);$('study-stage').classList.toggle('quiz-stage',test);
 const freshDetail=renderedId!==id||renderedRevealed!==revealed||renderedTest!==test;
 if(freshDetail){$('study-stage').scrollTop=0;detailTab='explain';detailScroll=0;renderedId=id;renderedRevealed=revealed;renderedTest=test;}
 for(const node of ['card','reveal','prev','next','edit','reverse','hide-answer'])$(node).hidden=empty;
 $('empty').hidden=!empty;$('grades').hidden=empty||!revealed||tab!=='study'||test;$('choices').hidden=true;$('answer-form').hidden=true;$('test-panel').hidden=!test;$('test-next').hidden=empty||!test||chosen===null;
 $('prev').disabled=current<=0||working||!!pending;$('next').disabled=current>=queue.length-1||working||!!pending;
 if(empty){$('test-next').hidden=true;text($('position'),'0 / 0');$('position-bar').style.width='0%';return}
 text($('position'),(current+1)+' / '+queue.length);$('position-bar').style.width=(current+1)/queue.length*100+'%';text($('tag'),w.category==='ChatGPT · Yeni kelimeler'?U('Yeni kelimeler'):U(w.category));
 text($('word'),reverse&&!revealed?w.meaning:w.word);text($('side-label'),revealed?U('Cevap'):reverse?(w._language==='de'?'Deutsch':LANGS[language]):'Deutsch');text($('card-number'),w.owner_id?U('Kişisel'):'#'+id);text($('level'),p?p.stage>=3?U('Öğrenildi'):p.last_rating==='again'?U('Tekrar gerekli'):U('Öğreniliyor'):U('Yeni'));$('level').dataset.state=p?(p.stage>=3?'learned':p.last_rating==='again'?'again':'learning'):'new';
 $('word').lang=reverse&&!revealed?(w._language||'tr'):'de';$('hide-answer').hidden=!revealed||test;$('card').classList.toggle('open',revealed);$('details').hidden=!revealed;$('reveal').hidden=revealed||test;text($('reverse'),reverse?language.toUpperCase()+' → DE':'DE → '+language.toUpperCase());text($('gesture-hint'),revealed?'':U('Dokun veya yukarı kaydır'));
 $('card').classList.toggle('quiz',test);$('speak').hidden=false;
 if(test){const kind=$('test-kind').value;quiz=exercise(w,kind,reverse);if(!quiz)return;
  if(choiceCard!==id){choiceCard=id;chosen=null;selectedOption=null;$('answer-input').value='';text($('answer-feedback'),'');$('answer-input').disabled=false;$('answer-form').querySelector('button').disabled=false;
   if(kind==='choice'){const pool=words.filter(x=>x.id!==id&&!displayed(x.id)._pending&&displayed(x.id).meaning!==w.meaning&&actual(x.id).word!==w.word);choices=[id];while(choices.length<4&&pool.length)choices.push(pool.splice(Math.floor(Math.random()*pool.length),1)[0].id);choices.sort(()=>Math.random()-.5)}}
  text($('word'),revealed?w.word:U(quiz.prompt));text($('side-label'),$('test-kind').selectedOptions[0].textContent);text($('gesture-hint'),kind==='listen'?U('Dinle ve duyduğunu yaz.'):U('Cevabını ver.'));$('speak').hidden=!revealed&&kind!=='listen';
  if(kind==='choice'||quiz.options){$('choices').hidden=false;$('choices').replaceChildren();for(const cid of (quiz.options||choices)){let label=quiz.options?cid:reverse?displayed(cid).word:displayed(cid).meaning,correct=quiz.options?cid===quiz.answer:cid===id,b=make('button',label,'choice');b.disabled=chosen!==null;if(chosen!==null){if(correct)b.classList.add('correct');else if(cid===selectedOption)b.classList.add('wrong')}b.onclick=()=>{selectedOption=cid;chosen=correct?id:-1;revealed=true;render()};$('choices').append(b)}}
  else{$('answer-form').hidden=false;if(chosen!==null){$('answer-input').disabled=true;$('answer-form').querySelector('button').disabled=true;text($('answer-feedback'),chosen===id?U('Doğru!'):U('Doğru cevap: ')+quiz.answer)}}
  $('test-next').hidden=chosen===null;text($('test-next'),chosen===id?U('Doğru · Sonraki soru'):U('Yanlış · Sonraki soru'));
 } else {for(const b of document.querySelectorAll('[data-rate]')){let n=rate(p,b.dataset.rate).due_at-Date.now();b.querySelector('small').textContent=n<3600000?U('10 dk'):Math.round(n/864e5)+U(' gün')}}
 $('word').classList.toggle('long-word',$('word').textContent.length>45);$('word').classList.toggle('very-long-word',$('word').textContent.length>90);
 if(revealed)renderAnswer(w,p,id,freshDetail);

}
// A compact answer with persistent meaning and three independently scrollable reading panels.
function renderAnswer(w,p,id,fresh){
 const d=$('details'),head=make('div',undefined,'answer-meaning'),label=make('span',w._pending?U('Çeviri hazırlanıyor')+' · Deutsch':L('meaning')+(language!=='tr'?' · '+U('Makine çevirisi'):''),'answer-label'),meaning=make('p',w.meaning,'meaning');
 head.append(label,meaning);meaning.lang=w._language||language;
 const controls=make('div',undefined,'answer-tabs');controls.setAttribute('role','group');controls.setAttribute('aria-label',U('Kart bilgileri'));
 const scroller=make('div',undefined,'answer-content');scroller.id='answer-content';scroller.tabIndex=0;scroller.setAttribute('aria-label',U('Seçili kart bilgisi'));
 const slots=[['explain',L('explanation')],['usage',L('usage')],['examples',L('examples')]];
 const groups={},buttons={};
 for(const [key,name] of slots){const panel=make('div',undefined,'answer-panel');panel.id='answer-'+key;panel.setAttribute('role','region');panel.setAttribute('aria-label',name);groups[key]=panel;scroller.append(panel);const btn=make('button',name,'answer-tab');btn.type='button';btn.setAttribute('aria-controls',panel.id);buttons[key]=btn;controls.append(btn)}
 function detail(k,l){const box=make('div',undefined,'detail');box.append(make('b',l),make('p',w[k]||U('Henüz eklenmedi.')));return box}
 const explanation=detail('explanation',U('Basit Almanca açıklama'));explanation.children[1].lang='de';groups.explain.append(explanation);
 groups.usage.append(detail('syn',U('Eş / yakın anlamlılar')),detail('coll',U('Kelime birliktelikleri')));
 groups.examples.append(renderExamples(w.example));
 const actions=make('div',undefined,'detail-actions');
 const deep=make('button',p?.lapses>=2?U('Derin tekrar'):U('Derin çalış'),'detail-deep quiet');deep.type='button';deep.onclick=()=>switchMethod('deep',true);
 const prof=make('button',U('Beceri profili'),'detail-deep quiet');prof.type='button';prof.onclick=()=>{text($('card-profile-title'),w.word);const box=$('card-profile-body');box.replaceChildren();renderMetrics(box,metrics(skillEvents,id));$('card-profile-dialog').showModal()};
 actions.append(deep,prof);
 if(!fresh){const previous=d.querySelector('.answer-content');detailScroll=previous?.scrollTop||0}
 d.replaceChildren(head,controls,scroller,actions);
 function select(key,reset=true){
  detailTab=key;const expanded=wideAnswer.matches&&!test;controls.hidden=expanded;scroller.classList.toggle('answer-spread',expanded);for(const [k] of slots){groups[k].hidden=!expanded&&k!==key;buttons[k].setAttribute('aria-pressed',String(k===key));buttons[k].classList.toggle('selected',k===key)}
  if(reset){scroller.scrollTop=0;detailScroll=0}
 }
 for(const [key] of slots)buttons[key].onclick=()=>select(key);
 select(detailTab,false);scroller.scrollTop=detailScroll;
}
function move(delta){if(working||pending)return;let i=current+delta;if(i>=0&&i<queue.length){if(returnToQuick){returnToQuick=false;studyMethod='quick';imm.reset()}current=i;revealed=false;chosen=null;choiceCard=null;render();window.scrollTo({top:0,behavior:'instant'})}}
const imm=createImmersive({root:$('immersive'),body:$('imm-body'),footer:$('imm-footer'),label:$('imm-label'),track:$('imm-track'),setMessage:report,getBank:()=>words.map(w=>displayed(w.id)).filter(w=>!w._pending),getMetadata:()=>enrichment,getEvents:()=>skillEvents,getProgress:id=>progress[id],record:recordSkill,saveNote:saveMnemonic,finish:r=>{revealed=true;return grade(r)},adaptiveEnabled:()=>$('adaptive-toggle').checked,speak:speakGerman});
function switchMethod(m,keep=true){
 if(working||pending||!['quick','deep','c1'].includes(m))return;
 const prev=keep?queue[current]:null;imm.reset();returnToQuick=false;studyMethod=m;test=false;revealed=false;chosen=null;choiceCard=null;$('test-toggle').textContent=U('Test');$('test-toggle').setAttribute('aria-pressed','false');
 if(!keep)seen=new Set();rebuild(prev);
}
for(const m of ['quick','deep','c1'])$('method-'+m).onclick=()=>switchMethod(m);
$('imm-restart').onclick=()=>{imm.reset();render()};
$('adaptive-toggle').onchange=()=>{put(adaptiveKey(),$('adaptive-toggle').checked);imm.reset();render()};
function reveal(open=!revealed){if(!queue.length||working||test||studyMethod!=='quick')return;revealed=open;render()}
function setTab(t){if(tab==='path'&&t!=='path')platform.leave();tab=t;document.body.classList.toggle('study-active',t==='study');for(const e of document.querySelectorAll('.screen'))e.hidden=e.id!==t;for(const b of document.querySelectorAll('nav button')){b.classList.toggle('selected',b.dataset.tab===t);if(b.dataset.tab===t)b.setAttribute('aria-current','page');else b.removeAttribute('aria-current')}if(t==='library')renderLibrary();if(t==='progress')renderProgress();if(t==='coach')renderCoach();if(t==='path')platform.enter();render();window.scrollTo(0,0)}
async function grade(rating){if(!ready||working||syncing||!revealed||!queue.length)return;const id=queue[current];if(pending&&(pending.card!==id||pending.rating!==rating)){report(U('Önce kaydedilemeyen değerlendirmeyi yeniden dene.'),true);return}working=true;document.querySelectorAll('[data-rate]').forEach(x=>x.disabled=true);
 try{const item={p_card:id,p_rating:rating,p_event:pending?.eventId||crypto.randomUUID(),p_client_ms:pending?.time||Date.now()};pending={card:id,rating,eventId:item.p_event,time:item.p_client_ms};
 if(session){try{if(outbox().length)await flushReviews();progress[id]=await api('rpc/deutschakademie_review_v2',{method:'POST',body:item});report(U('Bulut kaydı aktif · FSRS değerlendirmesi kaydedildi.'))}catch(e){if(!e.network&&navigator.onLine)throw e;put(snapshotKey()+'-outbox',[...outbox().filter(x=>x.p_event!==item.p_event),item]);progress[id]=rate({...progress[id],card_id:id},rating,item.p_client_ms);report(U('Çevrimdışı · ')+outbox().length+U(' değerlendirme bekliyor.'))}}else{progress[id]=rate({...progress[id],card_id:id},rating,item.p_client_ms);report(U('Deneme modu · Kalıcı takip için giriş yap.'))}
 events.unshift({review_id:item.p_event,card_id:id,rating,reviewed_at:new Date(item.p_client_ms).toISOString()});
 if(studyMethod==='quick'){let skill=test?({choice:reverse?'recall':'reading',write:reverse?'reading':'writing',listen:'listening',article:'writing',cloze:'recall',collocation:'collocation'}[$('test-kind').value]):'recall';recordSkill(id,skill,test?chosen===id:['good','easy'].includes(rating),test?'automatic':'self','quick')}
 snapshot();pending=null;
 // Second failed quick recall triggers a guided intervention on the same card.
 if(studyMethod==='quick'&&!test&&rating==='again'&&$('adaptive-toggle').checked&&Number(progress[id]?.lapses||0)>=2){
  studyMethod='deep';returnToQuick=true;imm.reset();revealed=false;chosen=null;choiceCard=null;report(U('Akıllı tekrar · Bu kelime için görsel ve sesli destek açıldı.'));return;
 }
 if(returnToQuick&&studyMethod==='deep'){returnToQuick=false;studyMethod='quick';imm.reset()}
 seen.add(id);queue.splice(current,1);if(current>=queue.length)current=Math.max(0,queue.length-1);revealed=false;chosen=null;choiceCard=null;window.scrollTo(0,0)
 }catch(e){report(U('Kaydedilemedi: ')+e.message,true)}finally{working=false;document.querySelectorAll('[data-rate]').forEach(x=>x.disabled=false);render()}
}
function renderLibrary(){let query=$('search').value.toLocaleLowerCase('de-DE');let list=words.filter(w=>!$('personal-only').checked||w.owner_id).filter(w=>[...Object.values(actual(w.id)),...Object.values(displayed(w.id))].join(' ').toLocaleLowerCase('de-DE').includes(query));let pages=Math.max(1,Math.ceil(list.length/25));libPage=Math.min(libPage,pages);let wrap=$('word-list');wrap.replaceChildren();for(const obj of list.slice((libPage-1)*25,libPage*25)){const w=displayed(obj.id),row=make('div',undefined,'row'),open=make('button',undefined,'open-word'),edit=make('button','✎','edit-word');open.append(make('b',w.word),make('small',w.meaning));open.onclick=()=>{studyMethod='quick';returnToQuick=false;imm.reset();test=false;$('test-toggle').textContent=U('Test');$('test-toggle').setAttribute('aria-pressed','false');$('mode').value='all';$('category').value='all';seen=new Set();rebuild(w.id);setTab('study')};edit.setAttribute('aria-label',w.word+U(' düzenle'));edit.onclick=()=>openEdit(w.id);row.append(open,edit);wrap.append(row)}text($('matches'),list.length+U(' sonuç'));text($('lib-page'),libPage+' / '+pages);$('lib-prev').disabled=libPage===1;$('lib-next').disabled=libPage===pages}
function renderProgress(){const profile=$('skill-profile');profile.replaceChildren();renderMetrics(profile,metrics(skillEvents));const vals=Object.values(progress).filter(p=>map.has(p.card_id)),total=vals.reduce((s,p)=>s+Number(p.attempts),0),correct=vals.reduce((s,p)=>s+Number(p.correct),0),stats=$('stats');stats.replaceChildren();for(const [l,n] of [[U('Toplam kelime'),words.length],[U('Çalışılan'),vals.length],[U('Öğrenildi'),vals.filter(p=>p.stage>=3).length],[U('Tekrar zamanı'),vals.filter(p=>p.due_at<=Date.now()).length],[U('Doğruluk'),total?Math.round(correct/total*100)+'%':'0%'],[U('Toplam değerlendirme'),total]]){let b=make('div',undefined,'stat');b.append(make('small',l),make('strong',n));stats.append(b)}const dates=Array.from({length:7},(_,i)=>new Date(Date.now()-(6-i)*864e5));let counts=dates.map(t=>events.filter(e=>day(e.reviewed_at)===day(t)).length),max=Math.max(1,...counts);$('chart').replaceChildren();dates.forEach((t,i)=>{let b=make('div');let bar=make('i');bar.style.height=Math.round(counts[i]/max*85)+'%';b.append(make('span',counts[i]),bar,make('small',t.toLocaleDateString(language,{weekday:'short',timeZone:'Europe/Berlin'})));$('chart').append(b)});$('weak-list').replaceChildren();let weak=vals.filter(p=>p.lapses>0||p.last_rating==='hard').sort((a,b)=>b.lapses-a.lapses).slice(0,12);if(!weak.length)$('weak-list').append(make('p',U('Henüz zor kelime kaydı yok.'),'muted'));for(const p of weak){let w=displayed(p.card_id),b=make('button',undefined,'open-word');b.append(make('b',w.word),make('small',w.meaning));b.onclick=()=>{$('mode').value='all';$('category').value='all';seen=new Set();rebuild(w.id);setTab('study')};let row=make('div',undefined,'row');row.append(b,make('span',p.lapses+U(' yanlış')));$('weak-list').append(row)}}
function openEdit(id){adding=id===null;editing=id;text($('edit-title'),adding?U('Kişisel kelime ekle'):U('Kelimeyi düzenle'));$('original').hidden=adding;let box=$('edit-fields');box.replaceChildren();let w=adding?{}:displayed(id);for(const [k,label] of Object.entries(fields)){let l=make('label',U(label)),f=make(k==='word'?'input':'textarea');f.name=k;f.value=w[k]||'';f.required=['word','meaning','explanation','coll'].includes(k);f.maxLength=k==='word'?200:4000;if(k!=='word')f.rows=2;l.append(f);box.append(l)}text($('edit-error'),'');$('edit-dialog').showModal()}
$('edit-form').onsubmit=async e=>{e.preventDefault();const btn=e.submitter;btn.disabled=true;let data=Object.fromEntries(new FormData(e.target));if(!adding&&edits[editing]?.mnemonic!==undefined)data.mnemonic=edits[editing].mnemonic;if(!adding&&language==='tr')data={...(edits[editing]||{}),...data};if(!adding&&language!=='tr'){const old=edits[editing]||{};const {meaning,example,...rest}=data;data={...old,...rest,localized:{...(old.localized||{}),[language]:{meaning,example}}};}try{if(adding){if(!session)throw Error(U('Önce giriş yap'));const result=await api('rpc/deutschakademie_add_personal',{method:'POST',body:Object.fromEntries(Object.entries(data).map(([k,v])=>['p_'+k,v]))});await loadCloud();if(result.added&&(result.id||result.card_id)&&language!=='tr'){await api('deutschakademie_edits?on_conflict=user_id,card_id',{method:'POST',prefer:'resolution=merge-duplicates,return=minimal',body:{user_id:session.user.id,card_id:result.id||result.card_id,data:{meaningLanguage:language}}});edits[result.id||result.card_id]={meaningLanguage:language};snapshot();}report(result.added?U('Kişisel kelime eklendi.'):U('Bu kelime zaten mevcut.'));$('edit-dialog').close();renderLibrary();return;}if(session){await api('deutschakademie_edits?on_conflict=user_id,card_id',{method:'POST',prefer:'resolution=merge-duplicates,return=minimal',body:{user_id:session.user.id,card_id:editing,data}});report(U('Kelime değişikliği buluta kaydedildi.'))}else report(U('Deneme modu · Değişiklik kalıcı değildir.'));edits[editing]=data;snapshot();$('edit-dialog').close();render();if(tab==='library')renderLibrary()}catch(e){text($('edit-error'),U('Kaydedilemedi: ')+e.message)}finally{btn.disabled=false}};
$('original').onclick=()=>{let w=language==='tr'?map.get(editing):displayed(editing);for(let k of Object.keys(fields))$('edit-form').elements[k].value=w[k]};
for(const b of document.querySelectorAll('dialog .close'))b.onclick=()=>b.closest('dialog').close();
async function checkGoogle(){
 const b=$('google-login'),review=$('review-login-panel');b.disabled=true;review.hidden=true;text($('google-status'),U('Google bağlantısı kontrol ediliyor…'));
 try{const settings=await req('/auth/v1/settings',{auth:false});b.disabled=!settings?.external?.google;review.hidden=settings?.external?.email!==true;text($('google-status'),b.disabled?U('Google bağlantısı henüz etkinleştirilmedi.'):U('Google hesabınla giriş yap. Şifren bu uygulamaya girilmez.'))}
 catch{ text($('google-status'),U('Google bağlantısı şu anda doğrulanamadı. Bağlantını kontrol edip tekrar dene.'))}
}
const base64url=bytes=>btoa(String.fromCharCode(...bytes)).replace(/\+/g,'-').replace(/\//g,'_').replace(/=+$/,'');
$('google-login').onclick=async()=>{
 if(working||syncing||session)return;
 const b=$('google-login');b.disabled=true;
 try{
  const verifier=base64url(crypto.getRandomValues(new Uint8Array(32)));
  const challenge=base64url(new Uint8Array(await crypto.subtle.digest('SHA-256',new TextEncoder().encode(verifier))));
  sessionStorage.setItem(oauthVerifierKey,verifier);
  const u=new URL(SB+'/auth/v1/authorize');
  u.search=new URLSearchParams({provider:'google',redirect_to:redirectUrl,code_challenge:challenge,code_challenge_method:'s256',scopes:'openid email profile'}).toString();
  location.replace(u.toString());
 }catch(e){b.disabled=false;text($('google-status'),U('Google girişi başlatılamadı: ')+e.message)}
};
$('review-login-form').onsubmit=async e=>{
 e.preventDefault();
 if(session||working||syncing||!ready||$('review-login-panel').hidden)return;
 const btn=$('review-signin'),google=$('google-login'),googleWasDisabled=google.disabled;
 const email=$('review-email').value.trim(),passwordField=$('review-password'),password=passwordField.value;
 passwordField.value='';
 text($('review-status'),'');
 if(!email||!password)return;
 btn.disabled=true;google.disabled=true;working=true;let signedIn=false;
 try{
  const data=await req('/auth/v1/token?grant_type=password',{method:'POST',auth:false,body:{email,password}});
  if(!data?.access_token||!data?.refresh_token||!data?.user?.id)throw Error('Missing session');
  saveSession({...data,expires_at:Math.floor(Date.now()/1000)+(data.expires_in||3600)});signedIn=true;
  await loadCloud();$('review-email').value='';$('account').close();
 }catch{
  if(signedIn){try{await req('/auth/v1/logout',{method:'POST'})}catch{}saveSession(null);resetPrivate();try{await platform.load(true)}catch{}}
  text($('review-status'),'Review sign-in failed. Check the provided account details and connection. / Giriş başarısız.');
 }finally{working=false;btn.disabled=false;google.disabled=googleWasDisabled}
};
$('account').addEventListener('close',()=>{$('review-password').value='';text($('review-status'),'')});
async function finishGoogle(){
 const p=new URLSearchParams(location.search),code=p.get('code'),error=p.get('error_description')||p.get('error');
 if(!code&&!error)return false;
 history.replaceState(null,'',redirectUrl);
 const verifier=sessionStorage.getItem(oauthVerifierKey);sessionStorage.removeItem(oauthVerifierKey);
 if(error)throw Error(U('Google girişi tamamlanamadı: ')+error);
 if(!verifier)throw Error(U('Google giriş oturumu süresi doldu. Tekrar giriş yap.'));
 const data=await req('/auth/v1/token?grant_type=pkce',{method:'POST',auth:false,body:{auth_code:code,code_verifier:verifier}});
 if(!data?.access_token||!data?.refresh_token)throw Error(U('Google giriş oturumu alınamadı.'));
 saveSession({...data,expires_at:Math.floor(Date.now()/1000)+(data.expires_in||3600)});
 return true;
}
function accountDialog(){let active=!!session;$('login-fields').hidden=active;$('logout').hidden=!active;$('delete-account').hidden=!active;text($('auth-message'),active?U('Giriş yapıldı: ')+(session.user?.email||''):'');$('account').showModal();if(!active)checkGoogle()}
$('account-btn').onclick=accountDialog;
$('delete-account').onclick=async()=>{
 if(!session?.user?.email||working||syncing)return;
 const user=session.user.id,email=session.user.email;
 const typed=prompt(U('Hesabını, kişisel kelimelerini ve tüm ilerlemeni kalıcı olarak silmek için hesap e-postanı yaz. Bu işlem geri alınamaz. / Permanently delete your account: enter your account email.'));
 if(typed===null)return;
 if(typed.trim().toLowerCase()!==email.toLowerCase()){text($('auth-message'),U('E-posta eşleşmedi. / Email does not match.'));return}
 if(!confirm(U('Hesabın ve kişisel öğrenme verilerin kalıcı olarak silinsin mi? Ortak kelime bankası silinmez. / Permanently delete your account and personal data?')))return;
 const deletion=$('delete-account');deletion.disabled=true;$('logout').disabled=true;working=true;
 try{
  if(session.expires_at<Date.now()/1000+60)await refresh();
  if(session?.user?.id!==user)throw Error(U('Hesap değişti'));
  const result=await req('/functions/v1/deutschflow-delete-account',{method:'POST',body:{confirm:'DELETE_MY_DEUTSCHFLOW_ACCOUNT',email:typed.trim()}});
  if(!result?.deleted)throw Error(U('Silme doğrulanamadı'));
  for(const key of Object.keys(localStorage))if(key==='deutschakademie-v6-'+user||key==='deutschakademie-v6-'+user+'-outbox'||key==='deutschakademie-adaptive-'+user||key==='deutschakademie-skills-'+user||key==='deutschakademie-skills-'+user+'-outbox'||key.startsWith('deutschflow-v12-'+user+'-'))localStorage.removeItem(key);
  saveSession(null);resetPrivate();await platform.load(true);$('account').close();report(U('Hesabın ve kişisel verilerin silindi. / Your account and personal data were deleted.'));
 }catch(e){text($('auth-message'),String(e.message).includes('Sign out and sign in')?U('Güvenlik için çıkış yapıp yeniden giriş yap, sonra silme işlemini tekrarla. / Sign out and sign in again before deleting.'):U('Silme tamamlanamadı. / Account deletion failed. ')+e.message)}
 finally{working=false;deletion.disabled=false;$('logout').disabled=false}
};
$('logout').onclick=async()=>{if(working||syncing)return;if(outbox().length){try{await flushReviews()}catch{report(U('Bekleyen çevrimdışı kayıtlar var. İnternete bağlanıp tekrar dene.'),true);$('account').close();return}}try{await flushSkills()}catch{}const key=snapshotKey();try{await req('/auth/v1/logout',{method:'POST'})}catch{}if(key)localStorage.removeItem(key);saveSession(null);resetPrivate();await platform.load(true);$('account').close();report(U('Deneme modu · Kalıcı takip için giriş yap.'))};
$('test-toggle').onclick=()=>{if(working||pending||studyMethod!=='quick')return;test=!test;revealed=false;chosen=null;choiceCard=null;$('test-toggle').textContent=test?U('Kart'):U('Test');$('test-toggle').setAttribute('aria-pressed',String(test));seen=new Set();rebuild();if(test)$('study-settings-dialog').showModal()};$('test-next').onclick=()=>{if(chosen!==null)grade(chosen===queue[current]?'good':'again')};$('prev').onclick=()=>move(-1);$('next').onclick=()=>move(1);$('reveal').onclick=()=>reveal(true);$('hide-answer').onclick=()=>reveal(false);$('reverse').onclick=()=>{reverse=!reverse;seen=new Set();rebuild()};$('edit').onclick=()=>openEdit(queue[current]);$('all').onclick=()=>{$('mode').value='all';$('category').value='all';seen=new Set();rebuild()};$('shuffle').onclick=()=>{if(!working&&!pending&&queue.length){current=Math.floor(Math.random()*queue.length);revealed=false;chosen=null;choiceCard=null;render()}};
$('mode').onchange=$('category').onchange=()=>{if(!pending){seen=new Set();rebuild()}};$('speak').onclick=e=>{e.stopPropagation();speakGerman(cleanWord(actual(queue[current]).word))};
let start=null,skip=false;const zone=$('swipe-zone');zone.onpointerdown=e=>{if(e.target.closest('button')||e.button!==0||working)return;start={x:e.clientX,y:e.clientY,id:e.pointerId};skip=false;zone.setPointerCapture(e.pointerId)};zone.onpointermove=e=>{if(!start||e.pointerId!==start.id)return;let x=e.clientX-start.x,y=e.clientY-start.y;if(Math.max(Math.abs(x),Math.abs(y))>12)skip=true;zone.style.transform='translate('+Math.max(-55,Math.min(55,x*.3))+'px,'+Math.max(-28,Math.min(28,y*.2))+'px)'};zone.onpointerup=e=>{if(!start)return;let x=e.clientX-start.x,y=e.clientY-start.y;start=null;zone.style.transform='';if(Math.max(Math.abs(x),Math.abs(y))<42)return;skip=true;if(Math.abs(x)>Math.abs(y))move(x>0?-1:1);else reveal(y<0)};zone.onpointercancel=()=>{start=null;skip=true;zone.style.transform=''};zone.onclick=e=>{if(skip){skip=false;return}if(!e.target.closest('button'))reveal()};zone.onkeydown=e=>{if(e.target!==zone)return;switch(e.key){case 'ArrowLeft':move(-1);break;case 'ArrowRight':move(1);break;case 'ArrowUp':reveal(true);break;case 'ArrowDown':reveal(false);break;case ' ':case 'Enter':reveal();break;default:return}e.preventDefault()};
let detailStart=null;const detailPane=$('details');
detailPane.onpointerdown=e=>{if(e.button!==0||working||test||e.target.closest('button,input,textarea'))return;detailStart={x:e.clientX,y:e.clientY,id:e.pointerId}};
detailPane.onpointerup=e=>{if(!detailStart||detailStart.id!==e.pointerId)return;let x=e.clientX-detailStart.x,y=e.clientY-detailStart.y;detailStart=null;if(Math.abs(x)>55&&Math.abs(x)>Math.abs(y)*1.5)move(x>0?-1:1)};
detailPane.onpointercancel=()=>{detailStart=null};
document.querySelectorAll('[data-rate]').forEach(b=>b.onclick=()=>grade(b.dataset.rate));document.querySelectorAll('nav [data-tab]').forEach(b=>b.onclick=()=>setTab(b.dataset.tab));$('search').oninput=()=>{libPage=1;renderLibrary()};$('lib-prev').onclick=()=>{libPage--;renderLibrary()};$('lib-next').onclick=()=>{libPage++;renderLibrary()};$('export').onclick=()=>{let a=make('a');let blob=new Blob([JSON.stringify({progress,edits,events,skillEvents,academic:platform.exportData(),exportedAt:new Date().toISOString()},null,2)],{type:'application/json'});a.href=URL.createObjectURL(blob);a.download='deutschakademie-progress.json';a.click();setTimeout(()=>URL.revokeObjectURL(a.href),1000)};
function readSavedSession(){try{return JSON.parse(localStorage.getItem(sessionKey))}catch{return null}}
async function restoreGoogleOrSavedSession(){
 let callbackError=null;
 try{await finishGoogle()}catch(e){callbackError=e}
 // OAuth callbacks are single-use: a duplicate callback must not discard an existing session.
 const saved=session||readSavedSession();
 if(saved?.refresh_token){
  saveSession(saved);
  try{await loadCloud();return}catch(firstError){if((firstError.network||!navigator.onLine)&&offlineRestore())return;
   try{await refresh();await loadCloud();return}catch(e){
    // If a concurrent tab refreshed the session, keep the newer credentials.
    const latest=readSavedSession();
    if(latest?.refresh_token&&latest.refresh_token!==saved.refresh_token&&latest.refresh_token!==session?.refresh_token){
     saveSession(latest);
     try{await loadCloud();return}catch{}
    }
    saveSession(null);resetPrivate();report(U('Bulut bağlantısı kurulamadı. Tekrar giriş yap.'),true);return;
   }
  }
 }
 if(callbackError){report(U('Google giriş bağlantısı kullanılmış veya süresi dolmuş. Giriş yap > Google ile giriş yap seçeneğine tekrar bas.'),true);return}
 report(U('Deneme modu · Kalıcı ilerleme için giriş yap.'))
}
async function boot(){
 try{
  try{const response=await fetch('enrichment.json?v=2');if(response.ok)enrichment=await response.json()}catch{}
  const sets=await Promise.all(Array.from({length:6},(_,i)=>fetch('vocabulary-'+(i+1)+'.json?v=3').then(r=>{if(!r.ok)throw Error(U('Kelime listesi yüklenemedi'));return r.json()})));
  const cached=read('deutschakademie-public-v6',[]).filter(w=>!retiredCardIds.has(w.id));put('deutschakademie-public-v6',cached);
  words=[...new Map([...sets.flat(),...cached].filter(w=>!retiredCardIds.has(w.id)).map(w=>[w.id,w])).values()];map=new Map(words.map(w=>[w.id,w]));
  ensureCategories();await syncCatalog(true);rebuild();await restoreGoogleOrSavedSession();ready=true;await platform.load();setTab('path');
  window.addEventListener('focus',()=>syncCatalog());document.addEventListener('visibilitychange',()=>{if(!document.hidden)syncCatalog()});setInterval(()=>{if(!document.hidden)syncCatalog()},60000);
 }catch(e){report(e.message,true)}
}

$('study-settings').onclick=()=>$('study-settings-dialog').showModal();
$('settings-done').onclick=()=>$('study-settings-dialog').close();
$('test-kind').onchange=()=>{if(!working&&!pending){seen=new Set();rebuild()}};
$('answer-form').onsubmit=e=>{e.preventDefault();if(!test||chosen!==null||!quiz)return;chosen=matches($('answer-input').value,quiz)?queue[current]:-1;revealed=true;render()};
$('add-word').onclick=()=>{if(!session){accountDialog();return}openEdit(null)};
$('personal-only').onchange=()=>{libPage=1;renderLibrary()};
function coachData(){const all=Object.values(progress).filter(p=>map.has(p.card_id)),due=all.filter(p=>p.due_at<=Date.now()),weak=all.filter(p=>p.lapses||p.last_rating==='hard').sort((a,b)=>b.lapses-a.lapses).slice(0,8),newCount=words.filter(w=>!progress[w.id]).length;return {all,due,weak,newCount}}
function renderCoach(){const {all,due,weak,newCount}=coachData(),box=$('coach-plan');box.replaceChildren();box.append(make('h2',U('Bugünkü çalışma planı')),make('p',session?U('Hesabındaki ')+all.length+U(' kartın çalışma verisine göre.'):U('Deneme modundaki çalışma verilerine göre.')));const list=make('ol');for(const line of [due.length+U(' zamanı gelen kartı tekrar et.'),Math.min(20,newCount)+U(' yeni kelime çalış.'),weak.length?U('Zorlandığın kelimeler: ')+weak.map(p=>actual(p.card_id).word).join(', ')+'.':U('Zorlandığın kelimeler henüz yok.'),U('Test modunda yazma ve boşluk doldurma çalış.'),U('Cümlelerde kelime birlikteliklerini kullan.')])list.append(make('li',line));const m=metrics(skillEvents),focus=Object.entries(m).filter(([k,v])=>v.total&&v.correct/v.total<.8).sort((a,b)=>a[1].correct/a[1].total-b[1].correct/b[1].total)[0];box.append(list,make('p',focus?U('Beceri önceliğin: ')+U(SKILLS[focus[0]])+'.':U('Beceri profili çalıştıkça kişiselleşir.'),'muted'),make('p',U('FSRS hedefi: %90 hatırlama.'),'muted'))}
$('coach-start').onclick=()=>{studyMethod='quick';returnToQuick=false;imm.reset();test=false;$('test-toggle').textContent=U('Test');$('test-toggle').setAttribute('aria-pressed','false');$('mode').value='today';$('category').value='all';seen=new Set();rebuild();setTab('study')};
$('coach-deep').onclick=()=>{const hasWeak=skillEvents.some(x=>!x.success)||Object.values(progress).some(p=>p.lapses||p.last_rating==='hard');$('mode').value=hasWeak?'weak':'today';$('category').value='all';switchMethod('deep',false);setTab('study')};
$('coach-c1').onclick=()=>{$('mode').value='today';$('category').value='all';switchMethod('c1',false);setTab('study')};
$('coach-copy').onclick=async()=>{const {all,due,weak,newCount}=coachData();const reportText=U('Almanca B2/C1 TestDaF koçum ol. Çalışılan: ')+all.length+U(', tekrar zamanı: ')+due.length+U(', yeni: ')+newCount+U('. Zor kelimeler: ')+weak.map(p=>actual(p.card_id).word+' ('+p.lapses+U(' yanlış)')).join(', ')+U('. Beceriler: ')+Object.entries(metrics(skillEvents)).map(([k,v])=>U(SKILLS[k])+': '+v.correct+'/'+v.total+' ('+v.self+U(' öz değerlendirme)')).join('; ')+U('. Bu verilere göre 20 dakikalık kişisel ders ve alıştırma oluştur.');try{await navigator.clipboard.writeText(reportText);report(U('Çalışma raporu kopyalandı.'))}catch{report(U('Kopyalanamadı.'),true)}};
window.addEventListener('online',async()=>{if(!ready||working||syncing||!session)return;syncing=true;try{await loadCloud();await syncCatalog();if(tab==='progress')renderProgress();if(tab==='coach')renderCoach()}catch(e){report(U('Eşitleme bekliyor: ')+e.message,true)}finally{syncing=false}});
let installPrompt;window.addEventListener('beforeinstallprompt',e=>{e.preventDefault();installPrompt=e;$('install').hidden=false});$('install').onclick=async()=>{if(installPrompt){await installPrompt.prompt();installPrompt=null;$('install').hidden=true}else report(U('Tarayıcı menüsünden Ana ekrana ekle veya Uygulamayı yükle seçeneğini kullan.'))};window.addEventListener('appinstalled',()=>{$('install').hidden=true});
if('serviceWorker' in navigator){navigator.serviceWorker.register('./sw.js').catch(()=>{});if(!matchMedia('(display-mode: standalone)').matches)$('install').hidden=false}


const themeButton=$('theme-toggle');
const themeQuery=matchMedia('(prefers-color-scheme: dark)');
function applyTheme(mode){
 document.documentElement.dataset.theme=mode;
 const dark=mode==='dark';
 themeButton.setAttribute('aria-label',dark?U('Açık görünümü aç'):U('Koyu görünümü aç'));
 themeButton.setAttribute('aria-pressed',String(dark));
 themeButton.querySelector('svg').innerHTML=dark?'<circle cx="12" cy="12" r="4"/><path d="M12 2v2m0 16v2M4.93 4.93l1.42 1.42m11.3 11.3 1.42 1.42M2 12h2m16 0h2M4.93 19.07l1.42-1.42m11.3-11.3 1.42-1.42"/>':'<path d="M20.9 13.35A9 9 0 1 1 10.65 3.1a7 7 0 0 0 10.25 10.25Z"/>';
 document.querySelector('meta[name="theme-color"]').setAttribute('content',dark?'#161714':'#f3f2ee');
}
const themeKey='deutschakademie-theme';
const getTheme=()=>{try{return localStorage.getItem(themeKey)}catch{return null}};
applyTheme(getTheme()||(themeQuery.matches?'dark':'light'));
themeButton.onclick=()=>{const next=document.documentElement.dataset.theme==='dark'?'light':'dark';try{localStorage.setItem(themeKey,next)}catch{}applyTheme(next)};
themeQuery.addEventListener('change',e=>{if(!getTheme())applyTheme(e.matches?'dark':'light')});

$('adaptive-toggle').checked=read(adaptiveKey(),true);
const platform=createPlatform({user:()=>session?.user?.id||null,api,onLanguage:setLanguage,goCards:()=>setTab('study'),goToday:()=>{$('mode').value='today';seen=new Set();rebuild();setTab('study')},goWord:id=>{studyMethod='quick';test=false;returnToQuick=false;imm.reset();$('mode').value='all';$('category').value='all';seen=new Set();rebuild(id);setTab('study')},relatedWords:source=>{const str=' '+source.toLocaleLowerCase('de-DE').replace(/[^\p{L}\p{N}]+/gu,' ')+' ';return words.filter(w=>!w.owner_id).filter(w=>{const x=w.word.replace(/^(der|die|das|ein|eine)\s+/i,'').replace(/\([^)]*\)/g,'').trim().toLocaleLowerCase('de-DE');return x.length>=4&&str.includes(' '+x+' ')}).slice(0,6)},stats:()=>({shared:words.filter(w=>!w.owner_id).length,personal:words.filter(w=>w.owner_id).length,due:Object.values(progress).filter(p=>map.has(p.card_id)&&p.due_at<=Date.now()).length,translated:language==='tr'?words.filter(w=>!w.owner_id).length:words.filter(w=>!w.owner_id&&displayed(w.id)._language===language).length}),speak:speakGerman});
applyStaticUI(true);
boot();


