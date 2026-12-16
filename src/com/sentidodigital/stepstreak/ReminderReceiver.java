package com.sentidodigital.stepstreak;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import java.text.NumberFormat;

/**
 * Recibe la alarma del recordatorio diario y avisa cuánto falta para la meta.
 *
 * Si el día ya está cumplido no molesta: el sentido del aviso es empujar
 * justo cuando todavía se puede salvar la racha.
 */
public class ReminderReceiver extends BroadcastReceiver {

    public static final String ACTION_REMIND = "com.sentidodigital.stepstreak.action.REMIND";
    public static final String CHANNEL_ID = "stepstreak_reminder";
    public static final int NOTIF_ID = 1202;

    private static final String TAG = "StepStreak";

    @Override
    public void onReceive(Context context, Intent intent) {
        final Context app = context.getApplicationContext();

        if (!Prefs.reminderOn(app)) {
            Reminders.cancel(app);
            return;
        }

        // Se reprograma siempre: el próximo aviso es mañana a la misma hora.
        Reminders.schedule(app);

        final PendingResult pending = goAsync();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    check(app);
                } catch (Throwable t) {
                    Log.w(TAG, "No se pudo preparar el recordatorio", t);
                } finally {
                    pending.finish();
                }
            }
        }).start();
    }

    private void check(Context context) {
        int goal = Prefs.goal(context);
        int today;
        Streak streak;

        Store store = new Store(context);
        try {
            today = store.dayTotal(Dates.todayKey());
            streak = Streak.compute(
                    store.totalsBetween(Streak.windowStartKey(), Dates.todayKey()),
                    goal);
        } finally {
            store.close();
        }

        if (today >= goal) {
            return;
        }

        int missing = goal - today;
        NumberFormat numbers = NumberFormat.getIntegerInstance(Dates.ES);

        String title = context.getString(R.string.reminder_notif_title,
                numbers.format(missing));
        String text = streak.current > 0
                ? context.getString(R.string.reminder_notif_streak,
                        streak.current, numbers.format(goal))
                : context.getString(R.string.reminder_notif_text, numbers.format(goal));

        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        createChannel(context, manager);

        PendingIntent open = PendingIntent.getActivity(context, 0,
                new Intent(context, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(context, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(context);
        }

        builder.setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .setPriority(Notification.PRIORITY_DEFAULT);

        try {
            manager.notify(NOTIF_ID, builder.build());
        } catch (Throwable t) {
            Log.w(TAG, "No se pudo mostrar el recordatorio", t);
        }
    }

    private static void createChannel(Context context, NotificationManager manager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription(context.getString(R.string.reminder_channel_desc));
        channel.setShowBadge(true);
        manager.createNotificationChannel(channel);
    }
}
