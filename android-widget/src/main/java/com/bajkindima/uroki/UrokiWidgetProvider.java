package com.bajkindima.uroki;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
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
        String subject, start, end, room, color;
        Lesson(JSONObject item) {
            subject = item.optString("subject", "Урок");
            start = item.optString("start", "");
            end = item.optString("end", "");
            room = item.optString("room", "");
            color = item.optString("color", "#7c6cf2");
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        updateAll(context);
    }

    public static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, UrokiWidgetProvider.class));
        for (int id : ids) updateOne(context, manager, id);
    }

    private static void updateOne(Context context, AppWidgetManager manager, int id) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.uroki_widget);
        JSONObject schedule = readSchedule(context);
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
            ArrayList<Lesson> list = lessonsFor(schedule, DAYS[index]);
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
            views.setTextViewText(R.id.widget_day, "СЛЕДУЮЩИЙ УРОК");
            views.setTextViewText(R.id.widget_day_badge, "");
            views.setTextViewText(R.id.widget_subject, "Уроки пока не добавлены");
            views.setTextViewText(R.id.widget_time, "Добавь расписание в приложении");
            views.setTextViewText(R.id.widget_next, "Виджет обновится автоматически");
        } else {
            String badge = dayOffset == 0 ? "Сегодня" : dayOffset == 1 ? "Завтра" : "Через " + dayOffset + " дн.";
            views.setTextViewText(R.id.widget_day, "СЛЕДУЮЩИЙ УРОК");
            views.setTextViewText(R.id.widget_day_badge, badge);
            views.setTextViewText(R.id.widget_subject, chosen.subject);
            views.setTextViewText(R.id.widget_time,
                (chosen.start.isEmpty() ? "--:--" : chosen.start) + " – " +
                (chosen.end.isEmpty() ? "--:--" : chosen.end) + "  ·  " + lessonNumber + "-й урок");
            StringBuilder next = new StringBuilder();
            int count = Math.min(3, later.size());
            for (int i = 0; i < count; i++) {
                Lesson item = later.get(i);
                if (i > 0) next.append(", ");
                next.append(item.subject);
                if (!item.start.isEmpty()) next.append(" ").append(item.start);
            }
            views.setTextViewText(R.id.widget_next,
                next.length() == 0 ? "Открой приложение для всего расписания" : "Дальше: " + next);
        }

        views.setInt(R.id.widget_lesson_card, "setBackgroundColor",
            colorForSubject(chosen == null ? "" : chosen.subject));
        int cardColor;
        try {
            cardColor = Color.parseColor(chosen == null ? "#7c6cf2" : chosen.color);
        } catch (Exception ignored) {
            cardColor = Color.rgb(124, 108, 242);
        }
        views.setColorStateList(R.id.widget_lesson_card, "setBackgroundTintList", ColorStateList.valueOf(cardColor));
        manager.updateAppWidget(id, views);
    }


    private static int colorForSubject(String subject) {
        String s = subject == null ? "" : subject.toLowerCase(Locale.ROOT);
        if (s.contains("матем") || s.contains("алгебр") || s.contains("геометр") ||
            s.contains("информат") || s.contains("физик")) return Color.rgb(232, 48, 34);
        if (s.contains("русск") || s.contains("литерат") || s.contains("чтен")) return Color.rgb(112, 78, 190);
        if (s.contains("англ") || s.contains("иностран") || s.contains("немец") ||
            s.contains("француз")) return Color.rgb(45, 105, 190);
        if (s.contains("хими") || s.contains("биолог") || s.contains("естеств")) return Color.rgb(35, 145, 105);
        if (s.contains("истор") || s.contains("обществ") || s.contains("прав")) return Color.rgb(170, 105, 48);
        if (s.contains("географ")) return Color.rgb(20, 135, 145);
        if (s.contains("физкульт") || s.contains("спорт")) return Color.rgb(205, 105, 35);
        if (s.contains("музык") || s.contains("искусств") || s.contains("рисован")) return Color.rgb(185, 65, 135);
        if (s.contains("технолог") || s.contains("труд")) return Color.rgb(95, 125, 75);
        int hue = Math.floorMod(s.hashCode(), 360);
        return Color.HSVToColor(new float[]{hue, 0.72f, 0.78f});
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

}
