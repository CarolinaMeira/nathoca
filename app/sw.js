// Guarda o app para abrir sem internet. Com internet, busca sempre a versao mais nova.
const C='nathoca',L=['./','icone-180.png','icone-192.png','manifesto.json'];
self.addEventListener('install',e=>{self.skipWaiting();e.waitUntil(caches.open(C).then(c=>c.addAll(L)))});
self.addEventListener('activate',e=>e.waitUntil(self.clients.claim()));
self.addEventListener('fetch',e=>{const r=e.request,u=new URL(r.url);if(r.method!='GET'||u.origin!=location.origin||!u.href.startsWith(self.registration.scope))return;
const k=r.mode=='navigate'?'./':r;e.respondWith((async()=>{const c=await caches.open(C),velho=await c.match(k),rede=fetch(u.href,{cache:'no-cache'}).then(async x=>{if(x.ok)await c.put(k,x.clone());return x});e.waitUntil(rede.catch(()=>{}));if(!velho)return rede;
return Promise.race([rede.then(x=>x.ok?x:velho).catch(()=>velho),new Promise(o=>setTimeout(()=>o(velho),5000))])})())});
