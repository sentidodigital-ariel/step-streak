package com.sentidodigital.stepstreak;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

/**
 * Vuelve a levantar el conteo después de reiniciar el teléfono
 * o después de actualizar la app.
 */
public class BootReceiver extends BroadcastReceiver {

    private static final String TAG = "StepStreak";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) {
            return;
        }

        String action = intent.getAction();
        boolean boot = Intent.ACTION_BOOT_COMPLETED.equals(action);
        boolean updated = Intent.ACTION_MY_PACKAGE_REPLACED.equals(action);
        if (!boot && !updated) {
            return;
        }

        // El recordatorio se reprograma siempre: si no, un reinicio lo pierde.
        Reminders.schedule(context);

        if (!Prefs.autoStart(context)) {
            return;
        }

        Intent service = new Intent(context, StepService.class)
                .setAction(StepService.ACTION_START);

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(service);
            } else {
                context.startService(service);
            }
        } catch (Throwable t) {
            Log.w(TAG, "No se pudo reiniciar el conteo tras el arranque", t);
        }
    }
}
