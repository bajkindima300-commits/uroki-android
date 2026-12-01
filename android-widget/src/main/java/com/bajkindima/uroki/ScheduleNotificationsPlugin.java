package com.bajkindima.uroki;

import android.Manifest;
import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.content.pm.PackageManager;
import androidx.core.app.ActivityCompat;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import org.json.JSONObject;

@CapacitorPlugin(name = "ScheduleNotifications")
public class ScheduleNotificationsPlugin extends Plugin {
    @PluginMethod public void syncSchedule(PluginCall call) {
        String json = call.getString("json", "{}");
        String settings = call.getString("settings", "{}");
        if (json == null || settings == null || json.length() > 1000000 || settings.length() > 10000) {
            call.reject("Некорректные данные расписания или настроек"); return;
        }
        try {
            JSONObject root = new JSONObject(json);
            JSONObject schedule = root.optJSONObject("schedule");
            if (schedule == null) { call.reject("Не найдено расписание"); return; }
            String[] days = {"Понедельник","Вторник","Среда","Четверг","Пятница","Суббота"};
            int total = 0;
            for (String day : days) {
                org.json.JSONArray list = schedule.optJSONArray(day);
                if (list == null) continue;
                if (list.length() > 30) { call.reject("Слишком много уроков в день"); return; }
                total += list.length();
                if (total > 120) { call.reject("Слишком много уроков в расписании"); return; }
                for (int i=0;i<list.length();i++) {
                    JSONObject lesson = list.optJSONObject(i);
                    if (lesson == null || lesson.optString("subject","").length() > 120) { call.reject("Некорректный урок"); return; }
                }
            }
            new JSONObject(settings);
            getContext().getSharedPreferences("uroki_notifications", Context.MODE_PRIVATE).edit()
                .putString("schedule", root.toString()).putString("settings", settings).apply();
            NotificationScheduler.scheduleAll(getContext());
            call.resolve();
        } catch (Exception e) { call.reject("Не удалось сохранить настройки уведомлений"); }
    }

    @PluginMethod public void requestNotificationPermission(PluginCall call) {
        if (Build.VERSION.SDK_INT >= 33 && getContext().checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(getActivity(), new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7811);
        }
        JSObject result = new JSObject();
        result.put("granted", Build.VERSION.SDK_INT < 33 || getContext().checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED);
        call.resolve(result);
    }

    @PluginMethod public void requestExactAlarmAccess(PluginCall call) {
        if (Build.VERSION.SDK_INT >= 31) {
            AlarmManager manager = (AlarmManager) getContext().getSystemService(Context.ALARM_SERVICE);
            if (manager != null && !manager.canScheduleExactAlarms()) {
                try {
                    Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:" + getContext().getPackageName()));
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    getActivity().startActivity(intent);
                } catch (Exception ignored) {}
            }
        }
        call.resolve();
    }
}