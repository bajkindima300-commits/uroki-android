package com.bajkindima.uroki;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.Locale;
import java.util.TimeZone;

final class NotificationScheduler {
    private static final String PREFS = "uroki_notifications";
    private static final String IDS = "scheduled_ids";
    private static final String CHANNEL = "uroki_lessons";
    private NotificationScheduler() {}

    static void scheduleAll(Context context) {
        try {
            Context app = context.getApplicationContext();
            scheduleWidgetUpdates(app);
            android.content.SharedPreferences prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            AlarmManager manager = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
            if (manager == null) return;
            JSONArray oldIds = new JSONArray(prefs.getString(IDS, "[]"));
            for (int i = 0; i < oldIds.length(); i++) {
                int id = oldIds.optInt(i, 0);
                PendingIntent old = PendingIntent.getBroadcast(app, id,
                    new Intent(app, UrokiNotificationReceiver.class).setAction("com.bajkindima.uroki.NOTIFY"), PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
                if (old != null) { manager.cancel(old); old.cancel(); }
            }
            JSONObject settings = new JSONObject(prefs.getString("settings", "{}"));
            JSONObject root = new JSONObject(prefs.getString("schedule", "{}"));
            JSONObject schedule = root.optJSONObject("schedule");
            if (schedule == null) schedule = root;
            if (!settings.optBoolean("enabled", false)) { prefs.edit().putString(IDS, "[]").apply(); return; }

            String[] days = {"Понедельник","Вторник","Среда","Четверг","Пятница","Суббота"};
            JSONArray dayEnabled = settings.optJSONArray("days");
            boolean before = settings.optBoolean("beforeEnabled", true);
            int beforeMinutes = Math.max(1, Math.min(180, settings.optInt("beforeMinutes", 10)));
            boolean endEnabled = settings.optBoolean("endEnabled", false);
            boolean nextEnabled = settings.optBoolean("nextEnabled", false);
            boolean morningEnabled = settings.optBoolean("morningEnabled", false);
            int[] morning = parseTime(settings.optString("morningTime", "20:00"));
            List<Integer> ids = new ArrayList<>();
            long now = System.currentTimeMillis();

            Calendar today = Calendar.getInstance();
            today.set(Calendar.HOUR_OF_DAY, 0); today.set(Calendar.MINUTE, 0);
            today.set(Calendar.SECOND, 0); today.set(Calendar.MILLISECOND, 0);
            for (int offset = 0; offset <= 8; offset++) {
                Calendar date = (Calendar) today.clone(); date.add(Calendar.DAY_OF_YEAR, offset);
                int dayIndex = (date.get(Calendar.DAY_OF_WEEK) + 5) % 7;
                if (dayIndex < 0 || dayIndex >= 6) continue;
                if (dayEnabled != null && dayIndex < dayEnabled.length() && !dayEnabled.optBoolean(dayIndex, true)) continue;
                JSONArray lessons = schedule.optJSONArray(days[dayIndex]);
                if (lessons == null || lessons.length() == 0) continue;
                List<JSONObject> ordered = new ArrayList<>();
                for (int i = 0; i < lessons.length() && i < 30; i++) {
                    JSONObject lesson = lessons.optJSONObject(i);
                    if (lesson != null && parseTime(lesson.optString("start", "")) != null) ordered.add(lesson);
                }
                Collections.sort(ordered, Comparator.comparing(o -> o.optString("start", "99:99")));
                if (ordered.isEmpty()) continue;
                String firstSubject = ordered.get(0).optString("subject", "урок");
                if (morningEnabled && morning != null) {
                    Calendar reminder = (Calendar) date.clone();
                    reminder.add(Calendar.DAY_OF_YEAR, -1);
                    reminder.set(Calendar.HOUR_OF_DAY, morning[0]); reminder.set(Calendar.MINUTE, morning[1]);
                    reminder.set(Calendar.SECOND, 0); reminder.set(Calendar.MILLISECOND, 0);
                    addAlarm(app, manager, ids, reminder.getTimeInMillis(), now,
                        "morning", "Завтра уроки", "Первый урок: " + firstSubject + " в " + ordered.get(0).optString("start", ""));
                }
                for (int i = 0; i < ordered.size(); i++) {
                    JSONObject lesson = ordered.get(i);
                    String subject = lesson.optString("subject", "Урок");
                    int[] start = parseTime(lesson.optString("start", ""));
                    int[] end = parseTime(lesson.optString("end", ""));
                    if (start == null) continue;
                    Calendar startAt = (Calendar) date.clone();
                    startAt.set(Calendar.HOUR_OF_DAY, start[0]); startAt.set(Calendar.MINUTE, start[1]);
                    startAt.set(Calendar.SECOND, 0); startAt.set(Calendar.MILLISECOND, 0);
                    if (before) addAlarm(app, manager, ids, startAt.getTimeInMillis() - beforeMinutes * 60000L, now,
                        "before", "Скоро урок", subject + " начнётся в " + lesson.optString("start", ""));
                    if (endEnabled && end != null) {
                        Calendar endAt = (Calendar) date.clone();
                        endAt.set(Calendar.HOUR_OF_DAY, end[0]); endAt.set(Calendar.MINUTE, end[1]);
                        endAt.set(Calendar.SECOND, 0); endAt.set(Calendar.MILLISECOND, 0);
                        addAlarm(app, manager, ids, endAt.getTimeInMillis(), now,
                            "end", "Урок окончен", subject + " завершился");
                    }
                    if (nextEnabled && i > 0) {
                        JSONObject previous = ordered.get(i - 1);
                        int[] previousEnd = parseTime(previous.optString("end", ""));
                        if (previousEnd != null) {
                            Calendar nextAt = (Calendar) date.clone();
                            nextAt.set(Calendar.HOUR_OF_DAY, previousEnd[0]); nextAt.set(Calendar.MINUTE, previousEnd[1]);
                            nextAt.set(Calendar.SECOND, 0); nextAt.set(Calendar.MILLISECOND, 0);
                            addAlarm(app, manager, ids, nextAt.getTimeInMillis(), now,
                                "next", "Следующий урок", subject + " — начало в " + lesson.optString("start", ""));
                        }
                    }
                }
            }
            JSONArray stored = new JSONArray();
            for (Integer id : ids) stored.put(id);
            prefs.edit().putString(IDS, stored.toString()).apply();
        } catch (Exception ignored) {
            // Invalid stored settings must never crash the application or receiver.
        }
    }

    private static void addAlarm(Context context, AlarmManager manager, List<Integer> ids,
                                 long triggerAt, long now, String type, String title, String body) {
        if (triggerAt <= now + 1500L || isQuiet(context, triggerAt)) return;
        int requestCode = (type + ":" + triggerAt).hashCode() & 0x7fffffff;
        if (requestCode == 0) requestCode = 1;
        Intent intent = new Intent(context, UrokiNotificationReceiver.class);
        intent.setAction("com.bajkindima.uroki.NOTIFY");
        intent.putExtra("title", title); intent.putExtra("body", body);
        intent.putExtra("notification_id", requestCode);
        intent.putExtra("type", type);
        PendingIntent pending = PendingIntent.getBroadcast(context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (Build.VERSION.SDK_INT >= 31 && manager.canScheduleExactAlarms()) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending);
        } else if (Build.VERSION.SDK_INT >= 23) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending);
        } else {
            manager.set(AlarmManager.RTC_WAKEUP, triggerAt, pending);
        }
        ids.add(requestCode);
    }

    // Schedule native widget refreshes exactly at every lesson boundary.
    // These alarms are independent from the optional notification preferences.
    static void scheduleWidgetUpdates(Context context) {
        try {
            Context app = context.getApplicationContext();
            android.content.SharedPreferences prefs = app.getSharedPreferences("uroki_widget", Context.MODE_PRIVATE);
            AlarmManager manager = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
            if (manager == null) return;
            JSONArray oldIds = new JSONArray(prefs.getString("widget_update_ids", "[]"));
            for (int i = 0; i < oldIds.length(); i++) {
                int id = oldIds.optInt(i, 0);
                PendingIntent old = PendingIntent.getBroadcast(app, id,
                    new Intent(app, UrokiWidgetProvider.class).setAction("com.bajkindima.uroki.WIDGET_REFRESH"),
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
                if (old != null) { manager.cancel(old); old.cancel(); }
            }
            int[] widgetIds = android.appwidget.AppWidgetManager.getInstance(app)
                .getAppWidgetIds(new android.content.ComponentName(app, UrokiWidgetProvider.class));
            if (widgetIds == null || widgetIds.length == 0) {
                prefs.edit().putString("widget_update_ids", "[]").apply();
                return;
            }
            JSONObject root = new JSONObject(prefs.getString("schedule", "{}"));
            JSONObject schedule = root.optJSONObject("schedule");
            if (schedule == null) schedule = root;
            String[] days = {"Понедельник","Вторник","Среда","Четверг","Пятница","Суббота"};
            Calendar today = Calendar.getInstance();
            today.set(Calendar.HOUR_OF_DAY, 0); today.set(Calendar.MINUTE, 0);
            today.set(Calendar.SECOND, 0); today.set(Calendar.MILLISECOND, 0);
            long now = System.currentTimeMillis();
            Set<Long> boundaries = new HashSet<>();
            for (int offset = 0; offset <= 8; offset++) {
                Calendar date = (Calendar) today.clone();
                date.add(Calendar.DAY_OF_YEAR, offset);
                int dayIndex = (date.get(Calendar.DAY_OF_WEEK) + 5) % 7;
                if (dayIndex < 0 || dayIndex >= 6) continue;
                JSONArray lessons = schedule.optJSONArray(days[dayIndex]);
                if (lessons == null) continue;
                for (int i = 0; i < lessons.length() && i < 30; i++) {
                    JSONObject lesson = lessons.optJSONObject(i);
                    if (lesson == null) continue;
                    int[] start = parseTime(lesson.optString("start", ""));
                    int[] end = parseTime(lesson.optString("end", ""));
                    if (start == null) continue;
                    Calendar startAt = (Calendar) date.clone();
                    startAt.set(Calendar.HOUR_OF_DAY, start[0]); startAt.set(Calendar.MINUTE, start[1]);
                    startAt.set(Calendar.SECOND, 0); startAt.set(Calendar.MILLISECOND, 0);
                    if (startAt.getTimeInMillis() > now + 1500L) boundaries.add(startAt.getTimeInMillis());
                    if (end != null && (end[0] * 60 + end[1]) > (start[0] * 60 + start[1])) {
                        Calendar endAt = (Calendar) date.clone();
                        endAt.set(Calendar.HOUR_OF_DAY, end[0]); endAt.set(Calendar.MINUTE, end[1]);
                        endAt.set(Calendar.SECOND, 0); endAt.set(Calendar.MILLISECOND, 0);
                        if (endAt.getTimeInMillis() > now + 1500L) boundaries.add(endAt.getTimeInMillis());
                    }
                }
            }
            JSONArray newIds = new JSONArray();
            for (Long triggerAt : boundaries) {
                int requestCode = ("widget:" + triggerAt).hashCode() & 0x7fffffff;
                if (requestCode == 0) requestCode = 1;
                Intent intent = new Intent(app, UrokiWidgetProvider.class);
                intent.setAction("com.bajkindima.uroki.WIDGET_REFRESH");
                PendingIntent pending = PendingIntent.getBroadcast(app, requestCode, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                if (Build.VERSION.SDK_INT >= 31 && manager.canScheduleExactAlarms()) {
                    manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending);
                } else if (Build.VERSION.SDK_INT >= 23) {
                    manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending);
                } else {
                    manager.set(AlarmManager.RTC_WAKEUP, triggerAt, pending);
                }
                newIds.put(requestCode);
            }
            prefs.edit().putString("widget_update_ids", newIds.toString()).apply();
        } catch (Exception ignored) {
            // A malformed schedule must not crash the app or the widget receiver.
        }
    }

    private static boolean isQuiet(Context context, long at) {
        try {
            JSONObject settings = new JSONObject(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("settings", "{}"));
            if (!settings.optBoolean("quietEnabled", true)) return false;
            int[] start = parseTime(settings.optString("quietStart", "22:00"));
            int[] end = parseTime(settings.optString("quietEnd", "07:00"));
            if (start == null || end == null) return false;
            Calendar c = Calendar.getInstance(); c.setTimeInMillis(at);
            int minutes = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
            int a = start[0] * 60 + start[1], b = end[0] * 60 + end[1];
            return a != b && (a < b ? minutes >= a && minutes < b : minutes >= a || minutes < b);
        } catch (Exception ignored) { return false; }
    }

    private static int[] parseTime(String value) {
        if (value == null || !value.matches("([01]\\d|2[0-3]):[0-5]\\d")) return null;
        return new int[]{Integer.parseInt(value.substring(0,2)), Integer.parseInt(value.substring(3,5))};
    }
}