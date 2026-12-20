// Garde l'application disponible sans internet.
const CACHE = 'fiche-culte-v1';
const FILES = ['./', './index.html', './manifest.webmanifest',
  './lib/jspdf.umd.min.js', './lib/jspdf.plugin.autotable.min.js', './lib/xlsx.full.min.js',
  './fonts/figtree-latin-400-normal.woff2', './fonts/figtree-latin-600-normal.woff2', './fonts/figtree-latin-800-normal.woff2',
  './icons/icon-180.png', './icons/icon-192.png', './icons/icon-512.png', './icons/maskable-512.png'];
self.addEventListener('install', e => { e.waitUntil(caches.open(CACHE).then(c => c.addAll(FILES)).then(() => self.skipWaiting())); });
self.addEventListener('activate', e => {
  e.waitUntil(caches.keys().then(ks => Promise.all(ks.filter(k => k !== CACHE).map(k => caches.delete(k)))).then(() => self.clients.claim()));
});
self.addEventListener('fetch', e => {
  if (e.request.method !== 'GET' || new URL(e.request.url).origin !== location.origin) return;
  // Réseau d'abord (pour recevoir les mises à jour), sinon la copie gardée.
  e.respondWith(fetch(e.request).then(r => { const c = r.clone(); caches.open(CACHE).then(k => k.put(e.request, c)); return r; })
    .catch(() => caches.match(e.request, { ignoreSearch: true }).then(r => r || caches.match('./index.html'))));
});
