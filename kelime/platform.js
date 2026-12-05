import {uiText as U} from './localization.js';
import {LANGS,tr,moduleKey,languageDirection} from './locale.js';
import {GOALS,LEVELS,MODULES,UNIVERSITIES,makeExercise,trainingLevel,trainingSummary} from './curriculum.js';
const $=id=>document.getElementById(id);
const el=(tag,txt,cls)=>{const n=document.createElement(tag);if(txt!==undefined)n.textContent=txt;if(cls)n.className=cls;return n};
function button(txt,fn,cls='quiet'){const b=el('button',txt,cls);b.type='button';b.onclick=fn;return b}
function anchor(txt,url){const a=el('a',txt,'flow-link');a.href=url;a.target='_blank';a.rel='noopener noreferrer';return a}
const read=(k,f)=>{try{return JSON.parse(localStorage.getItem(k))??f}catch{return f}};
const put=(k,v)=>{try{localStorage.setItem(k,JSON.stringify(v))}catch{}};
const initial={language:'tr',level:'B2',goal:'university',university:'',program:''};
const norm=x=>String(x).trim().toLowerCase().replace(/[.!?]+$/,'').replace(/\s+/g,' ');
export function createPlatform({user,api,onLanguage,goCards,goToday,goWord,relatedWords,stats,speak}){
 let uid=null,profile={...initial},attempts=[],loaded=false,epoch=0,active=null,timeHandle=null,recorder=null,stream=null,recordedURL=null,recordGeneration=0,syncing=null,cloudState='local',visible=false,view='home';
 const key=s=>'deutschflow-v12-'+(uid||'guest')+'-'+s;
 const local=(k,f)=>read(key(k),f),save=(k,v)=>put(key(k),v);
 const goalName=(k,lang=profile.language)=>k==='university'?(U('Almanya’da üniversite okumak',lang)):k==='general'?(U('Genel Almancamı geliştirmek',lang)):GOALS[k].name;
 const t=k=>tr(profile.language,k),msg=(trText,enText)=>U(trText,profile.language,enText);
 const root=$('flow-home'),dialog=$('flow-profile');
 function stop(){
  if(timeHandle)clearInterval(timeHandle);timeHandle=null;
  recordGeneration++;if(recorder&&recorder.state==='recording')recorder.stop();recorder=null;
  if(stream)stream.getTracks().forEach(x=>x.stop());stream=null;
  if(recordedURL)URL.revokeObjectURL(recordedURL);recordedURL=null;
  if(window.speechSynthesis)window.speechSynthesis.cancel();active=null;
 }
 function syncLabel(){return cloudState==='synced'?msg('Hesabınla eşitlendi','Synced to your account'):uid?msg('Cihazda kayıtlı · eşitleme bekliyor','Saved on device · sync pending'):msg('Bu cihazda kayıtlı · eşitlemek için giriş yap','Saved on this device · sign in to sync')}
 async function flush(){
  if(!uid||uid!==user())return;if(syncing)return syncing;
  const who=uid,version=epoch;
  const task=(async()=>{try{
   const pending=local('profile-pending',null);
   if(pending){await api('deutschflow_profiles?on_conflict=user_id',{method:'POST',prefer:'resolution=merge-duplicates,return=minimal',body:{...pending,user_id:who}});if(epoch!==version||user()!==who)return;if(local('profile-pending',null)?.updated_at===pending.updated_at)save('profile-pending',null)}
   const queue=local('outbox',[]);
   for(let i=0;i<queue.length;i+=100){const batch=queue.slice(i,i+100);await api('deutschflow_practice_attempts?on_conflict=user_id,attempt_id',{method:'POST',prefer:'resolution=ignore-duplicates,return=minimal',body:batch});if(epoch!==version||user()!==who)return;const done=new Set(batch.map(x=>x.attempt_id));save('outbox',local('outbox',[]).filter(x=>!done.has(x.attempt_id)))}
   if(epoch===version)cloudState=local('profile-pending',null)||local('outbox',[]).length?'local':'synced';
  }catch{if(epoch===version)cloudState='local'}})();syncing=task;try{await task}finally{if(syncing===task)syncing=null}
 }
 async function load(force=false){
  const who=user()||null;if(loaded&&who===uid&&!force){await flush();return}
  if(!loaded||who!==uid){stop();view='home';uid=who;syncing=null;cloudState='local';profile={...initial,...local('profile',{})};attempts=local('attempts',[]);loaded=true;if(dialog.open)dialog.close()}
  const version=++epoch;
  if(uid){
   await flush();
   if(version!==epoch||who!==user())return;
   try{
    const rows=await api('deutschflow_profiles?select=language,level,goal,university,program,updated_at&user_id=eq.'+who);
    const all=[];let offset=0;while(true){const page=await api('deutschflow_practice_attempts?select=*&user_id=eq.'+who+'&order=attempt_id.asc&limit=1000&offset='+offset);if(version!==epoch||who!==user())return;all.push(...page);if(page.length<1000)break;offset+=page.length}
    if(version!==epoch||who!==user())return;
    if(rows[0]&&!local('profile-pending',null)){profile={...initial,...rows[0]};save('profile',profile)}
    attempts=[...new Map([...attempts,...all,...local('outbox',[])].map(x=>[x.attempt_id,x])).values()];save('attempts',attempts);cloudState=local('profile-pending',null)||local('outbox',[]).length?'local':'synced';
   }catch{cloudState='local'}
  }
  if(version!==epoch)return;
  await onLanguage(profile.language);if(version!==epoch)return;
  if(visible&&!active&&view==='home')home();if(!local('profile',null)&&visible)settings(true);
 }
 function persist(p,refresh=true){profile={...p,updated_at:new Date().toISOString()};save('profile',profile);if(uid){save('profile-pending',profile);cloudState='local';flush().then(()=>{if(refresh&&visible&&!active&&view==='home')home()})}}
 function settings(first=false){
  $('flow-profile-title').textContent=t('profile');const fields=$('flow-profile-fields');fields.replaceChildren();
  const makeSelect=(title,options,value)=>{const label=el('label',title);const select=el('select');for(const [v,txt] of options)select.append(new Option(txt,v));select.value=value;label.append(select);fields.append(label);return select};
  const flags={"tr":"🇹🇷","zh":"🇨🇳","ru":"🇷🇺","uk":"🇺🇦","ko":"🇰🇷","fa":"🇮🇷","ar":"🇸🇦","bg":"🇧🇬","pl":"🇵🇱","en":"🇬🇧","es":"🇪🇸","fr":"🇫🇷","pt":"🇵🇹","ro":"🇷🇴","hi":"🇮🇳"};
  const language=makeSelect(t('language'),Object.entries(LANGS).map(([code,name])=>[code,flags[code]+' '+name]),profile.language);
  const level=makeSelect(t('level'),LEVELS.map(x=>[x,x+' · '+U(({B1:'Temel hazırlık',B2:'Orta ileri',C1:'Akademik Almanca',C2:'İleri uzmanlık'})[x],profile.language)]),profile.level);
  const goal=makeSelect(t('goal'),Object.keys(GOALS).map(k=>[k,goalName(k)]),profile.goal);
  language.onchange=()=>{const l=language.value;for(const [i,key] of ['language','level','goal'].entries()){const label=fields.children[i];if(label.firstChild?.nodeType===3)label.firstChild.nodeValue=tr(l,key)}
   $('flow-profile-title').textContent=tr(l,'profile');$('flow-profile-save').textContent=tr(l,first?'start':'save');$('flow-profile-close').textContent=tr(l,'back');for(const opt of goal.options)opt.textContent=goalName(opt.value,l);for(const opt of level.options)opt.textContent=opt.value+' · '+U(({B1:'Temel hazırlık',B2:'Orta ileri',C1:'Akademik Almanca',C2:'İleri uzmanlık'})[opt.value],l);
  };
  $('flow-profile-save').textContent=first?t('start'):t('save');$('flow-profile-close').textContent=t('back');
  $('flow-profile-close').onclick=()=>dialog.close();$('flow-profile-save').onclick=async()=>{const b=$('flow-profile-save');b.disabled=true;try{stop();persist({...profile,language:language.value,level:level.value,goal:goal.value});await onLanguage(profile.language);dialog.close();home()}finally{b.disabled=false}};
  if(!dialog.open)dialog.showModal();
 }
 function heading(title,sub){const head=el('div',undefined,'flow-section-heading');head.append(el('h2',title));if(sub)head.append(el('p',sub,'muted'));return head}
 function tile(title,desc,number,fn){const b=button('',fn,'flow-tile');const top=el('div',undefined,'flow-tile-top');top.append(el('span',number,'flow-number'),el('span','>','flow-arrow'));b.append(top,el('strong',title),el('small',desc));return b}
 function home(){
  if(!visible)return;view='home';stop();root.replaceChildren();root.dir=languageDirection(profile.language);
  const g=GOALS[profile.goal],s=stats(),header=el('div',undefined,'flow-hero');const left=el('div');left.append(el('div','BILGE PANTER  /  DEUTSCHFLOW','flow-kicker'),el('h1',msg('Almanca yolculuğun','Your German journey')),el('p',profile.level+' · '+goalName(profile.goal),'flow-hero-sub'),button(t('profile')+' >',()=>settings(),'flow-edit'));header.append(left,el('div',profile.level,'flow-level'));root.append(header);
  const resume=el('div',undefined,'flow-resume');const info=el('div');info.append(el('span',t('cards').toUpperCase(),'flow-kicker'),el('strong',s.shared+' '+t('shared')+' · '+s.personal+' '+t('personal')),el('small',syncLabel(),'muted'));resume.append(info,button(t('continue')+' →',goCards,'primary'));root.append(resume);
  if(profile.language!=='tr'&&s.translated<s.shared)root.append(el('p',s.translated+'/'+s.shared+' · '+msg('Makine çevirisi hazırlanıyor; eksik kartlar Almanca açıklama gösterir.','Machine translations: remaining cards show their German explanations.'),'muted'));
  const levelStats=trainingSummary(attempts,profile.level,profile.goal);
  const weakest=levelStats.filter(x=>x.total).sort((a,b)=>a.correct/a.total-b.correct/b.total)[0];
  const next=weakest&&weakest.correct/weakest.total<.8?weakest.module:(levelStats.find(x=>!x.attempts)?.module||'lesen');
  const daily=el('div',undefined,'flow-daily');const intro=el('div');intro.append(el('span',msg('BUGÜNKÜ PLAN','TODAY’S PLAN'),'flow-kicker'),el('strong',profile.level+' · '+t(moduleKey[next])),el('small',(s.due?s.due+' '+t('review'):'5–10 '+t('cards'))+' + '+t(moduleKey[next]),'muted'));daily.append(intro,button(t('cards'),goToday),button(t('start'),()=>exercise(next,false),'primary'));root.append(daily);
  root.append(heading(msg('Çalışma alanların','Your learning modules'),msg('Seviyene uygun kısa, özgün alıştırmalar.','Short original exercises for your selected level.')));
  const grid=el('div',undefined,'flow-grid');
  for(const [i,m] of MODULES.entries())grid.append(tile(t(moduleKey[m]),({lesen:'Lesen',hoeren:'Hören',schreiben:'Schreiben',sprechen:'Sprechen',grammatik:'Grammatik'})[m]+' · '+profile.level,'0'+(i+1),()=>exercise(m,false)));
  grid.append(tile(t('exam'),goalName(profile.goal),'06',examPage));root.append(grid);
  const summary=trainingSummary(attempts,profile.level,profile.goal);const examLevel=trainingLevel(profile,true);const examOnly=examLevel===profile.level?[]:trainingSummary(attempts.filter(x=>x.goal===profile.goal),examLevel,profile.goal);
  root.append(heading(t('analysis'),msg('Otomatik doğruluk ve öz değerlendirme ayrıdır.','Objective accuracy and self-assessment are separate.')));
  const panel=el('div',undefined,'flow-analysis');for(const r of summary){const row=el('div',undefined,'flow-metric');const val=r.total?Math.round(r.correct/r.total*100)+'%':r.selfTotal?r.selfCorrect+'/'+r.selfTotal+' · '+t('rubric'):'—';row.append(el('span',t(moduleKey[r.module])),el('strong',val),el('small',r.attempts+' '+t('practice')));panel.append(row)}root.append(panel);if(examOnly.some(r=>r.attempts)){root.append(heading(t('exam')+' · '+examLevel,g.name));const box=el('div',undefined,'flow-analysis');for(const r of examOnly){const row=el('div',undefined,'flow-metric');row.append(el('span',t(moduleKey[r.module])),el('strong',r.total?Math.round(r.correct/r.total*100)+'%':r.selfTotal?r.selfCorrect+'/'+r.selfTotal:'—'),el('small',r.attempts+' '+t('practice')));box.append(row)}root.append(box)}root.append(button(t('university')+' >',guide,'flow-guide-button'));
 }
 function examPage(){
  view='exam';stop();root.replaceChildren();const g=GOALS[profile.goal];root.append(button('‹ '+t('back'),home,'flow-back'),heading(t('exam'),goalName(profile.goal)));const card=el('div',undefined,'flow-panel');card.append(el('p',g.format),el('small',g.time,'muted'),anchor(t('official'),g.src),el('p',msg('Özgün kısa alıştırmalar. Tam sınav simülasyonu, resmî soru veya resmî puan değildir.','Original mini-drills, not a full mock exam, official questions or official scoring.'),'muted'));root.append(card);const grid=el('div',undefined,'flow-grid');for(const [i,m] of MODULES.entries())grid.append(tile(t(moduleKey[m]),trainingLevel(profile,true)+' · '+t('practice'),'0'+(i+1),()=>exercise(m,true)));root.append(grid);
 }
 function guide(){
  view='guide';stop();root.replaceChildren();root.append(button('‹ '+t('back'),home,'flow-back'),heading(t('university'),msg('Dil koşulları bölüme, başvuru türüne ve döneme göre değişebilir.','Language requirements depend on programme, application route and semester.')));
  const p=el('div',undefined,'flow-panel'),sel=el('select'),input=el('input');sel.append(new Option(msg('Üniversite seç','Select university'),''));for(const u of UNIVERSITIES)sel.append(new Option(u.name,u.id));sel.value=profile.university||'';input.placeholder=msg('Bölüm / program','Degree programme');input.value=profile.program||'';input.maxLength=150;const result=el('div');function render(){result.replaceChildren();const u=UNIVERSITIES.find(x=>x.id===sel.value);if(u){result.append(el('h3',u.name),el('p',u.requirement),el('small',u.scope,'muted'),el('p',msg('Önerilen hedef: ','Suggested target: ')+u.target),anchor(t('official'),u.source));}else result.append(el('p',msg('Resmî üniversite ve bölüm sayfasından doğrula.','Verify the official university and programme page.')));result.append(anchor('DAAD · Degree programmes','https://www.daad.de/en/studying-in-germany/universities/all-degree-programmes/'),anchor('DAAD · German language','https://www.daad.de/en/studying-in-germany/living-in-germany/german-language/'),anchor('HRK · Sprachnachweis','https://www.hrk.de/themen/internationales/internationale-studierende-und-forschende/hochschulzugang-fuer-internationale-studierende/sprachnachweis-deutsch/'),el('p',msg('Bölüme özgü kesin koşulu otomatik doğrulayamıyoruz. C1 akademik hazırlık genel öneridir; otomatik kabul garantisi değildir.','Exact programme requirements are not automatically verified. C1 academic preparation is a general recommendation, not guaranteed admission.'),'muted'))}
  sel.onchange=render;p.append(el('label',t('university')),sel,el('label',msg('Bölüm','Programme')),input,button(t('save'),()=>{persist({...profile,university:sel.value,program:input.value.trim()},false);render()},'primary'),result);root.append(p);render();
 }
 function exercise(module,exam){
  view='exercise';stop();const n=attempts.filter(x=>x.module===module&&x.goal===(exam?profile.goal:'general')).length,ex=makeExercise(profile,module,exam,n);active=ex;
  root.replaceChildren();const bar=el('div',undefined,'flow-exercise-bar');bar.append(button('‹ '+t('back'),exam?examPage:home,'flow-back'),el('span',ex.level+' · '+t(moduleKey[module]),'flow-kicker'));const clock=el('span','', 'flow-clock');bar.append(clock);root.append(bar,heading(ex.title,exam?GOALS[profile.goal].name:msg('Seviye alıştırması','Level practice')));
  const started=Date.now();const tick=()=>{const left=Math.max(0,ex.minutes*60-Math.floor((Date.now()-started)/1000));clock.textContent=Math.floor(left/60)+':'+String(left%60).padStart(2,'0');};tick();timeHandle=setInterval(tick,1000);
  const panel=el('div',undefined,'flow-panel');panel.lang='de';panel.dir='ltr';panel.append(el('p',ex.instruction,'flow-instruction'));root.append(panel);
  const record=(correct,total,evidence)=>{if(active!==ex)return;active='completed';if(timeHandle)clearInterval(timeHandle);timeHandle=null;const row={attempt_id:crypto.randomUUID(),exercise_id:ex.id,module,goal:ex.goal,level:ex.level,correct,total,evidence,seconds:Math.min(7200,Math.floor((Date.now()-started)/1000)),attempted_at:new Date().toISOString()};if(uid)row.user_id=uid;attempts.push(row);save('attempts',attempts);if(uid){save('outbox',[...local('outbox',[]),row]);cloudState='local'}const finish=el('div',undefined,'flow-result');finish.append(el('strong',correct+' / '+total+' · '+(evidence==='self'?t('rubric'):t('correct'))),el('small',syncLabel(),'muted'),button(t('next'),()=>exercise(module,exam),'primary'),button(t('plan'),home));const words=relatedWords([ex.title,ex.instruction,ex.passage,ex.model].filter(Boolean).join(' '));
   if(words.length){const links=el('div',undefined,'flow-related');links.append(el('strong',msg('Bu alıştırmadaki kelimeler','Vocabulary from this exercise')));for(const w of words)links.append(button(w.word,()=>goWord(w.id),'quiet'));root.append(links)}
   root.append(finish);if(uid)flush().then(()=>{if(active==='completed')finish.children[1].textContent=syncLabel()})};
  if(ex.kind==='objective'){
   if(ex.passage&&module==='hoeren'){panel.append(button('▶ '+t('listen'),()=>{if(!speak(ex.passage))status.textContent=msg('Almanca ses desteği bulunamadı.','German device speech is unavailable.');},'primary'));const status=el('p','', 'muted');panel.append(status);const transcript=el('details');transcript.hidden=true;transcript.append(el('summary','Transkript'),el('p',ex.passage));panel.append(transcript);ex.transcript=transcript;}
   else if(ex.passage)panel.append(el('p',ex.passage,'flow-passage'));
   const answers=[],nodes=[],feedback=[];ex.questions.forEach((q,i)=>{const box=el('fieldset',undefined,'flow-question');box.append(el('legend',(i+1)+'. '+q.prompt));if(q.type==='short'){const input=el('input');input.placeholder='Antwort';input.oninput=()=>{answers[i]=input.value};box.append(input);nodes.push([input]);}else{const opts=[...q.choices];if(i%2===0)opts.push(opts.shift());else opts.unshift(opts.pop());const buttons=opts.map(v=>{const b=button(v,()=>{answers[i]=v;buttons.forEach(x=>x.classList.toggle('picked',x===b))},'flow-choice');box.append(b);return b});nodes.push(buttons)}const fb=el('p','','flow-feedback');box.append(fb);feedback.push(fb);panel.append(box);});
   const check=button(t('check'),()=>{if(ex.questions.some((_,i)=>!String(answers[i]||'').trim())){check.textContent=msg('Tüm soruları cevapla','Answer all questions');return}check.disabled=true;let correct=0;ex.questions.forEach((q,i)=>{const ok=[q.answer,...(q.accept||[])].some(a=>norm(a)===norm(answers[i]));correct+=Number(ok);nodes[i].forEach(b=>b.disabled=true);feedback[i].textContent=(ok?'✓ ':'✕ ')+q.answer+' · '+q.feedback});if(ex.transcript)ex.transcript.hidden=false;record(correct,ex.questions.length,'objective')},'primary wide');panel.append(check);
  }else{
   const response=el('textarea');response.placeholder=module==='schreiben'?'Schreiben Sie hier …':'Notizen …';response.rows=6;const count=el('small','0 Wörter','muted');response.oninput=()=>count.textContent=response.value.trim().split(/\s+/).filter(Boolean).length+' Wörter';panel.append(response,count);
   if(module==='sprechen'){
    const audio=el('audio');audio.controls=true;audio.hidden=true;const note=el('small',msg('Kayıt yalnızca bu oturumda cihazında kalır.','Recording stays on this device for this session.'),'muted');
    const mic=button('● '+msg('Kayda başla','Record'),async()=>{if(recorder?.state==='recording'){recorder.stop();return}const generation=++recordGeneration;try{const media=await navigator.mediaDevices.getUserMedia({audio:true});if(generation!==recordGeneration||active!==ex){media.getTracks().forEach(x=>x.stop());return}stream=media;const parts=[];recorder=new MediaRecorder(media);recorder.ondataavailable=e=>{if(e.data.size)parts.push(e.data)};recorder.onstop=()=>{media.getTracks().forEach(x=>x.stop());if(generation!==recordGeneration||(active!==ex&&active!=='completed'))return;if(recordedURL)URL.revokeObjectURL(recordedURL);recordedURL=URL.createObjectURL(new Blob(parts,{type:recorder.mimeType||'audio/webm'}));audio.src=recordedURL;audio.hidden=false;mic.textContent='● '+msg('Yeniden kaydet','Record again')};recorder.start();mic.textContent='■ '+msg('Durdur','Stop')}catch{note.textContent=msg('Mikrofon kullanılamıyor. Sesli olarak çevrimdışı pratik yap.','Microphone unavailable. Practise speaking aloud.')}},'quiet');panel.append(mic,note,audio);
   }
   const rubric=el('div',undefined,'flow-rubric');rubric.hidden=true;rubric.append(el('h3',t('model')),el('p',ex.model,'flow-passage'),el('h3',t('rubric')));const items=ex.rubric.map(label=>{const row=el('label'),c=el('input');c.type='checkbox';row.append(c,el('span',label));rubric.append(row);return c});const done=button(t('save'),()=>{done.disabled=true;items.forEach(c=>c.disabled=true);response.disabled=true;if(recorder?.state==='recording')recorder.stop();record(items.filter(c=>c.checked).length,items.length,'self')},'primary wide');rubric.append(done);const reveal=button(t('model'),()=>{if(module==='schreiben'&&!response.value.trim()){response.focus();return}reveal.disabled=true;rubric.hidden=false},'primary wide');panel.append(reveal,rubric);
  }
 }
 return {async load(force){return load(force)},enter(){visible=true;home();if(loaded&&!local('profile',null))settings(true)},leave(){visible=false;stop();if(dialog.open)dialog.close()},refresh(){if(visible&&!active&&view==='home')home()},settings,language:()=>profile.language,exportData:()=>({profile:{...profile},attempts:[...attempts]})};
}

