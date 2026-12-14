package com.royal.floatbubble;
import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.FrameLayout;
public class FloatingService extends Service {
    private static final String CH="royal_float_service"; private static final int NID=103;
    private static final long T=15_000L;
    private WindowManager wm; private FrameLayout overlay; private boolean black=false, added=false;
    private Handler h; private Runnable rr;
    private void ch(){ if(Build.VERSION.SDK_INT>=26){ NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CH,"MrCP Overlay",NotificationManager.IMPORTANCE_LOW)); } }
    private Notification n(){ Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,CH):new Notification.Builder(this);
        return b.setSmallIcon(R.drawable.ic_mrcp).setContentTitle("MrCP").setContentText("Overlay active").setOngoing(true).build(); }
    private WindowManager.LayoutParams lp(){
        int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;
        int flags=WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH;
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT,type,flags,PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.TOP|Gravity.START; return p; }
    private void add(){
        if(added||wm==null) return;
        try{
            if(overlay==null){
                overlay=new FrameLayout(this); overlay.setBackgroundColor(Color.TRANSPARENT);
                overlay.setClickable(true); overlay.setFocusable(false);
                overlay.setOnTouchListener((v,e)->{
                    if(e.getAction()==MotionEvent.ACTION_DOWN && !black){ black=true; overlay.setBackgroundColor(Color.BLACK); }
                    return true;
                });
            }
            wm.addView(overlay,lp()); added=true;
        }catch(Exception ignored){}
    }
    private void rem(){ if(!added||wm==null||overlay==null) return; try{ wm.removeView(overlay); }catch(Exception ignored){} added=false; }
    private void reset(){ black=false; if(overlay!=null) overlay.setBackgroundColor(Color.TRANSPARENT); }
    @Override public void onCreate(){ super.onCreate(); ch(); Notification notif=n();
        if(Build.VERSION.SDK_INT>=34) startForeground(NID,notif,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else if(Build.VERSION.SDK_INT>=26) startForeground(NID,notif);
        wm=(WindowManager)getSystemService(Context.WINDOW_SERVICE); add();
        h=new Handler(Looper.getMainLooper()); rr=new Runnable(){ public void run(){ rem(); reset(); add(); h.postDelayed(this,T); } };
        h.postDelayed(rr,T); }
    @Override public int onStartCommand(Intent i,int f,int s){ return START_STICKY; }
    @Override public void onTimeout(int s,int t){ stopSelf(); }
    @Override public void onDestroy(){ if(h!=null&&rr!=null) h.removeCallbacks(rr); rem(); super.onDestroy(); }
    @Override public IBinder onBind(Intent i){ return null; }
}
