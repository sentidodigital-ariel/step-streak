package com.sentidodigital.stepstreak;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorManager;

/**
 * Distingue la edición Ultra (package ...ultra) de la versión estándar.
 * La Ultra aprovecha sensores extra cuando el teléfono los tiene:
 * detector de pasos para el velocímetro y barómetro para pisos subidos.
 */
public final class Edition {

    private Edition() {
    }

    public static boolean isUltra(Context context) {
        if (context == null) {
            return false;
        }
        String pkg = context.getPackageName();
        return pkg != null && pkg.endsWith(".ultra");
    }

    public static boolean hasSensor(Context context, int type) {
        if (context == null) {
            return false;
        }
        SensorManager manager = (SensorManager) context.getApplicationContext()
                .getSystemService(Context.SENSOR_SERVICE);
        return manager != null && manager.getDefaultSensor(type) != null;
    }

    public static boolean hasStepCounter(Context context) {
        return hasSensor(context, Sensor.TYPE_STEP_COUNTER);
    }

    public static boolean hasStepDetector(Context context) {
        return hasSensor(context, Sensor.TYPE_STEP_DETECTOR);
    }

    public static boolean hasBarometer(Context context) {
        return hasSensor(context, Sensor.TYPE_PRESSURE);
    }

    /** Texto para la tarjeta de Ajustes con los sensores disponibles en este teléfono. */
    public static String sensorSummary(Context context) {
        String yes = context.getString(R.string.sensor_yes);
        String no = context.getString(R.string.sensor_no);
        return context.getString(R.string.ultra_sensors_fmt,
                hasStepCounter(context) ? yes : no,
                hasStepDetector(context) ? yes : no,
                hasBarometer(context) ? yes : no);
    }
}
