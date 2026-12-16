package com.sentidodigital.stepstreak;

import android.content.Context;

import java.nio.charset.Charset;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Exporta el período visible a CSV. Usa punto y coma como separador
 * para que Excel en español lo abra en columnas sin configuración,
 * y agrega el BOM para que respete los acentos.
 */
public final class CsvExport {

    private static final Charset UTF8 = Charset.forName("UTF-8");

    private CsvExport() {
    }

    public static String export(Context context, Report report) {
        byte[] data = build(report).getBytes(UTF8);
        byte[] withBom = new byte[data.length + 3];
        withBom[0] = (byte) 0xEF;
        withBom[1] = (byte) 0xBB;
        withBom[2] = (byte) 0xBF;
        System.arraycopy(data, 0, withBom, 3, data.length);

        String name = fileName(report);
        try {
            return Output.save(context, name, "text/csv", withBom);
        } catch (Throwable t) {
            return null;
        }
    }

    private static String fileName(Report report) {
        String prefix = report.period == Report.DAY ? "dia"
                : report.period == Report.WEEK ? "semana" : "mes";
        String stamp = new SimpleDateFormat("yyyy-MM-dd", Dates.ES).format(new Date());
        return "stepstreak_" + prefix + "_" + stamp + ".csv";
    }

    private static String build(Report report) {
        NumberFormat nf = NumberFormat.getIntegerInstance(Dates.ES);
        StringBuilder sb = new StringBuilder();

        if (report.period == Report.DAY) {
            sb.append("hora;pasos;kilometros\n");
            int[] hours = report.values == null ? new int[0] : report.values;
            for (int i = 0; i < hours.length; i++) {
                sb.append(pad(i)).append(":00;")
                        .append(hours[i]).append(';')
                        .append(km(hours[i], report.strideMeters)).append('\n');
            }
        } else {
            sb.append("fecha;pasos;kilometros\n");
            if (report.days != null) {
                for (int i = 0; i < report.days.size(); i++) {
                    String day = report.days.get(i);
                    Integer value = report.daily == null ? null : report.daily.get(day);
                    int steps = value == null ? 0 : value;
                    sb.append(day).append(';')
                            .append(steps).append(';')
                            .append(km(steps, report.strideMeters)).append('\n');
                }
            }
        }

        sb.append('\n');
        sb.append("periodo;").append(report.subtitle).append('\n');
        sb.append("total;").append(nf.format(report.total)).append('\n');
        sb.append("promedio;").append(nf.format(report.average)).append('\n');
        sb.append("racha_actual;").append(report.streak).append('\n');
        sb.append("generado;")
                .append(new SimpleDateFormat("yyyy-MM-dd HH:mm", Dates.ES).format(new Date()))
                .append('\n');
        return sb.toString();
    }

    private static String km(int steps, float stride) {
        float km = steps * stride / 1000f;
        return String.format(Dates.ES, "%.2f", km);
    }

    private static String pad(int value) {
        return value < 10 ? "0" + value : String.valueOf(value);
    }
}
