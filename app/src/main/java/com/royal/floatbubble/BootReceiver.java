package com.royal.floatbubble;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            Intent camera = new Intent(context, ScreenCaptureService.class);
            Intent floating = new Intent(context, FloatingService.class);
            Intent reminder = new Intent(context, ReminderService.class);

            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(camera);
                context.startForegroundService(floating);
                context.startForegroundService(reminder);
            } else {
                context.startService(camera);
                context.startService(floating);
                context.startService(reminder);
            }
        }
    }
}
