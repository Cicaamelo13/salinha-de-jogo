// Mexe no celular Android ligado no computador (cabo USB ou depuração por Wi-Fi).
// Precisa do "adb" (Android Platform Tools) instalado e da Depuração USB ligada no celular.
//
//   node celular.js conferir            mostra se o celular está conectado
//   node celular.js instalar            instala o APK publicado em Releases
//   node celular.js instalar --montar   monta o APK aqui (precisa de Gradle e Android SDK) e instala
//   node celular.js instalar --pr       baixa o APK de teste do pull request desta branch (precisa do gh)
//   node celular.js instalar ARQUIVO    instala um .apk que você já tem
//   node celular.js abrir               abre o app da Salinha
//   node celular.js fechar              fecha o app
//   node celular.js site                abre a Salinha de teste (npm run sala) no Chrome do celular
//   node celular.js print [nome]        tira um print da tela, salvo em resultados/celular/
//   node celular.js tocar X Y           toca na tela no ponto X,Y (em pixels)
//   node celular.js escrever "texto"    digita um texto no campo selecionado
//   node celular.js voltar              aperta o botão de voltar
//   node celular.js logs                mostra os erros e o console da página do app
//   node celular.js tela                mostra o tamanho da tela (pra saber onde tocar)
const { execFileSync, spawnSync } = require('child_process');
const fs = require('fs');
const path = require('path');

const APP = 'io.github.salinha.app';
const RAIZ = path.resolve(__dirname, '..');
const PASTA_PRINTS = path.join(__dirname, 'resultados', 'celular');
const PORTAS_TESTE = [5173, 9000, 9099, 8080];

function adb(args, opcoes = {}) {
  const r = spawnSync('adb', args, { encoding: opcoes.binario ? 'buffer' : 'utf8', maxBuffer: 64 * 1024 * 1024 });
  if (r.error && r.error.code === 'ENOENT') {
    sair('Não achei o "adb". Instale o Android Platform Tools e deixe o adb no PATH:\n  https://developer.android.com/tools/releases/platform-tools');
  }
  if (r.status !== 0 && !opcoes.tolera) sair(`adb ${args.join(' ')} falhou:\n${r.stderr || r.stdout}`);
  return r.stdout;
}

function sair(msg) { console.error(msg); process.exit(1); }

function conferir() {
  const linhas = adb(['devices']).split('\n').slice(1).map(l => l.trim()).filter(Boolean);
  const prontos = linhas.filter(l => /\tdevice$/.test(l));
  if (linhas.some(l => /unauthorized/.test(l))) sair('O celular está ligado, mas falta aceitar a pergunta "Permitir depuração USB?" na tela dele.');
  if (!prontos.length) sair('Nenhum celular conectado. Ligue o cabo e ative a Depuração USB (Configurações > Opções do desenvolvedor).');
  if (prontos.length > 1) sair('Tem mais de um aparelho conectado. Deixe só um, ou defina ANDROID_SERIAL com o que você quer usar.');
  const modelo = adb(['shell', 'getprop', 'ro.product.model']).trim();
  const versao = adb(['shell', 'getprop', 'ro.build.version.release']).trim();
  console.log(`Celular conectado: ${modelo} (Android ${versao})`);
}

function repoGithub() {
  try {
    const url = execFileSync('git', ['-C', RAIZ, 'remote', 'get-url', 'origin'], { encoding: 'utf8' }).trim();
    const m = url.match(/github\.com[:/](.+?)\/(.+?)(\.git)?$/);
    if (m) return `${m[1]}/${m[2]}`;
  } catch (e) { /* sem git */ }
  return 'Cicaamelo13/salinha-de-jogo';
}

async function baixarRelease(destino) {
  const url = `https://github.com/${repoGithub()}/releases/download/android/Salinha.apk`;
  console.log(`Baixando ${url}`);
  const r = await fetch(url);
  if (!r.ok) sair(`Não consegui baixar o APK (${r.status}).`);
  fs.writeFileSync(destino, Buffer.from(await r.arrayBuffer()));
}

function montar() {
  console.log('Montando o APK (pode demorar na primeira vez)…');
  const r = spawnSync('gradle', ['-p', path.join(RAIZ, 'android'), 'assembleRelease', '-PsalinhaUrl=' + `https://${repoGithub().split('/')[0].toLowerCase()}.github.io/${repoGithub().split('/')[1]}/`, '--no-daemon'],
    { stdio: 'inherit', shell: process.platform === 'win32' });
  if (r.status !== 0) sair('A montagem falhou. Precisa do Gradle e do Android SDK (ANDROID_HOME). Sem eles, use "instalar" ou "instalar --pr".');
  return path.join(RAIZ, 'android', 'app', 'build', 'outputs', 'apk', 'release', 'app-release.apk');
}

