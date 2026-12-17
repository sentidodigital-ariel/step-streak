package com.sentidodigital.stepstreak;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    private static final int REQ_PERMISSIONS = 110;

    private RingView ring;
    private TextView rateValue;
    private TextView kmhValue;
    private TextView zoneLabel;
    private TextView avgLine;
    private TextView distanceLine;
    private TextView floorsLine;
    private TextView streakChip;
    private TextView btnToggle;
    private TextView statusLine;
    private CadenceGaugeView gauge;

    private int goal = Prefs.DEFAULT_GOAL;
    private float stride = Prefs.DEFAULT_STRIDE_CM / 100f;
    private boolean ultra = false;
    private boolean hasBarometer = false;
    private Streak streak = Streak.empty();
    private GradientDrawable primaryBackground;

    private final NumberFormat numbers = NumberFormat.getIntegerInstance(Dates.ES);
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable refresh = new Runnable() {
        @Override
        public void run() {
            updateUi();
            handler.postDelayed(this, 500L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(Palette.themeRes(this));
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        ultra = Edition.isUltra(this);
        hasBarometer = Edition.hasBarometer(this);
        if (ultra) {
            TextView title = (TextView) findViewById(R.id.appTitle);
            title.setText(R.string.app_name_upper_ultra);
        }

        ring = (RingView) findViewById(R.id.ring);
        rateValue = (TextView) findViewById(R.id.rateValue);
        kmhValue = (TextView) findViewById(R.id.kmhValue);
        zoneLabel = (TextView) findViewById(R.id.zoneLabel);
        avgLine = (TextView) findViewById(R.id.avgLine);
        distanceLine = (TextView) findViewById(R.id.distanceLine);
        floorsLine = (TextView) findViewById(R.id.floorsLine);
        floorsLine.setVisibility(ultra ? View.VISIBLE : View.GONE);
        streakChip = (TextView) findViewById(R.id.streakChip);
        btnToggle = (TextView) findViewById(R.id.btnToggle);
        statusLine = (TextView) findViewById(R.id.statusLine);
        gauge = (CadenceGaugeView) findViewById(R.id.gauge);

        ImageView settings = (ImageView) findViewById(R.id.btnSettings);
        settings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });

        findViewById(R.id.btnHistory).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, HistoryActivity.class));
            }
        });

        btnToggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (StepService.running) {
                    stopService(new Intent(MainActivity.this, StepService.class));
                    handler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            updateUi();
                        }
                    }, 250L);
                } else {
                    beginCounting();
                }
            }
        });

        reload();
        updateUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyPalette();
        reload();
        handler.removeCallbacks(refresh);
        handler.post(refresh);
    }

    /** Aplica el color de acento guardado a los elementos con color propio. */
    private void applyPalette() {
        int accent = Palette.accent(this);
        streakChip.setTextColor(accent);
        kmhValue.setTextColor(Palette.soft(this));
        if (ultra) {
            floorsLine.setTextColor(Palette.soft(this));
        }
        primaryBackground = Palette.primaryBackground(this);
        ring.refreshPalette();
        gauge.refreshPalette();
        updateUi();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(refresh);
    }

    private boolean hasStepSensor() {
        return getPackageManager().hasSystemFeature(PackageManager.FEATURE_SENSOR_STEP_COUNTER);
    }

    private void beginCounting() {
        if (!hasStepSensor()) {
            Toast.makeText(this, R.string.status_no_sensor, Toast.LENGTH_LONG).show();
            return;
        }
        if (!hasPermissions()) {
            if (activityPermissionBlocked()) {
                showPermissionDialog();
            } else {
                Prefs.setPermissionAsked(this, true);
                requestPermissions(neededPermissions(), REQ_PERMISSIONS);
            }
            return;
        }

        Intent service = new Intent(this, StepService.class)
                .setAction(StepService.ACTION_START);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(service);
            } else {
                startService(service);
            }
        } catch (Throwable t) {
            Toast.makeText(this, "No se pudo iniciar el conteo", Toast.LENGTH_LONG).show();
        }

        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                updateUi();
            }
        }, 500L);
    }

    private String[] neededPermissions() {
        List<String> list = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            list.add(Manifest.permission.ACTIVITY_RECOGNITION);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        return list.toArray(new String[0]);
    }

    private boolean hasPermissions() {
        for (String permission : neededPermissions()) {
            if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_PERMISSIONS) {
            return;
        }
        if (hasPermissions()) {
            beginCounting();
        } else if (activityPermissionBlocked()) {
            showPermissionDialog();
            updateUi();
        } else {
            Toast.makeText(this, R.string.status_need_permission, Toast.LENGTH_LONG).show();
            updateUi();
        }
    }

    /**
     * Android deja de mostrar el diálogo después de dos rechazos. Cuando eso
     * pasó, pedir el permiso otra vez no hace nada: hay que mandar al usuario
     * a los ajustes de la app.
     */
    private boolean activityPermissionBlocked() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return false;
        }
        if (checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)
                == PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return Prefs.permissionAsked(this)
                && !shouldShowRequestPermissionRationale(
                        Manifest.permission.ACTIVITY_RECOGNITION);
    }

    private void showPermissionDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.permission_title)
                .setMessage(R.string.permission_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.permission_open,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                openAppSettings();
                            }
                        })
                .show();
    }

    private void openAppSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName())));
        } catch (Throwable t) {
            Toast.makeText(this, R.string.status_need_permission, Toast.LENGTH_LONG).show();
        }
    }

    /** Relee ajustes, total del día y racha. */
    private void reload() {
        goal = Prefs.goal(this);
        stride = Prefs.strideMeters(this);

        final int currentGoal = goal;
        final boolean readFloors = ultra && hasBarometer;
        new Thread(new Runnable() {
            @Override
            public void run() {
                int today = 0;
                int floors = 0;
                Streak result = Streak.empty();
                Store store = new Store(MainActivity.this);
                try {
                    today = store.dayTotal(Dates.todayKey());
                    if (readFloors) {
                        floors = store.dayFloors(Dates.todayKey());
                    }
                    result = Streak.compute(
                            store.totalsBetween(Streak.windowStartKey(), Dates.todayKey()),
                            currentGoal);
                } catch (Throwable ignored) {
                    // se mantienen los valores anteriores
                } finally {
                    store.close();
                }

                final int todayValue = today;
                final int floorsValue = floors;
                final Streak computed = result;

                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        streak = computed;
                        if (!StepService.running) {
                            StepService.today = todayValue;
                            if (ultra) {
                                StepService.todayFloors = floorsValue;
                            }
                        }
                        updateStreakChip();
                        updateUi();
                    }
                });

                StepWidget.update(MainActivity.this);
            }
        }).start();
    }

    private void updateStreakChip() {
        if (streak.current <= 0) {
            streakChip.setText(R.string.streak_none);
        } else if (streak.current == 1) {
            streakChip.setText(R.string.streak_one);
        } else {
            streakChip.setText(getString(R.string.streak_many, streak.current));
        }
    }

    private String zoneText(int zone) {
        switch (zone) {
            case CadenceGaugeView.ZONE_WALK:
                return getString(R.string.zone_walk);
            case CadenceGaugeView.ZONE_BRISK:
                return getString(R.string.zone_brisk);
            case CadenceGaugeView.ZONE_FAST:
                return getString(R.string.zone_fast);
            default:
                return getString(R.string.zone_rest);
        }
    }

    private void updateUi() {
        boolean tracking = StepService.running;
        boolean noSensor = !hasStepSensor();

        int today = StepService.today;
        int rate = StepService.rate;
        int average = StepService.rateAvg;

        ring.setSteps(today, goal);

        int zone = CadenceGaugeView.zoneOf(rate);
        rateValue.setText(numbers.format(rate));
        kmhValue.setText(String.format(Dates.ES, "%.1f", rate * stride * 0.06f));
        gauge.setRate(rate);
        zoneLabel.setText(zoneText(zone));
        zoneLabel.setTextColor(CadenceGaugeView.zoneColor(this, zone));
        avgLine.setText(getString(R.string.avg_minute_fmt, numbers.format(average)));
        distanceLine.setText(getString(R.string.distance_fmt,
                String.format(Dates.ES, "%.1f", today * stride / 1000f)));

        if (ultra) {
            if (hasBarometer) {
                int floors = StepService.todayFloors;
                if (floors == 1) {
                    floorsLine.setText(R.string.floors_today_one);
                } else {
                    floorsLine.setText(getString(R.string.floors_today_many,
                            numbers.format(floors)));
                }
            } else {
                floorsLine.setText(R.string.floors_unavailable);
            }
        }

        if (tracking) {
            btnToggle.setText(R.string.stop_counting);
            btnToggle.setTextColor(getColor(R.color.text));
            btnToggle.setBackgroundResource(R.drawable.btn_ghost);
        } else {
            btnToggle.setText(R.string.start_counting);
            btnToggle.setTextColor(getColor(R.color.bg));
            if (primaryBackground == null) {
                primaryBackground = Palette.primaryBackground(this);
            }
            btnToggle.setBackground(primaryBackground);
        }

        if (noSensor) {
            btnToggle.setAlpha(0.45f);
            statusLine.setText(R.string.status_no_sensor);
        } else {
            btnToggle.setAlpha(1f);
            statusLine.setText(tracking ? R.string.status_running : R.string.status_idle);
        }
    }
}
