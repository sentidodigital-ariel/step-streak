package com.sentidodigital.stepstreak;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Servicio en primer plano que escucha el sensor de pasos del
 * dispositivo. Sigue funcionando con la pantalla apagada.
 *
 * El sensor TYPE_STEP_COUNTER entrega un acumulado desde el arranque,
 * así que se trabaja con diferencias entre lecturas. Cada 15 segundos
 * lo acumulado se vuelca a la base para no perder pasos si el sistema
 * cierra el proceso.
 *
 * Se mantienen dos medidas distintas:
 *  - rate:    cadencia instantánea (ventana corta, suavizada) para el velocímetro.
 *  - rateAvg: pasos reales del último minuto, más estable.
 */
public class StepService extends Service implements SensorEventListener {

    private static final String TAG = "StepStreak";

    public static final String ACTION_START = "com.sentidodigital.stepstreak.action.START";
    public static final String ACTION_STOP = "com.sentidodigital.stepstreak.action.STOP";

    public static final String CHANNEL_ID = "stepstreak_tracking";
    public static final int NOTIF_ID = 1101;

    public static final String PREFS = "stepstreak";
    public static final String KEY_AUTOSTART = "auto_start";

    private static final long WINDOW_MS = 60_000L;
    private static final long LIVE_WINDOW_MS = 20_000L;
    private static final float LIVE_FACTOR = 60f / 20f;
    private static final long FLUSH_MS = 15_000L;

    // Estado compartido con la interfaz (mismo proceso).
    public static volatile int rate = 0;
    public static volatile int rateAvg = 0;
    public static volatile int today = 0;
    public static volatile int todayFloors = 0;
    public static volatile boolean running = false;
    public static volatile boolean sensorAvailable = true;
    public static volatile boolean detectorActive = false;
    public static volatile boolean barometerActive = false;

    private SensorManager sensorManager;
    private Sensor sensor;
    private Sensor detector;
    private Sensor pressure;
    private boolean ultra;
    private ElevationTracker elevation;
    private Handler handler;
    private ExecutorService io;
    private Store store;

    private float baseline = -1f;
    private float smoothed = 0f;
    private int pending = 0;
    private int pendingFloors = 0;
    private long lastDetectorAt = 0L;
    private int lastNotifiedRate = -1;
    private int lastNotifiedToday = -1;

    private PendingIntent openIntent;
    private PendingIntent stopIntent;

    private final RateWindow window = new RateWindow(WINDOW_MS);
    private final RateWindow liveWindow = new RateWindow(LIVE_WINDOW_MS);

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            long now = System.currentTimeMillis();

            int raw = Math.round(liveWindow.stepsInWindow(now) * LIVE_FACTOR);
            smoothed += (raw - smoothed) * 0.35f;
            if (raw == 0 && smoothed < 0.7f) {
                smoothed = 0f;
            }
            rate = Math.round(smoothed);
            rateAvg = window.stepsInWindow(now);

