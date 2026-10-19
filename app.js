import { LESSONS } from './data.js';
import { SUPABASE_URL, SUPABASE_ANON_KEY } from './cloud-config.js';

const STORE_KEY = 'deutschflow_state_v1';
const DIRTY_KEY = 'deutschflow_unsynced_v1';
const TOTAL = LESSONS.length;
const LESSON_BY_ID = new Map(LESSONS.map(l => [l.id, l]));
const content = document.getElementById('app-content');
const overlay = document.getElementById('modal-overlay');
const cloudEnabled = Boolean(SUPABASE_URL.trim() && SUPABASE_ANON_KEY.trim());
let currentView = 'dashboard';
let searchQuery = '';
let levelFilter = 'all';
let statusFilter = 'all';
let authMode = 'login';
let installPrompt = null;
let cloudTimer = null;
let syncInProgress = false;
let syncRequested = false;
const cloud = { client:null, user:null, ready:false, lastSync:null, error:null };

const emptyRecord = () => ({ completed:false, completedAt:null, note:'', updatedAt:null });
const defaults = () => ({
  version:1,
  progress:Object.fromEntries(LESSONS.filter(l=>l.initialDone).map(l=>[l.id, { completed:true, completedAt:null, note:'', updatedAt:null }])),
  settings:{weeklyGoal:5, startDate:'', baselineDone:13, updatedAt:null}
});
const safeRecord = raw => ({
  completed:raw?.completed === true,
  completedAt: typeof raw?.completedAt === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(raw.completedAt) ? raw.completedAt : null,
  note:typeof raw?.note === 'string' ? raw.note.slice(0,3000) : '',
  updatedAt:typeof raw?.updatedAt === 'string' ? raw.updatedAt : null
});
const safeSettings = raw => ({
  weeklyGoal:Math.min(30,Math.max(1,parseInt(raw?.weeklyGoal,10)||5)),
  startDate:typeof raw?.startDate === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(raw.startDate) ? raw.startDate : '',
  baselineDone: Math.max(0, Math.min(TOTAL, parseInt(raw?.baselineDone,10)||0)),
  updatedAt:typeof raw?.updatedAt === 'string' ? raw.updatedAt : null
});
function loadState() {
  try {
    const raw = localStorage.getItem(STORE_KEY);
    if (!raw) return defaults();
    const from = JSON.parse(raw);
    const progress = {};
    for(const [idStr,value] of Object.entries(from.progress || {})) {
      const id = Number(idStr);
      if (LESSON_BY_ID.has(id)) progress[id] = safeRecord(value);
    }
    return {version:1,progress,settings:safeSettings(from.settings || {})};
  } catch { return defaults(); }
}
let state = loadState();
let dirty = {lessons:new Set(), settings:false};
try {
  const raw = JSON.parse(localStorage.getItem(DIRTY_KEY)||'{}');
  dirty.lessons = new Set((raw.lessons||[]).map(Number).filter(id=>LESSON_BY_ID.has(id)));
  dirty.settings = raw.settings === true;
} catch { /* Bozuk eski veri, en güncel yerel durum korunur. */ }

