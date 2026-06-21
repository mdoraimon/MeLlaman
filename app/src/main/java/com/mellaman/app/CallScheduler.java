package com.mellaman.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

final class CallScheduler {
    private static final int REQUEST_CODE = 4102;

    private CallScheduler() {
    }

    static boolean canScheduleExact(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return true;
        }
        AlarmManager manager = context.getSystemService(AlarmManager.class);
        return manager != null && manager.canScheduleExactAlarms();
    }

    static void schedule(Context context, int minutes) {
        long triggerAt = System.currentTimeMillis() + minutes * 60_000L;
        AlarmManager manager = context.getSystemService(AlarmManager.class);
        if (manager == null) {
            throw new IllegalStateException("El servicio de alarmas no está disponible");
        }

        manager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                alarmIntent(context)
        );
        Prefs.setTriggerAt(context, triggerAt);
    }

    static void cancel(Context context) {
        AlarmManager manager = context.getSystemService(AlarmManager.class);
        if (manager != null) {
            manager.cancel(alarmIntent(context));
        }
        Prefs.clearTrigger(context);
        RingingService.stop(context);
    }

    private static PendingIntent alarmIntent(Context context) {
        Intent intent = new Intent(context, AlarmReceiver.class);
        return PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
