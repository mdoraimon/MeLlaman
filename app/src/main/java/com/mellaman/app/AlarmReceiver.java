package com.mellaman.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Prefs.clearTrigger(context);

        Intent serviceIntent = new Intent(context, RingingService.class)
                .setAction(RingingService.ACTION_RING)
                .putExtra(RingingService.EXTRA_CONTACT, Prefs.getContact(context));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent);
        } else {
            context.startService(serviceIntent);
        }
    }
}
