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
    @Override public void onReceive(Context context, Intent intent) {
        if (intent != null && "com.bajkindima.uroki.WIDGET_REFRESH".equals(intent.getAction())) {
            updateAll(context);
            NotificationScheduler.scheduleWidgetUpdates(context);
            return;
        }
        super.onReceive(context, intent);
    }
    @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){
        updateAll(c);
        NotificationScheduler.scheduleWidgetUpdates(c);
    }
    @Override public void onDisabled(Context context) {
        super.onDisabled(context);
        NotificationScheduler.scheduleWidgetUpdates(context);
    }
    @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,android.os.Bundle b){updateOne(c,m,id);}
    public static void updateAll(Context c){AppWidgetManager m=AppWidgetManager.getInstance(c);for(int id:m.getAppWidgetIds(new ComponentName(c,UrokiWidgetProvider.class)))updateOne(c,m,id);}
    private static void updateOne(Context c,AppWidgetManager manager,int id){
        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.uroki_widget);
        android.os.Bundle opts=manager.getAppWidgetOptions(id);boolean compact=opts!=null&&opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,300)<220;
        v.setViewVisibility(R.id.widget_next,compact?android.view.View.GONE:android.view.View.VISIBLE);
        v.setViewVisibility(R.id.widget_stats,compact?android.view.View.GONE:android.view.View.VISIBLE);
        JSONObject schedule=readSchedule(c);Calendar now=Calendar.getInstance();int dow=now.get(Calendar.DAY_OF_WEEK);boolean sunday=dow==Calendar.SUNDAY;int today=sunday?5:dow-Calendar.MONDAY;
        String nowTime=new SimpleDateFormat("HH:mm",Locale.US).format(now.getTime());Lesson chosen=null;ArrayList<Lesson> later=new ArrayList<>();int calendarOffsetChosen=0,num=0;boolean current=false;
        for(int off=sunday?1:0;off<7&&chosen==null;off++){ArrayList<Lesson> list=lessonsFor(schedule,DAYS[(today+off)%6]);Collections.sort(list,Comparator.comparing(a->a.start));if(list.isEmpty())continue;
            if(off==0){for(int i=0;i<list.size();i++){Lesson x=list.get(i);if(!x.start.isEmpty()&&!x.end.isEmpty()&&x.start.compareTo(nowTime)<=0&&x.end.compareTo(nowTime)>0){chosen=x;num=i+1;current=true;later.addAll(list.subList(i+1,list.size()));break;}}
                if(chosen==null)for(int i=0;i<list.size();i++)if(list.get(i).start.compareTo(nowTime)>0){chosen=list.get(i);num=i+1;later.addAll(list.subList(i+1,list.size()));break;}
            }else{chosen=list.get(0);num=1;later.addAll(list.subList(1,list.size()));}if(chosen!=null)calendarOffsetChosen=off+((sunday?-1:today)+off)/6;
        }
        if(chosen==null){v.setTextViewText(R.id.widget_day,"СЛЕДУЮЩИЙ УРОК");v.setTextViewText(R.id.widget_day_badge,"");v.setTextViewText(R.id.widget_subject,"Уроки пока не добавлены");v.setTextViewText(R.id.widget_time,"Добавь расписание в приложении");v.setTextViewText(R.id.widget_next,"Виджет обновится автоматически");v.setViewVisibility(R.id.widget_countdown,android.view.View.GONE);}
        else{
            v.setTextViewText(R.id.widget_day,current?"СЕЙЧАС ИДЁТ УРОК":"СЛЕДУЮЩИЙ УРОК");v.setTextViewText(R.id.widget_day_badge,calendarOffsetChosen==0?"Сегодня":calendarOffsetChosen==1?"Завтра":"Через "+calendarOffsetChosen+" дн.");
            v.setTextViewText(R.id.widget_subject,chosen.subject);v.setTextViewText(R.id.widget_time,chosen.start+" – "+chosen.end+"  ·  "+num+"-й урок");
            StringBuilder n=new StringBuilder();for(int i=0;i<Math.min(3,later.size());i++){if(i>0)n.append(", ");n.append(later.get(i).subject);if(!later.get(i).start.isEmpty())n.append(" ").append(later.get(i).start);}
            v.setTextViewText(R.id.widget_next,n.length()==0?"Открой приложение для всего расписания":"Дальше: "+n);
            try{String clock=current?chosen.end:chosen.start;Calendar target=(Calendar)now.clone();target.add(Calendar.DAY_OF_YEAR,calendarOffsetChosen);target.set(Calendar.HOUR_OF_DAY,Integer.parseInt(clock.substring(0,2)));target.set(Calendar.MINUTE,Integer.parseInt(clock.substring(3,5)));target.set(Calendar.SECOND,0);target.set(Calendar.MILLISECOND,0);long rem=target.getTimeInMillis()-now.getTimeInMillis();if(rem>0){v.setChronometer(R.id.widget_countdown,SystemClock.elapsedRealtime()+rem,current?"До конца: %s":"До начала: %s",true);v.setChronometerCountDown(R.id.widget_countdown,true);v.setViewVisibility(R.id.widget_countdown,android.view.View.VISIBLE);}else v.setViewVisibility(R.id.widget_countdown,android.view.View.GONE);}catch(Exception e){v.setViewVisibility(R.id.widget_countdown,android.view.View.GONE);}
        }
        int count=lessonsFor(schedule,DAYS[today]).size(),week=0;for(String d:DAYS)week+=lessonsFor(schedule,d).size();v.setTextViewText(R.id.widget_stats,themeTag(c)+"Сегодня: "+count+" уроков   ·   За неделю: "+week);
        android.content.SharedPreferences p=c.getSharedPreferences("uroki_widget",Context.MODE_PRIVATE);
        String[] themes={"#7C6CF2","#172033","#F2F4F8","#168B86","#D65D83","#6C315E"};int theme=p.getInt("widget_theme",0);int base=Color.parseColor(themes[Math.max(0,Math.min(themes.length-1,theme))]);int opacity=p.getInt("widget_opacity",92);int radius=p.getInt("widget_radius",24);
        String photo=p.getString("photo_uri",null); Bitmap photoBitmap=null;
        if(photo!=null){try{photoBitmap=decodeWallpaper(c,Uri.parse(photo),720,420);}catch(Exception ignored){}}
        boolean lightTheme=theme==2;int textColor=lightTheme?Color.rgb(34,39,51):Color.WHITE;
        int mutedColor=lightTheme?Color.rgb(65,72,88):(theme==5?Color.rgb(255,211,231):Color.rgb(255,241,238));
        for(int viewId:new int[]{R.id.widget_day,R.id.widget_day_badge,R.id.widget_subject,R.id.widget_time,R.id.widget_countdown,R.id.widget_next,R.id.widget_stats,R.id.widget_settings})v.setInt(viewId,"setTextColor",textColor);
        v.setInt(R.id.widget_time,"setTextColor",mutedColor);v.setInt(R.id.widget_next,"setTextColor",mutedColor);
        Bitmap background=(theme==5&&photoBitmap==null)?makeViceCityBackground(opacity,radius):makeRoundedBackground(base,opacity,radius,photoBitmap);
        v.setImageViewBitmap(R.id.widget_wallpaper,background);
        v.setViewVisibility(R.id.widget_wallpaper,android.view.View.VISIBLE);
        v.setInt(R.id.widget_lesson_card,"setBackgroundColor",Color.TRANSPARENT);
        Intent cfg=new Intent(c,UrokiWidgetConfigActivity.class);cfg.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);cfg.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);int flags=PendingIntent.FLAG_UPDATE_CURRENT|(android.os.Build.VERSION.SDK_INT>=23?PendingIntent.FLAG_IMMUTABLE:0);v.setOnClickPendingIntent(R.id.widget_settings,PendingIntent.getActivity(c,id,cfg,flags));
        manager.updateAppWidget(id,v);
    }
    private static String themeTag(Context c) {
        return c.getSharedPreferences("uroki_widget",Context.MODE_PRIVATE).getInt("widget_theme",0)==5?"VICE CITY EDITION  •  ":"";
    }
    private static Bitmap makeViceCityBackground(int opacity,int radius) {
        int w=720,h=420;Bitmap out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas=new android.graphics.Canvas(out);
        android.graphics.Path clip=new android.graphics.Path();
        clip.addRoundRect(new android.graphics.RectF(0,0,w,h),Math.max(0,radius)*2f,Math.max(0,radius)*2f,android.graphics.Path.Direction.CW);
        canvas.clipPath(clip);
        int layer=canvas.saveLayerAlpha(0,0,w,h,Math.max(0,Math.min(100,opacity))*255/100);
        android.graphics.Paint p=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        p.setShader(new android.graphics.LinearGradient(0,0,w,h, new int[]{Color.rgb(40,25,75),Color.rgb(151,57,111),Color.rgb(246,126,126)},null,android.graphics.Shader.TileMode.CLAMP));
        canvas.drawRect(0,0,w,h,p);p.setShader(null);
        p.setColor(Color.argb(150,255,190,183));canvas.drawCircle(555,125,66,p);
        p.setColor(Color.argb(55,255,245,225));canvas.drawCircle(555,125,83,p);
        p.setColor(Color.argb(130,38,28,69));
        float[] buildings={0,230,75,420,70,190,135,420,128,245,195,420,188,205,252,420,245,260,305,420,300,215,365,420,358,250,425,420,418,205,485,420,478,235,545,420,538,195,605,420,598,250,665,420,658,220,720,420};
        for(int i=0;i<buildings.length;i+=4)canvas.drawRect(buildings[i],buildings[i+1],buildings[i+2],buildings[i+3],p);
        p.setColor(Color.argb(155,255,174,205));
        for(int x=20;x<700;x+=48)for(int y=265;y<385;y+=34)canvas.drawRect(x,y,x+8,y+13,p);
        p.setColor(Color.argb(170,38,24,64));canvas.drawRect(0,382,w,h,p);
        p.setColor(Color.argb(170,255,112,166));canvas.drawRect(0,378,w,382,p);
        p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(5);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
        p.setColor(Color.argb(210,255,166,203));
        android.graphics.Path palm=new android.graphics.Path();palm.moveTo(90,420);palm.quadTo(80,320,112,245);palm.quadTo(126,210,151,195);canvas.drawPath(palm,p);
        for(int i=0;i<6;i++){android.graphics.Path leaf=new android.graphics.Path();leaf.moveTo(151,195);leaf.quadTo(105+i*17,150-i*3,45+i*32,165+i*4);canvas.drawPath(leaf,p);}
        p.setStyle(android.graphics.Paint.Style.FILL);p.setColor(Color.argb(180,35,25,65));canvas.drawRect(0,405,w,h,p);
        canvas.restoreToCount(layer);
        return out;
    }
    private static Bitmap decodeWallpaper(Context context, Uri uri, int reqWidth, int reqHeight) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream input = context.getContentResolver().openInputStream(uri)) {
            if (input == null) return null;
            BitmapFactory.decodeStream(input, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
        int sample = 1;
        while (bounds.outWidth / sample > reqWidth * 2 || bounds.outHeight / sample > reqHeight * 2) {
            sample *= 2;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        options.inPreferredConfig = Bitmap.Config.RGB_565;
        try (InputStream input = context.getContentResolver().openInputStream(uri)) {
            return input == null ? null : BitmapFactory.decodeStream(input, null, options);
        }
    }
    private static Bitmap makeRoundedBackground(int color,int opacity,int radius,Bitmap photo){
        int w=720,h=420;Bitmap out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas=new android.graphics.Canvas(out);
        android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        paint.setAlpha(Math.max(0,Math.min(100,opacity))*255/100);
        android.graphics.RectF rect=new android.graphics.RectF(0,0,w,h);
        if(photo!=null){paint.setAlpha(Math.max(0,Math.min(100,opacity))*255/100);android.graphics.BitmapShader shader=new android.graphics.BitmapShader(photo,android.graphics.Shader.TileMode.CLAMP,android.graphics.Shader.TileMode.CLAMP);android.graphics.Matrix matrix=new android.graphics.Matrix();float scale=Math.max((float)w/photo.getWidth(),(float)h/photo.getHeight());matrix.setScale(scale,scale);matrix.postTranslate((w-photo.getWidth()*scale)/2f,(h-photo.getHeight()*scale)/2f);shader.setLocalMatrix(matrix);paint.setShader(shader);}else{paint.setColor(Color.argb(Math.max(0,Math.min(100,opacity))*255/100,Color.red(color),Color.green(color),Color.blue(color)));}
        canvas.drawRoundRect(rect,Math.max(0,radius)*2f,Math.max(0,radius)*2f,paint);
        return out;
    }
    private static JSONObject readSchedule(Context c){String s=c.getSharedPreferences("uroki_widget",Context.MODE_PRIVATE).getString("schedule","{}");try{JSONObject d=new JSONObject(s);JSONObject x=d.optJSONObject("schedule");return x==null?d:x;}catch(Exception e){return new JSONObject();}}
    private static ArrayList<Lesson> lessonsFor(JSONObject s,String day){ArrayList<Lesson> a=new ArrayList<>();JSONArray ar=s.optJSONArray(day);if(ar!=null)for(int i=0;i<ar.length();i++){JSONObject o=ar.optJSONObject(i);if(o!=null)a.add(new Lesson(o));}return a;}
}