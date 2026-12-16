package com.sentidodigital.stepstreak;

import java.util.List;
import java.util.Map;

/**
 * Datos ya calculados de un período del historial, listos para
 * mostrarse en pantalla o volcarse a un PDF.
 */
public class Report {

    public static final int DAY = 0;
    public static final int WEEK = 1;
    public static final int MONTH = 2;

    public int period;
    public String title;
    public String subtitle;
    public String fileName;

    /** Barras del gráfico (24 horas, 7 días o los días del mes). */
    public int[] values;
    public String[] labels;

    public int total;
    public int average;
    public int best;
    public String bestLabel;

    /** Zancada en metros usada para estimar distancias. */
    public float strideMeters = 0.72f;

    /** Racha de días consecutivos cumpliendo la meta. */
    public int streak;

    /** Solo se usa en la vista de mes. */
    public List<String> days;
    public Map<String, Integer> daily;

    public boolean isEmpty() {
        return total <= 0;
    }
}
