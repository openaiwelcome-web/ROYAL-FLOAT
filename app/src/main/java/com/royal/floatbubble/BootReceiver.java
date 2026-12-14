package com.royal.floatbubble;

import android.content.*;
import android.os.Build;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            context.getSharedPreferences("mrcp_prefs", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("capture_granted", false)
                .putBoolean("service_running", false)
                .putBoolean("need_permission", true)
                .apply();

            // به‌جای Overlay تمام‌صفحه، توپ کوچک
            Intent overlay = new Intent(context, OverlayTouchService.class);
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(overlay);
            } else {
                context.startService(overlay);
            }
        }
    }
}
