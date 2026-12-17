package com.sentidodigital.stepstreak;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.NumberFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Map;

public class HistoryActivity extends Activity {

    private int period = Report.WEEK;
    private Report current;
    private boolean exporting;

    private TextView segDay;
    private TextView segWeek;
    private TextView segMonth;
    private TextView periodTitle;
    private TextView statTotal;
    private TextView statAverage;
    private TextView statBest;
    private TextView emptyNote;
    private TextView pickLabel;
    private TextView btnExport;
    private TextView btnCsv;
    private TextView btnShare;
    private FrameLayout chartBox;

    private final NumberFormat numbers = NumberFormat.getIntegerInstance(Dates.ES);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(Palette.themeRes(this));
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        segDay = (TextView) findViewById(R.id.segDay);
        segWeek = (TextView) findViewById(R.id.segWeek);
        segMonth = (TextView) findViewById(R.id.segMonth);
        periodTitle = (TextView) findViewById(R.id.periodTitle);
        statTotal = (TextView) findViewById(R.id.statTotal);
        statAverage = (TextView) findViewById(R.id.statAverage);
        statBest = (TextView) findViewById(R.id.statBest);
        emptyNote = (TextView) findViewById(R.id.emptyNote);
        pickLabel = (TextView) findViewById(R.id.pickLabel);
        btnExport = (TextView) findViewById(R.id.btnExport);
        btnCsv = (TextView) findViewById(R.id.btnCsv);
        btnShare = (TextView) findViewById(R.id.btnShare);
        chartBox = (FrameLayout) findViewById(R.id.chartBox);