            updateNotificationIfNeeded();
            handler.postDelayed(this, 1000L);
        }
    };

    private final Runnable flusher = new Runnable() {
        @Override
        public void run() {
            flush();
            handler.postDelayed(this, FLUSH_MS);
        }
    };

    /** Con la pantalla apagada no hay a quién mostrarle el ritmo. */
    private final BroadcastReceiver screenReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null) {
                return;
            }
            if (Intent.ACTION_SCREEN_ON.equals(intent.getAction())) {
                handler.removeCallbacks(ticker);
                handler.post(ticker);
            } else if (Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) {
                handler.removeCallbacks(ticker);
                rate = 0;
                smoothed = 0f;
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        handler = new Handler(Looper.getMainLooper());
        io = Executors.newSingleThreadExecutor();
        store = new Store(this);

        createChannel();

        openIntent = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        stopIntent = PendingIntent.getService(this, 1,
                new Intent(this, StepService.class).setAction(ACTION_STOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        try {
            startForeground(NOTIF_ID, buildNotification("Contando pasos en segundo plano"));
        } catch (Throwable t) {
            Log.w(TAG, "No se pudo pasar a primer plano", t);
        }

        running = true;

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        sensor = sensorManager == null
                ? null
                : sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        sensorAvailable = sensor != null;

        // La edición Ultra suma el detector de pasos y el barómetro cuando el
        // teléfono los tiene; la estándar se queda solo con el podómetro.
        ultra = Edition.isUltra(this);
        if (ultra && sensorManager != null) {
            detector = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
            pressure = sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE);
            elevation = new ElevationTracker();
        }

        if (ultra) {
            todayFloors = 0;
        }
        io.execute(new Runnable() {
            @Override
            public void run() {
                today = store.dayTotal(Dates.todayKey());
                if (ultra) {
                    todayFloors = store.dayFloors(Dates.todayKey());
                }
            }
        });

        registerScreenReceiver();
        handler.post(ticker);
        handler.postDelayed(flusher, FLUSH_MS);
    }

    private void registerScreenReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(screenReceiver, filter);
            }
        } catch (Throwable t) {
            Log.w(TAG, "No se pudo escuchar la pantalla", t);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }

        if (sensor == null) {
            running = false;
            stopSelf();
            return START_NOT_STICKY;
        }

        sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL);
        if (ultra) {
            if (detector != null) {
                detectorActive = sensorManager.registerListener(
                        this, detector, SensorManager.SENSOR_DELAY_NORMAL);
            }
            if (pressure != null) {
                barometerActive = sensorManager.registerListener(
                        this, pressure, SensorManager.SENSOR_DELAY_NORMAL);
            }
        }
        return START_STICKY;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.values == null || event.values.length == 0
                || event.sensor == null) {
            return;
        }
        int type = event.sensor.getType();
        long now = System.currentTimeMillis();

        if (type == Sensor.TYPE_STEP_DETECTOR) {
            if (!ultra) {
                return;
            }
            // Un evento por paso: el velocímetro reacciona al instante.
            lastDetectorAt = now;
            window.add(now, 1);
            liveWindow.add(now, 1);
            if (elevation != null) {
                elevation.onStep(now);
            }
            return;
        }

        if (type == Sensor.TYPE_PRESSURE) {
            if (!ultra || elevation == null) {
                return;
            }
            int floors = elevation.onPressure(event.values[0], now);
            if (floors > 0) {
                synchronized (this) {
                    pendingFloors += floors;
                    todayFloors += floors;
                }
            }
            return;
        }

        if (type != Sensor.TYPE_STEP_COUNTER) {
            return;
        }

        float raw = event.values[0];

        if (baseline < 0f) {
            baseline = raw;
            return;
        }

        int delta = (int) (raw - baseline);
        if (delta <= 0) {
            // El contador se reinició (reinicio del teléfono) o no hubo avance.
            baseline = raw;
            return;
        }
        baseline = raw;

        // Si el detector de pasos está funcionando, él alimenta el ritmo con
        // cada paso; así el contador no duplica esos mismos pasos en la ventana.
        boolean detectorWorking = ultra && detectorActive
                && now - lastDetectorAt <= 15_000L;
        if (!detectorWorking) {
            window.add(now, delta);
            liveWindow.add(now, delta);
        }
        if (elevation != null) {
            elevation.onStep(now);
        }
        synchronized (this) {
            pending += delta;
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No hace falta reaccionar.
    }

    private void flush() {
        final int steps;
        final int floors;
        synchronized (this) {
            steps = pending;
            pending = 0;
            floors = pendingFloors;
            pendingFloors = 0;
        }
        if (steps <= 0 && floors <= 0) {
            return;
        }
        final long ts = System.currentTimeMillis();
        io.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    if (steps > 0) {
                        store.addSteps(steps, ts);
                    }
                    if (floors > 0) {
                        store.addFloors(floors, ts);
                    }
                    String day = Dates.dayKey(ts);
                    int value = store.dayTotal(day);
                    if (value != today) {
                        today = value;
                        StepWidget.update(StepService.this);
                    }
                    if (ultra) {
                        int dbFloors = store.dayFloors(day);
                        synchronized (StepService.this) {
                            // Solo se recalibra si no entraron pisos nuevos mientras se guardaba.
                            if (pendingFloors == 0) {
                                todayFloors = dbFloors;
                            }
                        }
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "No se pudieron guardar los pasos", t);
                }
            }
        });
    }

    private void flushNow() {
        int steps;
        int floors;
        synchronized (this) {
            steps = pending;
            pending = 0;
            floors = pendingFloors;
            pendingFloors = 0;
        }
        if (steps <= 0 && floors <= 0) {
            return;
        }
        try {
            long ts = System.currentTimeMillis();
            if (steps > 0) {
                store.addSteps(steps, ts);
            }
            if (floors > 0) {
                store.addFloors(floors, ts);
            }
            String day = Dates.dayKey(ts);
            today = store.dayTotal(day);
            if (ultra) {
                todayFloors = store.dayFloors(day);
            }
        } catch (Throwable t) {
            Log.w(TAG, "No se pudieron guardar los pasos", t);
        }
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager nm =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                getString(R.string.channel_name),
                NotificationManager.IMPORTANCE_LOW);
        channel.setDescription(getString(R.string.channel_desc));
        channel.setShowBadge(false);
        nm.createNotificationChannel(channel);
    }

    private Notification buildNotification(String text) {
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(this, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(this);
        }

        int titleRes = Edition.isUltra(this)
                ? R.string.notif_title_ultra
                : R.string.notif_title;
        builder.setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(getString(titleRes))
                .setContentText(text)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setContentIntent(openIntent)
                .setPriority(Notification.PRIORITY_LOW)
                .addAction(0, getString(R.string.stop), stopIntent);

        return builder.build();
    }

    private void updateNotificationIfNeeded() {
        if (rate == lastNotifiedRate && today == lastNotifiedToday) {
            return;
        }
        lastNotifiedRate = rate;
        lastNotifiedToday = today;

        String text;
        if (rate > 0) {
            text = rate + " pasos/min · " + today + " hoy";
        } else {
            text = "Contando en segundo plano · " + today + " hoy";
        }

        NotificationManager nm =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            try {
                nm.notify(NOTIF_ID, buildNotification(text));
            } catch (Throwable t) {
                Log.w(TAG, "No se pudo actualizar la notificación", t);
            }
        }
    }

    @Override
    public void onDestroy() {
        running = false;
        rate = 0;
        rateAvg = 0;
        detectorActive = false;
        barometerActive = false;
        smoothed = 0f;

        if (sensorManager != null) {
            try {
                sensorManager.unregisterListener(this);
            } catch (Throwable ignored) {
                // sin problema
            }
        }
        try {
            unregisterReceiver(screenReceiver);
        } catch (Throwable ignored) {
            // no estaba registrado
        }
        if (handler != null) {
            handler.removeCallbacksAndMessages(null);
        }

        flushNow();

        if (io != null) {
            io.shutdown();
            io = null;
        }
        if (store != null) {
            store.close();
            store = null;
        }

        final Context context = getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                StepWidget.update(context);
            }
        }).start();

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
