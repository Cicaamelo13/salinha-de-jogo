package io.github.salinha.app;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

/* Fica ligado enquanto a pessoa está numa sala, igual a uma ligação:
   o Android não congela o app em segundo plano, então a voz e a conexão continuam.
   A notificação tem o botão "Sair da sala". */
public class SalaService extends Service {

    public static final String ACAO_SAIR = "sair";
    public static final String EXTRA_NOME = "nome";

    public interface Ouvinte {
        void sair();
    }

    public static volatile Ouvinte ouvinte;

    public static void ligar(Context c, String nome) {
        Intent i = new Intent(c, SalaService.class).putExtra(EXTRA_NOME, nome == null ? "" : nome);
        try {
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
            else c.startService(i);
        } catch (Exception e) {
            // o Android não deixou (app em segundo plano): segue sem o serviço
        }
    }

    public static void desligar(Context c) {
        try {
            c.stopService(new Intent(c, SalaService.class));
        } catch (Exception e) {
            // já estava desligado
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACAO_SAIR.equals(intent.getAction())) {
            Ouvinte o = ouvinte;
            if (o != null) o.sair();
            stopSelf();
            return START_NOT_STICKY;
        }
        String nome = intent != null ? intent.getStringExtra(EXTRA_NOME) : "";
        Notification aviso = criarNotificacao(nome);
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                boolean temMic = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
                int tipo = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK;
                if (temMic) tipo |= ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
                startForeground(2, aviso, tipo);
            } else {
                startForeground(2, aviso);
            }
        } catch (Exception e) {
            try {
                if (Build.VERSION.SDK_INT >= 29) startForeground(2, aviso, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
                else startForeground(2, aviso);
            } catch (Exception e2) {
                stopSelf();
            }
        }
        return START_NOT_STICKY;
    }

    private Notification criarNotificacao(String nome) {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26)
            nm.createNotificationChannel(new NotificationChannel("sala", "Na salinha", NotificationManager.IMPORTANCE_LOW));
        Intent sair = new Intent(this, SalaService.class).setAction(ACAO_SAIR);
        PendingIntent ps = PendingIntent.getService(this, 3, sair, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Intent abrir = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pa = PendingIntent.getActivity(this, 4, abrir, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, "sala") : new Notification.Builder(this);
        String titulo = nome == null || nome.isEmpty() ? "Você está numa salinha" : "Na salinha “" + nome + "”";
        return b.setContentTitle(titulo)
                .setContentText("A voz continua mesmo com o app fechado.")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setOngoing(true)
                .setContentIntent(pa)
                .addAction(new Notification.Action.Builder(null, "Sair da sala", ps).build())
                .build();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
