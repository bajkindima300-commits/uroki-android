package com.bajkindima.uroki;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(ScheduleWidgetPlugin.class);
        registerPlugin(ScheduleNotificationsPlugin.class);
        super.onCreate(savedInstanceState);
        if ((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
                && getIntent() != null && getIntent().getBooleanExtra("urokiSmokeNotification", false)) {
            UrokiNotificationReceiver.postNotification(this, "UrokiNotificationSmokeTest", "NotificationManager accepted test notification", 314159);
        }
    }
}
