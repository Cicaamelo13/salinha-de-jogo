# Salinha de jogo

Uma salinha online pra assistir e jogar junto à distância. Quem abre a sala compartilha a tela do computador (um jogo, um vídeo, o que quiser), e quem entra assiste, conversa por voz e chat, tudo pelo navegador, com contas de @ e senha.

Com o **Modo console**, a sala vai além: se a tela compartilhada for um console no Remote Play (como o PS5 pelo [chiaki-ng](https://github.com/streetpea/chiaki-ng)), a dona da sala pode dar o controle a quem está assistindo, que joga pelo teclado e mouse. As teclas vêm prontas pro GTA 6 no esquema Clássico e podem ser trocadas na própria sala.

> Projeto independente, sem ligação com a Sony, a Microsoft ou a Rockstar.

## Como funciona

```
PS5 ──imagem──▶ chiaki-ng (computador da sala)
                   │ tela capturada
                   ▼
             Salinha no Chrome ──imagem, som e voz──▶ quem entra na sala
                   ▲                                  (PC ou celular)
                   └──────────── teclas e mouse ◀─────┘
                   │
                   ▼
           controle virtual (controle/controle.py) ──botões──▶ chiaki-ng ──▶ PS5
```

- **Computador da sala (estação):** roda o chiaki-ng, transmite a tela pela Salinha e recebe as teclas de quem está jogando. O `controle.py` cria controles virtuais de PlayStation e de Xbox, que funcionam com o chiaki-ng, o app do Xbox, a Steam e jogos de PC.
- **Quem entra:** abre o link da Salinha em qualquer navegador, assiste, conversa e, quando recebe o controle, joga com teclado e mouse.
- **Dona da sala pelo celular:** entra na própria sala com a mesma conta e vira admin. Por ali ela aceita pedidos, dá e pega o controle e tira pessoas da sala.

O vídeo, a voz e o chat vão direto entre os aparelhos (WebRTC). As contas e as configurações ficam no Firebase. O site em si é só o `index.html`, que pode ficar no GitHub Pages.

## O que tem aqui

| Arquivo | Para que serve |
| --- | --- |
| `index.html` | A Salinha inteira: contas, sala, telinha, voz, chat e teclas |
| `config.js` | A configuração do **seu** Firebase (você preenche) |
| `firestore.rules` | As regras de segurança do banco de dados |
| `controle/controle.py` | O controle virtual (cria um controle de PlayStation e um de Xbox ao mesmo tempo), roda no computador da sala |
| `controle/Iniciar controle.bat` | Liga o controle virtual com dois cliques (Windows) |

## Instalação

São quatro partes, feitas uma vez só: o Firebase, o GitHub Pages, o computador da sala e o PS5.

### 1. Criar o Firebase (contas e dados salvos)

1. Entre em [console.firebase.google.com](https://console.firebase.google.com) com uma conta Google e crie um projeto novo (pode desligar o Google Analytics).
2. **Contas com senha:** no menu, abra **Authentication**, clique em começar e, em **Método de login**, ative **E-mail/senha**.
3. **Banco de dados:** abra **Firestore Database**, crie um banco no **modo de produção** e escolha um local perto de você (por exemplo, São Paulo).
4. **Regras:** na aba **Regras** do Firestore, apague o que estiver lá, cole o conteúdo do arquivo `firestore.rules` e clique em **Publicar**.
5. **Configuração:** em **Configurações do projeto** (engrenagem), na parte **Seus apps**, adicione um app **Web** (ícone `</>`). O Firebase mostra um bloco `firebaseConfig`.
6. Copie cada valor desse bloco para o lugar certo no `config.js`, trocando os `COLE_AQUI`.

Os valores do `config.js` não são senha e podem ficar públicos. Quem protege os dados são as regras do passo 4: cada pessoa só lê e escreve as próprias informações.

A Salinha usa o @ como login. Por baixo, ela cria contas no formato `seuarroba@salinha-de-jogo.app` (por exemplo, `bia@salinha-de-jogo.app`), mas nenhum e-mail é enviado. Se alguém esquecer a senha, quem cuida do Firebase pode apagar a conta em **Authentication > Usuários** para a pessoa criar de novo.

### 2. Publicar no GitHub Pages (o link da Salinha)

1. Crie uma conta em [github.com](https://github.com) e um repositório **público** chamado `salinha-de-jogo`.
2. Na página do repositório, use **Add file > Upload files** e arraste todos os arquivos deste projeto, incluindo a pasta `controle`. Clique em **Commit changes**.
3. Vá em **Settings > Pages**. Em **Build and deployment > Source**, escolha **Deploy from a branch**, a branch **main** e a pasta **/ (root)**. Clique em **Save**.
4. Em um ou dois minutos, a Salinha fica no ar em `https://SEU-USUARIO.github.io/salinha-de-jogo/`.

O Chrome do celular só libera o microfone em sites com https, e o GitHub Pages já entrega isso.

Para atualizar depois, envie o arquivo novo pelo mesmo **Upload files**. Ele substitui o antigo, e o site atualiza sozinho.

### 3. Computador da sala (Windows)

1. **chiaki-ng:** baixe em [github.com/streetpea/chiaki-ng](https://github.com/streetpea/chiaki-ng) (Releases). Entre com a conta da PSN e vincule o PS5 com o código de 8 números que aparece em *Configurações > Sistema > Reprodução Remota > Vincular dispositivo*. Comece com 1080p e 30 fps, ou 720p num computador fraco.
2. **Python:** instale o Python 3.12 pela Microsoft Store.
3. **Controle virtual:** baixe a pasta `controle` e dê dois cliques em `Iniciar controle.bat`. Na primeira vez ele instala o que falta. Se aparecer o instalador do **ViGEmBus**, aceite até o fim.

### 4. PS5

- *Configurações > Sistema > Reprodução Remota:* ative **Habilitar Reprodução Remota**.
- *Configurações > Sistema > Economia de energia > Recursos disponíveis no modo de repouso:* ative **Permanecer conectado à internet** e **Ativar ligar o PS5 pela rede**.
- No GTA 6: *Configurações > Controles >* esquema **Clássico**, que é o padrão de teclas da Salinha.

## Usando

**Cada pessoa, uma vez:** abre o link, clica em **Criar conta**, escolhe um @, uma senha e um bonequinho. Depois é só entrar com @ e senha, em qualquer aparelho.

**A dona da sala, uma vez:** em **Abrir minha sala aqui**, adiciona o @ de quem pode entrar. Se for conversar pelo celular, marca **Este computador só transmite**. Isso fica salvo na conta.

**Toda vez que forem jogar:**

| # | Computador da sala | Celular da dona | Quem joga |
| --- | --- | --- | --- |
| 1 | Abre o `Iniciar controle.bat` | | |
| 2 | Abre o chiaki-ng e entra no jogo | | |
| 3 | Abre a Salinha > **Abrir a sala** | | |
| 4 | **Mostrar a tela do jogo** > Tela inteira > Compartilhar áudio do sistema | | |
| 5 | Deixa o chiaki-ng em tela cheia, na frente de tudo | | |
| 6 | | **Entrar numa sala** com o próprio @ (entra como admin) | |
| 7 | | | **Entrar numa sala** com o @ da dona |
| 8 | | **Aceitar** > **Dar controle** | **Modo jogar** (Esc sai) |

Se o Chrome do computador da sala perguntar se o site pode acessar **dispositivos na rede local**, clique em **Permitir**. É a Salinha falando com o controle virtual no mesmo computador.

## Modo console

Dentro da sala, a dona vê o botão **🎮 Modo console**. Desligado, a sala só compartilha a tela. Ligado, aparece **Dar controle** ao lado de cada pessoa, e quem recebe o controle usa **Modo jogar** e **Configurar teclas**.

Pra funcionar, o computador da sala precisa estar com o console no Remote Play (chiaki-ng) em tela cheia e com o controle virtual (`controle/Iniciar controle.bat`) rodando.

## Teclas padrão (GTA 6, esquema Clássico)

| Ação | A pé | No carro |
| --- | --- | --- |
| Andar / virar | W A S D | A D |
| Acelerar · frear e ré | | W · S |
| Câmera | Mouse | Mouse |
| Correr | Shift | |
| Pular / escalar | Espaço | |
| Freio de mão | | Espaço |
| Agachar | X | |
| Soco | R | R |
| Interagir · entrar ou sair do carro | E ou F | F |
| Cobertura | Q | |
| Mirar · atirar | Clique direito · clique esquerdo | · clique esquerdo |
| Guardar arma / armas | Tab | |
| Buzina / nitro · farol | | E · H |
| Olhar pra trás | C | C |
| Celular · rádio · mapa rápido · parceiro | ↑ ← ↓ → | |
| Mapa · pausar | M · P | M · P |
| **Trocar entre a pé e carro** | **V** | **V** |

Na sala, **Configurar teclas** deixa trocar qualquer tecla, com até duas por botão, mais a velocidade da câmera. Tudo fica salvo na conta.

## Problemas comuns

| O que aparece | O que fazer |
| --- | --- |
| "Falta configurar o Firebase" | Preencha o `config.js` (passo 1). |
| "O login com senha não está ligado no Firebase" | Ative **E-mail/senha** em Authentication (passo 1.2). |
| "Não consegui salvar na nuvem" | Confira se as regras do `firestore.rules` foram publicadas. |
| "A sala não está aberta" | A dona precisa clicar em **Abrir a sala** antes. |
| "O seu @ não está na lista" | A dona adiciona o @ em **Quem pode pedir pra entrar**. |
| Fica em "Conectando…" pra sempre | A internet de alguém pode bloquear conexão direta. Teste em outra rede (o 4G do celular, por exemplo). |
| Quem assiste não ouve o jogo | Mostrar a tela de novo, escolhendo **Tela inteira** e marcando **Compartilhar áudio do sistema**. |
| As teclas aparecem, mas o boneco não mexe | O chiaki-ng precisa estar na frente, em tela cheia. Confira no Windows (`joy.cpl`) se o "Wireless Controller" recebe os botões. |
| Imagem travando | Use 720p no seletor ao lado de **Mostrar a tela do jogo** e no chiaki-ng. Cabo de rede no PS5 e no computador ajuda muito. |

## Peças usadas

- [PeerJS](https://peerjs.com) para conectar os aparelhos (usa o servidor público gratuito do PeerJS só para o "aperto de mão" inicial).
- [Firebase](https://firebase.google.com) Authentication e Firestore para contas e dados.
- [chiaki-ng](https://github.com/streetpea/chiaki-ng) para o Remote Play no computador.
- [vgamepad](https://github.com/yannbouteiller/vgamepad) e [ViGEmBus](https://github.com/nefarius/ViGEmBus) para o controle virtual.
