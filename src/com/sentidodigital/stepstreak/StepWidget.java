package com.sentidodigital.stepstreak;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import java.text.NumberFormat;

/**
 * Widget de pantalla de inicio: pasos de hoy, distancia y racha.
 * Se refresca solo cada 30 minutos y además cada vez que el servicio
 * vuelca pasos nuevos a la base.
 */
public class StepWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] ids) {
        final PendingResult pending = goAsync();
        final Context app = context.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    update(app);
                } finally {
                    pending.finish();
                }
            }
        }).start();
    }

    /** Debe llamarse desde un hilo que no sea el principal. */
    public static void update(Context context) {
        Context app = context.getApplicationContext();
        AppWidgetManager manager = AppWidgetManager.getInstance(app);
        if (manager == null) {
            return;
        }
        ComponentName name = new ComponentName(app, StepWidget.class);
        int[] ids = manager.getAppWidgetIds(name);
        if (ids == null || ids.length == 0) {
            return;
        }
        try {
            manager.updateAppWidget(ids, build(app));
        } catch (Throwable ignored) {
            // si el lanzador no está disponible no hay nada que hacer
        }
    }

    private static RemoteViews build(Context context) {
        int goal = Prefs.goal(context);
        int today;
        Streak streak;

        Store store = new Store(context);
        try {
            today = store.dayTotal(Dates.todayKey());
            streak = Streak.compute(
                    store.totalsBetween(Streak.windowStartKey(), Dates.todayKey()),
                    goal);
        } catch (Throwable t) {
            today = 0;
            streak = Streak.empty();
        } finally {
            store.close();
        }

        NumberFormat numbers = NumberFormat.getIntegerInstance(Dates.ES);
        float km = today * Prefs.strideMeters(context) / 1000f;

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget);
        int accent = Palette.accent(context);
        views.setTextColor(R.id.widgetTitle, accent);
        views.setTextColor(R.id.widgetStreak, accent);
        views.setTextViewText(R.id.widgetSteps, numbers.format(today));
        views.setTextViewText(R.id.widgetDetail, context.getString(
                R.string.widget_detail_fmt,
                String.format(Dates.ES, "%.1f", km),
                numbers.format(goal)));

        String streakText;
        if (streak.current <= 0) {
            streakText = context.getString(R.string.widget_no_streak);
        } else if (streak.current == 1) {
            streakText = context.getString(R.string.widget_streak_one);
        } else {
            streakText = context.getString(R.string.widget_streak_many, streak.current);
        }
        views.setTextViewText(R.id.widgetStreak, streakText);

        Intent open = new Intent(context, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widgetRoot, pendingIntent);

        return views;
    }
}
