package com.bajkindima.uroki;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import android.graphics.Color;

public class UrokiWidgetConfigActivity extends Activity {
    private static final int PICK_PHOTO=42;
    private int widgetId=AppWidgetManager.INVALID_APPWIDGET_ID;
    private Spinner theme; private SeekBar opacity,radius; private TextView opacityLabel,radiusLabel,photoLabel;
    @Override protected void onCreate(Bundle b){super.onCreate(b);setResult(RESULT_CANCELED);
        widgetId=getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID);
        android.content.SharedPreferences p=getSharedPreferences("uroki_widget",MODE_PRIVATE);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(28,24,28,24);root.setBackgroundColor(Color.rgb(248,249,252));
        TextView title=new TextView(this);title.setText("Оформление виджета");title.setTextSize(22);title.setTextColor(Color.rgb(25,31,45));title.setPadding(0,0,0,20);root.addView(title);
        addLabel(root,"Тема");theme=new Spinner(this);String[] themes={"Фиолетовая","Тёмная","Светлая","Бирюзовая","Розовая","GTA VI — Vice City"};theme.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,themes));theme.setSelection(p.getInt("widget_theme",0));root.addView(theme);
        opacityLabel=addLabel(root,"Прозрачность: "+p.getInt("widget_opacity",92)+"%");opacity=new SeekBar(this);opacity.setMax(100);opacity.setProgress(p.getInt("widget_opacity",92));root.addView(opacity);opacity.setOnSeekBarChangeListener(listener(opacityLabel,"Прозрачность: ","%"));
        radiusLabel=addLabel(root,"Скругление: "+p.getInt("widget_radius",24)+" dp");radius=new SeekBar(this);radius.setMax(40);radius.setProgress(p.getInt("widget_radius",24));root.addView(radius);radius.setOnSeekBarChangeListener(listener(radiusLabel,"Скругление: "," dp"));
        Button choose=new Button(this);choose.setText("Выбрать фотографию на фон");root.addView(choose);photoLabel=new TextView(this);photoLabel.setText(p.getString("photo_uri","").isEmpty()?"Фоновое изображение не выбрано":"Фоновое изображение выбрано");root.addView(photoLabel);
        choose.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK_PHOTO);});
        Button clear=new Button(this);clear.setText("Убрать фотографию");root.addView(clear);clear.setOnClickListener(v->{p.edit().remove("photo_uri").apply();photoLabel.setText("Фоновое изображение не выбрано");UrokiWidgetProvider.updateAll(this);});
        Button save=new Button(this);save.setText("Сохранить оформление");root.addView(save);save.setOnClickListener(v->{p.edit().putInt("widget_theme",theme.getSelectedItemPosition()).putInt("widget_opacity",opacity.getProgress()).putInt("widget_radius",radius.getProgress()).apply();UrokiWidgetProvider.updateAll(this);Intent result=new Intent();result.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,widgetId);setResult(RESULT_OK,result);finish();});
        ScrollView scroll=new ScrollView(this);scroll.addView(root);setContentView(scroll);
    }
    private TextView addLabel(LinearLayout root,String value){TextView t=new TextView(this);t.setText(value);t.setTextSize(15);t.setTextColor(Color.DKGRAY);t.setPadding(0,18,0,4);root.addView(t);return t;}
    private SeekBar.OnSeekBarChangeListener listener(TextView label,String prefix,String suffix){return new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int v,boolean u){label.setText(prefix+v+suffix);}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}};}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==PICK_PHOTO&&result==RESULT_OK&&data!=null&&data.getData()!=null){Uri uri=data.getData();try{getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}getSharedPreferences("uroki_widget",MODE_PRIVATE).edit().putString("photo_uri",uri.toString()).apply();photoLabel.setText("Фоновое изображение выбрано");UrokiWidgetProvider.updateAll(this);}}
}