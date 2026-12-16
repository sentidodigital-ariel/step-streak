package com.sentidodigital.stepstreak;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.text.TextUtils;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Genera el informe en PDF sin librerías externas.
 */
public final class PdfReport {

    private static final String TAG = "StepStreak";

    private static final int PAGE_W = 595;
    private static final int PAGE_H = 842;
    private static final float M = 42f;

    private static final int INK = 0xFF11181F;
    private static final int MUTED = 0xFF6E7A86;
    private static final int ACCENT = 0xFF7FB018;
    private static final int LINE = 0xFFDCE3EA;
    private static final int CARD = 0xFFF4F7FA;

    private PdfReport() {
    }

    public static String export(Context context, Report report) {
        byte[] data = bytes(report);
        if (data == null) {
            return null;
        }
        try {
            return Output.save(context, fileName(report), "application/pdf", data);
        } catch (Throwable t) {
            Log.w(TAG, "No se pudo guardar el PDF", t);
            return null;
        }
    }

    /**
     * El PDF en memoria. Se separa de {@link #export} para poder guardarlo
     * y compartirlo generándolo una sola vez.
     */
    public static byte[] bytes(Report report) {
        PdfDocument document = new PdfDocument();
        try {
            PdfDocument.PageInfo info =
                    new PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create();
            PdfDocument.Page page = document.startPage(info);
            draw(page.getCanvas(), report);
            document.finishPage(page);

            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            document.writeTo(buffer);
            return buffer.toByteArray();
        } catch (Throwable t) {
            Log.w(TAG, "No se pudo generar el PDF", t);
            return null;
        } finally {
            try {
                document.close();
            } catch (Throwable ignored) {
                // nada que hacer
            }
        }
    }

    public static String fileName(Report report) {
        String prefix = report.period == Report.DAY ? "dia"
                : report.period == Report.WEEK ? "semana" : "mes";
        String stamp = new SimpleDateFormat("yyyy-MM-dd", Dates.ES).format(new Date());
        return "stepstreak_" + prefix + "_" + stamp + ".pdf";
    }

    private static void draw(Canvas canvas, Report report) {
        NumberFormat numbers = NumberFormat.getIntegerInstance(Dates.ES);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        canvas.drawColor(Color.WHITE);

        paint.setColor(ACCENT);
        canvas.drawRect(0, 0, PAGE_W, 6, paint);

        paint.setColor(MUTED);
        paint.setTextSize(9);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paint.setLetterSpacing(0.14f);
        canvas.drawText("STEP STREAK", M, 40, paint);
        paint.setLetterSpacing(0f);

        paint.setColor(INK);
        paint.setTextSize(25);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText(report.title, M, 82, paint);

        paint.setColor(MUTED);
        paint.setTextSize(11);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        canvas.drawText(report.subtitle, M, 103, paint);

        String generated = "Generado el "
                + new SimpleDateFormat("dd/MM/yyyy HH:mm", Dates.ES).format(new Date());
        paint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(generated, PAGE_W - M, 103, paint);
        paint.setTextAlign(Paint.Align.LEFT);

        paint.setColor(LINE);
        paint.setStrokeWidth(1);
        canvas.drawLine(M, 118, PAGE_W - M, 118, paint);

        float cardTop = 138;
        float cardHeight = 76;
        float gap = 14;
        float cardWidth = (PAGE_W - 2 * M - gap) / 2f;

        drawStatCard(canvas, M, cardTop, cardWidth, cardHeight,
                "TOTAL DEL PERÍODO", numbers.format(report.total) + " pasos");
        drawStatCard(canvas, M + cardWidth + gap, cardTop, cardWidth, cardHeight,
                "PROMEDIO", numbers.format(report.average) + " pasos");

        float detailY = cardTop + cardHeight + 24;

        paint.setColor(INK);
        paint.setTextSize(11);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        String best = TextUtils.isEmpty(report.bestLabel)
                ? "Mejor día: sin datos suficientes"
                : "Mejor día: " + report.bestLabel;
        canvas.drawText(best, M, detailY, paint);

        if (report.streak > 0) {
            paint.setColor(ACCENT);
            paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            paint.setTextAlign(Paint.Align.RIGHT);
            String streak = report.streak == 1
                    ? "Racha actual: 1 día"
                    : "Racha actual: " + report.streak + " días";
            canvas.drawText(streak, PAGE_W - M, detailY, paint);
            paint.setTextAlign(Paint.Align.LEFT);
        }

        paint.setColor(MUTED);
        paint.setTextSize(9);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        canvas.drawText("DETALLE", M, 250, paint);

        drawChart(canvas, report, 268f, 648f);

        paint.setColor(LINE);
        paint.setStrokeWidth(1);
        canvas.drawLine(M, 712, PAGE_W - M, 712, paint);

        paint.setColor(INK);
        paint.setTextSize(12);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("Creado por Sentido Digital", PAGE_W / 2f, 742, paint);

        paint.setColor(MUTED);
        paint.setTextSize(9);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        canvas.drawText("Step Streak · conteo de pasos por minuto",
                PAGE_W / 2f, 760, paint);
        paint.setTextAlign(Paint.Align.LEFT);
    }

