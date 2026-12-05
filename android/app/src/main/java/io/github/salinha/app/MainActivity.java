package io.github.salinha.app;

import android.Manifest;
import android.app.PictureInPictureParams;
import android.content.res.Configuration;
import android.util.Rational;
import android.media.projection.MediaProjectionManager;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import androidx.webkit.JavaScriptReplyProxy;
import androidx.webkit.WebMessageCompat;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import org.json.JSONObject;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

/**
 * Salinha de Jogo para Android: abre a Salinha numa tela própria, com microfone,
 * tela cheia (gira pra horizontal) e os controles funcionando.
 */
public class MainActivity extends Activity {

    private static final int PEDIDO_MICROFONE = 1;
    private static final int PEDIDO_TELA_PERMISSOES = 2;
    private static final int PEDIDO_CAPTURA = 3;

    private final Handler principal = new Handler(Looper.getMainLooper());
    private final AtomicInteger naFila = new AtomicInteger();
    private JavaScriptReplyProxy ponte;
    private boolean binario;
    private int ladoPedido = 1280, fpsPedido = 30;
    private boolean videoNaTela;
    private int videoW = 16, videoH = 9;

    private WebView web;
    private boolean emSala;
    private AudioManager audio;
    private AudioDeviceCallback ouvidoFones;
    private FrameLayout raiz;
    private PermissionRequest pedidoPendente;
    private View telaCheia;
    private WebChromeClient.CustomViewCallback telaCheiaFim;

