# Salinha de Jogo: instruções pro Claude

Sala particular na internet: quem abre compartilha a tela (jogo, filme), quem entra assiste, conversa por voz e chat e, no Modo console, joga com o controle. Tem versão no navegador (GitHub Pages), app de Android e instalador de Windows.

Escreva tudo em português do Brasil, no jeito simples do projeto: textos curtos, "pra", sem jargão. Isso vale pros textos da tela, comentários, mensagens de commit e descrições de PR.

## Onde fica cada coisa

| Arquivo | O que é |
| --- | --- |
| `index.html` | O site inteiro: HTML, CSS e JavaScript num arquivo só, sem build. É aqui que quase tudo acontece. |
| `config.js` | Config do Firebase **de verdade** (contas das pessoas) e do TURN. Não mexa sem a dona pedir. |
| `firestore.rules` | Quem pode ler e gravar o quê no Firestore. Toda mudança que lê ou grava dados novos precisa conferir isto. |
| `sw.js`, `manifest.webmanifest` | Deixa instalar como app (PWA). |
| `android/` | App de Android: um WebView que abre o site publicado, mais a captura de tela do celular (`TelaService`) e o serviço que mantém a sala ligada (`SalaService`). |
| `controle/controle.py` | Controle virtual do Modo console (vgamepad + ViGEmBus), roda no Windows da sala. |
| `instalador/` | Instalador de Windows (Inno Setup), já com o controle virtual. |
| `.github/workflows/` | Monta o APK e o instalador e publica em Releases. |
| `testes/` | Testes automáticos com várias pessoas na sala e o script do celular. Veja `testes/README.md`. |

Partes do `index.html`, na ordem: telas (`#conta`, `#inicio`, `#sala`, janelas `.modal`), depois o script: conta e Firebase → início → salinha com nome e senha (`abrirSalinha`, `entrarSalinha`) → conexão (`boot`, PeerJS) → dona (`hostReady`, `accept`, `fromGuest`) → convidada (`knock`, `handle`) → tela (`#share`, `sendScreenTo`) → voz → Modo console e teclas → chat.

Como funciona por baixo: a dona é o centro. Cada convidada conecta na dona pelo PeerJS (`salinha-ps5-sala-<nome>`), e a dona repassa chat, lista de pessoas, voz e tela. O Firestore guarda contas, nomes de salinhas ocupados e o código de recuperação.

## Estilo do código

- JavaScript puro, sem framework e sem etapa de build. Não adicione dependências no site.
- O código é compacto, com nomes em português (`abrirSalinha`, `pintaShare`, `sys`, `toast`). Siga o mesmo jeito do trecho ao redor.
- Texto que vem de outra pessoa (nome, @, chat) entra com `textContent`, nunca com `innerHTML`.
- O app de Android abre o site **publicado**. Então mudar o site muda também o app de quem já instalou. Mensagens novas pro `window.salinhaNativo` precisam funcionar mesmo num APK antigo que não conhece a mensagem.

## Regras do time

- Trabalhe sempre numa branch nova e abra um pull request. Nunca faça push na `main`: quem aprova é a dona do projeto.
- Uma mudança por PR, pequena, com título no jeito dos commits do projeto ("Arruma…", "Adiciona…", "Tira…").
- Só um agente mexe no código por vez. Testador e revisor só leem e rodam coisas.
- Nunca grave senha, chave ou token no repositório.
- Antes de dizer que terminou: rode `npm test` na pasta `testes/` e confira que passou.

### Os agentes

- **programador**: faz a mudança, escreve ou ajusta o teste dela e abre o PR.
- **testador**: roda os testes no computador e no celular e conta o que quebrou. Não mexe no código.
- **revisor**: lê a mudança sem ter participado dela e aponta problemas. Não mexe no código.

Fluxo de uma tarefa: programador → testador → revisor → programador corrige o que eles acharam → a dona aprova o PR.

## Testes

```bash
cd testes
npm run instalar   # só na primeira vez
npm test           # 5 testes com 2 ou 3 pessoas na sala, uns 2 minutos
```

Os testes usam um Firebase de mentira (emulador) e um servidor de conexão local. Nunca tocam nas contas de verdade. Quando mudar um fluxo da sala, ajuste ou acrescente um teste em `testes/sala.spec.js`, usando os atalhos de `testes/ajuda.js`.

Celular (Android ligado por cabo com Depuração USB): `node testes/celular.js` lista os comandos (instalar, abrir, print, tocar, logs).

### O que não dá pra testar sozinho

Fica com a dona, peça pra ela conferir: Modo console de verdade (console, Remote Play, controle físico, driver ViGEmBus), qualidade do som e do atraso, instalador de Windows, iPhone, e se a tela ficou bonita no celular dela.

## Pendências conhecidas

- A chave de assinatura do Android (`android/salinha.jks`) e a senha dela (`android/app/build.gradle.kts`) estão públicas no repositório. Qualquer pessoa consegue assinar um APK como se fosse da Salinha. Precisa trocar a chave e guardar nos Secrets do GitHub Actions. Isso obriga quem já tem o app a desinstalar e instalar de novo uma vez.
