package com.royal.floatbubble;
import android.content.*;
import android.os.Build;
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i){
        if(Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())){
            Intent f=new Intent(c,FloatingService.class), r=new Intent(c,ReminderService.class);
            if(Build.VERSION.SDK_INT>=26){ c.startForegroundService(f); c.startForegroundService(r); }
            else { c.startService(f); c.startService(r); }
        }
    }
}
