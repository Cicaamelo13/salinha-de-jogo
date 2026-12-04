<div align="center">

# Salinha de Jogo

**Sala online para assistir, conversar e jogar junto. No navegador, no Windows ou no Android.**

[![Acessar](https://img.shields.io/badge/acessar-cicaamelo13.github.io-ff6b8b?style=flat-square)](https://cicaamelo13.github.io/salinha-de-jogo/)
[![Licença MIT](https://img.shields.io/badge/licen%C3%A7a-MIT-3fd6b8?style=flat-square)](LICENSE)
![WebRTC](https://img.shields.io/badge/WebRTC-peer--to--peer-1a1d3d?style=flat-square)
[![Windows](https://img.shields.io/badge/Windows-instalador-1a1d3d?style=flat-square)](../../releases/tag/windows)
[![Android](https://img.shields.io/badge/Android-APK-1a1d3d?style=flat-square)](../../releases/tag/android)

**[Acessar no navegador](https://cicaamelo13.github.io/salinha-de-jogo/) · [Baixar para Windows](../../releases/download/windows/SalinhaInstalador.exe) · [Baixar para Android](../../releases/download/android/Salinha.apk)**

[Instalação](#instalação) · [Modo console](#modo-console) · [Problemas comuns](#problemas-comuns)

<br>

<img src="docs/sala.png" alt="Sala com a tela compartilhada, lista de pessoas e chat" width="860">

</div>

## Sobre

A Salinha de Jogo é uma sala privada na web. Quem abre a sala compartilha a tela do computador (um jogo, um filme, qualquer coisa) e as pessoas convidadas assistem em tempo real, conversam por voz e por chat.

Com o **Modo console** ligado, a dona da sala pode passar o controle para quem está assistindo. A pessoa joga de casa com teclado e mouse, e os comandos chegam ao console por um controle virtual.

Tudo roda no navegador, no computador ou no celular. O site é um único arquivo estático, hospedado de graça no GitHub Pages.

## Funcionalidades

- **Transmissão de tela** em 1080p ou 720p, com o som do computador. Cada pessoa escolhe a qualidade que recebe (1080p, 720p ou 480p), sem afetar as outras.
- **Voz e chat** entre todas as pessoas da sala, com mudo, troca de microfone e de saída de som, medidor de volume, redução de ruído e cancelamento de eco. Quem está falando ganha um anel verde, cada pessoa pode ter o volume ajustado separadamente, e mensagens novas avisam com som quando a aba está em segundo plano.
- **Contas** com @ e senha, que funcionam em qualquer aparelho. Perfil, preferências e teclas ficam salvos na nuvem. A conta pode ser ligada a um Google para recuperar a senha.
- **Salinhas com nome e senha:** a dona escolhe o nome da salinha e, se quiser, uma senha. Com senha, quem souber entra direto. Sem senha, a dona aceita ou recusa cada pedido. Também dá para convidar por link.
- **Administração pelo celular:** a dona entra na própria sala pelo celular para aceitar pedidos, passar o controle e remover pessoas, enquanto o computador só transmite.
- **Modo console:** quem assiste pode pedir a vez com **✋ Quero jogar**. Quem recebe o controle joga com um controle de verdade (Xbox, PlayStation ou genérico) ligado no próprio PC, com o controle desenhado na tela do celular, ou com teclado e mouse e teclas configuráveis. O controle virtual no computador da sala é compatível com PlayStation e Xbox, com gatilhos analógicos, e a imagem chega com o menor atraso possível para quem está jogando. Um medidor mostra o atraso da rede.
- **Reconexão:** quem cai ou fecha a aba entra de novo sem esperar outra aprovação.
- **Apps:** além do navegador, tem instalador para **Windows** (já com o controle virtual) e app para **Android**, os dois em Releases.

<p align="center"><img src="docs/celular.png" alt="Salinha aberta no celular, com a dona como admin" width="280"></p>

## Como funciona

```mermaid
flowchart LR
    subgraph Computador da sala
        A[Jogo, Remote Play ou qualquer janela] --> B[Salinha no Chrome]
        B -- comandos --> C[Controle virtual]
        C --> A
    end
    B <-- "vídeo, voz e chat (WebRTC)" --> D[Convidados<br>PC ou celular]
    B -. login e preferências .-> E[(Firebase)]
    D -. login e preferências .-> E
```

O vídeo, a voz e o chat vão direto entre os aparelhos, por WebRTC, sem passar por um servidor próprio. O PeerJS faz só a apresentação inicial entre eles. As contas e as preferências ficam no Firebase (Authentication e Firestore). O controle virtual é um pequeno programa em Python que roda no computador da sala e só aceita conexões do próprio computador.

## Instalação

### Pré-requisitos

- Uma conta Google, para o Firebase.
- Uma conta no GitHub, para hospedar o site.
- No computador da sala: Windows 10 ou 11 e Google Chrome.
- Para o Modo console: um cliente de Remote Play, como o [chiaki-ng](https://github.com/streetpea/chiaki-ng).

### 1. Firebase

1. Crie um projeto em [console.firebase.google.com](https://console.firebase.google.com).
2. Em **Authentication > Método de login**, ative **E-mail/senha**.
3. Em **Firestore Database**, crie o banco no modo de produção.
4. Na aba **Regras** do Firestore, cole o conteúdo de [`firestore.rules`](firestore.rules) e publique.
5. Em **Configurações do projeto > Seus apps**, adicione um app Web e copie os valores de `firebaseConfig` para o [`config.js`](config.js).
6. *(Opcional, para recuperar senhas)* Em **Authentication > Método de login**, ative também o **Google**. Em **Authentication > Configurações > Domínios autorizados**, adicione o endereço do seu site (por exemplo, `seu-usuario.github.io`).

> [!NOTE]
> Os valores do `config.js` não são segredos e podem ficar públicos. Os dados são protegidos pelas regras do Firestore: cada conta só lê e altera as próprias informações.

### 2. Publicação no GitHub Pages

1. Faça um fork deste repositório ou envie os arquivos para um repositório público seu.
2. Em **Settings > Pages**, escolha **Deploy from a branch**, a branch `main` e a pasta `/ (root)`.
3. Depois de um ou dois minutos, o site fica disponível em `https://SEU-USUARIO.github.io/NOME-DO-REPOSITORIO/`.

O GitHub Pages já entrega o site em HTTPS, que os navegadores exigem para liberar o microfone.

### 3. Modo console (opcional)

1. Instale e configure o cliente de Remote Play do seu console no computador da sala.
2. Baixe o **[SalinhaInstalador.exe](../../releases/download/windows/SalinhaInstalador.exe)** e instale. Ele instala a Salinha e o controle virtual juntos, e cria os atalhos **Salinha de Jogo** e **Salinha - Controle virtual**. Na primeira vez que o controle abrir, ele chama o instalador do driver [ViGEmBus](https://github.com/nefarius/ViGEmBus): aceite até o fim.
3. Deixe a janela do controle aberta enquanto estiverem jogando.

> [!TIP]
> O instalador é gerado automaticamente pelo GitHub Actions, a partir de [`controle/controle.py`](controle/controle.py) e [`instalador/salinha.iss`](instalador/salinha.iss), e publicado em **Releases > Salinha para Windows**. Como ele não é assinado, o Windows pode mostrar "O Windows protegeu o computador": clique em **Mais informações > Executar assim mesmo**. Quem preferir pode rodar pelo Python, com [`controle/Iniciar controle.bat`](controle/Iniciar%20controle.bat).

## Uso

**Onde usar:** no navegador, sem instalar nada, ou nos apps:

| | Como instalar |
| --- | --- |
| **Windows** | Baixe o [SalinhaInstalador.exe](../../releases/download/windows/SalinhaInstalador.exe) e instale. Ele cria o atalho **Salinha de Jogo** e já traz o controle virtual. |
| **Android** | Baixe o [Salinha.apk](../../releases/download/android/Salinha.apk) no celular e toque nele. Se o Android perguntar, permita instalar apps desta fonte. |

1. Cada pessoa cria uma conta, uma vez só, com @, senha e um avatar.
2. A dona entra em **Abrir minha sala aqui**, escolhe o nome da salinha e clica em **Abrir a sala**. Para uma salinha privada, ela fecha o cadeado de **Senha da salinha** e escreve a senha. Para administrar pelo celular, ela marca antes **Este computador só transmite** e depois entra pelo celular com o nome da salinha.
3. Na sala, ela clica em **Compartilhar tela** e escolhe a tela inteira, com o áudio do sistema.
4. Para convidar, ela envia o nome da salinha (e a senha, se tiver) ou o link de **Copiar convite**.
5. Os convidados entram em **Entrar numa sala** com o nome. Se a salinha for privada, o campo de senha aparece. Sem senha, eles aguardam a aprovação.

Na primeira vez, o navegador pede permissão para usar o microfone. No computador que só transmite, essa permissão também ajuda os celulares conectados no mesmo Wi-Fi a encontrarem a sala.

## Modo console

Dentro da sala, a dona liga **Modo console**. A partir daí, aparece **Dar controle** ao lado de cada pessoa. Quem recebe o controle pode jogar de dois jeitos:

- **Controle de verdade:** basta ligar um controle de Xbox, PlayStation ou genérico no PC, por cabo ou Bluetooth, e apertar qualquer botão. Analógicos e gatilhos funcionam como no console.
- **Controle na tela:** no celular, o botão **📱 Controle na tela** desenha analógicos, direcional e botões por cima do jogo, em tela cheia e na horizontal.
- **Teclado e mouse:** clicando em **Modo jogar** (Esc sai).

Quem quiser jogar pode clicar em **✋ Quero jogar**: a dona recebe o aviso e o pedido aparece na lista **Na sala**.

Enquanto o controle está com alguém, o canto da tela mostra o atraso da rede até a sala (📶 em ms). Em **Configurar teclas**, cada pessoa ajusta os comandos e a sensibilidade da câmera, e tudo fica salvo na conta.

O controle virtual cria ao mesmo tempo um controle de PlayStation (DualShock 4) e um de Xbox 360. Assim, ele funciona com o chiaki-ng, o Xbox app, a Steam e jogos de PC, sem nenhuma configuração extra.

<details>
<summary><b>Teclas padrão</b> (GTA 6, esquema Clássico)</summary>

| Ação | A pé | No veículo |
| --- | --- | --- |
| Movimento | W A S D | A D |
| Acelerar · frear/ré | | W · S |
| Câmera | Mouse | Mouse |
| Correr | Shift | |
| Pular / escalar | Espaço | |
| Freio de mão | | Espaço |
| Agachar | X | |
| Soco | R | R |
| Interagir · entrar/sair do veículo | E ou F | F |
| Cobertura | Q | |
| Mirar · atirar | Botão direito · esquerdo | · Botão esquerdo |
| Roda de armas | Tab | |
| Buzina/nitro · farol | | E · H |
| Olhar para trás | C | C |
| Celular · rádio · mapa rápido · parceiro | ↑ ← ↓ → | |
| Mapa · pausa | M · P | M · P |
| Alternar a pé / veículo | V | V |

</details>

## Problemas comuns

| Sintoma | Solução |
| --- | --- |
| "Falta configurar o Firebase" | Preencha o `config.js` (passo 1). |
| "Não consegui salvar na nuvem" | Confira se as regras do `firestore.rules` foram publicadas. |
| "A salinha ainda não foi aberta" | A dona precisa abrir a salinha antes de os convidados entrarem. |
| "Não consegui reservar o nome" | Cole de novo o `firestore.rules` na aba **Regras** do Firestore e publique. |
| Celular no mesmo Wi-Fi não conecta | Permita o microfone no computador da sala. Se continuar falhando, compare a faixa de Wi-Fi mostrada no erro com a que aparece na sala: se forem diferentes, os aparelhos estão em roteadores diferentes. |
| Fica em "Conectando…" | Algumas redes, como Wi-Fi de visitantes ou de condomínio, isolam os aparelhos. Teste em outra rede. |
| Convidados não ouvem o jogo | Compartilhe a tela de novo, escolhendo **Tela inteira** e **Compartilhar áudio do sistema**. |
| Teclas chegam, mas o jogo não responde | A janela do Remote Play precisa estar em primeiro plano. Confira em `joy.cpl` se o controle virtual recebe os botões. |
| Android diz "app não instalado" | Desinstale a versão antiga da Salinha e instale o `Salinha.apk` de novo. |
| No app de Android, o "Entrar com o Google" não abre | O Google não deixa entrar por dentro de apps. Use o navegador do celular pra ligar a conta ao Google ou recuperar a senha. |
| Imagem travando | Use 720p na sala e no Remote Play, e cabo de rede no console e no computador. |

## Estrutura

```
salinha-de-jogo/
├── index.html          # aplicação completa (interface, sala, voz, chat e controles)
├── config.js           # configuração do Firebase
├── firestore.rules     # regras de segurança do banco
├── manifest.webmanifest, sw.js   # instalação como aplicativo
├── icones/             # ícones do aplicativo
├── instalador/         # instalador do Windows (Inno Setup)
├── android/            # app de Android (WebView)
├── controle/
│   ├── controle.py     # controle virtual (WebSocket local → ViGEm)
│   ├── icone.ico
│   └── Iniciar controle.bat
├── .github/workflows/
│   ├── controle-exe.yml  # gera o SalinhaInstalador.exe
│   └── android.yml       # gera o Salinha.apk
└── docs/               # imagens do README
```

## Tecnologias

- [PeerJS](https://peerjs.com) e WebRTC: conexão direta entre os aparelhos.
- [Firebase](https://firebase.google.com): Authentication e Cloud Firestore.
- [vgamepad](https://github.com/yannbouteiller/vgamepad) e [ViGEmBus](https://github.com/nefarius/ViGEmBus): controle virtual no Windows.
- HTML, CSS e JavaScript puros, sem framework e sem etapa de build.

## Privacidade

- O vídeo e a voz não são gravados nem passam por servidores do projeto.
- O Firebase guarda apenas o @, o avatar, as preferências e as teclas de cada conta.
- Ninguém entra numa salinha sem a senha ou sem a aprovação da dona.
- O nome de cada salinha fica reservado para quem o criou primeiro. A senha não fica salva em lugar nenhum e vale só enquanto a salinha estiver aberta.

## Contribuindo

Sugestões e correções são bem-vindas. Abra uma [issue](../../issues) para relatar um problema ou um pull request com a melhoria.

## Licença

Distribuído sob a licença MIT. Veja [`LICENSE`](LICENSE).

---

<sub>Projeto independente, sem vínculo com Sony, Microsoft, Rockstar Games ou outras marcas citadas. PlayStation, Xbox e GTA são marcas de seus respectivos donos.</sub>
