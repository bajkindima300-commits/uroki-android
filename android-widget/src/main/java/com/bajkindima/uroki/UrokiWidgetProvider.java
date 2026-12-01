package com.bajkindima.uroki;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.SystemClock;
import android.widget.RemoteViews;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;

public class UrokiWidgetProvider extends AppWidgetProvider {
    private static final String[] DAYS={"Понедельник","Вторник","Среда","Четверг","Пятница","Суббота"};
    static class Lesson {
        String subject,start,end,color;
        Lesson(JSONObject item){subject=item.optString("subject","Урок");start=item.optString("start","");end=item.optString("end","");color=item.optString("color","#7c6cf2");}
    }
    @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){updateAll(c);}
    @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,android.os.Bundle b){updateOne(c,m,id);}
    public static void updateAll(Context c){AppWidgetManager m=AppWidgetManager.getInstance(c);for(int id:m.getAppWidgetIds(new ComponentName(c,UrokiWidgetProvider.class)))updateOne(c,m,id);}
    private static void updateOne(Context c,AppWidgetManager manager,int id){
        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.uroki_widget);
        android.os.Bundle opts=manager.getAppWidgetOptions(id);boolean compact=opts!=null&&opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,300)<220;
        v.setViewVisibility(R.id.widget_next,compact?android.view.View.GONE:android.view.View.VISIBLE);
        v.setViewVisibility(R.id.widget_stats,compact?android.view.View.GONE:android.view.View.VISIBLE);
        JSONObject schedule=readSchedule(c);Calendar now=Calendar.getInstance();int dow=now.get(Calendar.DAY_OF_WEEK);boolean sunday=dow==Calendar.SUNDAY;int today=sunday?5:dow-Calendar.MONDAY;
        String nowTime=new SimpleDateFormat("HH:mm",Locale.US).format(now.getTime());Lesson chosen=null;ArrayList<Lesson> later=new ArrayList<>();int offsetChosen=0,num=0;boolean current=false;
        for(int off=sunday?1:0;off<7&&chosen==null;off++){ArrayList<Lesson> list=lessonsFor(schedule,DAYS[(today+off)%6]);Collections.sort(list,Comparator.comparing(a->a.start));if(list.isEmpty())continue;
            if(off==0){for(int i=0;i<list.size();i++){Lesson x=list.get(i);if(!x.start.isEmpty()&&!x.end.isEmpty()&&x.start.compareTo(nowTime)<=0&&x.end.compareTo(nowTime)>0){chosen=x;num=i+1;current=true;later.addAll(list.subList(i+1,list.size()));break;}}
                if(chosen==null)for(int i=0;i<list.size();i++)if(list.get(i).start.compareTo(nowTime)>0){chosen=list.get(i);num=i+1;later.addAll(list.subList(i+1,list.size()));break;}
            }else{chosen=list.get(0);num=1;later.addAll(list.subList(1,list.size()));}if(chosen!=null)offsetChosen=off;
        }
        if(chosen==null){v.setTextViewText(R.id.widget_day,"СЛЕДУЮЩИЙ УРОК");v.setTextViewText(R.id.widget_day_badge,"");v.setTextViewText(R.id.widget_subject,"Уроки пока не добавлены");v.setTextViewText(R.id.widget_time,"Добавь расписание в приложении");v.setTextViewText(R.id.widget_next,"Виджет обновится автоматически");v.setViewVisibility(R.id.widget_countdown,android.view.View.GONE);}
        else{
            v.setTextViewText(R.id.widget_day,current?"СЕЙЧАС ИДЁТ УРОК":"СЛЕДУЮЩИЙ УРОК");v.setTextViewText(R.id.widget_day_badge,offsetChosen==0?"Сегодня":offsetChosen==1?"Завтра":"Через "+offsetChosen+" дн.");
            v.setTextViewText(R.id.widget_subject,chosen.subject);v.setTextViewText(R.id.widget_time",chosen.start+" – "+chosen.end+"  ·  "+num+"-й урок");
            StringBuilder n=new StringBuilder();for(int i=0;i<Math.min(3,later.size());i++){if(i>0)n.append(", ");n.append(later.get(i).subject);if(!later.get(i).start.isEmpty())n.append(" ").append(later.get(i).start);}
            v.setTextViewText(R.id.widget_next,n.length()==0?"Открой приложение для всего расписания":"Дальше: "+n);
            try{String clock=current?chosen.end:chosen.start;Calendar target=(Calendar)now.clone();target.set(Calendar.HOUR_OF_DAY,Integer.parseInt(clock.substring(0,2)));target.set(Calendar.MINUTE,Integer.parseInt(clock.substring(3,5)));target.set(Calendar.SECOND,0);target.set(Calendar.MILLISECOND,0);long rem=target.getTimeInMillis()-now.getTimeInMillis();if(rem>0){v.setChronometer(R.id.widget_countdown,SystemClock.elapsedRealtime()+rem,current?"До конца: %s":"До начала: %s",true);v.setChronometerCountDown(R.id.widget_countdown,true);v.setViewVisibility(R.id.widget_countdown,android.view.View.VISIBLE);}else v.setViewVisibility(R.id.widget_countdown,android.view.View.GONE);}catch(Exception e){v.setViewVisibility(R.id.widget_countdown,android.view.View.GONE);}
        }
        int count=lessonsFor(schedule,DAYS[today]).size(),week=0;for(String d:DAYS)week+=lessonsFor(schedule,d).size();v.setTextViewText(R.id.widget_stats,"Сегодня: "+count+" уроков   ·   За неделю: "+week);
        android.content.SharedPreferences p=c.getSharedPreferences("uroki_widget",Context.MODE_PRIVATE);
        String[] themes={"#7C6CF2","#172033","#F2F4F8","#168B86","#D65D83"};int theme=p.getInt("widget_theme",0);int base=Color.parseColor(themes[Math.max(0,Math.min(themes.length-1,theme))]);int opacity=p.getInt("widget_opacity",92);int radius=p.getInt("widget_radius",24);
        GradientDrawable bg=new GradientDrawable();bg.setColor(Color.argb(Math.max(0,Math.min(100,opacity))*255/100,Color.red(base),Color.green(base),Color.blue(base)));bg.setCornerRadius(radius*c.getResources().getDisplayMetrics().density);v.setInt(R.id.widget_lesson_card,"setBackgroundColor",Color.TRANSPARENT);v.setInt(R.id.widget_lesson_card,"setBackgroundResource",0);v.setViewVisibility(R.id.widget_wallpaper,android.view.View.GONE);v.setInt(R.id.widget_content,"setBackgroundColor",Color.TRANSPARENT);
        v.setInt(R.id.widget_lesson_card,"setBackgroundColor",Color.TRANSPARENT);
        v.setInt(R.id.widget_lesson_card,"setBackgroundTintList",Color.TRANSPARENT);
        v.setInt(R.id.widget_content,"setBackgroundColor",Color.TRANSPARENT);
        v.setInt(R.id.widget_lesson_card,"setBackground",0);
        v.setInt(R.id.widget_lesson_card,"setBackgroundColor",Color.TRANSPARENT);
        v.setInt(R.id.widget_lesson_card,"setClipToOutline",1);
        v.setInt(R.id.widget_lesson_card,"setBackgroundColor",Color.TRANSPARENT);
        // Background drawable is applied as a resource-compatible rounded shape via a generated bitmap-free color layer.
        v.setInt(R.id.widget_lesson_card,"setBackgroundColor",Color.argb(Math.max(0,Math.min(100,opacity))*255/100,Color.red(base),Color.green(base),Color.blue(base)));
        String photo=p.getString("photo_uri",null);if(photo!=null){try(InputStream in=c.getContentResolver().openInputStream(Uri.parse(photo))){Bitmap b=BitmapFactory.decodeStream(in);if(b!=null){v.setImageViewBitmap(R.id.widget_wallpaper,b);v.setViewVisibility(R.id.widget_wallpaper,android.view.View.VISIBLE);}}catch(Exception ignored){}}
        Intent cfg=new Intent(c,UrokiWidgetConfigActivity.class);cfg.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);cfg.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);int flags=PendingIntent.FLAG_UPDATE_CURRENT|(android.os.Build.VERSION.SDK_INT>=23?PendingIntent.FLAG_IMMUTABLE:0);v.setOnClickPendingIntent(R.id.widget_settings,PendingIntent.getActivity(c,id,cfg,flags));
        manager.updateAppWidget(id,v);
    }
    private static JSONObject readSchedule(Context c){String s=c.getSharedPreferences("uroki_widget",Context.MODE_PRIVATE).getString("schedule","{}");try{JSONObject d=new JSONObject(s);JSONObject x=d.optJSONObject("schedule");return x==null?d:x;}catch(Exception e){return new JSONObject();}}
    private static ArrayList<Lesson> lessonsFor(JSONObject s,String day){ArrayList<Lesson> a=new ArrayList<>();JSONArray ar=s.optJSONArray(day);if(ar!=null)for(int i=0;i<ar.length();i++){JSONObject o=ar.optJSONObject(i);if(o!=null)a.add(new Lesson(o));}return a;}
}