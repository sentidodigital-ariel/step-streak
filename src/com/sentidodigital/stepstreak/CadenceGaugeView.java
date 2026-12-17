package com.sentidodigital.stepstreak;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * Barra de cadencia dividida en zonas de intensidad.
 * Se llena hasta el ritmo actual y marca la posición exacta.
 *
 * Los cortes no son decorativos: 100 pasos/min es el umbral que se
 * usa para considerar una caminata de intensidad moderada.
 */
public class CadenceGaugeView extends View {

    public static final int ZONE_REST = 0;
    public static final int ZONE_WALK = 1;
    public static final int ZONE_BRISK = 2;
    public static final int ZONE_FAST = 3;

    private static final float MAX = 180f;
    private static final float[] LIMITS = {0f, 60f, 100f, 130f, 180f};
    private static final int COL_REST = 0xFF3A4A59;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final int[] colors = new int[4];

    private int rate = 0;
    private float density;

    public CadenceGaugeView(Context context) {
        super(context);
        init();
    }

    public CadenceGaugeView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        density = getResources().getDisplayMetrics().density;
        applyPalette();
    }

    /** Relee el color de acento guardado y repinta la barra. */
    public void refreshPalette() {
        applyPalette();
        invalidate();
    }

    private void applyPalette() {
        colors[0] = COL_REST;
        colors[1] = Palette.soft(getContext());
        colors[2] = Palette.accent(getContext());
        colors[3] = Palette.ORANGE;
    }

    public void setRate(int value) {
        if (rate == value) {
            return;
        }
        rate = value;
        invalidate();
    }

    public static int zoneOf(int stepsPerMinute) {
        if (stepsPerMinute >= 130) {
            return ZONE_FAST;
        }
        if (stepsPerMinute >= 100) {
            return ZONE_BRISK;
        }
        if (stepsPerMinute >= 60) {
            return ZONE_WALK;
        }
        return ZONE_REST;
    }

    public static int zoneColor(Context context, int zone) {
        switch (zone) {
            case ZONE_WALK:
                return Palette.soft(context);
            case ZONE_BRISK:
                return Palette.accent(context);
            case ZONE_FAST:
                return Palette.ORANGE;
            default:
                return Palette.MUTED;
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = (int) (12 * density);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float width = getWidth();
        float height = getHeight();
        float radius = height / 2f;
        float gap = dp(3);

        canvas.save();
        canvas.clipRect(0, 0, width, height);

        for (int i = 0; i < 4; i++) {
            float from = LIMITS[i] / MAX * width;
            float to = LIMITS[i + 1] / MAX * width;

            rect.set(from + (i == 0 ? 0 : gap / 2f), 0,
                    to - (i == 3 ? 0 : gap / 2f), height);

            paint.setColor(colors[i]);
            paint.setAlpha(48);
            canvas.drawRoundRect(rect, radius, radius, paint);

            float filled = Math.min(1f, Math.max(0f,
                    (rate - LIMITS[i]) / (LIMITS[i + 1] - LIMITS[i])));
            if (filled > 0f) {
                float end = from + (to - from) * filled;
                rect.set(from + (i == 0 ? 0 : gap / 2f), 0,
                        Math.max(from + radius, end), height);
                paint.setColor(colors[i]);
                paint.setAlpha(255);
                canvas.drawRoundRect(rect, radius, radius, paint);
            }
        }

        canvas.restore();

        // Marcador de posición.
        float markerX = Math.min(width - dp(2), Math.max(dp(2), rate / MAX * width));
        paint.setColor(0xFFFFFFFF);
        paint.setAlpha(230);
        canvas.drawRoundRect(markerX - dp(1.5f), 0, markerX + dp(1.5f), height,
                dp(1.5f), dp(1.5f), paint);
    }

    private float dp(float value) {
        return value * density;
    }
}
