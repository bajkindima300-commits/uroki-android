package com.bajkindima.uroki;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(ScheduleWidgetPlugin.class);
        registerPlugin(ScheduleNotificationsPlugin.class);
        super.onCreate(savedInstanceState);
    }
}
