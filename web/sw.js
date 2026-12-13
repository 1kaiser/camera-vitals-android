const CACHE_NAME = 'camera-vitals-pwa-v8';

const PRECACHE_ASSETS = [
  './',
  './index.html',
  './styles.css',
  './manifest.webmanifest',
  './icons/icon-192.png',
  './icons/icon-512.png',
  './src/app.js',
  './src/vitals-worker.js',
  './src/webcam-controller.js',
  './src/storage-export.js',
  './vendor/vitals-core/wasm/vitals-core-wasm.mjs',
  './vendor/vitals-core/wasm/vitals-core-wasm.wasm',
  './vendor/vitals-core/wasm/vitals-core-wasm.import-object.mjs',
  './vendor/vitals-core/wasm/vitals-core-wasm.js-builtins.mjs',
  './vendor/vitals-core/js/vitals-core-js.mjs',
  './vendor/vitals-core/js/kotlin-kotlin-stdlib.mjs',
  './vendor/vitals-core/js/kotlin_org_jetbrains_kotlin_kotlin_dom_api_compat.mjs',
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => cache.addAll(PRECACHE_ASSETS)).then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k)))
    ).then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (event) => {
  if (event.request.method !== 'GET') return;
  const url = new URL(event.request.url);
  if (url.origin !== self.location.origin) return;
  if (url.pathname.startsWith('/api/')) return;

  event.respondWith(
    caches.match(event.request).then((cached) => {
      if (cached) return cached;
      return fetch(event.request).then((resp) => {
        if (resp && resp.status === 200) {
          const clone = resp.clone();
          caches.open(CACHE_NAME).then((cache) => cache.put(event.request, clone));
        }
        return resp;
      });
    })
  );
});
