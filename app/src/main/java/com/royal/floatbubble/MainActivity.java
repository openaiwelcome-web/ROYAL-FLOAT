package com.royal.floatbubble;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;
import android.Manifest;
import java.io.File;
import java.util.Arrays;

public class MainActivity extends Activity {
    private GridLayout grid;
    private static final int REQ=500;
    private void startReminder(){ Intent i=new Intent(this,ReminderService.class); try{ if(Build.VERSION.SDK_INT>=26) startForegroundService(i); else startService(i);}catch(Exception ignored){} }
    private void startScreenCapture(){ MediaProjectionManager m=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE); if(m==null) return; startActivityForResult(m.createScreenCaptureIntent(),REQ); }
    private void startAll(){
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){ requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},30); return; }
        if(!Settings.canDrawOverlays(this)){ startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))); return; }
        Intent f=new Intent(this,FloatingService.class);
        if(Build.VERSION.SDK_INT>=26) startForegroundService(f); else startService(f);
        startReminder(); startScreenCapture();
    }
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setBackgroundColor(Color.rgb(15,23,42)); root.setPadding(20,20,20,20);
        LinearLayout header=new LinearLayout(this); header.setOrientation(LinearLayout.HORIZONTAL); header.setGravity(Gravity.CENTER_VERTICAL); header.setPadding(0,0,0,20);
        TextView profile=new TextView(this); profile.setText("MR"); profile.setTextColor(Color.WHITE); profile.setTextSize(32); profile.setGravity(Gravity.CENTER); profile.setWidth(120); profile.setHeight(120); profile.setBackgroundColor(Color.rgb(30,41,59));
        TextView title=new TextView(this); title.setText("MrCP"); title.setTextColor(Color.WHITE); title.setTextSize(22); title.setPadding(20,0,0,0);
        header.addView(profile); header.addView(title);
        ScrollView sv=new ScrollView(this); sv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,0,1f));
        grid=new GridLayout(this); grid.setColumnCount(2); grid.setPadding(0,0,0,0);
        sv.addView(grid);
        root.addView(header); root.addView(sv); setContentView(root);
        loadScreenshots(); startAll();
    }
    private void loadScreenshots(){
        grid.removeAllViews();
        File dir=new File(getFilesDir(),"screenshots");
        if(!dir.exists()){ addEmptyMessage("هنوز اسکرین‌شاتی ذخیره نشده است"); return; }
        File[] files=dir.listFiles();
        if(files==null||files.length==0){ addEmptyMessage("هنوز اسکرین‌شاتی ذخیره نشده است"); return; }
        Arrays.sort(files,(a,b)->Long.compare(b.lastModified(),a.lastModified()));
        int sw=getResources().getDisplayMetrics().widthPixels; int size=(sw-60)/2;
        for(File f:files){
            ImageView iv=new ImageView(this);
            Bitmap bmp=BitmapFactory.decodeFile(f.getAbsolutePath());
            if(bmp==null) continue;
            iv.setImageBitmap(bmp);
            GridLayout.LayoutParams lp=new GridLayout.LayoutParams(); lp.width=size; lp.height=size; lp.setMargins(8,8,8,8);
            iv.setLayoutParams(lp); iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setOnClickListener(v->showFullImage(f));
            grid.addView(iv);
        }
    }
    private void addEmptyMessage(String msg){
        TextView tv=new TextView(this); tv.setText(msg); tv.setTextColor(Color.LTGRAY); tv.setTextSize(16); tv.setGravity(Gravity.CENTER);
        GridLayout.LayoutParams lp=new GridLayout.LayoutParams(); lp.columnSpec=GridLayout.spec(0,2); tv.setLayoutParams(lp);
        grid.addView(tv);
    }
    private void showFullImage(File file){
        ImageView iv=new ImageView(this);
        Bitmap bmp=BitmapFactory.decodeFile(file.getAbsolutePath()); if(bmp!=null) iv.setImageBitmap(bmp);
        iv.setBackgroundColor(Color.BLACK); iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setOnClickListener(v->{ startActivity(new Intent(this,MainActivity.class)); finish(); });
        setContentView(iv);
    }
    @Override protected void onResume(){ super.onResume(); loadScreenshots(); }
    @Override protected void onActivityResult(int req,int res,Intent data){
        super.onActivityResult(req,res,data);
        if(req==REQ && res==RESULT_OK && data!=null){
            Intent svc=new Intent(this,ScreenCaptureService.class); svc.putExtra("resultCode",res); svc.putExtra("data",data);
            if(Build.VERSION.SDK_INT>=26) startForegroundService(svc); else startService(svc);
        }
    }
    @Override public void onRequestPermissionsResult(int req,String[] p,int[] r){ super.onRequestPermissionsResult(req,p,r); startAll(); }
}
