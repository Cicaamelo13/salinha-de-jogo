// Configuração do Firebase da SUA Salinha.
// Quem for usar este projeto: crie o seu próprio Firebase (passo a passo no README)
// e troque os valores abaixo pelos do seu projeto.
// Esses valores não são senha: podem ficar públicos no GitHub.
// Quem protege os dados são as regras do arquivo firestore.rules.
window.SALINHA_FIREBASE = {
  apiKey: "AIzaSyDyMNfvHsPdrXoCZL_0SjlKASwhLRU0fEI",
  authDomain: "salinha-e46ac.firebaseapp.com",
  projectId: "salinha-e46ac",
  storageBucket: "salinha-e46ac.firebasestorage.app",
  messagingSenderId: "233021636734",
  appId: "1:233021636734:web:33d2915ef2246fe7e1982f"
};

// OPCIONAL, mas recomendado: servidor de retransmissão (TURN).
// Faz a ponte quando a conexão direta entre as casas é bloqueada (comum em 4G/5G).
// 1. Crie uma conta grátis em metered.ca e abra o painel do TURN Server.
// 2. Em Credentials, crie uma credencial e clique em "Show API Key".
// 3. Cole aqui o link de credenciais, trocando SEU-APP e SUA-CHAVE:
//    "https://SEU-APP.metered.live/api/v1/turn/credentials?apiKey=SUA-CHAVE"
// Deixe vazio ("") pra usar só a conexão direta.
window.SALINHA_TURN_URL = "";