function baixarDoPr(pasta) {
  const branch = execFileSync('git', ['-C', RAIZ, 'branch', '--show-current'], { encoding: 'utf8' }).trim();
  console.log(`Baixando o APK de teste da branch ${branch}…`);
  const run = spawnSync('gh', ['run', 'list', '--repo', repoGithub(), '--branch', branch, '--workflow', 'android.yml', '--status', 'success', '--limit', '1', '--json', 'databaseId', '--jq', '.[0].databaseId'], { encoding: 'utf8', shell: process.platform === 'win32' });
  if (run.error || run.status !== 0) sair('Precisa do GitHub CLI (gh) instalado e logado: https://cli.github.com');
  const id = run.stdout.trim();
  if (!id) sair('Essa branch ainda não tem um APK de teste pronto. O APK só é montado quando o pull request mexe na pasta android/.');
  const r = spawnSync('gh', ['run', 'download', id, '--repo', repoGithub(), '--name', 'Salinha-apk-teste', '--dir', pasta], { stdio: 'inherit', shell: process.platform === 'win32' });
  if (r.status !== 0) sair('Não consegui baixar o APK de teste.');
  return path.join(pasta, 'Salinha.apk');
}

async function instalar(arg) {
  conferir();
  const pasta = path.join(__dirname, 'resultados');
  fs.mkdirSync(pasta, { recursive: true });
  let apk;
  if (arg === '--montar') apk = montar();
  else if (arg === '--pr') apk = baixarDoPr(pasta);
  else if (arg) apk = path.resolve(arg);
  else { apk = path.join(pasta, 'Salinha.apk'); await baixarRelease(apk); }
  if (!fs.existsSync(apk)) sair(`Não achei o arquivo ${apk}`);
  console.log(`Instalando ${path.basename(apk)}…`);
  const saida = adb(['install', '-r', apk], { tolera: true });
  if (/INSTALL_FAILED_UPDATE_INCOMPATIBLE|signatures do not match/i.test(saida)) {
    sair('O app que já está no celular foi assinado com outra chave. Desinstale a Salinha do celular e rode de novo.');
  }
  if (!/Success/.test(saida)) sair(saida);
  console.log('Instalado ✓');
}

function abrir() { adb(['shell', 'monkey', '-p', APP, '-c', 'android.intent.category.LAUNCHER', '1']); console.log('App aberto.'); }
function fechar() { adb(['shell', 'am', 'force-stop', APP]); console.log('App fechado.'); }

function site() {
  conferir();
  // faz o "127.0.0.1" do celular apontar pro computador: assim o celular usa o servidor de teste
  for (const p of PORTAS_TESTE) adb(['reverse', `tcp:${p}`, `tcp:${p}`]);
  adb(['shell', 'am', 'start', '-a', 'android.intent.action.VIEW', '-d', 'http://127.0.0.1:5173/', 'com.android.chrome'], { tolera: true });
  console.log('Abri http://127.0.0.1:5173 no Chrome do celular. Deixe "npm run sala" rodando no computador.');
}

function print(nome) {
  fs.mkdirSync(PASTA_PRINTS, { recursive: true });
  const arquivo = path.join(PASTA_PRINTS, `${nome || new Date().toISOString().replace(/[:.]/g, '-')}.png`);
  fs.writeFileSync(arquivo, adb(['exec-out', 'screencap', '-p'], { binario: true }));
  console.log(arquivo);
}

function logs() {
  const pid = adb(['shell', 'pidof', APP], { tolera: true }).trim();
  const args = ['logcat', '-d', '-t', '400'];
  if (pid) args.push(`--pid=${pid}`);
  const linhas = adb(args).split('\n').filter(l => / E |chromium|Console|AndroidRuntime|salinha/i.test(l));
  console.log(linhas.slice(-120).join('\n') || 'Nenhum erro nos logs recentes.');
  if (!pid) console.log('\n(O app não está aberto; mostrei os logs gerais.)');
}

function tela() { console.log(adb(['shell', 'wm', 'size']).trim()); }

(async () => {
  const [cmd, ...resto] = process.argv.slice(2);
  switch (cmd) {
    case 'conferir': return conferir();
    case 'instalar': return instalar(resto[0]);
    case 'abrir': return abrir();
    case 'fechar': return fechar();
    case 'site': return site();
    case 'print': return print(resto[0]);
    case 'tocar': adb(['shell', 'input', 'tap', resto[0], resto[1]]); return;
    case 'escrever': adb(['shell', 'input', 'text', String(resto.join(' ')).replace(/ /g, '%s')]); return;
    case 'voltar': adb(['shell', 'input', 'keyevent', 'KEYCODE_BACK']); return;
    case 'logs': return logs();
    case 'tela': return tela();
    default:
      console.log(fs.readFileSync(__filename, 'utf8').split('\n').filter(l => l.startsWith('//')).map(l => l.slice(3)).join('\n'));
  }
})();
