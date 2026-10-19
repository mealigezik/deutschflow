const CACHE_NAME = 'deutschflow-pwa-v1';
const LOCAL_ASSETS = [
  './', './index.html', './styles.css', './app.js', './data.js',
  './cloud-config.js', './manifest.webmanifest',
  './icons/icon-180.png', './icons/icon-192.png', './icons/icon-512.png'
];
self.addEventListener('install', event => {
  event.waitUntil(caches.open(CACHE_NAME).then(cache => cache.addAll(LOCAL_ASSETS)).then(() => self.skipWaiting()));
});
self.addEventListener('activate', event => {
  event.waitUntil(Promise.all([
    caches.keys().then(keys => Promise.all(keys.filter(k => k !== CACHE_NAME).map(k => caches.delete(k)))),
    self.clients.claim()
  ]));
});
self.addEventListener('fetch', event => {
  const request = event.request;
  if (request.method !== 'GET' || new URL(request.url).origin !== self.location.origin) return;
  const isNavigation = request.mode === 'navigate';
  event.respondWith((async () => {
    const cache = await caches.open(CACHE_NAME);
    if (isNavigation) {
      try {
        const response = await fetch(request);
        if (response.ok) cache.put(request, response.clone());
        return response;
      } catch { return await cache.match(request) || await cache.match('./index.html') || Response.error(); }
    }
    // Cache'ten hemen aç; çevrim içiyken yeni sürümü arka planda indir.
    const cached = await cache.match(request);
    const refresh = fetch(request).then(response => {
      if (response.ok) return cache.put(request, response.clone()).then(() => response);
      return response;
    });
    if (cached) { event.waitUntil(refresh.catch(() => {})); return cached; }
    return await refresh;
  })());
});
