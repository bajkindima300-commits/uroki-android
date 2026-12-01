package com.bajkindima.uroki;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import java.io.OutputStream;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;

import androidx.activity.result.ActivityResult;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.annotation.ActivityCallback;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.PluginMethod;

@CapacitorPlugin(name = "ScheduleWidget")
public class ScheduleWidgetPlugin extends Plugin {
    private static boolean isValidSchedule(String json) {
        if (json == null || json.length() > 1_000_000) return false;
        try {
            JSONObject root = new JSONObject(json);
            JSONObject schedule = root.optJSONObject("schedule");
            if (schedule == null) schedule = root;
            String[] days = {"Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота"};
            int total = 0;
            for (String day : days) {
                JSONArray lessons = schedule.optJSONArray(day);
                if (lessons == null) continue;
                if (lessons.length() > 30) return false;
                total += lessons.length();
                if (total > 120) return false;
                for (int i = 0; i < lessons.length(); i++) {
                    JSONObject lesson = lessons.optJSONObject(i);
                    if (lesson == null) return false;
                    String subject = lesson.optString("subject", "");
                    String start = lesson.optString("start", "");
                    String end = lesson.optString("end", "");
                    if (subject.length() > 120 || start.length() > 5 || end.length() > 5) return false;
                    if (!start.isEmpty() && !start.matches("([01]\\\\d|2[0-3]):[0-5]\\\\d")) return false;
                    if (!end.isEmpty() && !end.matches("([01]\\\\d|2[0-3]):[0-5]\\\\d")) return false;
                }
            }
            return true;
        } catch (JSONException error) {
            return false;
        }
    }

    @PluginMethod
    public void saveSchedule(PluginCall call) {
        String json = call.getString("json", "{}");
        if (!isValidSchedule(json)) {
            call.reject("Некорректное расписание или слишком большой файл");
            return;
        }
        getContext().getSharedPreferences("uroki_widget", Activity.MODE_PRIVATE)
            .edit().putString("schedule", json).apply();
        UrokiWidgetProvider.updateAll(getContext());
        call.resolve();
    }

    @PluginMethod
    public void setPhoto(PluginCall call) {
        String dataUrl = call.getString("dataUrl", "");
        getContext().getSharedPreferences("uroki_widget", Activity.MODE_PRIVATE)
            .edit().putString("photo", dataUrl).apply();
        UrokiWidgetProvider.updateAll(getContext());
        call.resolve();
    }

    @PluginMethod
    public void exportJson(PluginCall call) {
        String json = call.getString("json", "{}");
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "uroki-schedule.json");
        startActivityForResult(call, intent, "handleExportResult");
    }

    @ActivityCallback
    private void handleExportResult(PluginCall call, ActivityResult result) {
        if (call == null) return;
        if (result == null || result.getResultCode() != Activity.RESULT_OK || result.getData() == null) {
            JSObject cancelled = new JSObject();
            cancelled.put("cancelled", true);
            call.resolve(cancelled);
            return;
        }
        Uri uri = result.getData().getData();
        if (uri == null) {
            call.reject("Не удалось получить файл для сохранения");
            return;
        }
        String json = call.getString("json", "{}");
        try (OutputStream stream = getContext().getContentResolver().openOutputStream(uri, "w")) {
            if (stream == null) throw new IllegalStateException("Не удалось открыть файл");
            stream.write(json.getBytes(StandardCharsets.UTF_8));
            stream.flush();
            call.resolve();
        } catch (Exception error) {
            call.reject("Ошибка сохранения JSON: " + error.getMessage(), error);
        }
    }
}
