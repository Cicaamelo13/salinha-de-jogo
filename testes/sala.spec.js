// Testes da sala com várias pessoas. Cada "pessoa" é um navegador separado.
const { test, expect } = require('@playwright/test');
const { novaPessoa, novaSala, abrirSala, entrarNaSala, aceitar, estaNaSala, mandarMensagem, pessoasNaLista } = require('./ajuda');

test('dona abre a sala, convidada entra depois de aceita, conversam e veem a tela', async ({ browser }) => {
  const dona = await novaPessoa(browser, 'dona');
  const amiga = await novaPessoa(browser, 'amiga');
  const sala = novaSala();

  await abrirSala(dona, sala);
  await entrarNaSala(amiga, sala);
  await expect(amiga.locator('#idleT')).toHaveText('Pedido enviado 💌');
  await aceitar(dona, amiga);
  await estaNaSala(amiga, dona);
  await expect(pessoasNaLista(dona)).toHaveCount(2);
  await expect(pessoasNaLista(amiga)).toHaveCount(2);

  // chat nos dois sentidos
  await mandarMensagem(dona, 'oi, chegou?');
  await expect(amiga.locator('#msgs .m')).toContainText(['oi, chegou?']);
  await mandarMensagem(amiga, 'cheguei!');
  await expect(dona.locator('#msgs .m').last()).toContainText('cheguei!');

  // a dona compartilha a tela e a imagem chega pra amiga
  await dona.click('#share');
  await expect(dona.locator('#badge')).toHaveText('Transmitindo pra sala');
  await expect(amiga.locator('#badge')).toHaveText(`Ao vivo: tela de @${dona.at}`);
  await expect.poll(() => amiga.locator('#vid').evaluate(v => v.videoWidth), { message: 'a imagem da tela precisa chegar' }).toBeGreaterThan(0);

  expect(dona.erros, 'erros de JavaScript na página da dona').toEqual([]);
  expect(amiga.erros, 'erros de JavaScript na página da amiga').toEqual([]);
});

test('a convidada também pode compartilhar a tela', async ({ browser }) => {
  const dona = await novaPessoa(browser, 'dona');
  const amiga = await novaPessoa(browser, 'amiga');
  const sala = novaSala();

  await abrirSala(dona, sala);
  await entrarNaSala(amiga, sala);
  await aceitar(dona, amiga);
  await estaNaSala(amiga, dona);

  await amiga.click('#share');
  await expect(amiga.locator('#badge')).toHaveText('Transmitindo pra sala');
  await expect(dona.locator('#badge')).toHaveText(`Ao vivo: tela de @${amiga.at}`);
  await expect.poll(() => dona.locator('#vid').evaluate(v => v.videoWidth)).toBeGreaterThan(0);
});

test('salinha com senha: senha errada não entra, senha certa entra sem precisar aceitar', async ({ browser }) => {
  const dona = await novaPessoa(browser, 'dona');
  const amiga = await novaPessoa(browser, 'amiga');
  const sala = novaSala();

  await abrirSala(dona, sala, 'segredo123');

  await entrarNaSala(amiga, sala, 'senha-errada');
  await expect(amiga.locator('#gErr')).toHaveText('Senha errada. Tente de novo.');

  await amiga.fill('#gSenha', 'segredo123');
  await amiga.click('#gGo');
  await estaNaSala(amiga, dona);
  await expect(dona.locator('#req')).toBeHidden();
});

test('três pessoas na sala, e a lista atualiza quando alguém sai', async ({ browser }) => {
  const dona = await novaPessoa(browser, 'dona');
  const ana = await novaPessoa(browser, 'ana');
  const bia = await novaPessoa(browser, 'bia');
  const sala = novaSala();

  await abrirSala(dona, sala);
  for (const p of [ana, bia]) {
    await entrarNaSala(p, sala);
    await aceitar(dona, p);
    await estaNaSala(p, dona);
  }
  for (const p of [dona, ana, bia]) await expect(pessoasNaLista(p)).toHaveCount(3);

  // mensagem de uma convidada chega pra outra (passa pela dona)
  await mandarMensagem(ana, 'oi bia');
  await expect(bia.locator('#msgs .m').last()).toContainText('oi bia');

  await bia.click('#sair');
  await expect(pessoasNaLista(dona)).toHaveCount(2);
  await expect(pessoasNaLista(ana)).toHaveCount(2);
});

test('não dá pra entrar numa salinha que não existe', async ({ browser }) => {
  const amiga = await novaPessoa(browser, 'amiga');
  await entrarNaSala(amiga, 'sala-que-nao-existe');
  await expect(amiga.locator('#gErr')).toContainText('Não existe nenhuma salinha com esse nome');
});
