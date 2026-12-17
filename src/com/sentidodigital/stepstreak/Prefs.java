package com.sentidodigital.stepstreak;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Preferencias de la app en un solo lugar.
 * El archivo se llama igual que antes para no perder lo ya guardado.
 */
public final class Prefs {

    public static final String FILE = "stepstreak";

    private static final String KEY_GOAL = "goal";
    private static final String KEY_STRIDE_CM = "stride_cm";
    private static final String KEY_AUTOSTART = "auto_start";
    private static final String KEY_REMINDER_ON = "reminder_on";
    private static final String KEY_REMINDER_HOUR = "reminder_hour";
    private static final String KEY_REMINDER_MINUTE = "reminder_minute";
    private static final String KEY_PERMISSION_ASKED = "permission_asked";
    private static final String KEY_THEME = "theme";

    public static final int DEFAULT_GOAL = 8000;
    public static final int DEFAULT_STRIDE_CM = 72;
    public static final int DEFAULT_REMINDER_HOUR = 20;
    public static final int DEFAULT_REMINDER_MINUTE = 0;

    public static final int MIN_GOAL = 1000;
    public static final int MAX_GOAL = 50000;
    public static final int MIN_STRIDE = 40;
    public static final int MAX_STRIDE = 120;

    private Prefs() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static int goal(Context context) {
        int value = prefs(context).getInt(KEY_GOAL, DEFAULT_GOAL);
        return value < MIN_GOAL || value > MAX_GOAL ? DEFAULT_GOAL : value;
    }

    public static void setGoal(Context context, int value) {
        prefs(context).edit().putInt(KEY_GOAL, value).apply();
    }

    public static int strideCm(Context context) {
        int value = prefs(context).getInt(KEY_STRIDE_CM, DEFAULT_STRIDE_CM);
        return value < MIN_STRIDE || value > MAX_STRIDE ? DEFAULT_STRIDE_CM : value;
    }

    public static void setStrideCm(Context context, int value) {
        prefs(context).edit().putInt(KEY_STRIDE_CM, value).apply();
    }

    public static float strideMeters(Context context) {
        return strideCm(context) / 100f;
    }

    public static boolean autoStart(Context context) {
        return prefs(context).getBoolean(KEY_AUTOSTART, true);
    }

    public static void setAutoStart(Context context, boolean value) {
        prefs(context).edit().putBoolean(KEY_AUTOSTART, value).apply();
    }

    public static boolean reminderOn(Context context) {
        return prefs(context).getBoolean(KEY_REMINDER_ON, false);
    }

    public static int reminderHour(Context context) {
        int value = prefs(context).getInt(KEY_REMINDER_HOUR, DEFAULT_REMINDER_HOUR);
        return value < 0 || value > 23 ? DEFAULT_REMINDER_HOUR : value;
    }

    public static int reminderMinute(Context context) {
        int value = prefs(context).getInt(KEY_REMINDER_MINUTE, DEFAULT_REMINDER_MINUTE);
        return value < 0 || value > 59 ? DEFAULT_REMINDER_MINUTE : value;
    }

    public static void setReminder(Context context, boolean on, int hour, int minute) {
        prefs(context).edit()
                .putBoolean(KEY_REMINDER_ON, on)
                .putInt(KEY_REMINDER_HOUR, hour)
                .putInt(KEY_REMINDER_MINUTE, minute)
                .apply();
    }

    /** Sirve para distinguir "nunca lo pedí" de "lo rechacé para siempre". */
    public static boolean permissionAsked(Context context) {
        return prefs(context).getBoolean(KEY_PERMISSION_ASKED, false);
    }

    public static void setPermissionAsked(Context context, boolean value) {
        prefs(context).edit().putBoolean(KEY_PERMISSION_ASKED, value).apply();
    }

    /** Color de acento elegido. Si el valor guardado no existe, vuelve al de fábrica. */
    public static String theme(Context context) {
        String id = prefs(context).getString(KEY_THEME, Palette.DEFAULT);
        return Palette.indexOf(id) >= 0 ? id : Palette.DEFAULT;
    }

    public static void setTheme(Context context, String id) {
        if (Palette.indexOf(id) < 0) {
            id = Palette.DEFAULT;
        }
        prefs(context).edit().putString(KEY_THEME, id).apply();
    }
}
