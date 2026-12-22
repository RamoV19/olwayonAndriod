package de.uhr.alwayson;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;

final class Prefs {
    static final String ENABLED = "enabled";
    static final String CHARGING_ONLY = "charging_only";
    static final String BRIGHTNESS = "brightness"; // 1..100
    static final String FONT = "font";

    static final String[] FONT_NAMES = {"Fett", "Normal", "Kursiv"};
    private static final String[] FONT_FILES = {"Bold", "Regular", "Italic"};

    static Typeface typeface(Context c, int font) {
        return Typeface.createFromAsset(c.getAssets(), "OldStandard-" + FONT_FILES[font] + ".ttf");
    }

    static SharedPreferences get(Context c) {
        return c.getSharedPreferences("clock", Context.MODE_PRIVATE);
    }

    private Prefs() {}
}
