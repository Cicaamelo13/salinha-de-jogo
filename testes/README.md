# Testes da Salinha

Testes automáticos que abrem várias "pessoas" (navegadores separados) numa sala: uma abre, as outras entram, conversam, compartilham a tela, saem. Rodam só no seu computador, com um Firebase de mentira, então nunca mexem nas contas de verdade.

## Preparar o computador (uma vez só)

1. Instale o [Node.js](https://nodejs.org) (versão 20 ou mais nova).
2. Instale o Java 21 ou mais novo (por exemplo, o [Temurin](https://adoptium.net)). O Firebase de mentira precisa dele.
3. Nesta pasta, rode:

```bash
npm run instalar
```

## Rodar os testes

```bash
npm test         # roda tudo escondido e mostra o resultado
npm run test:ver # abre os navegadores na tela, pra você ver acontecendo
```

Se algo falhar, o relatório com prints e o passo a passo fica em `relatorio/index.html`.

## Abrir uma Salinha de teste pra mexer com as mãos

```bash
npm run sala
```

Depois abra http://127.0.0.1:5173 em duas janelas anônimas (ou em navegadores diferentes) e crie contas quaisquer. Tudo some quando você fecha com Ctrl+C.

## Celular

1. No Android, vá em **Configurações > Sobre o telefone** e toque 7 vezes em **Número da versão**.
2. Em **Configurações > Sistema > Opções do desenvolvedor**, ligue a **Depuração USB**.
3. Instale o [Android Platform Tools](https://developer.android.com/tools/releases/platform-tools) no computador e deixe o `adb` no PATH.
4. Ligue o cabo e aceite a pergunta **Permitir depuração USB?** no celular.

Aí é só usar:

```bash
node celular.js conferir   # o celular está conectado?
node celular.js instalar   # instala o APK publicado
node celular.js abrir      # abre o app
node celular.js print      # tira um print da tela do celular
node celular.js site       # abre a Salinha de teste (npm run sala) no Chrome do celular
node celular.js            # lista todos os comandos
```

O app de Android abre o site **publicado**. Pra testar uma mudança no site antes de publicar, use `npm run sala` e `node celular.js site`.

## Trabalhar com o time de agentes

No Claude Code, dentro da pasta da Salinha, peça normalmente. Por exemplo:

> Usa o programador pra fazer o chat mostrar a hora das mensagens. Depois o testador testa e o revisor revisa.

Os agentes ficam em `.claude/agents/` e as regras do time no `CLAUDE.md`.
