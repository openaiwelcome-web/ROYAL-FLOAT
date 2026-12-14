package com.royal.floatbubble;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            // مجوز MediaProjection بعد از بوت باطل است
            context.getSharedPreferences("mrcp_prefs", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("capture_granted", false)
                .putBoolean("service_running", false)
                .apply();

            Intent svc = new Intent(context, ScreenCaptureService.class);
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(svc);
            } else {
                context.startService(svc);
            }
        }
    }
}
