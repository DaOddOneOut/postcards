// Offline support. Pages and config are network-first (always fresh when online);
// icons, stickers and fonts are cache-first.
const CACHE = 'postcards-v56';
const SHELL = ['./', './index.html', './manifest.webmanifest', './icon-192.png', './icon-512.png', './qr.js'];
self.addEventListener('install', e => {
  e.waitUntil(caches.open(CACHE).then(c => c.addAll(SHELL)).then(() => self.skipWaiting()));
});
self.addEventListener('activate', e => {
  e.waitUntil(caches.keys().then(keys => Promise.all(keys.filter(k => k !== CACHE).map(k => caches.delete(k)))).then(() => self.clients.claim()));
});
self.addEventListener('fetch', e => {
  if (e.request.method !== 'GET') return;
  const u = new URL(e.request.url);
  const same = u.origin === self.location.origin;
  if (!same && !u.hostname.startsWith('fonts.g')) return; // Firebase and other APIs go straight to the network
  if (same && u.pathname.endsWith('firebase-config.js')) return; // never cache the config
  const fresh = same && (e.request.mode === 'navigate' || /\.(html|js|webmanifest)$/.test(u.pathname) || u.pathname.endsWith('/'));
  const save = res => { if (res.ok) { const copy = res.clone(); caches.open(CACHE).then(c => c.put(e.request, copy)); } return res; };
  if (fresh) {
    // no-cache: always ask GitHub if there's a newer copy (its own cache would otherwise hold old code for up to 10 minutes)
    const req = e.request.mode === 'navigate' ? new Request(e.request.url, { cache: 'no-cache', credentials: 'same-origin' }) : new Request(e.request, { cache: 'no-cache' });
    e.respondWith(fetch(req).then(save).catch(() => caches.match(e.request).then(h => h || caches.match('./index.html'))));
  } else {
    // Stickers and art: cache-first. The ?r= retry marker is ignored, and a failed download is tried once more.
    const clean = same && u.search ? new Request(u.origin + u.pathname) : e.request;
    const save2 = res => { if (res.ok) { const copy = res.clone(); caches.open(CACHE).then(c => c.put(clean, copy)); } return res; };
    const get = () => fetch(clean).then(res => res.ok || !same ? res : Promise.reject(res));
    e.respondWith(caches.match(clean).then(hit => hit || get().catch(() => new Promise(r => setTimeout(r, 700)).then(() => fetch(clean))).then(save2)));
  }
});