    private static void drawStatCard(Canvas canvas, float left, float top,
                                     float width, float height,
                                     String label, String value) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        RectF rect = new RectF(left, top, left + width, top + height);

        paint.setColor(CARD);
        canvas.drawRoundRect(rect, 10, 10, paint);

        paint.setColor(MUTED);
        paint.setTextSize(8.5f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paint.setLetterSpacing(0.12f);
        canvas.drawText(label, left + 16, top + 26, paint);
        paint.setLetterSpacing(0f);

        paint.setColor(INK);
        paint.setTextSize(20);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText(value, left + 16, top + 56, paint);
    }

    private static void drawChart(Canvas canvas, Report report, float top, float bottom) {
        if (report.values == null || report.values.length == 0) {
            return;
        }

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(0xFFE6ECF2);
        paint.setStrokeWidth(1);
        for (int i = 0; i <= 3; i++) {
            float y = bottom - (bottom - top) * i / 3f;
            canvas.drawLine(M, y, PAGE_W - M, y, paint);
        }

        int n = report.values.length;
        int max = 1;
        for (int value : report.values) {
            if (value > max) {
                max = value;
            }
        }

        float usable = PAGE_W - 2 * M;
        float slot = usable / n;
        float barWidth = Math.min(slot * 0.62f, 24f);

        Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
        bar.setColor(ACCENT);

        Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
        label.setColor(MUTED);
        label.setTextSize(7.5f);
        label.setTextAlign(Paint.Align.CENTER);

        boolean dense = report.labels != null;
        if (dense) {
            for (String text : report.labels) {
                if (text == null || text.length() == 0) {
                    dense = false;
                    break;
                }
            }
        }
        int skip = (dense && slot < 17) ? 2 : 1;

        RectF rect = new RectF();
        for (int i = 0; i < n; i++) {
            float cx = M + slot * i + slot / 2f;
            int value = report.values[i];
            if (value <= 0) {
                rect.set(cx - barWidth / 2f, bottom - 1.5f, cx + barWidth / 2f, bottom);
            } else {
                float height = (bottom - top) * Math.min(1f, value / (float) max);
                if (height < 3f) {
                    height = 3f;
                }
                rect.set(cx - barWidth / 2f, bottom - height, cx + barWidth / 2f, bottom);
            }
            canvas.drawRoundRect(rect, 3, 3, bar);

            if (report.labels != null && i < report.labels.length) {
                String text = report.labels[i];
                if (text != null && text.length() > 0 && i % skip == 0) {
                    canvas.drawText(text, cx, bottom + 14, label);
                }
            }
        }

        Paint caption = new Paint(Paint.ANTI_ALIAS_FLAG);
        caption.setColor(MUTED);
        caption.setTextSize(8);
        caption.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText("máx. " + NumberFormat.getIntegerInstance(Dates.ES).format(max),
                PAGE_W - M, top - 8, caption);
    }
}
