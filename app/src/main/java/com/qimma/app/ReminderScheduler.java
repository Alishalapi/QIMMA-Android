package com.qimma.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

final class ReminderScheduler {
    private ReminderScheduler() {
    }

    static void schedule(Context context) {
        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }

        android.content.SharedPreferences preferences =
                context.getSharedPreferences("qimma_data", Context.MODE_PRIVATE);
        Calendar firstReminder = Calendar.getInstance();
        firstReminder.set(Calendar.HOUR_OF_DAY, preferences.getInt("reminder_hour", 20));
        firstReminder.set(Calendar.MINUTE, preferences.getInt("reminder_minute", 0));
        firstReminder.set(Calendar.SECOND, 0);
        firstReminder.set(Calendar.MILLISECOND, 0);
        if (firstReminder.getTimeInMillis() <= System.currentTimeMillis()) {
            firstReminder.add(Calendar.DAY_OF_YEAR, 1);
        }

        alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                firstReminder.getTimeInMillis(),
                AlarmManager.INTERVAL_DAY,
                pendingIntent(context));
    }

    static void cancel(Context context) {
        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager != null) {
            alarmManager.cancel(pendingIntent(context));
        }
    }

    private static PendingIntent pendingIntent(Context context) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.setAction(ReminderReceiver.ACTION_DAILY_REMINDER);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getBroadcast(context, 0, intent, flags);
    }
}
