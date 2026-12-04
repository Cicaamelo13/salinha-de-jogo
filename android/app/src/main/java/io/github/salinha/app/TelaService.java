package io.github.salinha.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioPlaybackCaptureConfiguration;
import android.media.AudioRecord;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Process;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.WindowManager;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;

/**
 * Captura a tela do celular (e o som dos apps, quando eles deixam) enquanto a dona
 * da salinha transmite pelo app. Os quadros vão em JPEG e o som em PCM pra página,
 * que monta o vídeo e manda pra sala pela mesma conexão de sempre.
 */
public class TelaService extends Service {

    /** Quem recebe o que foi capturado (a MainActivity). */
    public interface Ouvinte {
        void quadro(byte[] jpegComTipo);
        void som(byte[] pcmComTipo);
        void aviso(String json);
        boolean ocupado();
    }

    public static final String EXTRA_CODIGO = "codigo";
    public static final String EXTRA_DADOS = "dados";
    public static final String EXTRA_LADO = "lado";
    public static final String EXTRA_FPS = "fps";
    public static final String ACAO_PARAR = "parar";

    public static volatile Ouvinte ouvinte;
    private static TelaService atual;

    private MediaProjection projecao;
    private VirtualDisplay tela;
    private ImageReader leitor;
    private HandlerThread linha;
    private Handler mao;
    private AudioRecord gravador;
    private Thread linhaSom;
    private volatile boolean rodando;
    private Bitmap bitmap;
    private ByteBuffer apoio;
    private int largura, altura, dpi;
    private int maiorLado = 1280;
    private int fps = 30;
    private long ultimoQuadro;
    private boolean deitado;

    public static boolean ativo() {
        return atual != null && atual.rodando;
    }

    public static void parar() {
        if (atual != null) atual.encerrar();
    }

    public static void mudarQualidade(int lado) {
        TelaService s = atual;
        if (s == null || s.mao == null) return;
        s.mao.post(() -> {
            s.maiorLado = lado;
            s.configurar();
        });
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACAO_PARAR.equals(intent.getAction())) {
            encerrar();
            return START_NOT_STICKY;
        }
        if (rodando || intent == null) return START_NOT_STICKY;

