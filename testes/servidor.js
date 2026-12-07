// Servidor só pros testes: mostra o site da Salinha em http://127.0.0.1:5173
// e roda um servidor de conexão (PeerJS) próprio em 9000, sem usar o da internet.
// O config.js de verdade nunca é usado aqui: no lugar dele vai o CONFIG_TESTE,
// que aponta pro Firebase de mentira (emulador). Assim os testes não mexem nas contas de ninguém.
const http = require('http');
const fs = require('fs');
const path = require('path');
const { PeerServer } = require('peer');

const RAIZ = path.resolve(__dirname, '..');

const CONFIG_TESTE = `
window.SALINHA_FIREBASE = { apiKey: "chave-de-teste", authDomain: "demo-salinha.firebaseapp.com", projectId: "demo-salinha", appId: "teste" };
window.SALINHA_TURN_URL = "";
window.SALINHA_TESTE = {
  auth: "http://127.0.0.1:9099",
  firestore: { host: "127.0.0.1", port: 8080 },
  peer: { host: "127.0.0.1", port: 9000, path: "/", secure: false }
};`;
const TIPOS = {
  '.html': 'text/html; charset=utf-8', '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css', '.json': 'application/json', '.webmanifest': 'application/manifest+json',
  '.png': 'image/png', '.ico': 'image/x-icon', '.svg': 'image/svg+xml',
};

http.createServer((req, res) => {
  let caminho = decodeURIComponent(new URL(req.url, 'http://x').pathname);
  if (caminho.endsWith('/')) caminho += 'index.html';
  if (caminho === '/config.js') {
    res.writeHead(200, { 'Content-Type': 'text/javascript; charset=utf-8', 'Cache-Control': 'no-store' });
    res.end(CONFIG_TESTE);
    return;
  }
  const arquivo = path.join(RAIZ, caminho);
  if (!arquivo.startsWith(RAIZ + path.sep) || arquivo.includes(`${path.sep}testes${path.sep}`)) {
    res.writeHead(404).end();
    return;
  }
  fs.readFile(arquivo, (erro, dados) => {
    if (erro) { res.writeHead(404).end(); return; }
    res.writeHead(200, { 'Content-Type': TIPOS[path.extname(arquivo)] || 'application/octet-stream', 'Cache-Control': 'no-store' });
    res.end(dados);
  });
}).listen(5173, '127.0.0.1', () => console.log('Site da Salinha em http://127.0.0.1:5173'));

PeerServer({ port: 9000, host: '127.0.0.1', path: '/' }, () => console.log('Servidor de conexão em http://127.0.0.1:9000'));
