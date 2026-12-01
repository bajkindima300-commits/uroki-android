package com.bajkindima.uroki;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.content.ContentResolver;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import com.getcapacitor.ActivityResult;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.annotation.ActivityCallback;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.PluginMethod;

@CapacitorPlugin(name = "ScheduleWidget")
public class ScheduleWidgetPlugin extends Plugin {
    @PluginMethod
    public void saveSchedule(PluginCall call) {
        String json = call.getString("json", "{}");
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
