package com.overlaypanel.app;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class OverlayService extends Service {
    private WindowManager wm;
    private WindowManager.LayoutParams lp;
    private LinearLayout root;
    private boolean collapsed=false, attached=false;
    private int opacity=85;
    private final int purple=0xFFDCCEFF;
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override public IBinder onBind(Intent i){return null;}
    @Override public int onStartCommand(Intent i,int flags,int id){
        if(i!=null && "STOP".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}
        if(!Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY;}
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("panel","Плавающая панель",NotificationManager.IMPORTANCE_LOW));
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,OverlayService.class).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent open=PendingIntent.getActivity(this,2,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n=new Notification.Builder(this,"panel").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("Overlay Panel").setContentText("Панель активна").setContentIntent(open).addAction(new Notification.Action.Builder(null,"Закрыть",stop).build()).setOngoing(true).build();
        if(Build.VERSION.SDK_INT>=34)startForeground(10,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);else startForeground(10,n);
        if(attached){if(i!=null && "REFRESH".equals(i.getAction()))render();return START_NOT_STICKY;}
        wm=getSystemService(WindowManager.class);
        opacity=getSharedPreferences("panel",0).getInt("opacity",85);
        lp=new WindowManager.LayoutParams(dp(280),-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.TOP|Gravity.LEFT; lp.x=dp(12);lp.y=dp(100);
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        render();
        try{wm.addView(root,lp);attached=true;}catch(RuntimeException e){stopSelf();}
        return START_NOT_STICKY;
    }
    private GradientDrawable glass(float radius){
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{Color.argb(opacity*255/100,62,48,83),Color.argb(opacity*255/100,26,23,36)});
        d.setCornerRadius(dp(radius));d.setStroke(dp(1),0x80BBA4FF);return d;
    }
    private TextView label(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextColor(purple);t.setTextSize(size);t.setGravity(Gravity.CENTER_VERTICAL);return t;}
    private void render(){
        root.removeAllViews();root.setBackground(glass(collapsed?32:20));
        root.setPadding(dp(collapsed?0:12),dp(collapsed?0:10),dp(collapsed?0:12),dp(collapsed?0:12));
        lp.width=dp(collapsed?56:280);lp.height=collapsed?dp(56):-2;
        if(collapsed){TextView dot=label("◈",26);dot.setGravity(Gravity.CENTER);root.addView(dot,new LinearLayout.LayoutParams(-1,-1));drag(dot,()->toggle());}
        else{
            LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
            TextView title=label("◈  Overlay Panel",18);header.addView(title,new LinearLayout.LayoutParams(0,dp(40),1));drag(title,null);
            TextView min=label("—",23);min.setGravity(Gravity.CENTER);min.setContentDescription("Свернуть");header.addView(min,new LinearLayout.LayoutParams(dp(42),dp(40)));min.setOnClickListener(v->toggle());
            TextView close=label("×",25);close.setGravity(Gravity.CENTER);close.setContentDescription("Закрыть");header.addView(close,new LinearLayout.LayoutParams(dp(38),dp(40)));close.setOnClickListener(v->stopSelf());root.addView(header);
            TextView note=label(getSharedPreferences("panel",0).getString("note","Нет заметки"),15);note.setPadding(0,dp(8),0,dp(8));root.addView(note);
            Button edit=new Button(this);edit.setAllCaps(false);edit.setText("Редактировать заметку");root.addView(edit);edit.setOnClickListener(v->editNote());
            TextView alpha=label("Непрозрачность: "+opacity+"%",13);root.addView(alpha);
            SeekBar seek=new SeekBar(this);seek.setMax(70);seek.setProgress(opacity-30);root.addView(seek);
            seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){} public void onStopTrackingTouch(SeekBar b){getSharedPreferences("panel",0).edit().putInt("opacity",opacity).apply();}public void onProgressChanged(SeekBar b,int p,boolean user){opacity=p+30;alpha.setText("Непрозрачность: "+opacity+"%");root.setBackground(glass(20));}});
        }
        if(attached){clamp();wm.updateViewLayout(root,lp);root.setScaleX(.96f);root.setScaleY(.96f);root.animate().scaleX(1f).scaleY(1f).setDuration(140).start();}
    }
    private void toggle(){collapsed=!collapsed;render();}
    private void clamp(){android.util.DisplayMetrics m=new android.util.DisplayMetrics();wm.getDefaultDisplay().getMetrics(m);lp.x=Math.max(0,Math.min(lp.x,Math.max(0,m.widthPixels-lp.width)));int h=collapsed?dp(56):Math.max(dp(220),root.getHeight());lp.y=Math.max(0,Math.min(lp.y,Math.max(0,m.heightPixels-h)));}
    private void drag(View v,Runnable click){v.setOnTouchListener(new View.OnTouchListener(){int x,y;float rx,ry;boolean moved;public boolean onTouch(View view,android.view.MotionEvent e){switch(e.getActionMasked()){
        case MotionEvent.ACTION_DOWN:x=lp.x;y=lp.y;rx=e.getRawX();ry=e.getRawY();moved=false;return true;
        case MotionEvent.ACTION_MOVE:float dx=e.getRawX()-rx,dy=e.getRawY()-ry;if(Math.abs(dx)>dp(5)||Math.abs(dy)>dp(5))moved=true;if(moved){lp.x=x+(int)dx;lp.y=y+(int)dy;clamp();wm.updateViewLayout(root,lp);}return true;
        case MotionEvent.ACTION_UP:if(!moved&&click!=null){view.performClick();click.run();}return true;
        case MotionEvent.ACTION_CANCEL:return true;default:return false;}}});}
    private void editNote(){Intent i=new Intent(this,NoteActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);}
    @Override public void onDestroy(){if(attached){try{wm.removeView(root);}catch(RuntimeException ignored){}attached=false;}stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();}
}