    @Override
    protected void onCreate(Bundle salvo) {
        super.onCreate(salvo);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        raiz = new FrameLayout(this);
        raiz.setBackgroundColor(Color.parseColor("#10122A"));
        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#10122A"));
        raiz.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(raiz);
        // Android 15 desenha o app por baixo da barra de status: afasta o conteúdo das barras e do teclado
        raiz.setOnApplyWindowInsetsListener((v, ins) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets b = ins.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                android.graphics.Insets t = ins.getInsets(WindowInsets.Type.ime());
                v.setPadding(b.left, b.top, b.right, Math.max(b.bottom, t.bottom));
                return WindowInsets.CONSUMED;
            }
            v.setPadding(ins.getSystemWindowInsetLeft(), ins.getSystemWindowInsetTop(), ins.getSystemWindowInsetRight(), ins.getSystemWindowInsetBottom());
            return ins.consumeSystemWindowInsets();
        });

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setUserAgentString(s.getUserAgentString() + " SalinhaApp/Android");
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView v, String url, android.graphics.Bitmap icone) {
                // página recarregou (Sair): a ligação acabou
                sairDaSala();
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                Uri destino = req.getUrl();
                Uri casa = Uri.parse(getString(R.string.salinha_url));
                String host = destino.getHost();
                if (host != null && host.equalsIgnoreCase(casa.getHost())) return false;
                // links de fora (GitHub, Google...) abrem no navegador
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, destino));
                } catch (ActivityNotFoundException e) {
                    // sem navegador: ignora
                }
                return true;
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(PermissionRequest pedido) {
                runOnUiThread(() -> {
                    boolean querMic = false;
                    for (String r : pedido.getResources()) {
                        if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(r)) querMic = true;
                    }
                    if (querMic && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                        pedidoPendente = pedido;
                        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, PEDIDO_MICROFONE);
                    } else {
                        pedido.grant(pedido.getResources());
                    }
                });
            }

            @Override
            public void onShowCustomView(View tela, CustomViewCallback fim) {
                if (telaCheia != null) {
                    fim.onCustomViewHidden();
                    return;
                }
                telaCheia = tela;
                telaCheiaFim = fim;
                raiz.addView(tela, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                web.setVisibility(View.GONE);
                esconderBarras(true);
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
            }

            @Override
            public void onHideCustomView() {
                sairDaTelaCheia();
            }
        });

        prepararPonte();
        if (Build.VERSION.SDK_INT >= 26) web.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false);

        if (salvo != null) web.restoreState(salvo);
        else web.loadUrl(getString(R.string.salinha_url) + "?app=android");
    }

    /* ---------- compartilhar a tela do celular ----------
       A página fala com o app pelo objeto "salinhaNativo" (só no site da Salinha).
       Página -> app: {"t":"iniciar","max":1280,"fps":30} | {"t":"parar"} | {"t":"qualidade","max":1920}
       App -> página: textos JSON ({"t":"pronto","w","h"}, "negado", "parou", "erro", "semSom")
                      e pacotes binários: 1 + JPEG (quadro) ou 2 + PCM 48 kHz estéreo (som). */
    private void prepararPonte() {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) return;
        binario = WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_ARRAY_BUFFER);
        Uri casa = Uri.parse(getString(R.string.salinha_url));
        String origem = casa.getScheme() + "://" + casa.getHost();
        WebViewCompat.addWebMessageListener(web, "salinhaNativo", Collections.singleton(origem),
                (view, mensagem, origemMsg, quadroPrincipal, resposta) -> {
                    if (!quadroPrincipal || mensagem.getType() != WebMessageCompat.TYPE_STRING) return;
                    ponte = resposta;
                    tratarPedido(mensagem.getData());
                });
        SalaService.ouvinte = () -> principal.post(() -> {
            if (ponte != null) ponte.postMessage("{\"t\":\"sair\"}");
            else sairDaSala();
        });
        TelaService.ouvinte = new TelaService.Ouvinte() {
            @Override
            public void quadro(byte[] jpeg) {
                enviar(jpeg);
            }

            @Override
            public void som(byte[] pcm) {
                enviar(pcm);
            }

            @Override
            public void aviso(String json) {
                principal.post(() -> {
                    if (ponte != null) ponte.postMessage(json);
                });
            }

            @Override
            public boolean ocupado() {
                return naFila.get() > 2;
            }
        };
    }

    private void enviar(byte[] pacote) {
        if (ponte == null) return;
        naFila.incrementAndGet();
        principal.post(() -> {
            naFila.decrementAndGet();
            if (ponte == null) return;
            try {
                if (binario) ponte.postMessage(pacote);
                else ponte.postMessage("b:" + Base64.encodeToString(pacote, Base64.NO_WRAP));
            } catch (Exception e) {
                // página saiu
            }
        });
    }

    private void tratarPedido(String texto) {
        try {
            JSONObject m = new JSONObject(texto);
            String t = m.optString("t");
            if ("iniciar".equals(t)) {
                ladoPedido = Math.max(480, Math.min(1920, m.optInt("max", 1280)));
                fpsPedido = Math.max(10, Math.min(60, m.optInt("fps", 30)));
                if (TelaService.ativo()) TelaService.parar();
                java.util.List<String> faltam = new java.util.ArrayList<>();
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
                    faltam.add(Manifest.permission.RECORD_AUDIO);
                if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                    faltam.add(Manifest.permission.POST_NOTIFICATIONS);
                if (faltam.isEmpty()) pedirCaptura();
                else requestPermissions(faltam.toArray(new String[0]), PEDIDO_TELA_PERMISSOES);
            } else if ("sala".equals(t)) {
                if (m.optBoolean("on")) {
                    emSala = true;
                    SalaService.ligar(this, m.optString("nome"));
                    vigiarFones();
                    rotaFoneLogo();
                } else {
                    sairDaSala();
                }
            } else if ("rota".equals(t)) {
                rotaFoneLogo();
            } else if ("parar".equals(t)) {
                TelaService.parar();
            } else if ("video".equals(t)) {
                videoNaTela = m.optBoolean("on");
                videoW = Math.max(1, m.optInt("w", 16));
                videoH = Math.max(1, m.optInt("h", 9));
                atualizarJanelinha();
            } else if ("pip".equals(t)) {
                entrarNaJanelinha();
            } else if ("qualidade".equals(t)) {
                TelaService.mudarQualidade(Math.max(480, Math.min(1920, m.optInt("max", 1280))));
            }
        } catch (Exception e) {
            // mensagem estranha: ignora
        }
    }

    /* ---------- som no fone ----------
       Quando a página pega o microfone de novo (ex.: ligar ou desligar "Reduzir barulho"),
       o Android às vezes joga o som pro alto-falante. Aqui o som volta pro fone, se tiver um. */
    private void sairDaSala() {
        emSala = false;
        SalaService.desligar(this);
        if (audio != null && ouvidoFones != null) {
            try {
                audio.unregisterAudioDeviceCallback(ouvidoFones);
            } catch (Exception ignorado) {
            }
        }
        ouvidoFones = null;
        if (audio != null && Build.VERSION.SDK_INT >= 31) {
            try {
                audio.clearCommunicationDevice();
            } catch (Exception ignorado) {
            }
        }
    }

    private void vigiarFones() {
        if (audio == null) audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        if (audio == null || ouvidoFones != null) return;
        ouvidoFones = new AudioDeviceCallback() {
            @Override
            public void onAudioDevicesAdded(AudioDeviceInfo[] novos) {
                rotaFoneLogo();
            }

            @Override
            public void onAudioDevicesRemoved(AudioDeviceInfo[] saiu) {
                rotaFoneLogo();
            }
        };
        audio.registerAudioDeviceCallback(ouvidoFones, principal);
    }

    private void rotaFoneLogo() {
        // o navegador ajusta o som logo depois de pegar o microfone; então confere algumas vezes
        principal.postDelayed(this::rotaFone, 300);
        principal.postDelayed(this::rotaFone, 1200);
        principal.postDelayed(this::rotaFone, 3000);
    }

    private static int prioridadeFone(int tipo) {
        if (tipo == AudioDeviceInfo.TYPE_WIRED_HEADSET || tipo == AudioDeviceInfo.TYPE_USB_HEADSET) return 5;
        if (tipo == AudioDeviceInfo.TYPE_WIRED_HEADPHONES) return 4;
        if (Build.VERSION.SDK_INT >= 31 && tipo == AudioDeviceInfo.TYPE_BLE_HEADSET) return 3;
        if (tipo == AudioDeviceInfo.TYPE_BLUETOOTH_SCO) return 2;
        if (tipo == AudioDeviceInfo.TYPE_USB_DEVICE) return 1;
        return 0;
    }

    private void rotaFone() {
        if (!emSala) return;
        if (audio == null) audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        if (audio == null) return;
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                AudioDeviceInfo melhor = null;
                for (AudioDeviceInfo d : audio.getAvailableCommunicationDevices()) {
                    if (prioridadeFone(d.getType()) > (melhor == null ? 0 : prioridadeFone(melhor.getType()))) melhor = d;
                }
                if (melhor == null) return;
                AudioDeviceInfo atual = audio.getCommunicationDevice();
                if (atual == null || atual.getId() != melhor.getId()) audio.setCommunicationDevice(melhor);
            } else {
                boolean temFone = false, temBt = false;
                for (AudioDeviceInfo d : audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
                    int p = prioridadeFone(d.getType());
                    if (p >= 4) temFone = true;
                    else if (p >= 2) temBt = true;
                }
                if (temFone) {
                    audio.setSpeakerphoneOn(false);
                } else if (temBt) {
                    audio.setSpeakerphoneOn(false);
                    audio.startBluetoothSco();
                    audio.setBluetoothScoOn(true);
                }
            }
        } catch (Exception ignorado) {
            // aparelho não deixou trocar: segue como está
        }
    }

    /* ---------- janelinha (picture-in-picture) ---------- */
    private PictureInPictureParams parametrosJanelinha() {
        float r = videoW / (float) videoH;
        r = Math.max(1f / 2.3f, Math.min(2.3f, r));
        PictureInPictureParams.Builder b = new PictureInPictureParams.Builder()
                .setAspectRatio(new Rational(Math.round(r * 1000), 1000));
        if (Build.VERSION.SDK_INT >= 31) b.setAutoEnterEnabled(videoNaTela).setSeamlessResizeEnabled(true);
        return b.build();
    }

    private void atualizarJanelinha() {
        if (Build.VERSION.SDK_INT < 26) return;
        try {
            setPictureInPictureParams(parametrosJanelinha());
        } catch (Exception ignorado) {
        }
    }

    private void entrarNaJanelinha() {
        if (Build.VERSION.SDK_INT < 26 || isInPictureInPictureMode()) return;
        try {
            enterPictureInPictureMode(parametrosJanelinha());
        } catch (Exception ignorado) {
        }
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        // Android 12+ já entra sozinho (setAutoEnterEnabled); antes disso, entra aqui
        if (Build.VERSION.SDK_INT < 31 && videoNaTela && telaCheia == null) entrarNaJanelinha();
    }

    @Override
    public void onPictureInPictureModeChanged(boolean janelinha, Configuration nova) {
        super.onPictureInPictureModeChanged(janelinha, nova);
        if (ponte != null) ponte.postMessage("{\"t\":\"pip\",\"on\":" + janelinha + "}");
    }

    private void pedirCaptura() {
        MediaProjectionManager gerente = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        try {
            startActivityForResult(gerente.createScreenCaptureIntent(), PEDIDO_CAPTURA);
        } catch (Exception e) {
            if (ponte != null) ponte.postMessage("{\"t\":\"erro\",\"m\":\"Este celular não deixa capturar a tela.\"}");
        }
    }

    @Override
    protected void onActivityResult(int codigo, int resultado, Intent dados) {
        super.onActivityResult(codigo, resultado, dados);
        if (codigo != PEDIDO_CAPTURA) return;
        if (resultado != RESULT_OK || dados == null) {
            if (ponte != null) ponte.postMessage("{\"t\":\"negado\"}");
            return;
        }
        Intent servico = new Intent(this, TelaService.class)
                .putExtra(TelaService.EXTRA_CODIGO, resultado)
                .putExtra(TelaService.EXTRA_DADOS, dados)
                .putExtra(TelaService.EXTRA_LADO, ladoPedido)
                .putExtra(TelaService.EXTRA_FPS, fpsPedido);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(servico);
        else startService(servico);
    }

    private void sairDaTelaCheia() {
        if (telaCheia == null) return;
        raiz.removeView(telaCheia);
        telaCheia = null;
        web.setVisibility(View.VISIBLE);
        esconderBarras(false);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        if (telaCheiaFim != null) telaCheiaFim.onCustomViewHidden();
        telaCheiaFim = null;
    }

    private void esconderBarras(boolean esconder) {
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = getWindow().getInsetsController();
            if (c == null) return;
            if (esconder) {
                c.hide(WindowInsets.Type.systemBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            } else {
                c.show(WindowInsets.Type.systemBars());
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(esconder
                    ? View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    : View.SYSTEM_UI_FLAG_VISIBLE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int codigo, String[] permissoes, int[] resultados) {
        if (codigo == PEDIDO_TELA_PERMISSOES) {
            pedirCaptura();
            return;
        }
        if (codigo != PEDIDO_MICROFONE || pedidoPendente == null) return;
        if (resultados.length > 0 && resultados[0] == PackageManager.PERMISSION_GRANTED) {
            pedidoPendente.grant(pedidoPendente.getResources());
        } else {
            pedidoPendente.deny();
        }
        pedidoPendente = null;
    }

    @Override
    public void onBackPressed() {
        if (telaCheia != null) {
            sairDaTelaCheia();
        } else if (web.canGoBack()) {
            web.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle estado) {
        super.onSaveInstanceState(estado);
        web.saveState(estado);
    }

    @Override
    protected void onDestroy() {
        sairDaSala();
        SalaService.ouvinte = null;
        TelaService.ouvinte = null;
        TelaService.parar();
        if (web != null) {
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
