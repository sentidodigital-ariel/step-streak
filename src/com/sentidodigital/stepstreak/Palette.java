package com.sentidodigital.stepstreak;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;

/**
 * Paleta de acento de la app. Los colores son los mismos que usa
 * Workout Streak para que ambas apps se sientan parte de la misma familia.
 */
public final class Palette {

    public static final String DEFAULT = "lima";

    public static final String[] IDS = {"celeste", "lima", "naranja", "violeta", "rosa"};
    public static final String[] NAMES = {"Celeste", "Lima", "Naranja", "Violeta", "Rosa"};
    public static final int[] COLORS = {
            0xFF4FC3F7, 0xFFA3E635, 0xFFFB923C, 0xFFA78BFA, 0xFFF472B6
    };

    public static final int BG = 0xFF0B0F14;
    public static final int TEXT = 0xFFE8EEF4;
    public static final int MUTED = 0xFF7A8794;
    public static final int TRACK = 0xFF232D38;
    public static final int ORANGE = 0xFFFFA53D;

    private Palette() {
    }

    public static int indexOf(String id) {
        if (id != null) {
            for (int i = 0; i < IDS.length; i++) {
                if (IDS[i].equals(id)) {
                    return i;
                }
            }
        }
        return -1;
    }

    public static int color(String id) {
        int index = indexOf(id);
        return COLORS[index < 0 ? indexOf(DEFAULT) : index];
    }

    /** Tono más claro del acento, usado en degradados y en la zona de paseo. */
    public static int soft(String id) {
        return blend(color(id), 0xFFFFFFFF, 0.38f);
    }

    /** Tono oscuro del acento para las celdas vacías del calendario. */
    public static int deep(String id) {
        return blend(0xFF1A222B, color(id), 0.24f);
    }

    public static int accent(Context context) {
        return color(Prefs.theme(context));
    }

    public static int soft(Context context) {
        return soft(Prefs.theme(context));
    }

    public static int deep(Context context) {
        return deep(Prefs.theme(context));
    }

    public static int blend(int from, int to, float t) {
        int r1 = (from >> 16) & 0xFF;
        int g1 = (from >> 8) & 0xFF;
        int b1 = from & 0xFF;

        int r2 = (to >> 16) & 0xFF;
        int g2 = (to >> 8) & 0xFF;
        int b2 = to & 0xFF;

        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);

        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    public static GradientDrawable primaryBackground(Context context) {
        return primaryBackground(context, Prefs.theme(context));
    }

    public static GradientDrawable primaryBackground(Context context, String id) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(color(id));
        drawable.setCornerRadius(dp(context, 18));
        return drawable;
    }

    public static GradientDrawable pillBackground(Context context) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(accent(context));
        drawable.setCornerRadius(dp(context, 100));
        return drawable;
    }

    /** Estilo de tema para los widgets del sistema (diálogos, selector de hora, switches). */
    public static int themeRes(Context context) {
        String id = Prefs.theme(context);
        if ("celeste".equals(id)) {
            return R.style.AppTheme_Celeste;
        }
        if ("naranja".equals(id)) {
            return R.style.AppTheme_Naranja;
        }
        if ("violeta".equals(id)) {
            return R.style.AppTheme_Violeta;
        }
        if ("rosa".equals(id)) {
            return R.style.AppTheme_Rosa;
        }
        return R.style.AppTheme_Lima;
    }

    public static float dp(Context context, float value) {
        return value * context.getResources().getDisplayMetrics().density;
    }
}