        // Android 14+: o serviço precisa estar em primeiro plano antes de pegar a captura
        Notification aviso = criarNotificacao();
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, aviso, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
        } else {
            startForeground(1, aviso);
        }

        maiorLado = intent.getIntExtra(EXTRA_LADO, 1280);
        fps = Math.max(10, Math.min(60, intent.getIntExtra(EXTRA_FPS, 30)));
        MediaProjectionManager gerente = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        Intent dados = intent.getParcelableExtra(EXTRA_DADOS);
        try {
            projecao = gerente.getMediaProjection(intent.getIntExtra(EXTRA_CODIGO, 0), dados);
        } catch (Exception e) {
            projecao = null;
        }
        if (projecao == null) {
            avisar("{\"t\":\"erro\",\"m\":\"O Android não liberou a captura da tela.\"}");
            pararServico();
            return START_NOT_STICKY;
        }

        atual = this;
        rodando = true;
        linha = new HandlerThread("salinha-tela");
        linha.start();
        mao = new Handler(linha.getLooper());
        projecao.registerCallback(new MediaProjection.Callback() {
            @Override
            public void onStop() {
                encerrar();
            }
        }, mao);
        mao.post(() -> {
            configurar();
            avisar("{\"t\":\"pronto\",\"w\":" + largura + ",\"h\":" + altura + "}");
            mao.postDelayed(this::conferirGiro, 1000);
        });
        iniciarSom();
        return START_NOT_STICKY;
    }

    /** Ajusta o tamanho da captura à tela (e de novo quando o celular gira). */
    private void configurar() {
        if (!rodando || projecao == null) return;
        Rect area = tamanhoDaTela();
        int w = area.width(), h = area.height();
        deitado = w > h;
        float escala = Math.min(1f, maiorLado / (float) Math.max(w, h));
        largura = Math.max(2, Math.round(w * escala) & ~1);
        altura = Math.max(2, Math.round(h * escala) & ~1);

        ImageReader antigo = leitor;
        leitor = ImageReader.newInstance(largura, altura, PixelFormat.RGBA_8888, 2);
        leitor.setOnImageAvailableListener(this::novaImagem, mao);
        if (tela == null) {
            tela = projecao.createVirtualDisplay("Salinha", largura, altura, dpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, leitor.getSurface(), null, mao);
        } else {
            tela.resize(largura, altura, dpi);
            tela.setSurface(leitor.getSurface());
        }
        if (antigo != null) antigo.close();
        bitmap = null;
    }

    private Rect tamanhoDaTela() {
        WindowManager wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        DisplayMetrics m = getResources().getDisplayMetrics();
        dpi = m.densityDpi;
        if (Build.VERSION.SDK_INT >= 30) {
            return wm.getMaximumWindowMetrics().getBounds();
        }
        DisplayMetrics real = new DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(real);
        return new Rect(0, 0, real.widthPixels, real.heightPixels);
    }

    private void conferirGiro() {
        if (!rodando) return;
        Rect area = tamanhoDaTela();
        if ((area.width() > area.height()) != deitado) configurar();
        mao.postDelayed(this::conferirGiro, 700);
    }

    private void novaImagem(ImageReader r) {
        Image img;
        try {
            img = r.acquireLatestImage();
        } catch (Exception e) {
            return;
        }
        if (img == null) return;
        long agora = SystemClock.uptimeMillis();
        Ouvinte o = ouvinte;
        if (!rodando || o == null || o.ocupado() || agora - ultimoQuadro < 1000 / fps) {
            img.close();
            return;
        }
        ultimoQuadro = agora;
        try {
            Image.Plane plano = img.getPlanes()[0];
            ByteBuffer buf = plano.getBuffer();
            int passo = plano.getPixelStride();
            int linhaBytes = plano.getRowStride();
            int w = img.getWidth(), h = img.getHeight();
            int larguraComSobra = linhaBytes / passo;
            if (bitmap == null || bitmap.getWidth() != larguraComSobra || bitmap.getHeight() != h) {
                bitmap = Bitmap.createBitmap(larguraComSobra, h, Bitmap.Config.ARGB_8888);
                apoio = null;
            }
            int precisa = larguraComSobra * h * 4;
            if (buf.remaining() < precisa) {
                if (apoio == null || apoio.capacity() < precisa) apoio = ByteBuffer.allocateDirect(precisa);
                apoio.clear();
                apoio.put(buf);
                apoio.rewind();
                bitmap.copyPixelsFromBuffer(apoio);
            } else {
                bitmap.copyPixelsFromBuffer(buf);
            }
            img.close();
            img = null;
            Bitmap recorte = larguraComSobra == w ? bitmap : Bitmap.createBitmap(bitmap, 0, 0, w, h);
            ByteArrayOutputStream saida = new ByteArrayOutputStream(96 * 1024);
            saida.write(1);
            recorte.compress(Bitmap.CompressFormat.JPEG, 72, saida);
            if (recorte != bitmap) recorte.recycle();
            o.quadro(saida.toByteArray());
        } catch (Exception e) {
            // um quadro perdido não atrapalha
        } finally {
            if (img != null) img.close();
        }
    }

    /** Som dos jogos e vídeos (Android 10+). Apps que não deixam capturar ficam de fora. */
    private void iniciarSom() {
        if (Build.VERSION.SDK_INT < 29
                || checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            avisar("{\"t\":\"semSom\"}");
            return;
        }
        try {
            AudioPlaybackCaptureConfiguration cfg = new AudioPlaybackCaptureConfiguration.Builder(projecao)
                    .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                    .addMatchingUsage(AudioAttributes.USAGE_GAME)
                    .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                    .excludeUid(Process.myUid())
                    .build();
            AudioFormat formato = new AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(48000)
                    .setChannelMask(AudioFormat.CHANNEL_IN_STEREO)
                    .build();
            int minimo = AudioRecord.getMinBufferSize(48000, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT);
            gravador = new AudioRecord.Builder()
                    .setAudioFormat(formato)
                    .setBufferSizeInBytes(Math.max(minimo, 3840 * 8))
                    .setAudioPlaybackCaptureConfig(cfg)
                    .build();
            gravador.startRecording();
        } catch (Exception e) {
            gravador = null;
            avisar("{\"t\":\"semSom\"}");
            return;
        }
        linhaSom = new Thread(() -> {
            byte[] bloco = new byte[3840]; // 20 ms de som estéreo a 48 kHz
            while (rodando && gravador != null) {
                int lidos = gravador.read(bloco, 0, bloco.length);
                if (lidos <= 0) continue;
                Ouvinte o = ouvinte;
                if (o == null) continue;
                byte[] pacote = new byte[lidos + 1];
                pacote[0] = 2;
                System.arraycopy(bloco, 0, pacote, 1, lidos);
                o.som(pacote);
            }
        }, "salinha-som");
        linhaSom.start();
    }

    private Notification criarNotificacao() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel("tela", "Compartilhar tela", NotificationManager.IMPORTANCE_LOW));
        }
        Intent parar = new Intent(this, TelaService.class).setAction(ACAO_PARAR);
        PendingIntent pi = PendingIntent.getService(this, 1, parar, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Intent abrir = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pa = PendingIntent.getActivity(this, 2, abrir, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, "tela") : new Notification.Builder(this);
        return b.setSmallIcon(android.R.drawable.ic_menu_share)
                .setContentTitle("Salinha")
                .setContentText("Compartilhando a tela com a salinha")
                .setContentIntent(pa)
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(null, "Parar", pi).build())
                .build();
    }

    private void avisar(String json) {
        Ouvinte o = ouvinte;
        if (o != null) o.aviso(json);
    }

    private synchronized void encerrar() {
        if (!rodando && projecao == null) {
            pararServico();
            return;
        }
        rodando = false;
        try {
            if (gravador != null) {
                gravador.stop();
                gravador.release();
            }
        } catch (Exception ignorado) {
        }
        gravador = null;
        try {
            if (tela != null) tela.release();
        } catch (Exception ignorado) {
        }
        tela = null;
        try {
            if (leitor != null) leitor.close();
        } catch (Exception ignorado) {
        }
        leitor = null;
        try {
            if (projecao != null) projecao.stop();
        } catch (Exception ignorado) {
        }
        projecao = null;
        if (linha != null) linha.quitSafely();
        avisar("{\"t\":\"parou\"}");
        pararServico();
    }

    private void pararServico() {
        if (atual == this) atual = null;
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE);
        else stopForeground(true);
        stopSelf();
    }

    @Override
    public void onDestroy() {
        if (rodando) encerrar();
        super.onDestroy();
    }
}
