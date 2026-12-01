package com.bajkindima.uroki;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.Color;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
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
        updateAll(context);
    }

    public static void updateAll(Context context) {
        refreshWeatherIfNeeded(context);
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

        Context app = context.getApplicationContext();
        android.content.SharedPreferences prefs = app.getSharedPreferences("uroki_widget", Context.MODE_PRIVATE);
        views.setTextViewText(R.id.widget_temp, prefs.getString("weather_temp", "--°"));
        views.setTextViewText(R.id.widget_city, "⌖ Саров");
        views.setTextViewText(R.id.widget_weather_icon, prefs.getString("weather_icon", "☁️"));
        views.setTextViewText(R.id.widget_forecast, prefs.getString("weather_forecast", "Погода обновляется"));
        views.setInt(R.id.widget_root, "setBackgroundColor", Color.TRANSPARENT);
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

    private static void refreshWeatherIfNeeded(Context context) {
        Context app = context.getApplicationContext();
        android.content.SharedPreferences prefs = app.getSharedPreferences("uroki_widget", Context.MODE_PRIVATE);
        long last = prefs.getLong("weather_last_fetch", 0L);
        if (System.currentTimeMillis() - last < 30L * 60L * 1000L) return;
        prefs.edit().putLong("weather_last_fetch", System.currentTimeMillis()).apply();
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL("https://api.open-meteo.com/v1/forecast?latitude=54.9228&longitude=43.3448&current=temperature_2m,weather_code&daily=weather_code&forecast_days=2&timezone=Europe%2FMoscow");
                connection = (HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(7000);
                connection.setReadTimeout(7000);
                connection.setRequestMethod("GET");
                try (InputStream input = connection.getInputStream();
                     ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                    byte[] buffer = new byte[4096];
                    int read;
                    while ((read = input.read(buffer)) != -1) output.write(buffer, 0, read);
                    JSONObject data = new JSONObject(output.toString("UTF-8"));
                    JSONObject current = data.optJSONObject("current");
                    JSONObject daily = data.optJSONObject("daily");
                    double temperature = current == null ? Double.NaN : current.optDouble("temperature_2m", Double.NaN);
                    int currentCode = current == null ? -1 : current.optInt("weather_code", -1);
                    JSONArray codes = daily == null ? null : daily.optJSONArray("weather_code");
                    int tomorrowCode = codes == null || codes.length() < 2 ? -1 : codes.optInt(1, -1);
                    String temp = Double.isNaN(temperature) ? "--°" : Math.round(temperature) + "°";
                    prefs.edit()
                        .putString("weather_temp", temp)
                        .putString("weather_icon", iconFor(currentCode))
                        .putString("weather_forecast", forecastFor(tomorrowCode))
                        .apply();
                    updateAllAfterWeather(app);
                }
            } catch (Exception ignored) {
                prefs.edit().putLong("weather_last_fetch", System.currentTimeMillis() - 25L * 60L * 1000L).apply();
            } finally {
                if (connection != null) connection.disconnect();
            }
        }).start();
    }

    private static void updateAllAfterWeather(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, UrokiWidgetProvider.class));
        for (int id : ids) updateOne(context, manager, id);
    }

    private static String iconFor(int code) {
        if (code == 0 || code == 1) return "☀️";
        if (code == 2 || code == 3 || code == 45 || code == 48) return "☁️";
        if (code >= 51 && code <= 67 || code >= 80 && code <= 82) return "🌧️";
        if (code >= 71 && code <= 77 || code == 85 || code == 86) return "❄️";
        if (code >= 95) return "⛈️";
        return "☁️";
    }

    private static String forecastFor(int code) {
        if (code >= 71 && code <= 77 || code == 85 || code == 86) return "Завтра возможен снег";
        if (code >= 51 && code <= 67 || code >= 80 && code <= 82) return "Завтра возможен дождь";
        if (code == 0 || code == 1) return "Завтра будет ясно";
        if (code == 2 || code == 3) return "Завтра облачно";
        if (code >= 95) return "Завтра возможна гроза";
        return "Прогноз на завтра";
    }
}
