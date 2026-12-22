package de.uhr.alwayson;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.PowerManager;
import android.util.Log;

/** Wartet auf "Bildschirm aus" und zeigt dann die Uhr. */
public class ClockService extends Service {
    private static final String CHANNEL = "clock";
    private final Handler handler = new Handler();

    static void start(Context c) {
        Intent i = new Intent(c, ClockService.class);
        try { // API 26, hier gegen API 23 gebaut
            Context.class.getMethod("startForegroundService", Intent.class).invoke(c, i);
        } catch (Exception e) {
            Log.e("AlwaysOnUhr", "Dienststart fehlgeschlagen", e);
        }
    }

    private final Runnable show = new Runnable() {
        @Override public void run() {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm.isInteractive()) return; // Nutzer hat schon wieder eingeschaltet
            startActivity(new Intent(ClockService.this, ClockActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION));
        }
    };

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (Intent.ACTION_USER_PRESENT.equals(i.getAction())) {
                ClockActivity.close();
                return;
            }
            // Bildschirm aus. War die Uhr zu sehen, will der Nutzer sie ausschalten.
            boolean wasClock = ClockActivity.wasShowing();
            ClockActivity.close();
            if (wasClock || !allowed()) return;
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "alwayson:show").acquire(3000);
            handler.removeCallbacks(show);
            handler.postDelayed(show, 500);
        }
    };

    private boolean allowed() {
        int mode = ((AudioManager) getSystemService(AUDIO_SERVICE)).getMode();
        if (mode != AudioManager.MODE_NORMAL) return false; // Telefonat
        if (!Prefs.get(this).getBoolean(Prefs.CHARGING_ONLY, false)) return true;
        Intent b = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        return b != null && b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
    }

    @Override public void onCreate() {
        super.onCreate();
        startForeground(1, notification());
        IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_USER_PRESENT);
        registerReceiver(receiver, f);
    }

    /** Benachrichtigungskanäle gibt es ab API 26, daher per Reflection. */
    private Notification notification() {
        Notification.Builder b = new Notification.Builder(this);
        try {
            Class<?> ch = Class.forName("android.app.NotificationChannel");
            Object channel = ch.getConstructor(String.class, CharSequence.class, int.class)
                    .newInstance(CHANNEL, "Always-On Uhr", 1 /* IMPORTANCE_MIN */);
            NotificationManager.class.getMethod("createNotificationChannel", ch)
                    .invoke(getSystemService(NOTIFICATION_SERVICE), channel);
            Notification.Builder.class.getMethod("setChannelId", String.class).invoke(b, CHANNEL);
        } catch (Exception e) {
            Log.e("AlwaysOnUhr", "Kanal fehlgeschlagen", e);
        }
        return b.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Always-On Uhr ist aktiv")
                .setContentIntent(PendingIntent.getActivity(this, 0,
                        new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE))
                .setOngoing(true).build();
    }

    @Override public int onStartCommand(Intent i, int flags, int id) { return START_STICKY; }

    @Override public void onDestroy() {
        handler.removeCallbacks(show);
        unregisterReceiver(receiver);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
