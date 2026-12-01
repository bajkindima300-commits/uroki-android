package com.bajkindima.uroki;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.util.Base64;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;

public class UrokiWidgetProvider extends AppWidgetProvider {
    private static final String[] DAYS = {
        "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота"
    };

    static class Lesson {
        String subject, start, end, room;
        Lesson(JSONObject item) {
            subject = item.optString("subject", "Урок");
            start = item.optString("start", "");
            end = item.optString("end", "");
            room = item.optString("room", "");
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) updateOne(context, manager, id);
    }

    public static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, UrokiWidgetProvider.class));
        for (int id : ids) updateOne(context, manager, id);
    }

    private static void updateOne(Context context, AppWidgetManager manager, int id) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.uroki_widget);
        JSONObject root = readSchedule(context);
        Calendar now = Calendar.getInstance();
        int dow = now.get(Calendar.DAY_OF_WEEK);
        boolean sunday = dow == Calendar.SUNDAY;
        int todayIndex = sunday ? 5 : dow - Calendar.MONDAY;
        String nowTime = new SimpleDateFormat("HH:mm", Locale.US).format(now.getTime());

        Lesson chosen = null;
        ArrayList<Lesson> later = new ArrayList<>();
        int dayOffset = 0;
        int lessonNumber = 0;
        for (int offset = sunday ? 1 : 0; offset < 7 && chosen == null; offset++) {
            int index = (todayIndex + offset) % DAYS.length;
            ArrayList<Lesson> list = lessonsFor(root, DAYS[index]);
            Collections.sort(list, Comparator.comparing(a -> a.start));
            if (list.isEmpty()) continue;
            if (offset == 0) {
                for (int i = 0; i < list.size(); i++) {
                    if (list.get(i).start.compareTo(nowTime) > 0) {
                        chosen = list.get(i);
                        lessonNumber = i + 1;
                        later.addAll(list.subList(i + 1, list.size()));
                        break;
                    }
                }
            } else {
                chosen = list.get(0);
                lessonNumber = 1;
                later.addAll(list.subList(1, list.size()));
            }
            if (chosen != null) dayOffset = offset;
        }

        if (chosen == null) {
            views.setTextViewText(R.id.widget_day, "РАСПИСАНИЕ");
            views.setTextViewText(R.id.widget_subject, "Уроки пока не добавлены");
            views.setTextViewText(R.id.widget_time, "Добавь расписание в приложении");
            views.setTextViewText(R.id.widget_next, "Виджет обновится автоматически");
        } else {
            String dayLabel = dayOffset == 0 ? "СЕГОДНЯ" : dayOffset == 1 ? "ЗАВТРА" : "ЧЕРЕЗ " + dayOffset + " ДН.";
            views.setTextViewText(R.id.widget_day, dayLabel);
            views.setTextViewText(R.id.widget_subject, chosen.subject);
            views.setTextViewText(R.id.widget_time,
                (chosen.start.isEmpty() ? "--:--" : chosen.start) + " – " +
                (chosen.end.isEmpty() ? "--:--" : chosen.end) + "  ·  " + lessonNumber + "-й урок");
            StringBuilder next = new StringBuilder();
            if (!chosen.room.isEmpty()) next.append("Кабинет ").append(chosen.room);
            int count = Math.min(2, later.size());
            for (int i = 0; i < count; i++) {
                Lesson item = later.get(i);
                if (next.length() > 0) next.append("  ·  ");
                next.append(item.subject);
                if (!item.start.isEmpty()) next.append(" ").append(item.start);
            }
            views.setTextViewText(R.id.widget_next,
                next.length() == 0 ? "Открой приложение для всего расписания" : next.toString());
        }

        String photo = context.getSharedPreferences("uroki_widget", Context.MODE_PRIVATE).getString("photo", "");
        Bitmap bitmap = decodePhoto(photo);
        if (bitmap != null) {
            views.setImageViewBitmap(R.id.widget_photo, bitmap);
            views.setViewVisibility(R.id.widget_photo, android.view.View.VISIBLE);
        } else {
            views.setViewVisibility(R.id.widget_photo, android.view.View.GONE);
            views.setInt(R.id.widget_root, "setBackgroundColor", Color.rgb(38, 27, 55));
        }
        manager.updateAppWidget(id, views);
    }

    private static JSONObject readSchedule(Context context) {
        String json = context.getSharedPreferences("uroki_widget", Context.MODE_PRIVATE)
            .getString("schedule", "{}");
        try {
            JSONObject data = new JSONObject(json);
            JSONObject schedule = data.optJSONObject("schedule");
            return schedule == null ? data : schedule;
        } catch (Exception ignored) {
            return new JSONObject();
        }
    }

    private static ArrayList<Lesson> lessonsFor(JSONObject schedule, String day) {
        ArrayList<Lesson> result = new ArrayList<>();
        JSONArray array = schedule.optJSONArray(day);
        if (array == null) return result;
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.optJSONObject(i);
            if (item != null) result.add(new Lesson(item));
        }
        return result;
    }

    private static Bitmap decodePhoto(String dataUrl) {
        try {
            int comma = dataUrl.indexOf(',');
            if (comma >= 0) dataUrl = dataUrl.substring(comma + 1);
            if (dataUrl.isEmpty()) return null;
            byte[] bytes = Base64.decode(dataUrl, Base64.DEFAULT);
            Bitmap source = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            if (source == null) return null;
            int width = Math.min(1000, source.getWidth());
            int height = Math.max(1, (int) (source.getHeight() * (width / (float) source.getWidth())));
            Bitmap scaled = Bitmap.createScaledBitmap(source, width, height, true);
            if (scaled != source) source.recycle();
            return scaled;
        } catch (Exception ignored) {
            return null;
        }
    }
}
