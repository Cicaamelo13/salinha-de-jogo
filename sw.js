// Salinha de Jogo: deixa instalar como aplicativo.
// Sempre busca a versão mais nova da página; a cópia guardada só aparece se estiver sem internet.
const CACHE = 'salinha-v1';

self.addEventListener('install', () => self.skipWaiting());
self.addEventListener('activate', e => e.waitUntil(self.clients.claim()));

self.addEventListener('fetch', e => {
  const r = e.request;
  if (r.mode !== 'navigate') return;
  e.respondWith(
    fetch(r, { cache: 'no-cache' })
      .then(res => {
        const copia = res.clone();
        caches.open(CACHE).then(c => c.put('./', copia));
        return res;
      })
      .catch(() => caches.match('./').then(m => m || new Response(
        '<meta charset="utf-8"><body style="background:#10122a;color:#fff;font-family:sans-serif;padding:40px">Sem internet. Conecte e abra a Salinha de novo.</body>',
        { headers: { 'Content-Type': 'text/html; charset=utf-8' } })))
  );
});
