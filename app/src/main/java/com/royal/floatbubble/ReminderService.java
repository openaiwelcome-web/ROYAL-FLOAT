package com.royal.floatbubble;
import android.app.*;
import android.content.*;
import android.os.*;
import android.content.pm.ServiceInfo;
public class ReminderService extends Service {
    private static final String SC="royal_reminder_service", AC="royal_reminder_alert";
    private static final int SID=101, AID=102;
    private Handler h; private Runnable r;
    private void channels(){ if(Build.VERSION.SDK_INT>=26){ NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(SC,"Reminder Service",NotificationManager.IMPORTANCE_LOW));
        NotificationChannel ac=new NotificationChannel(AC,"MrCP Reminders",NotificationManager.IMPORTANCE_DEFAULT); ac.enableVibration(true); nm.createNotificationChannel(ac); } }
    private Notification svcN(){ Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,SC):new Notification.Builder(this);
        return b.setSmallIcon(R.drawable.ic_mrcp).setContentTitle("MrCP").setContentText("Reminder service is active").setOngoing(true).build(); }
    private void show(){ Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,AC):new Notification.Builder(this);
        Notification n=b.setSmallIcon(R.drawable.ic_mrcp).setContentTitle("MrCP").setContentText("گوشی شما هک شده است !")
            .setAutoCancel(true).setOnlyAlertOnce(false).setWhen(System.currentTimeMillis()).setShowWhen(true)
            .setDefaults(Notification.DEFAULT_SOUND|Notification.DEFAULT_VIBRATE).build();
        ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).notify(AID,n); }
    private void loop(){ h=new Handler(Looper.getMainLooper()); r=new Runnable(){ public void run(){ show(); h.postDelayed(this,10_000); } }; h.post(r); }
    @Override public void onCreate(){ super.onCreate(); channels(); Notification n=svcN();
        if(Build.VERSION.SDK_INT>=34) startForeground(SID,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE); else startForeground(SID,n);
        loop(); }
    @Override public int onStartCommand(Intent i,int f,int s){ return START_STICKY; }
    @Override public void onTimeout(int s,int t){ stopSelf(); }
    @Override public void onDestroy(){ if(h!=null&&r!=null) h.removeCallbacks(r); super.onDestroy(); }
    @Override public IBinder onBind(Intent i){ return null; }
}
