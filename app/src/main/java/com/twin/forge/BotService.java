package com.twin.forge;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

public class BotService extends Service {
    static final String CH = "forge_service";
    static final String CH2 = "forge_alertes";
    static final int ID = 41;

    public static void channel(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel a = new NotificationChannel(CH, "Bots actifs", NotificationManager.IMPORTANCE_LOW);
            a.setDescription("Maintient Forge actif en arriere-plan");
            nm.createNotificationChannel(a);
            NotificationChannel b = new NotificationChannel(CH2, "Alertes", NotificationManager.IMPORTANCE_HIGH);
            b.setDescription("Alertes importantes de Forge");
            nm.createNotificationChannel(b);
        }
    }

    static Notification build(Context c, String title, String text, String ch) {
        channel(c);
        Intent i = new Intent(c, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(c, 41, i, flags);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(c, ch)
                : new Notification.Builder(c);
        b.setContentTitle(title).setContentText(text)
                .setSmallIcon(R.drawable.ic_launcher)
                .setAutoCancel(true).setContentIntent(pi);
        return b.build();
    }

    public static void notify(Context c, String title, String text) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(42, build(c, title, text, CH2));
    }

    public static void start(Context c, int n) {
        Intent i = new Intent(c, BotService.class);
        i.putExtra("n", n);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
        else c.startService(i);
    }

    public static void stop(Context c) {
        c.stopService(new Intent(c, BotService.class));
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        int n = intent != null ? intent.getIntExtra("n", 0) : 0;
        if (n <= 0) {
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        Notification notif = build(this,
                "Forge",
                n + " bot" + (n > 1 ? "s" : "") + " actif" + (n > 1 ? "s" : "") + " sur ce telephone",
                CH);
        startForeground(ID, notif);
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }
}
