package com.cctv.cameraview;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Starts the camera view after the Chromecast boots (needs "display over other apps" on Android 10+). */
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        try {
            if (!Prefs.autoStart(context) || !Prefs.isConfigured(context)) return;
            Intent i = new Intent(context, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(i);
        } catch (Exception ignored) { }
    }
}