const esc = text => String(text ?? '').replace(/[&<>"']/g,ch=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[ch]));
const getRecord = id => state.progress[id] || emptyRecord();
const countDone = () => LESSONS.filter(l => getRecord(l.id).completed).length;
const getNext = () => LESSONS.find(l => !getRecord(l.id).completed) || null;
const levelClass = level => level==='C1'?'c1':level==='B2/C1'?'mix':'';
const pct = (a,b) => b ? Math.round(a / b * 100) : 0;
const dateLocal = (date=new Date()) => {
  const d=new Date(date);return `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`;
};
const niceDate = value => !value ? '—' : new Date(value+'T12:00:00').toLocaleDateString('tr-TR',{day:'numeric',month:'short',year:'numeric'});
const datePlusDays = (base, days) => {const d=new Date(base);d.setDate(d.getDate()+days);return dateLocal(d);};
const persist = () => {
  localStorage.setItem(STORE_KEY, JSON.stringify(state));
  localStorage.setItem(DIRTY_KEY, JSON.stringify({lessons:[...dirty.lessons],settings:dirty.settings}));
};
function changeLesson(id, edits) {
  const old=getRecord(id);
  state.progress[id]=safeRecord({...old,...edits,updatedAt:new Date().toISOString()});
  dirty.lessons.add(id);persist();updateUI();queueCloudSync();
}
function setSettings(settings) {
  state.settings=safeSettings({...state.settings,...settings,updatedAt:new Date().toISOString()});
  dirty.settings=true;persist();updateUI();queueCloudSync();
}
function toast(message,isError=false) {
  const stack=document.getElementById('toast-stack');
  const item=document.createElement('div');item.className=`toast${isError?' error':''}`;item.textContent=message;
  stack.append(item);setTimeout(()=>item.remove(),4700);
}
function navigate(view) {
  if(!['dashboard','lessons','stats','settings'].includes(view))return;
  currentView=view;
  document.querySelectorAll('[data-view]').forEach(button=>{
    const active=button.dataset.view===view;
    button.classList.toggle('active',active);
    if(active)button.setAttribute('aria-current','page'); else button.removeAttribute('aria-current');
  });
  document.getElementById('topbar-name').textContent=({dashboard:'Öğrenme paneli',lessons:'Ders kütüphanesi',stats:'İlerleme analizi',settings:'Ayarlar & senkron'}[view]);
  renderContent();window.scrollTo({top:0,behavior:'auto'});
}
function updateChrome() {
  const done=countDone(), progress=pct(done,TOTAL);
  document.getElementById('sidebar-progress').style.width=`${progress}%`;
  document.getElementById('sidebar-done').textContent=`${done} / ${TOTAL} ders`;
  document.getElementById('sidebar-percent').textContent=`${progress}%`;
  const net=document.getElementById('network-status');
  const label= !navigator.onLine?'Çevrimdışı':
    !cloudEnabled?'Cihazda kayıtlı':
    cloud.error?'Bağlantı sorunu':
    !cloud.user?'Bulut hazır, giriş gerekli':
    syncInProgress?'Senkronize ediliyor':
    dirty.lessons.size||dirty.settings?'Kaydedilecek değişiklik var':'Bulutla eşitlendi';
  net.textContent='';let dot=document.createElement('i');net.append(dot,document.createTextNode(' '+label));
  net.className='network-status '+(cloud.error?'error':cloud.user&&!syncInProgress&&!dirty.lessons.size&&!dirty.settings?'synced':cloud.user?'pending':'');
  document.getElementById('cloud-button').title=label;
}
function updateUI() {updateChrome();renderContent();}
function renderContent() {
  if(currentView==='dashboard')content.innerHTML=dashboardHTML();
  else if(currentView==='lessons')content.innerHTML=lessonsHTML();
  else if(currentView==='stats')content.innerHTML=statsHTML();
  else content.innerHTML=settingsHTML();
}
function headerHTML(eyebrow,title,desc) {
  return `<div class="page-head"><div><p class="page-eyebrow">${esc(eyebrow)}</p><h1 class="page-title">${title}</h1><p class="page-desc">${desc}</p></div><div class="date-pill">${new Date().toLocaleDateString('tr-TR',{day:'numeric',month:'long',year:'numeric'})} ✦</div></div>`;
}
function planStatus() {
  const s=state.settings,done=countDone();
  if(!s.startDate) return {label:'Plan tarihi bekleniyor',description:'Hız karşılaştırması için Ayarlar bölümünden plan başlangıç tarihini seç.',type:'empty'};
  const beginning=new Date(s.startDate+'T00:00:00');
  if(Number.isNaN(+beginning))return {label:'Geçersiz tarih',description:'Plan başlangıcını düzelt.',type:'error'};
  const elapsed=Math.floor((new Date(dateLocal()+'T12:00:00')-new Date(s.startDate+'T12:00:00'))/86400000);
  if(elapsed<0)return {label:'Plan henüz başlamadı',description:`Planın ${niceDate(s.startDate)} tarihinde başlayacak.`,type:'empty'};
  const expected=Math.floor(elapsed * s.weeklyGoal / 7);
  const gained=Math.max(0,done-s.baselineDone);
  const diff=gained-expected;
  if(diff>=1)return {label:`${diff} video öndesin ✦`,description:`Plan başladığından beri ${gained} video · beklenen ${expected}.`,type:'ahead'};
  if(diff<=-1)return {label:`${Math.abs(diff)} video geridesin`,description:`Plan başladığından beri ${gained} video · beklenen ${expected}.`,type:'behind'};
  return {label:'Plandasın ✓',description:`Plan başladığından beri ${gained} video · beklenen ${expected}.`,type:'ontrack'};
}
function thisWeekDone(){
  const now=new Date(),day=(now.getDay()+6)%7,monday=new Date(now.getFullYear(),now.getMonth(),now.getDate()-day);
  const sunday=new Date(monday);sunday.setDate(monday.getDate()+7);
  return LESSONS.filter(l=>{const d=getRecord(l.id);return d.completed && d.completedAt && d.completedAt>=dateLocal(monday) && d.completedAt<dateLocal(sunday);}).length;
}
function nextStepsCard(l){return `<div class="next-item"><div class="next-num">${String(l.id).padStart(2,'0')}</div><div><div class="next-name">${esc(l.title)}</div><div class="next-sub">Lektion ${esc(l.lektion)} · ${esc(l.level)}</div></div><a class="next-action" href="${esc(l.url)}" target="_blank" rel="noopener noreferrer" aria-label="${esc(l.title)} YouTube'da aç">▶ Aç ↗</a></div>`;}
function levelBars() {
  return ['B2','B2/C1','C1'].map((level,index)=>{
    const group=LESSONS.filter(l=>l.level===level),done=group.filter(l=>getRecord(l.id).completed).length;
    const labels=['B2 · Temel ve pekiştirme','B2/C1 · Köprü konular','C1 · İleri anlatım'];
    return `<div class="progress-line"><div class="progress-line-head"><span>${labels[index]}</span><span>${done}/${group.length} · %${pct(done,group.length)}</span></div><div class="bar-track"><div class="bar-fill ${index===1?'blue':index===2?'purple':''}" style="width:${pct(done,group.length)}%"></div></div></div>`;
  }).join('');
}
function dashboardHTML(){
  const done=countDone(),remaining=TOTAL-done,next=getNext(),percentage=pct(done,TOTAL);
  const goal=state.settings.weeklyGoal,weeks=Math.ceil(remaining/goal),finish=remaining?niceDate(datePlusDays(new Date(),weeks*7)):'Tamamlandı';
  const circle=2*Math.PI*74,off=circle*(1-done/TOTAL);
  const plan=planStatus();
  return headerHTML('KİŞİSEL DİL YOLCULUĞUN','Guten Tag! <span style="color:var(--mint)">✳</span>','Hazırsan kaldığın yerden devam edelim. Her tamamlanan ders seni hedefine yaklaştırıyor.')+
  `<section class="dashboard-hero" aria-label="Sıradaki ders">
    <div class="hero-content"><span class="hero-tag">✦ &nbsp; SIRADAKİ DERS · ${next?`#${next.id}`:'TAMAMLANDI'}</span>
      <h2 class="hero-title">${next?esc(next.title):'Tebrikler! 107 dersi de tamamladın.'}</h2>
      <p class="hero-desc">${next?`Lektion ${esc(next.lektion)} · ${esc(next.level)} · Doğrudan YouTube videosuna git.`:'Yeni tekrar hedefleri belirleyerek dilini geliştirmeye devam et.'}</p>
      <div class="hero-actions">${next?`<a class="button" href="${esc(next.url)}" target="_blank" rel="noopener noreferrer">▶ &nbsp; Videoyu aç ↗</a><button class="button ghost" data-complete="${next.id}">✓ &nbsp; Bitirdim</button>`:`<button class="button" data-view="stats">İlerlemeni incele ↗</button>`}</div>
    </div><div class="hero-ring-wrap"><svg class="hero-ring" viewBox="0 0 178 178" aria-hidden="true"><circle class="ring-base" cx="89" cy="89" r="74"/><circle class="ring-value" cx="89" cy="89" r="74" stroke-dasharray="${circle}" stroke-dashoffset="${off}"/></svg><div class="hero-ring-label"><strong>${percentage}%</strong><span>İLERLEME</span></div></div>
  </section>
  <div class="metric-grid">
    <div class="metric-card"><div class="metric-title">✓ Tamamlanan</div><div class="metric-value mint">${done}</div><div class="metric-helper">${TOTAL} dersin içinden</div></div>
    <div class="metric-card"><div class="metric-title">◷ Kalan ders</div><div class="metric-value">${remaining}</div><div class="metric-helper">Sıradaki adımların</div></div>
    <div class="metric-card"><div class="metric-title">⊞ Haftalık hedef</div><div class="metric-value sky">${goal}</div><div class="metric-helper">Bu hafta: ${thisWeekDone()} tamamlandı</div></div>
    <div class="metric-card"><div class="metric-title">⌁ Tahmini kalan</div><div class="metric-value amber">${weeks} <span style="font-size:14px;font-weight:700">hafta</span></div><div class="metric-helper">Bitiş: ${finish}</div></div>
  </div>
  <div class="dashboard-panels">
    <section><div class="section-heading"><h2 class="section-title">Sıradaki adımlar</h2><button type="button" data-view="lessons" class="section-link">Tüm dersler ↗</button></div><div class="panel"><p class="panel-title">Öğrenme sıran</p><p class="panel-subtitle">Yarım kalan ilk üç ders · Tek dokunuşla videoya geç</p><div class="next-list">${LESSONS.filter(l=>!getRecord(l.id).completed).slice(0,3).map(nextStepsCard).join('')||'<p>Hiç ders kalmadı. Harika iş!</p>'}</div></div></section>
    <section><div class="section-heading"><h2 class="section-title">Seviye bazında</h2><button type="button" data-view="stats" class="section-link">Ayrıntılar ↗</button></div><div class="panel"><p class="panel-title">B2 → C1 ilerlemen</p><p class="panel-subtitle">Sınıflandırma: B2 / B2–C1 ortak / C1 ağırlıklı</p>${levelBars()}<div class="soft-footnote">✦ Seviye etiketleri konu ağırlığına göre yol göstericidir; resmî ve kesin sınav konu listesi değildir.</div></div></section>
  </div>
  <div class="plan-strip"><div class="plan-left"><strong>${esc(plan.label)}</strong><p>${esc(plan.description)}</p></div><div class="plan-right"><button type="button" data-view="settings" class="section-link">Hedefi düzenle ↗</button></div></div>`;
}
function lessonCard(l) {
  const r=getRecord(l.id);
  return `<article class="lesson-card ${r.completed?'is-done':''}" data-lesson-id="${l.id}"><div class="lesson-index">${r.completed?'✓':String(l.id).padStart(2,'0')}</div><div><div class="lesson-heading"><h3 class="lesson-title">${esc(l.title)}</h3><span class="level-tag ${levelClass(l.level)}">${esc(l.level)}</span></div><div class="lesson-sub">Lektion ${esc(l.lektion)} · ${r.completed?'Tamamlandı'+(r.completedAt?' · '+niceDate(r.completedAt):' · eski kayıt'):'Henüz tamamlanmadı'}</div><div class="lesson-actions"><button type="button" class="text-btn" data-note="${l.id}">✎ ${r.note?'Notu düzenle':'Not ekle'}</button>${r.note?`<span class="inline-note">${esc(r.note)}</span>`:''}</div></div><div class="lesson-tools"><a class="button secondary small" href="${esc(l.url)}" target="_blank" rel="noopener noreferrer">▶ Video ↗</a><button type="button" data-complete="${l.id}" class="complete-btn ${r.completed?'is-done':''}" aria-pressed="${r.completed}">${r.completed?'✓ Bitti':'○ Bitirdim'}</button></div></article>`;
}
function matchingLessons(){
  const query=searchQuery.toLocaleLowerCase('tr-TR').trim();
  return LESSONS.filter(l=>(levelFilter==='all'||l.level===levelFilter)&&
    (statusFilter==='all'||(statusFilter==='done'&&getRecord(l.id).completed)||(statusFilter==='todo'&&!getRecord(l.id).completed))&&
    (!query||`${l.id} ${l.lektion} ${l.title} ${l.why}`.toLocaleLowerCase('tr-TR').includes(query)));
}
function renderLessonList() {
  const results=matchingLessons(),list=document.getElementById('lesson-list'),count=document.getElementById('lesson-count');
  if(!list)return;
  count.textContent=`${results.length} / ${TOTAL} ders gösteriliyor`;
  list.innerHTML=results.length?results.map(lessonCard).join(''):'<div class="empty-state">Bu filtrelere uygun ders bulunamadı.<br>Arama veya filtreleri değiştirmeyi dene.</div>';
}
function lessonsHTML() {
  return headerHTML('DERS KÜTÜPHANESİ','107 ders. Tek bir yolculuk.','Video bağlantıları, B2/C1 seviyeleri ve kişisel notların tek bir yerde.')+
  `<div class="page-toolbar"><label class="search-box"><span class="search-symbol">⌕</span><input type="search" id="lesson-search" placeholder="Ders veya konu ara (örn. Passiv)…" value="${esc(searchQuery)}" aria-label="Ders ara"></label>
    <div class="segmented" aria-label="Seviye filtresi">${[['all','Hepsi'],['B2','B2'],['B2/C1','B2/C1'],['C1','C1']].map(([v,t])=>`<button type="button" data-level="${v}" class="${levelFilter===v?'active':''}" aria-pressed="${levelFilter===v}">${t}</button>`).join('')}</div></div>
  <div class="page-toolbar" style="margin-bottom:7px"><div class="segmented" aria-label="Durum filtresi">${[['all','Tüm durumlar'],['todo','Yapılacak'],['done','Tamamlanan']].map(([v,t])=>`<button type="button" data-status="${v}" class="${statusFilter===v?'active':''}" aria-pressed="${statusFilter===v}">${t}</button>`).join('')}</div><span class="notice" style="padding:7px 10px">YouTube için internet gerekir ↗</span></div>
  <div class="list-summary"><span id="lesson-count">${matchingLessons().length} / ${TOTAL} ders gösteriliyor</span><span>Durumunu istediğin zaman değiştirebilirsin</span></div><div id="lesson-list" class="lesson-list">${matchingLessons().map(lessonCard).join('')}</div>`;
}
function statsHTML(){
  const done=countDone(),goal=state.settings.weeklyGoal,week=thisWeekDone(),rem=TOTAL-done;
  const plan=planStatus(),levels=['B2','B2/C1','C1'];
  const amounts=levels.map(level=>LESSONS.filter(l=>l.level===level).length);
  return headerHTML('VERİYLE ÖĞREN','İlerleme analizin.','Nerede olduğunu ve bir sonraki kilometre taşını net biçimde gör.')+
  `<div class="metric-grid"><div class="metric-card"><div class="metric-title">Genel ilerleme</div><div class="metric-value mint">${pct(done,TOTAL)}%</div><div class="metric-helper">${done}/${TOTAL} ders</div></div><div class="metric-card"><div class="metric-title">Bu hafta tamamlanan</div><div class="metric-value sky">${week}</div><div class="metric-helper">Hedef: ${goal} video</div></div><div class="metric-card"><div class="metric-title">Eksik video</div><div class="metric-value">${rem}</div><div class="metric-helper">Henüz izlenmemiş</div></div><div class="metric-card"><div class="metric-title">Plan karşılaştırması</div><div class="metric-value amber" style="font-size:17px;padding-top:8px">${esc(plan.label)}</div><div class="metric-helper">${esc(plan.type==='empty'?'Başlangıç tarihi seçilmeli':plan.description)}</div></div></div>
  <div class="stats-grid"><section class="panel"><h2 class="chart-title">Tüm videoların dağılımı</h2><div class="stacked-track"><div style="width:${pct(done,TOTAL)}%;background:#54e7b0"></div><div style="width:${pct(rem,TOTAL)}%;background:#273953"></div></div><div class="legend"><span><b style="background:#54e7b0"></b>${done} tamamlandı</span><span><b style="background:#536783"></b>${rem} kaldı</span></div><div class="small-kpis"><div class="small-kpi"><strong>${amounts[0]}</strong><span>B2 videosu</span></div><div class="small-kpi"><strong>${amounts[1]}</strong><span>B2/C1 ortak</span></div><div class="small-kpi"><strong>${amounts[2]}</strong><span>C1 ağırlıklı</span></div><div class="small-kpi"><strong>${Math.ceil(rem/goal)}</strong><span>Hedefle kalan hafta</span></div></div></section>
  <section class="panel"><h2 class="chart-title">Seviyelere göre ilerleme</h2>${levelBars()}<div class="soft-footnote">Sınıflandırma Schubert-Verlag'ın B2/C1 alıştırmaları ve Goethe seviye tanımlarına dayanan pratik bir rehberdir.</div></section>
  <section class="panel"><h2 class="chart-title">Kilometre taşların</h2>${[25,50,75,100].map(percent=>{const threshold=Math.ceil(TOTAL*percent/100),left=Math.max(0,threshold-done);return `<div class="milestone"><div><strong>%${percent} · ${threshold} ders</strong><p>${left?'Bu hedefe '+left+' video kaldı':'Tebrikler, bu eşik tamamlandı.'}</p></div><div class="milestone-value">${left?'−'+left:'✓ Bitti'}</div></div>`;}).join('')}</section>
  <section class="panel"><h2 class="chart-title">Çalışma ritmin</h2><p class="page-desc" style="margin:0">Bu haftanın tamamlanmış dersleri (gerçek tarih girilmiş olanlar)</p><div class="progress-line"><div class="progress-line-head"><span>${week} / ${goal} video</span><span>%${Math.min(100,pct(week,goal))}</span></div><div class="bar-track"><div class="bar-fill blue" style="width:${Math.min(100,pct(week,goal))}%"></div></div></div><div class="soft-footnote">Excel'den gelen ilk 13 dersin tamamlanma tarihleri bilinmediği için haftalık başarıya geriye dönük eklenmez. Bundan sonra işaretlediklerin otomatik tarihlenir.</div></section></div>`;
}
function settingsHTML(){
  const s=state.settings;
  const user=cloud.user;
  const isOnline=navigator.onLine;
  return headerHTML('KENDİ SİSTEMİNİ KUR','Ayarlar & senkron.','Hedeflerini değiştir, ilerlemeni yedekle veya başka cihazlarınla eşitle.')+
  `<div class="settings-layout">
  <section class="settings-card"><h2>🎯 Çalışma planın</h2><p>Haftalık video hedefini belirle. Plan başlangıcından itibaren önde mi geride mi olduğunu takip et.</p><form id="settings-form"><div class="form-field"><label for="weekly-goal">Haftalık hedef (video)</label><input id="weekly-goal" name="weeklyGoal" type="number" min="1" max="30" required value="${s.weeklyGoal}"><small>Örn. 5 video / hafta. Bitirme tarihi otomatik hesaplanır.</small></div><div class="form-field"><label for="start-date">Takip başlangıç tarihi</label><input id="start-date" name="startDate" type="date" value="${esc(s.startDate)}"><small>Boşsa 'önde/geride' sonucu gösterilmez.</small></div><div class="notice">İlk planı oluşturduğunda o ana kadar bitirmiş olduğun ders sayısı başlangıç değeri kabul edilir. Böylece geçmişteki 13 derse yanlış tarih atamayız.</div><button type="submit" class="button">✓ Planı kaydet</button></form></section>
  <section class="settings-card"><h2>☁ Cihazlar arası senkronizasyon</h2><p>Bilgisayarda bitirdiğin ders telefonda da görünsün.</p>${!cloudEnabled?`<div class="notice warning">Şu anda yalnızca bu tarayıcıya kaydediliyor. GitHub Pages tek başına cihazlar arasında veri paylaşmaz.</div><ol class="setup-steps"><li>Ücretsiz Supabase projesi oluştur.</li><li><code>supabase-setup.sql</code> dosyasını SQL Editor'da çalıştır.</li><li><code>cloud-config.js</code> içindeki URL ve public key değerlerini girip yeniden yayımla.</li><li>Uygulamada hesabınla giriş yap.</li></ol><button class="button secondary" type="button" data-cloud-modal>Bulut kurulumu hakkında bilgi</button>`:
   user?`<div class="account-badge">✓ Bağlı hesap: <strong>${esc(user.email||'Kullanıcı')}</strong></div><div class="notice">${cloud.error?'Son senkronizasyonda sorun oluştu. Yerel değişikliklerin saklandı.':'Bulut hesabın etkin. Değişiklikler bağlantı olduğunda aktarılır.'}</div><div class="modal-actions"><button class="button" data-sync>↻ Şimdi senkronize et</button><button class="button secondary" data-logout>Çıkış yap</button></div><p style="margin-top:15px;font-size:11px">${cloud.lastSync?'Son eşitleme: '+new Date(cloud.lastSync).toLocaleString('tr-TR'):'Henüz eşitlenmedi.'} ${!isOnline?'· Çevrimdışısın':''}</p>`:
   `<div class="notice">Bulut yapılandırması hazır. Hesabına giriş yapınca cihazlar arasında eşitlenecek.</div><button class="button" data-cloud-modal>⇢ Hesap oluştur / giriş yap</button>`}</section>
  <section class="settings-card"><h2>▤ İlerleme yedeğin</h2><p>JSON dosyası olarak indir. Başka cihazda içe aktarabilir veya verilerini saklayabilirsin.</p><div class="modal-actions"><button class="button secondary" data-export>↓ JSON yedeği indir</button><button class="button secondary" data-import-click>↑ Yedek yükle</button></div><input type="file" id="import-file" accept=".json,application/json" hidden><div class="danger-line"><span style="font-size:12px;color:#829ab2">Verileri sıfırlamak geri alınamaz. Önce yedek al.</span><br><button class="button danger small" data-reset style="margin-top:11px">Tüm ilerlemeyi sıfırla</button></div></section>
  <section class="settings-card"><h2>✦ Uygulamayı yükle</h2><p>Telefonunda ana ekrana ekle; bilgisayarda uygulama penceresinde aç. Çalışma listesi çevrimdışı da kullanılabilir, YouTube videoları için internet gerekir.</p><button class="button secondary" data-install>↗ Ana ekrana ekleme rehberi</button><div class="soft-footnote">Android Chrome: menü → “Ana ekrana ekle / Uygulamayı yükle”.<br>iPhone Safari: Paylaş → “Ana Ekrana Ekle”.</div></section></div>`;
}
function openModal(title,html) {
  document.getElementById('modal-title').textContent=title;
  document.getElementById('modal-body').innerHTML=html;
  overlay.hidden=false;
  document.body.style.overflow='hidden';
  document.querySelector('.close-modal').focus();
}
function closeModal(){ overlay.hidden=true; document.body.style.overflow=''; }
function openNote(id) {
  const lesson=LESSON_BY_ID.get(id);if(!lesson)return;
  const rec=getRecord(id);
  openModal('Ders notun',`<p class="modal-meta">#${id} · ${esc(lesson.title)}</p><form id="note-form" data-id="${id}"><div class="form-field"><label for="note-text">Kişisel notlar</label><textarea id="note-text" name="note" maxlength="3000" placeholder="Örn. Buradaki kuralı tekrar etmem lazım…">${esc(rec.note)}</textarea><small>Notların bu cihazda saklanır; bulut etkinse diğer cihazlara da eşitlenir.</small></div><div class="modal-actions"><button type="submit" class="button">✓ Notu kaydet</button><button class="button secondary" type="button" data-close-modal>İptal</button></div></form><p class="modal-meta" style="margin-top:20px"><a href="${esc(lesson.source)}" target="_blank" rel="noopener noreferrer">Seviye sınıflandırması kaynağı ↗</a><br>${esc(lesson.why)}</p>`);
  document.getElementById('note-text').focus();
}
function openCloudModal() {
  if (!cloudEnabled) {
    openModal('Bulut senkronizasyonu kurulumu',`<p class="modal-meta">GitHub Pages uygulamanı yayımlar. Gerçek cihazlar arası veri eşitlemek için Supabase hesabınla saklanan özel veritabanına ihtiyacımız var.</p><ol class="setup-steps"><li>Supabase üzerinde bir proje oluştur.</li><li>Paketteki <code>supabase-setup.sql</code> dosyasını SQL Editor'da çalıştır.</li><li>Project Settings → API bölümündeki <strong>Project URL</strong> ve <strong>publishable / anon key</strong> değerlerini <code>cloud-config.js</code> dosyasına ekle.</li><li>Dosyaları yeniden GitHub Pages'e yükle. Sonra buradan e-posta ile hesap aç.</li></ol><div class="notice warning">Service role veya secret anahtarı asla GitHub'a yükleme. RLS güvenlik kurallarını mutlaka etkinleştir.</div><p class="modal-meta" style="margin-top:15px">Kurulum yönergeleri: README.md</p>`);
    return;
  }
  if (cloud.user){navigate('settings');return;}
  openAuthModal();
}
function openAuthModal(){
  openModal('Bulut hesabın',`<p class="modal-meta">Aynı e-posta ve şifreyle telefonda, tablette ve bilgisayarda giriş yap.</p>
    <div class="auth-toggle"><button type="button" data-auth-mode="login" class="${authMode==='login'?'active':''}">Giriş yap</button><button type="button" data-auth-mode="signup" class="${authMode==='signup'?'active':''}">Hesap oluştur</button></div>
    <form id="auth-form"><div class="form-field"><label for="email">E-posta</label><input id="email" type="email" name="email" required autocomplete="email" placeholder="adresin@ornek.com"></div><div class="form-field"><label for="password">Şifre (en az 8 karakter)</label><input id="password" type="password" name="password" required minlength="8" autocomplete="${authMode==='signup'?'new-password':'current-password'}"></div><button type="submit" class="button wide">${authMode==='login'?'Giriş yap →':'Hesap oluştur →'}</button></form>
    <p class="modal-meta" style="margin-top:15px">Hesap açılışında e-posta doğrulaması istenebilir.</p>`);
}
async function performAuth(form) {
  if(!cloud.client){toast('Bulut servisi hazır değil. İnternet bağlantını kontrol et.',true);return;}
  const button=form.querySelector('button[type=submit]');button.disabled=true;
  try {
    const email=form.email.value.trim(),password=form.password.value;
    const result=authMode==='signup' ? await cloud.client.auth.signUp({email,password,options:{emailRedirectTo:location.origin+location.pathname}})
      : await cloud.client.auth.signInWithPassword({email,password});
    if(result.error)throw result.error;
    if(authMode==='signup' && !result.data.session){toast('Hesap oluşturma isteği gönderildi. E-postanı doğruladıktan sonra giriş yap.');closeModal();}
    else {toast('Giriş başarılı. İlerlemen senkronize ediliyor.');closeModal();}
  } catch(err){toast('Hesap işlemi başarısız: '+String(err.message||err),true);} finally{button.disabled=false;}
}
function exportBackup(){
  const data={app:'deutschflow',version:1,exportedAt:new Date().toISOString(),state};
  const file=new Blob([JSON.stringify(data,null,2)],{type:'application/json'});
  const a=document.createElement('a');a.href=URL.createObjectURL(file);a.download=`deutschflow-yedek-${dateLocal()}.json`;
  document.body.appendChild(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(a.href),1000);
  toast('Yedek dosyası indirildi.');
}
async function importBackup(file){
  if(!file)return;
  try{
    if(file.size>3_000_000)throw new Error('Dosya beklenenden büyük.');
    const data=JSON.parse(await file.text());
    if(data.app!=='deutschflow'||data.version!==1||!data.state||typeof data.state.progress!=='object')throw new Error('Bu dosya DeutschFlow yedeği değil.');
    if(!confirm('Mevcut ders ilerlemen ve notların yedekteki verilerle değiştirilecek. Devam edilsin mi?'))return;
    const newProgress={};
    for(const [idStr,value] of Object.entries(data.state.progress)){const id=Number(idStr);if(LESSON_BY_ID.has(id))newProgress[id]=safeRecord(value);}
    state={version:1,progress:newProgress,settings:safeSettings(data.state.settings||{})};
    const at=new Date().toISOString();
    for(const l of LESSONS){state.progress[l.id]={...getRecord(l.id),updatedAt:at};dirty.lessons.add(l.id);}
    state.settings.updatedAt=at;dirty.settings=true;
    persist();updateUI();queueCloudSync();toast('Yedek geri yüklendi.');
  }catch(err){toast('Yedek açılamadı: '+String(err.message||err),true);}
}
function resetAll(){
  if(!confirm('107 dersin işaretleri, notların ve hedef ayarların sıfırlanacak. Emin misin?'))return;
  const at=new Date().toISOString();
  state={version:1,progress:Object.fromEntries(LESSONS.map(l=>[l.id,{...emptyRecord(),updatedAt:at}])),settings:{...safeSettings({weeklyGoal:5,startDate:'',baselineDone:0}),updatedAt:at}};
  dirty.lessons=new Set(LESSONS.map(l=>l.id));dirty.settings=true;
  persist();updateUI();queueCloudSync();toast('İlerlemen sıfırlandı.');
}
function installApp(){
  if(installPrompt){installPrompt.prompt();installPrompt.userChoice.then(()=>{installPrompt=null;});return;}
  openModal('Ana ekrana ekle',`<div class="notice">Uygulamayı GitHub Pages üzerinde HTTPS ile yayımladıktan sonra telefonundan aç.</div><ol class="setup-steps"><li><strong>Android / Chrome:</strong> ⋮ menüsü → “Ana ekrana ekle” veya “Uygulamayı yükle”.</li><li><strong>iPhone / Safari:</strong> Paylaş simgesi → “Ana Ekrana Ekle”.</li><li><strong>Bilgisayar / Chrome:</strong> Adres çubuğundaki uygulamayı yükle simgesi.</li></ol><p class="modal-meta">GitHub Pages üzerinde yayınlandıktan sonra uygulama dosyaları önbelleğe alınarak çevrimdışı erişimi destekler. Videolar YouTube üzerinde açılır ve internet ister.</p>`);
}

document.addEventListener('click',async event=>{
  const b=event.target.closest('button'); if(!b)return;
  if(b.hasAttribute('data-close-modal')){closeModal();return;}
  if(b.hasAttribute('data-view')){navigate(b.dataset.view);return;}
  if(b.hasAttribute('data-complete')){
    const id=Number(b.dataset.complete),rec=getRecord(id),nowDone=!rec.completed;
    changeLesson(id,{completed:nowDone,completedAt:nowDone?(rec.completedAt||dateLocal()):null});
    toast(nowDone?'Ders tamamlandı olarak işaretlendi ✓':'Ders tekrar yapılacaklara alındı.');return;
  }
  if(b.hasAttribute('data-note')){openNote(Number(b.dataset.note));return;}
  if(b.hasAttribute('data-level')){levelFilter=b.dataset.level;renderContent();return;}
  if(b.hasAttribute('data-status')){statusFilter=b.dataset.status;renderContent();return;}
  if(b.id==='cloud-button'||b.hasAttribute('data-cloud-modal')){openCloudModal();return;}
  if(b.hasAttribute('data-auth-mode')){authMode=b.dataset.authMode;openAuthModal();return;}
  if(b.hasAttribute('data-export')){exportBackup();return;}
  if(b.hasAttribute('data-import-click')){document.getElementById('import-file')?.click();return;}
  if(b.hasAttribute('data-reset')){resetAll();return;}
  if(b.hasAttribute('data-install')){installApp();return;}
  if(b.hasAttribute('data-sync')){await syncCloud();return;}
  if(b.hasAttribute('data-logout')){
    if(cloud.client){const {error}=await cloud.client.auth.signOut();if(error)toast(error.message,true);else toast('Bulut hesabından çıkış yaptın. Yerel veriler cihazda kaldı.');}
  }
});
document.addEventListener('input',event=>{
  if(event.target.id==='lesson-search'){searchQuery=event.target.value;renderLessonList();}
});
document.addEventListener('change',event=>{
  if(event.target.id==='import-file'){importBackup(event.target.files?.[0]);}
});
document.addEventListener('submit',event=>{
  if(!['settings-form','note-form','auth-form'].includes(event.target.id))return;
  event.preventDefault();
  const form=event.target;
  if(form.id==='settings-form'){
    const goal=Number(form.querySelector('[name=weeklyGoal]').value);
    if(!Number.isInteger(goal)||goal<1||goal>30){toast('Haftalık hedef 1–30 arası olmalı.',true);return;}
    const date=form.querySelector('[name=startDate]').value;
    const baselineChanged=date!==state.settings.startDate;
    setSettings({weeklyGoal:goal,startDate:date,baselineDone:baselineChanged?countDone():state.settings.baselineDone});
    toast('Çalışma planı kaydedildi.');return;
  }
  if(form.id==='note-form'){
    changeLesson(Number(form.dataset.id),{note:form.querySelector('textarea[name=note]').value.trim()});
    closeModal();toast('Notun kaydedildi.');return;
  }
  if(form.id==='auth-form'){performAuth(form);}
});
overlay.addEventListener('click',event=>{if(event.target===overlay)closeModal();});
document.addEventListener('keydown',event=>{if(event.key==='Escape'&&!overlay.hidden)closeModal();});
window.addEventListener('beforeinstallprompt',event=>{event.preventDefault();installPrompt=event;});
window.addEventListener('online',()=>{updateChrome();if(cloudEnabled){if(!cloud.client)initializeCloud();else queueCloudSync(150);}});
window.addEventListener('offline',updateChrome);
document.addEventListener('visibilitychange',()=>{if(document.visibilityState==='visible'&&cloud.user)queueCloudSync(100);});

// Bulut senkronu opsiyoneldir. URL/public key yoksa uygulama tamamen bağımsız çalışır.
async function initializeCloud(){
  if(!cloudEnabled||cloud.client||!navigator.onLine)return;
  try{
    const {createClient}=await import('https://cdn.jsdelivr.net/npm/@supabase/supabase-js@2/+esm');
    cloud.client=createClient(SUPABASE_URL,SUPABASE_ANON_KEY,{auth:{persistSession:true,autoRefreshToken:true,detectSessionInUrl:true}});
    cloud.ready=true;cloud.error=null;
    cloud.client.auth.onAuthStateChange((type,session)=>{
      const next=session?.user||null,previous=cloud.user?.id||null;
      cloud.user=next;updateChrome();
      if(next && previous!==next.id)setTimeout(()=>syncCloud(),0);
      if(!next&&previous){cloud.lastSync=null;updateUI();}
    });
    const {data,error}=await cloud.client.auth.getSession();
    if(error)throw error;
    if(data.session?.user){const changed=cloud.user?.id!==data.session.user.id;cloud.user=data.session.user;if(changed)queueCloudSync(100);}
    updateChrome();
  }catch(err){cloud.error=String(err.message||err);updateChrome();}
}
function queueCloudSync(delay=700){
  if(!cloud.user)return;
  if(cloudTimer)clearTimeout(cloudTimer);
  cloudTimer=setTimeout(()=>syncCloud(true),delay);
}
async function syncCloud(quiet=false){
  if(!cloud.client||!cloud.user){if(!quiet)toast('Önce bulut hesabına giriş yap.',true);return;}
  if(!navigator.onLine){if(!quiet)toast('Çevrimdışısın. Değişikliklerin cihazında tutuluyor.',true);return;}
  if(syncInProgress){syncRequested=true;return;}
  syncInProgress=true;cloud.error=null;updateChrome();
  try{
    const userId=cloud.user.id;
    const [lessonsResponse,settingsResponse]=await Promise.all([
      cloud.client.from('lesson_progress').select('lesson_id,completed,completed_at,notes,updated_at').eq('user_id',userId),
      cloud.client.from('study_settings').select('weekly_goal,start_date,baseline_done,updated_at').eq('user_id',userId).maybeSingle()
    ]);
    if(lessonsResponse.error)throw lessonsResponse.error;
    if(settingsResponse.error)throw settingsResponse.error;
    const remote=lessonsResponse.data||[];
    if(remote.length===0){
      // İlk hesap bağlantısında Excel'den gelen ilk 13 ders buluta aktarılır.
      for(const id of Object.keys(state.progress))dirty.lessons.add(Number(id));
    } else {
      // Önce uzaktaki verileri al; çevrimdışında yerel olarak DEĞİŞTİRİLEN dersleri koru.
      const oldLocal=state.progress,merged={};
      for(const r of remote){
        if(!LESSON_BY_ID.has(r.lesson_id))continue;
        merged[r.lesson_id]=safeRecord({completed:r.completed,completedAt:r.completed_at,note:r.notes,updatedAt:r.updated_at});
      }
      for(const id of dirty.lessons){if(oldLocal[id])merged[id]=oldLocal[id];}
      state.progress=merged;
    }
    if(settingsResponse.data){
      if(!dirty.settings){
        const r=settingsResponse.data;
        state.settings=safeSettings({weeklyGoal:r.weekly_goal,startDate:r.start_date||'',baselineDone:r.baseline_done,updatedAt:r.updated_at});
      }
    } else dirty.settings=true;
    persist();updateUI();
    const snapshot=[...dirty.lessons].map(id=>({id,record:{...getRecord(id)}}));
    if(snapshot.length){
      const payload=snapshot.map(({id,record})=>({user_id:userId,lesson_id:id,completed:record.completed,completed_at:record.completedAt,notes:record.note,updated_at:record.updatedAt||new Date().toISOString()}));
      const {error}=await cloud.client.from('lesson_progress').upsert(payload,{onConflict:'user_id,lesson_id'});
      if(error)throw error;
      for(const item of snapshot){if(getRecord(item.id).updatedAt===item.record.updatedAt)dirty.lessons.delete(item.id);}
    }
    if(dirty.settings){
      const current={...state.settings};
      const {error}=await cloud.client.from('study_settings').upsert({user_id:userId,weekly_goal:current.weeklyGoal,start_date:current.startDate||null,baseline_done:current.baselineDone,updated_at:current.updatedAt||new Date().toISOString()},{onConflict:'user_id'});
      if(error)throw error;
      if(current.updatedAt===state.settings.updatedAt)dirty.settings=false;
    }
    cloud.lastSync=new Date().toISOString();cloud.error=null;persist();updateChrome();
    if(!quiet)toast('Derslerin bulutla eşitlendi. ✓');
  }catch(err){cloud.error=String(err.message||err);updateChrome();if(!quiet)toast('Senkronizasyon hatası: '+cloud.error,true);}
  finally{syncInProgress=false;updateChrome();if(syncRequested){syncRequested=false;queueCloudSync(200);}}
}

updateUI();
if(!localStorage.getItem(STORE_KEY))persist();
if(cloudEnabled)initializeCloud();
if('serviceWorker' in navigator && location.protocol.startsWith('http')){
  window.addEventListener('load',()=>navigator.serviceWorker.register('./sw.js').catch(()=>{}));
}
// Başka cihazdan gelen değişiklikleri, uygulama açıkken de aralıklı olarak kontrol eder.
setInterval(()=>{if(cloud.user && navigator.onLine && document.visibilityState==='visible')syncCloud(true);},60000);
