// Atalhos pros testes: criar uma "pessoa" (um navegador separado), abrir sala, entrar, aceitar.
// Tudo roda no próprio computador: Firebase de mentira (emulador) e servidor de conexão local.
// O config.js de teste vem do servidor.js.
const path = require('path');
const { expect } = require('@playwright/test');

const MODULOS = path.join(__dirname, 'node_modules');

const sorteio = () => Math.random().toString(36).slice(2, 7);
const novoNome = base => `${base}_${sorteio()}`;
const novaSala = () => `teste-${sorteio()}`;

// Abre um navegador novo (como se fosse outra pessoa, em outra casa) e cria a conta.
async function novaPessoa(browser, base) {
  const contexto = await browser.newContext();
  // usa as bibliotecas instaladas aqui em vez de baixar da internet: mais rápido e funciona offline
  await contexto.route('https://www.gstatic.com/firebasejs/**', r => {
    const arquivo = new URL(r.request().url()).pathname.split('/').pop();
    return r.fulfill({ path: path.join(MODULOS, 'firebase', arquivo), contentType: 'text/javascript' });
  });
  await contexto.route('https://cdn.jsdelivr.net/npm/peerjs@*/dist/peerjs.min.js', r =>
    r.fulfill({ path: path.join(MODULOS, 'peerjs', 'dist', 'peerjs.min.js'), contentType: 'text/javascript' }));

  const pagina = await contexto.newPage();
  const erros = [];
  pagina.on('pageerror', e => erros.push(e.message));
  pagina.erros = erros;

  const at = novoNome(base);
  pagina.at = at;
  await pagina.goto('/');
  await pagina.click('#tCriar');
  await pagina.fill('#cAt', at);
  await pagina.fill('#cSenha', 'senha-de-teste');
  await pagina.fill('#cSenha2', 'senha-de-teste');
  await pagina.click('#cGo');
  await expect(pagina.locator('#iOi')).toHaveText(`Oi, @${at}!`);
  // conta nova mostra o código de recuperação: fecha a janela
  const codigo = pagina.locator('#cdOk');
  await codigo.waitFor({ state: 'visible', timeout: 10_000 }).then(() => codigo.click()).catch(() => {});
  return pagina;
}

async function abrirSala(pagina, nome, senha) {
  await pagina.click('#tSala');
  await pagina.fill('#aNome', nome);
  if (senha) {
    await pagina.click('#aTranca');
    await pagina.fill('#aSenha', senha);
  }
  await pagina.click('#aOpen');
  await expect(pagina.locator('#idleT')).toHaveText('Sala aberta!');
}

async function entrarNaSala(pagina, nome, senha) {
  await pagina.click('#tEntra');
  await pagina.fill('#gHost', nome);
  if (senha) {
    await expect(pagina.locator('#gSenhaBox')).toBeVisible();
    await pagina.fill('#gSenha', senha);
  }
  await pagina.click('#gGo');
}

async function aceitar(dona, quem) {
  await expect(dona.locator('#reqT')).toContainText(`@${quem.at} quer entrar`);
  await dona.click('#reqY');
}

async function estaNaSala(pagina, dona) {
  await expect(pagina.locator('#status')).toHaveText(new RegExp(`Na sala de .* @${dona.at}`));
}

async function mandarMensagem(pagina, texto) {
  await pagina.fill('#txt', texto);
  await pagina.press('#txt', 'Enter');
}

// quantas pessoas aparecem em "Na sala"
const pessoasNaLista = pagina => pagina.locator('#ppl .pp');

module.exports = { novaPessoa, novaSala, abrirSala, entrarNaSala, aceitar, estaNaSala, mandarMensagem, pessoasNaLista };
