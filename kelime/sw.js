const CACHE='deutschakademie-v16-brand1';
const ASSETS=['./','./index.html','./privacy.html','./delete-account.html','./style.css?v=13','./app.js?v=16','./config.js','./platform.js?v=14','./curriculum.js','./locale.js','./localization.js','./ui-seed.js','./learning.js','./immersive.js?v=13','./enrichment.json?v=2','./manifest.webmanifest','./icon-192.png','./icon-512.png','./icon-maskable-512.png','./apple-touch-icon.png','./favicon.ico','./favicon-32.png','./icon.svg','./deutschnivo-web-logo.svg',...Array.from({length:6},(_,i)=>'./vocabulary-'+(i+1)+'.json?v=3')];
self.addEventListener('install',e=>e.waitUntil(caches.open(CACHE).then(c=>c.addAll(ASSETS)).then(()=>self.skipWaiting())));
self.addEventListener('activate',e=>e.waitUntil(caches.keys().then(keys=>Promise.all(keys.filter(k=>k.startsWith('deutschakademie-')&&k!==CACHE).map(k=>caches.delete(k)))).then(()=>self.clients.claim())));
self.addEventListener('fetch',e=>{
 const u=new URL(e.request.url),scope=new URL(self.registration.scope);
 if(e.request.method!=='GET'||u.origin!==scope.origin||!u.pathname.startsWith(scope.pathname))return;
 if(e.request.mode==='navigate'){e.respondWith(fetch(e.request).catch(()=>caches.open(CACHE).then(async c=>{const relative=u.pathname.slice(scope.pathname.length);if(relative==='privacy.html'||relative==='delete-account.html')return (await c.match('./'+relative))||Response.error();return c.match('./index.html')})));return}
 if(!ASSETS.some(path=>new URL(path,scope).href===u.href))return;
 e.respondWith(caches.open(CACHE).then(async c=>{let saved=await c.match(e.request);if(saved)return saved;return fetch(e.request)}));
});

