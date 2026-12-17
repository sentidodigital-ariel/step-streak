package com.sentidodigital.stepstreak;

import android.hardware.SensorManager;

/**
 * Convierte lecturas del barómetro en pisos subidos.
 *
 * Solo cuenta mientras hay pasos recientes (así no confunde cambios de clima
 * ni viajes en ascensor) y exige 3 metros de ascenso por piso. Cuando el
 * usuario baja, la referencia acompaña la altura para que el próximo tramo
 * que suba se cuente desde el nuevo nivel.
 */
public class ElevationTracker {

    private static final float FLOOR_METERS = 3.0f;
    private static final long RECENT_STEP_MS = 20_000L;
    private static final float SMOOTH = 0.18f;
    private static final float DOWN_RESET_METERS = 1.2f;

    private float pressure = -1f;
    private float reference = Float.NaN;
    private long lastStepAt = 0L;

    public void onStep(long now) {
        lastStepAt = now;
    }

    /**
     * Procesa una lectura de presión en hPa.
     * Devuelve la cantidad de pisos nuevos detectados (0 si ninguno).
     */
    public int onPressure(float hPa, long now) {
        if (hPa <= 0f) {
            return 0;
        }
        if (pressure < 0f) {
            pressure = hPa;
        } else {
            pressure += (hPa - pressure) * SMOOTH;
        }

        float altitude = SensorManager.getAltitude(
                SensorManager.PRESSURE_STANDARD_ATMOSPHERE, pressure);

        if (Float.isNaN(reference)) {
            reference = altitude;
            return 0;
        }

        if (lastStepAt <= 0L || now - lastStepAt > RECENT_STEP_MS) {
            reference = altitude;
            return 0;
        }

        float diff = altitude - reference;

        if (diff >= FLOOR_METERS) {
            int floors = (int) (diff / FLOOR_METERS);
            reference += floors * FLOOR_METERS;
            return floors;
        }

        if (diff <= -DOWN_RESET_METERS) {
            reference = altitude;
        }

        return 0;
    }

    public void reset() {
        pressure = -1f;
        reference = Float.NaN;
        lastStepAt = 0L;
    }
}
