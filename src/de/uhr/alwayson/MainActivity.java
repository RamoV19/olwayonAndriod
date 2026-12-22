package de.uhr.alwayson;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

public class MainActivity extends Activity {
    private Button overlay, battery;
    private Switch enabled;

    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        int pad = dp(24);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad);

        overlay = button(box, new View.OnClickListener() {
            @Override public void onClick(View v) { open(Settings.ACTION_MANAGE_OVERLAY_PERMISSION); }
        });
        battery = button(box, new View.OnClickListener() {
            @Override public void onClick(View v) { open(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS); }
        });

        enabled = toggle(box, "Uhr bei ausgeschaltetem Bildschirm", Prefs.ENABLED);
        enabled.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean on) {
                Prefs.get(MainActivity.this).edit().putBoolean(Prefs.ENABLED, on).apply();
                sync();
            }
        });
        toggle(box, "Nur beim Laden anzeigen", Prefs.CHARGING_ONLY)
                .setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean on) {
                Prefs.get(MainActivity.this).edit().putBoolean(Prefs.CHARGING_ONLY, on).apply();
            }
        });

        text(box, "Schrift");
        RadioGroup fonts = new RadioGroup(this);
        fonts.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < Prefs.FONT_NAMES.length; i++) {
            RadioButton r = new RadioButton(this);
            r.setId(i + 1);
            r.setText(Prefs.FONT_NAMES[i]);
            r.setTextSize(20);
            r.setTypeface(Prefs.typeface(this, i));
            fonts.addView(r, new RadioGroup.LayoutParams(0, dp(48), 1f));
        }
        fonts.check(Prefs.get(this).getInt(Prefs.FONT, 0) + 1);
        fonts.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(RadioGroup g, int id) {
                if (id > 0) Prefs.get(MainActivity.this).edit().putInt(Prefs.FONT, id - 1).apply();
            }
        });
        box.addView(fonts);

        text(box, "Helligkeit der Uhr");
        SeekBar bar = new SeekBar(this);
        bar.setMax(99);
        bar.setProgress(Prefs.get(this).getInt(Prefs.BRIGHTNESS, 10) - 1);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int p, boolean user) {
                Prefs.get(MainActivity.this).edit().putInt(Prefs.BRIGHTNESS, p + 1).apply();
            }
            @Override public void onStartTrackingTouch(SeekBar b) { }
            @Override public void onStopTrackingTouch(SeekBar b) { }
        });
        box.addView(bar, new LinearLayout.LayoutParams(-1, dp(48)));

        button(box, new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, ClockActivity.class));
            }
        }).setText("Uhr jetzt anzeigen");

        text(box, "Doppeltippen schließt die Uhr. Die Ein/Aus-Taste schaltet sie ganz aus.");

        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        setContentView(scroll);
    }

    @Override protected void onResume() {
        super.onResume();
        boolean o = Settings.canDrawOverlays(this);
        overlay.setText(o ? "✓ Darf über anderen Apps erscheinen" : "1. „Über anderen Apps einblenden“ erlauben");
        overlay.setEnabled(!o);
        boolean b = ((PowerManager) getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName());
        battery.setText(b ? "✓ Akku nicht eingeschränkt" : "2. Akku-Optimierung ausschalten");
        battery.setEnabled(!b);
        enabled.setEnabled(o); // ohne diese Erlaubnis blockiert Android den Start der Uhr
        sync();
    }

    private void sync() {
        if (Prefs.get(this).getBoolean(Prefs.ENABLED, false) && Settings.canDrawOverlays(this))
            ClockService.start(this);
        else stopService(new Intent(this, ClockService.class));
    }

    private void open(String action) {
        startActivity(new Intent(action, Uri.parse("package:" + getPackageName())));
    }

    private Button button(LinearLayout box, View.OnClickListener l) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setOnClickListener(l);
        box.addView(b, new LinearLayout.LayoutParams(-1, -2));
        return b;
    }

    private Switch toggle(LinearLayout box, String label, String key) {
        Switch w = new Switch(this);
        w.setText(label);
        w.setTextSize(17);
        w.setChecked(Prefs.get(this).getBoolean(key, false));
        box.addView(w, new LinearLayout.LayoutParams(-1, dp(60)));
        return w;
    }

    private void text(LinearLayout box, String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(15);
        t.setPadding(0, dp(16), 0, dp(4));
        box.addView(t);
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
