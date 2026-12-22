package de.uhr.alwayson;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

public class ClockActivity extends Activity implements SensorEventListener {
    private static ClockActivity current;
    private static boolean visible;
    private static long hiddenAt = -10000;

    private ClockView view;
    private GestureDetector gestures;
    private boolean covered;

    /** War die Uhr gerade eben sichtbar? onStop kann knapp vor SCREEN_OFF kommen. */
    static boolean wasShowing() {
        return visible || SystemClock.elapsedRealtime() - hiddenAt < 1500;
    }

    static void close() {
        if (current != null) current.finish();
        visible = false;
        hiddenAt = -10000;
    }

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (Intent.ACTION_POWER_DISCONNECTED.equals(i.getAction())) {
                if (Prefs.get(c).getBoolean(Prefs.CHARGING_ONLY, false)) close();
            } else {
                view.invalidate();
            }
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        current = this;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_FULLSCREEN);

        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = Prefs.get(this).getInt(Prefs.BRIGHTNESS, 10) / 100f;
        // Niedrigste Bildwiederholrate spart Strom.
        float min = Float.MAX_VALUE;
        for (float r : getWindowManager().getDefaultDisplay().getSupportedRefreshRates()) min = Math.min(min, r);
        if (min < Float.MAX_VALUE) lp.preferredRefreshRate = min;
        try { // API 28: Bereich neben der Kamera mitnutzen (SHORT_EDGES = 1)
            WindowManager.LayoutParams.class.getField("layoutInDisplayCutoutMode").setInt(lp, 1);
        } catch (Exception ignored) { }
        getWindow().setAttributes(lp);

        view = new ClockView(this);
        setContentView(view);
        gestures = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onDoubleTap(MotionEvent e) { close(); return true; }
        });
    }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        if (!covered) gestures.onTouchEvent(e);
        return true;
    }

    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) view.setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    @Override protected void onStart() {
        super.onStart();
        visible = true;
        IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        f.addAction(Intent.ACTION_POWER_DISCONNECTED);
        registerReceiver(receiver, f);
        SensorManager sm = (SensorManager) getSystemService(SENSOR_SERVICE);
        Sensor p = sm.getDefaultSensor(Sensor.TYPE_PROXIMITY);
        if (p != null) sm.registerListener(this, p, SensorManager.SENSOR_DELAY_NORMAL);
        view.invalidate();
    }

    @Override protected void onStop() {
        super.onStop();
        if (visible) hiddenAt = SystemClock.elapsedRealtime();
        visible = false;
        unregisterReceiver(receiver);
        ((SensorManager) getSystemService(SENSOR_SERVICE)).unregisterListener(this);
        covered = false;
        view.setBlank(false);
    }

    @Override protected void onDestroy() {
        if (current == this) current = null;
        super.onDestroy();
    }

    /** In der Tasche oder auf dem Display liegend: alles schwarz, Berührungen aus. */
    @Override public void onSensorChanged(SensorEvent e) {
        covered = e.values[0] < Math.min(5f, e.sensor.getMaximumRange());
        view.setBlank(covered);
    }

    @Override public void onAccuracyChanged(Sensor s, int a) { }
}
