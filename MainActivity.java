package com.overlaypanel.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.widget.*;
import android.graphics.Color;
import android.view.View;

public class MainActivity extends Activity {
    private TextView status;
    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout layout = new LinearLayout(this); layout.setOrientation(1); layout.setPadding(dp(24),dp(32),dp(24),dp(24));
        TextView title = new TextView(this); title.setText("Overlay Panel"); title.setTextSize(28); title.setTextColor(0xFFDCCEFF); layout.addView(title);
        TextView info = new TextView(this); info.setText("Плавающая панель с ручной заметкой. Не читает содержимое других приложений и не использует интернет."); info.setTextSize(16); info.setTextColor(Color.WHITE); info.setPadding(0,dp(18),0,dp(18)); layout.addView(info);
        status = new TextView(this); layout.addView(status);
        button(layout,"Разрешить показ поверх приложений",v -> startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:"+getPackageName()))));
        button(layout,"Запустить панель",v -> {
            if (!Settings.canDrawOverlays(this)) { Toast.makeText(this,"Сначала предоставьте разрешение",Toast.LENGTH_SHORT).show(); return; }
            startForegroundService(new Intent(this,OverlayService.class));
        });
        button(layout,"Закрыть панель",v -> stopService(new Intent(this,OverlayService.class)));
        setContentView(layout);
    }
    private void button(LinearLayout l,String s,View.OnClickListener c) { Button b=new Button(this); b.setText(s); b.setAllCaps(false); b.setOnClickListener(c); l.addView(b,new LinearLayout.LayoutParams(-1,-2)); }
    @Override protected void onResume() { super.onResume(); if(status!=null) status.setText(Settings.canDrawOverlays(this)?"Разрешение: есть":"Разрешение: не предоставлено"); }
}
