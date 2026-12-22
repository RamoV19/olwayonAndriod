package de.uhr.alwayson;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (Prefs.get(c).getBoolean(Prefs.ENABLED, false)) ClockService.start(c);
    }
}
