package com.sentidodigital.stepstreak;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

/**
 * Programa el recordatorio diario con una alarma inexacta.
 *
 * Se usa {@code setAndAllowWhileIdle} y no una alarma exacta a propósito:
 * un aviso de "te faltan pasos" no necesita precisión al segundo, y así
 * la app no pide el permiso de alarmas exactas ni despierta el equipo de más.
 *
 * Cada vez que la alarma suena se vuelve a programar para el día siguiente.
 */
public final class Reminders {

    private static final String TAG = "StepStreak";
    private static final int REQUEST = 4201;

    private Reminders() {
    }

    public static PendingIntent pending(Context context) {
        Intent intent = new Intent(context, ReminderReceiver.class)
                .setAction(ReminderReceiver.ACTION_REMIND);
        return PendingIntent.getBroadcast(context, REQUEST, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void schedule(Context context) {
        Context app = context.getApplicationContext();
        if (!Prefs.reminderOn(app)) {
            cancel(app);
            return;
        }

        AlarmManager manager = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
        if (manager == null) {
            return;
        }

        long at = nextTrigger(app);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(app));
            } else {
                manager.set(AlarmManager.RTC_WAKEUP, at, pending(app));
            }
        } catch (Throwable t) {
            Log.w(TAG, "No se pudo programar el recordatorio", t);
        }
    }

    public static void cancel(Context context) {
        AlarmManager manager =
                (AlarmManager) context.getApplicationContext()
                        .getSystemService(Context.ALARM_SERVICE);
        if (manager == null) {
            return;
        }
        try {
            manager.cancel(pending(context));
        } catch (Throwable ignored) {
            // si no estaba programada, no hay nada que hacer
        }
    }

    /** Hoy a la hora elegida, o mañana si esa hora ya pasó. */
    public static long nextTrigger(Context context) {
        return Dates.nextDaily(Prefs.reminderHour(context), Prefs.reminderMinute(context),
                System.currentTimeMillis());
    }
}
