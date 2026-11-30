package com.overlaypanel.app;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.widget.*;
public class NoteActivity extends Activity {
 @Override public void onCreate(Bundle b){super.onCreate(b);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(24,24,24,24);EditText e=new EditText(this);e.setHint("Заметка");e.setMaxLines(4);e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(160)});e.setText(getSharedPreferences("panel",0).getString("note",""));l.addView(e,new LinearLayout.LayoutParams(-1,-2));Button save=new Button(this);save.setText("Сохранить");l.addView(save);save.setOnClickListener(v->{getSharedPreferences("panel",0).edit().putString("note",e.getText().toString()).apply();startForegroundService(new Intent(this,OverlayService.class).setAction("REFRESH"));finish();});setContentView(l);}
}
