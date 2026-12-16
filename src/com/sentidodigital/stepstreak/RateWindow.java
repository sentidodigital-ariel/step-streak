package com.sentidodigital.stepstreak;

import java.util.ArrayDeque;
import java.util.Iterator;

/**
 * Ventana deslizante de 60 segundos.
 * Guarda cuántos pasos se detectaron en cada evento y descarta
 * lo que ya salió de la ventana. La suma resultante es el ritmo
 * en pasos por minuto.
 */
public class RateWindow {

    private static final class Sample {
        final long time;
        final int steps;

        Sample(long time, int steps) {
            this.time = time;
            this.steps = steps;
        }
    }

    private final long windowMs;
    private final ArrayDeque<Sample> samples = new ArrayDeque<>();

    public RateWindow(long windowMs) {
        this.windowMs = windowMs;
    }

    public synchronized void add(long time, int steps) {
        if (steps > 0) {
            samples.addLast(new Sample(time, steps));
        }
        prune(time);
    }

    public synchronized int stepsInWindow(long now) {
        prune(now);
        int total = 0;
        for (Sample s : samples) {
            total += s.steps;
        }
        return total;
    }

    public synchronized void clear() {
        samples.clear();
    }

    private void prune(long now) {
        while (!samples.isEmpty() && now - samples.peekFirst().time > windowMs) {
            samples.removeFirst();
        }
        // Protección extra: si por algún motivo quedan elementos viejos, se limpian.
        Iterator<Sample> it = samples.iterator();
        while (it.hasNext()) {
            if (now - it.next().time > windowMs) {
                it.remove();
            }
        }
    }
}