        btnExport.setBackground(Palette.primaryBackground(this));
        btnExport.setTextColor(getColor(R.color.bg));

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        segDay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectPeriod(Report.DAY);
            }
        });
        segWeek.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectPeriod(Report.WEEK);
            }
        });
        segMonth.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectPeriod(Report.MONTH);
            }
        });

        btnExport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                export(true);
            }
        });
        btnCsv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                export(false);
            }
        });
        btnShare.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                share();
            }
        });

        selectPeriod(Report.WEEK);
    }

    private void selectPeriod(int value) {
        period = value;
        applySegments();
        load();
    }

    private void applySegments() {
        styleSegment(segDay, period == Report.DAY);
        styleSegment(segWeek, period == Report.WEEK);
        styleSegment(segMonth, period == Report.MONTH);
    }

    private void styleSegment(TextView view, boolean active) {
        view.setTextColor(getColor(active ? R.color.bg : R.color.muted));
        view.setTypeface(Typeface.create(Typeface.DEFAULT,
                active ? Typeface.BOLD : Typeface.NORMAL));
        view.setBackground(active ? Palette.pillBackground(this) : null);
    }

    private void load() {
        final int requested = period;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final Report report = build(requested);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (requested == period) {
                            render(report);
                        }
                    }
                });
            }
        }).start();
    }

    private Report build(int requested) {
        NumberFormat nf = NumberFormat.getIntegerInstance(Dates.ES);
        int goal = Prefs.goal(this);
        float stride = Prefs.strideMeters(this);

        Store store = new Store(this);
        try {
            Report report;
            if (requested == Report.DAY) {
                report = buildDay(store, nf);
            } else if (requested == Report.WEEK) {
                report = buildWeek(store, nf);
            } else {
                report = buildMonth(store, nf);
            }
            report.strideMeters = stride;
            report.streak = Streak.compute(
                    store.totalsBetween(Streak.windowStartKey(), Dates.todayKey()),
                    goal).current;
            return report;
        } finally {
            store.close();
        }
    }

    private Report buildDay(Store store, NumberFormat nf) {
        String day = Dates.todayKey();
        int[] hours = store.hourly(day);

        Report report = new Report();
        report.period = Report.DAY;
        report.values = hours;
        report.labels = new String[24];
        for (int i = 0; i < 24; i++) {
            report.labels[i] = (i % 3 == 0) ? i + "h" : "";
        }

        int total = 0;
        for (int value : hours) {
            total += value;
        }

        report.total = total;
        report.average = total;
        report.best = total;
        report.title = "Informe diario";
        report.subtitle = "Hoy · " + Dates.longDay(day);
        report.bestLabel = total > 0 ? nf.format(total) + " pasos" : null;
        report.days = null;
        report.daily = null;
        return report;
    }

    private Report buildWeek(Store store, NumberFormat nf) {
        List<String> days = Dates.lastDays(7);
        Map<String, Integer> totals =
                store.totalsBetween(days.get(0), days.get(days.size() - 1));

        Report report = new Report();
        report.period = Report.WEEK;
        report.values = new int[days.size()];
        report.labels = new String[days.size()];

        int total = 0;
        int best = 0;
        String bestDay = null;

        for (int i = 0; i < days.size(); i++) {
            String key = days.get(i);
            Integer stored = totals.get(key);
            int steps = stored == null ? 0 : stored;
            report.values[i] = steps;
            report.labels[i] = Dates.shortDay(key);
            total += steps;
            if (steps > best) {
                best = steps;
                bestDay = key;
            }
        }

        report.total = total;
        report.average = total / days.size();
        report.best = best;
        report.bestLabel = bestDay == null
                ? null
                : Dates.shortDay(bestDay) + " " + Dates.dayOfMonth(bestDay)
                + " · " + nf.format(best) + " pasos";
        report.title = "Informe semanal";
        report.subtitle = "Últimos 7 días · "
                + Dates.shortDay(days.get(0)) + " " + Dates.dayOfMonth(days.get(0))
                + " – "
                + Dates.shortDay(days.get(days.size() - 1)) + " "
                + Dates.dayOfMonth(days.get(days.size() - 1));
        report.days = days;
        report.daily = totals;
        return report;
    }

    private Report buildMonth(Store store, NumberFormat nf) {
        Calendar now = Calendar.getInstance();
        List<String> days = Dates.monthDays(now);
        Map<String, Integer> totals =
                store.totalsBetween(days.get(0), days.get(days.size() - 1));

        Report report = new Report();
        report.period = Report.MONTH;
        report.values = new int[days.size()];
        report.labels = new String[days.size()];

        int total = 0;
        int best = 0;
        String bestDay = null;

        for (int i = 0; i < days.size(); i++) {
            String key = days.get(i);
            Integer stored = totals.get(key);
            int steps = stored == null ? 0 : stored;
            report.values[i] = steps;
            report.labels[i] = String.valueOf(Dates.dayOfMonth(key));
            total += steps;
            if (steps > best) {
                best = steps;
                bestDay = key;
            }
        }

        report.total = total;
        report.average = total / Math.max(1, Dates.elapsedDaysInMonth(now));
        report.best = best;
        report.bestLabel = bestDay == null
                ? null
                : Dates.shortDay(bestDay) + " " + Dates.dayOfMonth(bestDay)
                + " · " + nf.format(best) + " pasos";
        report.title = "Informe mensual";
        report.subtitle = "Mes de " + Dates.monthName(now);
        report.days = days;
        report.daily = totals;
        return report;
    }

    private void render(Report report) {
        current = report;

        periodTitle.setText(report.subtitle);
        statTotal.setText(numbers.format(report.total));
        statAverage.setText(numbers.format(report.average));
        statBest.setText(report.bestLabel == null
                ? "Mejor día: sin datos suficientes"
                : "Mejor día: " + report.bestLabel);

        boolean empty = report.isEmpty();
        emptyNote.setVisibility(empty ? View.VISIBLE : View.GONE);
        emptyNote.setText(report.period == Report.DAY
                ? R.string.empty_day
                : R.string.empty_period);

        pickLabel.setText(R.string.pick_hint);
        pickLabel.setTextColor(getColor(R.color.muted));

        float alpha = empty ? 0.45f : 1f;
        btnExport.setAlpha(alpha);
        btnCsv.setAlpha(alpha);
        btnShare.setAlpha(alpha);

        chartBox.removeAllViews();

        if (report.period == Report.MONTH) {
            HeatmapView heatmap = new HeatmapView(this);
            heatmap.setData(report.days, report.daily);
            heatmap.setOnPickListener(new HeatmapView.OnPickListener() {
                @Override
                public void onPick(int index) {
                    showPick(index);
                }
            });
            chartBox.addView(heatmap, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
        } else {
            BarChartView chart = new BarChartView(this);
            chart.setData(report.values, report.labels);
            chart.setOnPickListener(new BarChartView.OnPickListener() {
                @Override
                public void onPick(int index) {
                    showPick(index);
                }
            });
            chartBox.addView(chart, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(190)));
        }
    }

    private void showPick(int index) {
        Report report = current;
        if (report == null || report.values == null
                || index < 0 || index >= report.values.length) {
            return;
        }

        int steps = report.values[index];
        String label;

        if (report.period == Report.DAY) {
            label = getString(R.string.pick_hour_fmt, pad(index), pad(index + 1));
        } else if (report.days != null && index < report.days.size()) {
            String key = report.days.get(index);
            label = Dates.shortDay(key) + " " + Dates.dayOfMonth(key);
        } else {
            label = String.valueOf(index + 1);
        }

        String km = String.format(Dates.ES, "%.2f",
                steps * report.strideMeters / 1000f);

        pickLabel.setText(getString(R.string.pick_fmt,
                label, numbers.format(steps), km));
        pickLabel.setTextColor(getColor(R.color.text));
    }

    private void export(final boolean pdf) {
        if (current == null || current.isEmpty() || exporting) {
            return;
        }
        exporting = true;

        final Report report = current;
        btnExport.setAlpha(0.5f);
        btnCsv.setAlpha(0.5f);
        if (pdf) {
            btnExport.setText(R.string.exporting);
        } else {
            btnCsv.setText(R.string.exporting);
        }

        new Thread(new Runnable() {
            @Override
            public void run() {
                final String message = pdf
                        ? PdfReport.export(HistoryActivity.this, report)
                        : CsvExport.export(HistoryActivity.this, report);

                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        exporting = false;
                        btnExport.setText(R.string.export_pdf);
                        btnCsv.setText(R.string.export_csv);

                        float alpha = current != null && current.isEmpty() ? 0.45f : 1f;
                        btnExport.setAlpha(alpha);
                        btnCsv.setAlpha(alpha);
                        btnShare.setAlpha(alpha);

                        Toast.makeText(HistoryActivity.this,
                                message == null
                                        ? "No se pudo generar el archivo"
                                        : message,
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
        }).start();
    }

    /**
     * Genera el PDF y abre el selector de Android para compartirlo.
     * No lo guarda en Descargas: si el usuario lo manda, no hace falta
     * dejar una copia; y si no lo manda, no ensucia la carpeta.
     */
    private void share() {
        if (current == null || current.isEmpty() || exporting) {
            return;
        }
        exporting = true;

        final Report report = current;
        btnShare.setAlpha(0.5f);
        btnShare.setText(R.string.exporting);

        new Thread(new Runnable() {
            @Override
            public void run() {
                Intent chooser = null;
                try {
                    byte[] data = PdfReport.bytes(report);
                    if (data != null) {
                        Uri uri = Share.prepare(HistoryActivity.this,
                                PdfReport.fileName(report), data);
                        chooser = Share.chooser(HistoryActivity.this, uri,
                                "application/pdf", report.title);
                    }
                } catch (Throwable ignored) {
                    chooser = null;
                }

                final Intent intent = chooser;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        exporting = false;
                        btnShare.setText(R.string.share_pdf);
                        btnShare.setAlpha(current != null && current.isEmpty() ? 0.45f : 1f);

                        if (intent == null) {
                            Toast.makeText(HistoryActivity.this,
                                    R.string.share_failed, Toast.LENGTH_LONG).show();
                            return;
                        }
                        try {
                            startActivity(intent);
                        } catch (Throwable t) {
                            Toast.makeText(HistoryActivity.this,
                                    R.string.share_failed, Toast.LENGTH_LONG).show();
                        }
                    }
                });
            }
        }).start();
    }

    private static String pad(int value) {
        return value < 10 ? "0" + value : String.valueOf(value);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}
