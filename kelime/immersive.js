import {uiText as U, currentUiLanguage, localizedFamily} from './localization.js';
import {normalize, exercise} from './learning.js';
export const SKILLS={reading:'Okuduğunu anlama',listening:'Duyduğunu anlama',writing:'Kelimeleri yazma',speaking:'Sesle söyleme',usage:'Cümlede kullanma',recall:'Aktif hatırlama',collocation:'Kelime birliktelikleri'};
export const MODES={quick:'Hızlı',deep:'Derin',c1:'C1 / TestDaF'};
export const cleanWord=s=>String(s||'').replace(/\s*\([^)]*\)/g,'').replace(/\s*\+\s*(Dativ|Akkusativ|Genitiv|Nominativ|Infinitiv)\b/gi,'').trim();
const key=s=>normalize(cleanWord(s)).replace(/[«»„“”"'….,!?;:]/g,'').replace(/\s*\/\s*/g,' ').replace(/\s+/g,' ').trim();
const noArticle=s=>s.replace(/^(der|die|das|ein|eine)\s+/,'');
export function wordMatches(input,target,{article=true}={}){
 const a=key(input),b=key(target);if(!a||!b)return false;
 if(a===b)return true;
 if(!article&&noArticle(a)===noArticle(b))return true;
 const simple=s=>s.replace(/\b(etwas|jemanden|jemandem|jemand|man)\b/g,'').replace(/\s+/g,' ').trim();
 return !!simple(a)&&simple(a)===simple(b);
}
export function pairs(value){return String(value||'').trim().split(/\n\s*\n|\s+\/\s+/).filter(Boolean).map(block=>{const p=block.split(/\s+=\s+|\s+-\s+|\n/);return [p.shift().trim(),p.join(' ').trim()]})}
const GESTURES={1:'Takvimde bugünkü kartı bir sonraki güne itme hareketi yap.',2:'Bir şeyi avuçlarına alıp kendine doğru getir.',3:'Hayali bir kuralın üzerini çiz ve kaldır.',6:'Ellerinle bir yapının dağıldığını göster.',21:'İki elini terazi gibi yan yana tut ve karşılaştır.',25:'Hayali bir tohumu toprağa koyup büyümesini göster.',35:'Telefonla birine haber veriyormuş gibi yap.',50:'Bir elindeki hayali nesneyi öbüründekiyle değiştir.',63:'Bir dosyayı eline alıp sorumluluğu üstleniyormuş gibi yap.',71:'Hayali bir nesneyi elinin arkasında gizle.',82:'İki parmağınla tek bir noktayı göster ve ona odaklan.',90:'Elini yukarıdan aşağıya indirerek miktarın azaldığını göster.',95:'Hayali bir randevuyu takvimde başka güne kaydır.',106:'Elinle kırık bir kalp şekli çiz; incitme anlamını düşün.',118:'Hayali bir bilgiyi kitap sayfasından zihnine taşı.',139:'Birini teselli ediyormuş gibi nazikçe omzuna dokunma hareketi yap.',162:'Büyük bir parçayı küçük parçalara ayırma hareketi yap.',168:'İki elini birbirine bağla; bir şeyin ötekine bağlı olduğunu düşün.',195:'İki elini köprü gibi birleştir.',202:'Hayali bir hedefe uzanıp dokun.',215:'İki seçeneği göster, birini seçip kendine çek.',216:'Bir yana hafifçe eğilerek eğilim anlamını canlandır.',217:'Elini kalbine koy, sonra hayali bir talebi karşındakine ilet.',218:'Bir engeli göster, ardından elini engelin ötesine taşı.',224:'Bir listeye hayali bir madde daha ekle.',265:'Bir elinle diğer elinin yönünü değiştir.',286:'Elini yukarı kaldır.',287:'Elini aşağı indir.',327:'Bir nesneyi arka planla aynı renk yapıyormuş gibi gizle.',333:'Avucunu ileri doğru tutarak hayali bir tehlikeyi uzaklaştır.',353:'Hayali parçaları birleştirerek bir nesne üret.',358:'Bir anahtarı arıyormuş gibi ellerini aç.',389:'Tohum ekme hareketi yap.',390:'Hayali bir meyveyi dalından kopar.',399:'Bitkiye su dökme hareketi yap.',525:'Bir elin yükseldikçe diğer elini de yükselt.',542:'Yüzünü ellerinle kapatarak utanma hareketi yap.',553:'Bir yere iz bırakıp uzaklaştığını canlandır.',556:'Karşındaki kişiye bir fikir anlat, sonra anlaşma için el sıkışma hareketi yap.'};
const FALLBACK=[[/sınav|kurs|öğren|eğitim|öğrenci|üniversite|ders/i,['📚','➡️','🎓']],[/para|para|maliyet|ücret|fiyat|satın|bütçe/i,['💶','↔️','📋']],[/sağlık|hasta|tedavi|tıp/i,['🩺','➡️','👤']],[/şehir|bina|konut|ev |inşaat|mimari/i,['🏢','📐','🏠']],[/doğa|çevre|bitki|hayvan|orman|su |deniz/i,['🌿','↔️','🌍']],[/artış|artmak|yüksel|büyü/i,['📊','↗️','📈']],[/azal|düşüş|düşmek/i,['📊','↘️','📉']],[/gizle|gizli|sakla/i,['👀','🚫','🔒']],[/karşı|zıt|aksine/i,['⬅️','↔️','➡️']],[/konuş|anlat|ifade|iletişim|görüş/i,['💬','↔️','👥']],[/iş|meslek|çalışma|proje/i,['💼','➡️','🎯']]];
export function enrichmentFor(w,metadata={},bank=[]){
 const m=metadata[String(w.id)],curated=m&&m.word===w.word;
 const scene=curated?m.scene:(FALLBACK.find(([r])=>r.test(w.meaning||''))?.[1]||['💭','➡️','💬']);
 const family=curated&&m.family?m.family.filter(([d])=>key(d)!==key(w.word)):[];
 const base=noArticle(key(w.word)).split(' ').filter(x=>x.length>=6);
 if(family.length<2&&base.length)for(const card of bank){
  if(card.id===w.id||!card.word)continue;
  const name=noArticle(key(card.word));if(base.some(b=>name.length>=6&&(name.includes(b)||b.includes(name)))&&!family.some(([d])=>d===card.word))family.push([card.word,card.meaning]);
  if(family.length>=3)break;
 }
 return {scene,family:family.slice(0,4),curated:!!curated};
}
export function metrics(events,cardId=null){
 const result=Object.fromEntries(Object.keys(SKILLS).map(k=>[k,{total:0,correct:0,self:0,speech:0}]));
 for(const e of events||[]){if(cardId!==null&&e.card_id!==cardId||!result[e.skill])continue;const s=result[e.skill];s.total++;s.correct+=e.success?1:0;s.self+=e.evidence==='self'?1:0;s.speech+=e.evidence==='speech_match'?1:0}
 return result;
}
export function adaptivePlan(mode,events,progress,enabled=true){
 const plan=mode==='c1'?['collocation','gap','usage','recall']:['reading','listening','speaking','writing','usage','recall'];
 const failures=Math.max(Number(progress?.lapses||0),(events||[]).filter(e=>!e.success).length);
 if(!enabled)return {plan,failures:0,focus:null};
 const m=metrics(events),weak=plan.filter(k=>m[k]&&m[k].total>0&&m[k].correct/m[k].total<.7).sort((a,b)=>m[a].correct/m[a].total-m[b].correct/m[b].total)[0]||null;
 // Escalate from a short reminder to a visual/voice practice loop; retain each normal step.
 if(failures>=2&&mode==='c1')plan.unshift('reading');
 if(failures>=4&&mode==='c1')plan.splice(1,0,'listening');
 if(failures>=3&&mode==='deep'&&weak&&weak!=='reading'&&weak!=='recall'){const i=plan.indexOf(weak);plan.splice(i,1);plan.splice(1,0,weak)}
 return {plan,failures,focus:weak};
}
export function choicesFor(w,bank,field='meaning',correct=w[field]){
 const pool=[],seen=new Set([key(correct)]);
 for(const other of bank){if(other.id===w.id)continue;const val=field==='coll'?(other.coll||'').split(';').map(x=>x.trim()).find(Boolean):other[field];if(!val||seen.has(key(val)))continue;seen.add(key(val));pool.push(val)}
 const a=[correct];while(pool.length&&a.length<4)a.push(pool.splice(Math.floor(Math.random()*pool.length),1)[0]);
 for(let i=a.length-1;i>0;i--){const j=Math.floor(Math.random()*(i+1));[a[i],a[j]]=[a[j],a[i]]}return a;
}
export function createImmersive(opts){
 const {root,body,footer,label,track,setMessage,getBank,getMetadata,getEvents,getProgress,record,saveNote,finish,adaptiveEnabled,speak}=opts;
 const el=(tag,txt,cls)=>{let n=document.createElement(tag);if(txt!==undefined)n.textContent=txt;if(cls)n.className=cls;return n};
 let w=null,mode=null,idx=0,steps=[],context='',stats=[],results={},planInfo={},recognition=null,stepToken=0,firstRepeat=false;
 function btn(t,click,cls='quiet'){let b=el('button',t,cls);b.type='button';b.onclick=click;return b}
 function p(t,cls=''){return el('p',t,cls)}
 function title(t,sub){body.append(el('h2',t,'imm-heading'));if(sub)body.append(p(sub,'imm-instruction'))}
 function bottom(t,action){footer.replaceChildren(btn(t,action,'primary wide'))}
 function speakButton(t,v){return btn(t,()=>speak(v),'listen-control quiet')}
 function showStatus(t,kind){let n=el('p',t,'imm-feedback '+(kind||''));n.setAttribute('role','status');body.append(n);return n}
 function abort(){stepToken++;if(recognition){try{recognition.abort()}catch{}recognition=null}if('speechSynthesis' in window)window.speechSynthesis.cancel()}
 function hide(){abort();context='';w=null;root.hidden=true}
 function show(card,m){
  root.hidden=false;const ctx=m+':'+card.id+':'+card.word;
  if(context===ctx)return;abort();context=ctx;w=card;mode=m;idx=0;stats=[];results={};firstRepeat=false;
  planInfo=adaptivePlan(mode,getEvents().filter(e=>e.card_id===w.id),getProgress(w.id),adaptiveEnabled());steps=[...planInfo.plan];draw();
 }
 function recordResult(skill,success,evidence='automatic'){
  const result={skill,success:!!success,evidence};stats.push(result);results[skill]=result;record(w.id,skill,!!success,evidence,mode);
 }
 function advance(){
  abort();idx++;
  if(idx===steps.length&&adaptiveEnabled()&&!firstRepeat){
   const missed=Object.entries(results).find(([s,r])=>!r.success&&['reading','listening','writing','collocation','recall'].includes(s));
   if(missed){firstRepeat=true;steps.push(missed[0])}
  }
  draw()
 }
 function displayExample(container,example){for(const [de,tr] of pairs(example)){const item=el('div',undefined,'imm-example');item.append(p(de,'example-de'));if(tr)item.append(p(tr,'example-tr'));item.append(speakButton(U('Dinle'),de));container.append(item)}}
 function support(){
  const data=enrichmentFor(w,getMetadata(),getBank()),box=el('div',undefined,'memory-support');
  const pic=el('div',undefined,'memory-scene');pic.setAttribute('role','img');pic.setAttribute('aria-label',w.meaning||w.word);for(const [i,s] of data.scene.entries())pic.append(el('span',s,i===1?'scene-link':'scene-object'));box.append(pic,el('div',w.word,'memory-word'),p(w.meaning,'imm-meaning'));
  const de=pairs(w.example)[0];if(de){const cue=el('div',undefined,'memory-cue');cue.append(el('strong',U('Zihninde canlandır')),p(de[1]||w.meaning));box.append(cue)}
  const gesture=el('div',undefined,'memory-cue');gesture.append(el('strong',U('Hareketle bağla')),p((currentUiLanguage()==='tr'?GESTURES[w.id]:null)||(data.scene[1].includes('➡')||data.scene[1].includes('↗')||data.scene[1].includes('⬆')?U('Görseldeki geçişi ellerinle gösterirken Almanca kelimeyi sesli söyle.'):U('Görselin anlamına uygun bir jest yap, aynı anda kelimeyi sesli söyle.'))));box.append(gesture);
  if(w.explanation)box.append(p(w.explanation,'imm-explanation'));
  const family=el('div',undefined,'imm-family');family.append(el('strong',data.family.length?U('Kelime ailesi ve bağlantılı ifadeler'):U('Yakın anlamlı ifadeler')));
  if(data.family.length){for(const [de,tr] of data.family){const item=el('div',undefined,'family-item');item.append(el('span',de));const gloss=localizedFamily(de,tr);if(gloss)item.append(el('small',gloss));family.append(item)}}else family.append(p(w.syn||U('Bu kart için henüz bağlantılı ifade eklenmedi.'),'muted'));
  box.append(family);
  const note=el('div',undefined,'memory-note'),input=el('textarea');input.rows=2;input.maxLength=400;input.placeholder=U('Kendi hayatından bir çağrışım yaz...');input.value=w.mnemonic||'';input.setAttribute('aria-label',U('Kişisel hafıza ipucun'));const status=p('','imm-note-status');let save=btn(U('İpucumu kaydet'),async()=>{save.disabled=true;const id=w.id;try{const message=await saveNote(id,input.value.trim());if(w?.id===id)w={...w,mnemonic:input.value.trim()};status.textContent=message}catch(e){status.textContent=U('Kaydedilemedi: ')+e.message}finally{save.disabled=false}});
  note.append(el('strong',U('Kendi hafıza ipucun')),input,save,status);box.append(note);
  body.append(box)
 }
 function optionsQuestion(skill,prompt,sub,field,correct,after,pre){
  title(prompt,sub);if(pre)pre();const list=el('div',undefined,'imm-choices');let locked=false;
  for(const value of choicesFor(w,getBank(),field,correct)){const b=btn(value,()=>{if(locked)return;locked=true;const ok=key(value)===key(correct);recordResult(skill,ok);for(const ch of list.children){ch.disabled=true;if(key(ch.textContent)===key(correct))ch.classList.add('correct');else if(ch===b)ch.classList.add('wrong')}if(skill==='reading'){body.replaceChildren();body.scrollTop=0;}showStatus(ok?U('Doğru.'):U('Doğru cevap: ')+correct,ok?'ok':'wrong');after?.();bottom(U('Devam'),advance)},'imm-choice');list.append(b)}
  body.append(list);bottom(U('Bu adımı atla'),advance)
 }
 function reading(){
  optionsQuestion('reading',w.word,U('Türkçe anlamını seç. Cevaptan sonra görsel ipucu açılır.'),'meaning',w.meaning,()=>support(),()=>body.append(speakButton(U('Kelimeyi dinle'),cleanWord(w.word))));
  // Listening is optional in reading; no score is claimed for simply viewing.
 }
 function listening(){
  title(U('Dinle ve anla'),U('Almanca kelimeyi dinle, Türkçe anlamını seç.'));
  let heard=false;const voice=btn(U('▶ Kelimeyi dinle'),()=>{heard=speak(cleanWord(w.word));if(heard){voice.textContent=U('↻ Tekrar dinle');for(const b of list.children)b.disabled=false}else showStatus(U('Bu cihazda Almanca seslendirme kullanılamıyor. Adımı atlayabilirsin.'),'wrong')},'audio-hero');
  body.append(voice);const list=el('div',undefined,'imm-choices');
  let done=false;for(const value of choicesFor(w,getBank(),'meaning',w.meaning)){const b=btn(value,()=>{if(!heard||done)return;done=true;const ok=key(value)===key(w.meaning);recordResult('listening',ok);for(const ch of list.children){ch.disabled=true;if(key(ch.textContent)===key(w.meaning))ch.classList.add('correct');else if(ch===b)ch.classList.add('wrong')}showStatus((ok?U('Doğru: '):U('Doğru kelime: '))+w.word,ok?'ok':'wrong');const pair=pairs(w.example)[0];if(pair)body.append(speakButton(U('Örnek cümleyi dinle'),pair[0]));bottom(U('Devam'),advance)},'imm-choice');b.disabled=true;list.append(b)}body.append(list);bottom(U('Bu adımı atla'),advance)
 }
 function typing(skill){
  title(w.meaning,skill==='recall'?U('Almanca karşılığını hafızandan getir.'):U('Almanca kelimeyi doğru yaz. İsimlerde artikeli de kullan.'));
  const input=el('input');input.autocomplete='off';input.autocapitalize='off';input.spellcheck=false;input.placeholder=U('Almanca cevap');input.setAttribute('aria-label',U('Almanca cevabın'));body.append(input);
  let done=false;const check=()=>{if(done||!input.value.trim()){input.focus?.();return}done=true;const ok=wordMatches(input.value,w.word);input.disabled=true;recordResult(skill,ok);showStatus(ok?U('Doğru!'):U('Doğru cevap: ')+w.word,ok?'ok':'wrong');body.append(speakButton(U('Doğru cevabı dinle'),cleanWord(w.word)));if(!ok)support();bottom(U('Devam'),advance)};
  input.onkeydown=e=>{if(e.key==='Enter'){e.preventDefault();check()}};
  bottom(U('Kontrol et'),check);body.append(btn(U('Atla'),advance,'quiet skip-control'))
 }
 function speaking(){
  title(w.word,U('Önce dinle, sonra kelimeyi veya kısa ifadeyi sesli söyle.'));
  body.append(speakButton(U('▶ Almanca sesi dinle'),cleanWord(w.word)));const info=p(U('Mikrofon yalnızca sen başlattığında açılır. Tarayıcı ses tanıma hizmeti kullanabilir; uygulama ham ses veya konuşma metnini saklamaz.'),'muted');body.append(info);
  const status=p('','imm-feedback');status.setAttribute('role','status');const rec=window.SpeechRecognition||window.webkitSpeechRecognition;
  let transcript=null,done=false;const selfBox=el('div',undefined,'imm-self');
  function complete(ok,evidence){if(done)return;done=true;recordResult('speaking',ok,evidence);abort();selfBox.replaceChildren(p(ok?U('Değerlendirme kaydedildi.'):U('Tekrar edilmesi gereken beceri olarak kaydedildi.'),'imm-feedback'));bottom(U('Devam'),advance)}
  const mic=btn(rec?U('🎙 Mikrofonu aç'):U('Mikrofon desteği yok'),()=>{if(!rec||done)return;abort();const token=stepToken;try{recognition=new rec();recognition.lang='de-DE';recognition.interimResults=false;recognition.maxAlternatives=3;recognition.continuous=false;
   recognition.onstart=()=>{if(token===stepToken){status.textContent=U('Dinliyorum...');mic.disabled=true}};
   recognition.onresult=e=>{if(token!==stepToken)return;const alt=Array.from(e.results[e.resultIndex||0]);transcript=alt[0]?.transcript||'';const matched=alt.some(x=>wordMatches(x.transcript,w.word,{article:false}));status.textContent=U('Tanındı: ')+transcript+(matched?U(' · Kelime eşleşti.'):U(' · Beklenen: ')+w.word);selfBox.replaceChildren(btn(matched?U('Eşleşmeyi kaydet'):U('Eşleşmedi olarak kaydet'),()=>complete(matched,'speech_match'),matched?'primary wide':'quiet wide'),p(U('Bu sonuç ses tanıma eşleşmesidir; telaffuz kalitesi puanı değildir.'),'muted'))};
   recognition.onerror=e=>{if(token===stepToken){status.textContent=U('Ses tanıma kullanılamadı: ')+(e.error==='not-allowed'?U('mikrofon izni verilmedi.'):U('bağlantı veya destek sorunu.'));mic.disabled=false;manual()}};
   recognition.onend=()=>{if(token===stepToken)mic.disabled=false};recognition.start()
  }catch{status.textContent=U('Ses tanıma başlatılamadı.');mic.disabled=false;manual()}},'audio-hero');mic.disabled=!rec;
  function manual(){if(done)return;selfBox.replaceChildren(p(U('Kendi sesini dinlediğin örnekle karşılaştır ve dürüstçe değerlendir.'),'muted'),btn(U('Söyleyebildim'),()=>complete(true,'self'),'quiet'),btn(U('Tekrar etmem lazım'),()=>complete(false,'self'),'quiet'))}
  body.append(mic,status,selfBox,btn(U('Kendi kendime değerlendireceğim'),manual,'quiet skip-control'));if(!rec)manual();bottom(U('Bu adımı atla'),advance)
 }
 function usage(){
  const connectors=[['weil','çünkü'],['obwohl','-mesine rağmen'],['deshalb','bu nedenle'],['außerdem','ayrıca'],['dennoch','yine de'],['während','iken'],['einerseits ... andererseits','bir yandan ... diğer yandan']];
  const [con,tr]=connectors[w.id%connectors.length];title(w.word,mode==='c1'?U('Sınav tarzı: kelimeyi kullanarak gerekçeli bir Almanca cümle yaz. Mümkünse “')+con+(currentUiLanguage()==='tr'?('” ('+tr+') bağlacını kullan.'):('”')):U('Bu kelimeyi kendi hayatınla ilgili bir Almanca cümlede kullan.'));
  const input=el('textarea');input.placeholder=U('Kendi Almanca cümlen...');input.rows=4;input.maxLength=1000;input.setAttribute('aria-label',U('Almanca örnek cümlen'));body.append(input);let compared=false;
  bottom(U('Örneklerle karşılaştır'),()=>{if(!input.value.trim()){input.focus?.();return}if(compared)return;compared=true;input.disabled=true;const box=el('div',undefined,'compare-box');box.append(el('strong',U('Model cümleler (Türkçeleriyle)')));displayExample(box,w.example);box.append(p(U('Kendi cümlenin anlamını, fiilin konumunu, hâl eklerini ve kelimenin bağlama uygunluğunu kontrol et. Bu adım öz değerlendirmedir; otomatik gramer puanı verilmez.'),'muted'));body.append(box);footer.replaceChildren(btn(U('Tekrar gerekli'),()=>{recordResult('usage',false,'self');advance()},'quiet'),btn(U('Doğru kullanabildim'),()=>{recordResult('usage',true,'self');advance()},'primary'))});body.append(btn(U('Atla'),advance,'quiet skip-control'))
 }
 function gap(){
  const q=pairs(w.example).map(([de])=>exercise({...w,example:de},'cloze')).find(Boolean);
  if(!q){title(U('Cümle içinde hatırla'),U('Türkçesinden Almanca kelimeyi hatırla. Bu kelimede otomatik boşluk oluşturulamıyor.'));body.append(p(w.meaning,'imm-prompt'));const input=el('input');input.placeholder=U('Almanca kelime');input.setAttribute('aria-label',U('Almanca kelime'));body.append(input);let done=false;const check=()=>{if(done||!input.value.trim())return;done=true;input.disabled=true;const ok=wordMatches(input.value,w.word);recordResult('recall',ok);showStatus(ok?U('Doğru!'):U('Doğru cevap: ')+w.word,ok?'ok':'wrong');displayExample(body,w.example);bottom(U('Devam'),advance)};bottom(U('Kontrol et'),check);body.append(btn(U('Atla'),advance,'quiet skip-control'));return}
  title(U('Boşluğu tamamla'),U('Akademik bağlamda eksik kelimeyi yaz.'));body.append(p(q.prompt,'imm-prompt'));const input=el('input');input.placeholder=U('Eksik kelime');input.setAttribute('aria-label',U('Eksik Almanca kelime'));input.autocomplete='off';body.append(input);let done=false;const check=()=>{if(done||!input.value.trim())return;done=true;input.disabled=true;const ok=wordMatches(input.value,q.answer);recordResult('recall',ok);showStatus(ok?U('Doğru!'):U('Doğru cevap: ')+q.answer,ok?'ok':'wrong');displayExample(body,w.example);bottom(U('Devam'),advance)};input.onkeydown=e=>{if(e.key==='Enter'){e.preventDefault();check()}};bottom(U('Kontrol et'),check);body.append(btn(U('Atla'),advance,'quiet skip-control'))
 }
 function collocation(){
  const coll=(w.coll||'').split(';').map(s=>s.trim()).find(Boolean);
  if(coll){optionsQuestion('collocation',w.word,U('Kelimeyle kullanılan uygun ifadeyi seç.'),'coll',coll,()=>displayExample(body,w.example));return}
  title(w.word,U('Bu kelimede henüz kolokasyon yok. Örnek cümleleri inceleyebilirsin.'));displayExample(body,w.example);bottom(U('Devam'),advance)
 }
 function done(){
  title(U('Çalışma tamamlandı'),w.word);const m=metrics(getEvents(),w.id);renderMetrics(body,m);
  const attempted=stats.length,correct=stats.filter(s=>s.success).length;body.append(p(attempted?correct+' / '+attempted+U(' başarılı etkinlik.'):U('Bu turda değerlendirilen etkinlik yok.'),'imm-feedback'));
  if(firstRepeat)body.append(p(U('Zorlandığın bir beceri tekrar çalışıldı.'),'muted'));
  body.append(p(U('Şimdi kendini değerlendir. Bu seçim bir sonraki FSRS tekrar tarihini belirler.'),'imm-instruction'));
  footer.replaceChildren(...[['again',U('Tekrar')],['hard',U('Zor')],['good',U('İyi')],['easy',U('Kolay')]].map(([r,t])=>btn(t,()=>finish(r),'deep-grade '+r)))
 }
 function draw(){
  if(!w)return;body.replaceChildren();body.scrollTop=0;footer.replaceChildren();
  const skill=steps[idx];label.textContent=skill?(mode==='c1'?'C1 / TestDaF':U('Derin öğrenme'))+' · '+(idx+1)+' / '+steps.length:U('Beceri profili');
  track.replaceChildren();for(let i=0;i<steps.length;i++){const bar=el('span',undefined,i<idx?'done':i===idx?'active':'');track.append(bar)}
  root.classList.toggle('finished',!skill);
  if(skill&&idx===0&&planInfo.failures>=2){const n=p(U('Akıllı çalışma: ')+(planInfo.focus?U(SKILLS[planInfo.focus])+U(' öncelikli.'):U('Görsel ve sesli destek öncelikli.')),'adaptive-note');body.append(n)}
  if(skill&&firstRepeat&&idx===steps.length-1)body.append(p(U('Ek tekrar · zorlandığın beceri'),'adaptive-note'));
  if(!skill){done();return}
  ({reading,listening,speaking,writing:()=>typing('writing'),recall:()=>typing('recall'),usage,collocation,gap})[skill]()
 }
 return {show,hide,reset:()=>{abort();context='';w=null},skip:()=>{if(w)advance()}}
}
export function renderMetrics(root,m){
 const wrap=document.createElement('div');wrap.className='skill-metrics';
 for(const [skill,label] of Object.entries(SKILLS)){
  const s=m[skill];const item=document.createElement('div');item.className='skill-metric';
  const row=document.createElement('div'),name=document.createElement('span'),count=document.createElement('strong');name.textContent=U(label);count.textContent=s.total?Math.round(s.correct/s.total*100)+'% ('+s.total+')':U('Henüz ölçülmedi');row.append(name,count);item.append(row);
  const meter=document.createElement('div');meter.className='skill-meter';const fill=document.createElement('span');fill.style.width=s.total?(s.correct/s.total*100)+'%':'0%';meter.append(fill);item.append(meter);
  if(s.self||s.speech){const note=document.createElement('small');note.textContent=[s.self?s.self+U(' öz değerlendirme'):'',s.speech?s.speech+U(' ses tanıma eşleşmesi'):''].filter(Boolean).join(' · ');item.append(note)}wrap.append(item)
 }
 root.append(wrap)
}

