package com.sentidodigital.stepstreak;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Utilidades de fecha. Se usa java.util.Calendar para mantener
 * compatibilidad con Android 6 en adelante.
 */
public final class Dates {

    private static final String PATTERN = "yyyy-MM-dd";

    private static final String[] SHORT_DAYS =
            {"dom", "lun", "mar", "mié", "jue", "vie", "sáb"};

    private static final String[] LONG_DAYS =
            {"domingo", "lunes", "martes", "miércoles", "jueves", "viernes", "sábado"};

    private static final String[] MONTHS =
            {"enero", "febrero", "marzo", "abril", "mayo", "junio",
                    "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"};

    static final Locale ES = new Locale("es", "PY");

    private Dates() {
    }

    private static SimpleDateFormat formatter() {
        return new SimpleDateFormat(PATTERN, Locale.US);
    }

    public static String dayKey(long ts) {
        return formatter().format(new Date(ts));
    }

    public static String todayKey() {
        return dayKey(System.currentTimeMillis());
    }

    /**
     * Próximo instante en que caen las {@code hour:minute}: hoy si todavía
     * no pasaron, mañana si ya pasaron. Se usa para el recordatorio diario.
     */
    public static long nextDaily(int hour, int minute, long now) {
        Calendar next = Calendar.getInstance();
        next.setTimeInMillis(now);
        next.set(Calendar.HOUR_OF_DAY, hour);
        next.set(Calendar.MINUTE, minute);
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        if (next.getTimeInMillis() <= now) {
            next.add(Calendar.DAY_OF_MONTH, 1);
        }
        return next.getTimeInMillis();
    }

    public static Calendar parse(String dayKey) {
        Calendar c = Calendar.getInstance();
        try {
            Date d = formatter().parse(dayKey);
            if (d != null) {
                c.setTime(d);
            }
        } catch (ParseException ignored) {
            // se deja la fecha de hoy
        }
        midnight(c);
        return c;
    }

    public static void midnight(Calendar c) {
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
    }

    public static String key(Calendar c) {
        return formatter().format(c.getTime());
    }

    /** Últimos n días, del más viejo al más nuevo (incluye hoy). */
    public static List<String> lastDays(int n) {
        Calendar base = Calendar.getInstance();
        midnight(base);
        List<String> out = new ArrayList<>(n);
        for (int i = n - 1; i >= 0; i--) {
            Calendar d = (Calendar) base.clone();
            d.add(Calendar.DAY_OF_MONTH, -i);
            out.add(key(d));
        }
        return out;
    }

    /** Todos los días del mes de referencia. */
    public static List<String> monthDays(Calendar ref) {
        Calendar c = (Calendar) ref.clone();
        c.set(Calendar.DAY_OF_MONTH, 1);
        midnight(c);
        int max = c.getActualMaximum(Calendar.DAY_OF_MONTH);
        List<String> out = new ArrayList<>(max);
        for (int i = 0; i < max; i++) {
            out.add(key(c));
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return out;
    }

    public static String shortDay(String dayKey) {
        return SHORT_DAYS[parse(dayKey).get(Calendar.DAY_OF_WEEK) - 1];
    }

    public static String longDay(String dayKey) {
        Calendar c = parse(dayKey);
        return LONG_DAYS[c.get(Calendar.DAY_OF_WEEK) - 1]
                + " " + c.get(Calendar.DAY_OF_MONTH)
                + " de " + MONTHS[c.get(Calendar.MONTH)];
    }

    public static String monthName(Calendar c) {
        return MONTHS[c.get(Calendar.MONTH)] + " " + c.get(Calendar.YEAR);
    }

    public static int dayOfMonth(String dayKey) {
        return parse(dayKey).get(Calendar.DAY_OF_MONTH);
    }

    /** 0 = lunes ... 6 = domingo. */
    public static int weekdayIndexMondayFirst(String dayKey) {
        int dow = parse(dayKey).get(Calendar.DAY_OF_WEEK); // 1 = domingo
        return (dow + 5) % 7;
    }

    /** Cantidad de días del mes que ya transcurrieron (para promediar). */
    public static int elapsedDaysInMonth(Calendar ref) {
        Calendar today = Calendar.getInstance();
        if (today.get(Calendar.YEAR) == ref.get(Calendar.YEAR)
                && today.get(Calendar.MONTH) == ref.get(Calendar.MONTH)) {
            return Math.max(1, today.get(Calendar.DAY_OF_MONTH));
        }
        return ref.getActualMaximum(Calendar.DAY_OF_MONTH);
    }
}
