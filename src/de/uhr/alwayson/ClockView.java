package de.uhr.alwayson;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Zeichnet HH:MM bildfüllend und darunter Day.dd.MM.yyyy. */
public class ClockView extends View {
    private final Paint time = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint date = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect box = new Rect();
    private boolean blank;

    public ClockView(Context c) {
        super(c);
        setBackgroundColor(Color.BLACK);
        time.setColor(Color.WHITE);
        Typeface font = Prefs.typeface(c, Prefs.get(c).getInt(Prefs.FONT, 0));
        time.setTypeface(font);
        time.setFontFeatureSettings("tnum");
        time.setTextAlign(Paint.Align.CENTER);
        date.setColor(0xFFBDBDBD);
        date.setTypeface(font);
        date.setTextAlign(Paint.Align.CENTER);
    }

    void setBlank(boolean b) {
        if (blank != b) { blank = b; invalidate(); }
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (blank || w == 0 || h == 0) return;

        Date now = new Date();
        String t = new SimpleDateFormat("HH:mm", Locale.GERMANY).format(now);
        String d = new SimpleDateFormat("EEEE.dd.MM.yyyy", Locale.getDefault()).format(now);

        // Feste Referenz "00:00", damit die Größe nicht jede Minute springt.
        time.setTextSize(100f);
        time.getTextBounds("00:00", 0, 5, box);
        float size = 100f * Math.min(w * 0.86f / time.measureText("00:00"), h * 0.60f / box.height());
        time.setTextSize(size);
        time.getTextBounds("00:00", 0, 5, box);
        float timeH = box.height();

        date.setTextSize(100f);
        date.setTextSize(Math.min(h * 0.14f, 100f * w * 0.80f / date.measureText(d)));
        date.getTextBounds("0", 0, 1, box);
        float dateH = box.height();

        float gap = h * 0.11f;
        float top = (h - timeH - gap - dateH) / 2f;

        // Einbrennschutz: Position wandert jede Minute ein kleines Stück.
        long m = now.getTime() / 60000L;
        float dx = (tri(m, 17) - 0.5f) * w * 0.04f;
        float dy = (tri(m, 23) - 0.5f) * h * 0.08f;

        canvas.drawText(t, w / 2f + dx, top + timeH + dy, time);
        canvas.drawText(d, w / 2f + dx, top + timeH + gap + dateH + dy, date);
    }

    /** Dreieckswelle 0..1. */
    private static float tri(long m, int half) {
        int p = (int) (m % (2 * half));
        return (p <= half ? p : 2 * half - p) / (float) half;
    }
}
