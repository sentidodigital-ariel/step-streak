package com.sentidodigital.stepstreak;

import java.util.Calendar;
import java.util.Map;

/**
 * Racha de días consecutivos cumpliendo la meta diaria.
 *
 * Si hoy todavía no llegó a la meta, la racha se cuenta desde ayer:
 * el día en curso no la corta hasta que termina.
 *
 * El cálculo no toca la base: recibe los totales ya agrupados por día,
 * así se puede probar sin Android de por medio.
 */
public final class Streak {

    public static final int LOOKBACK_DAYS = 400;

    public final int current;
    public final int best;

    private Streak(int current, int best) {
        this.current = current;
        this.best = Math.max(current, best);
    }

    public static Streak empty() {
        return new Streak(0, 0);
    }

    /** Primer día (inclusive) que hay que consultar para calcular la racha. */
    public static String windowStartKey() {
        Calendar start = Calendar.getInstance();
        Dates.midnight(start);
        start.add(Calendar.DAY_OF_MONTH, -(LOOKBACK_DAYS - 1));
        return Dates.key(start);
    }

    public static Streak compute(Map<String, Integer> totals, int goal) {
        return compute(totals, goal, Calendar.getInstance());
    }

    public static Streak compute(Map<String, Integer> totals, int goal, Calendar reference) {
        if (goal <= 0) {
            goal = Prefs.DEFAULT_GOAL;
        }
        if (totals == null) {
            totals = new java.util.HashMap<>();
        }

        Calendar today = (Calendar) reference.clone();
        Dates.midnight(today);

        int current = 0;
        Calendar cursor = (Calendar) today.clone();
        if (valueOf(totals, Dates.key(today)) < goal) {
            cursor.add(Calendar.DAY_OF_MONTH, -1);
        }
        while (current < LOOKBACK_DAYS) {
            if (valueOf(totals, Dates.key(cursor)) >= goal) {
                current++;
                cursor.add(Calendar.DAY_OF_MONTH, -1);
            } else {
                break;
            }
        }

        Calendar start = (Calendar) today.clone();
        start.add(Calendar.DAY_OF_MONTH, -(LOOKBACK_DAYS - 1));

        int best = 0;
        int run = 0;
        Calendar walk = (Calendar) start.clone();
        while (!walk.after(today)) {
            if (valueOf(totals, Dates.key(walk)) >= goal) {
                run++;
                if (run > best) {
                    best = run;
                }
            } else {
                run = 0;
            }
            walk.add(Calendar.DAY_OF_MONTH, 1);
        }

        return new Streak(current, best);
    }

    private static int valueOf(Map<String, Integer> totals, String key) {
        Integer value = totals.get(key);
        return value == null ? 0 : value;
    }
}
