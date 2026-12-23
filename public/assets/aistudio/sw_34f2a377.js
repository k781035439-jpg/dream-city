const CACHE_NAME = 'dreamcity-static-v4';
const CORE = ['./index.php','./logo.png','./app-192.png','./app-512.png','./manifest.webmanifest','./menu_data.json'];
self.addEventListener('install', event => { event.waitUntil(caches.open(CACHE_NAME).then(c => c.addAll(CORE)).then(() => self.skipWaiting())); });
self.addEventListener('activate', event => { event.waitUntil(caches.keys().then(keys => Promise.all(keys.filter(k => k !== CACHE_NAME).map(k => caches.delete(k)))).then(() => self.clients.claim())); });
self.addEventListener('fetch', event => { const req=event.request; if(req.method!=='GET') return; const url=new URL(req.url); if(url.origin!==location.origin) return; if(/\.(?:png|jpe?g|webp|gif|css|woff2?)$/i.test(url.pathname)){ event.respondWith(caches.match(req).then(hit => { const fresh=fetch(req).then(res=>{if(res.ok){const copy=res.clone();caches.open(CACHE_NAME).then(c=>c.put(req,copy));}return res;}).catch(()=>hit); return hit||fresh; })); }});
