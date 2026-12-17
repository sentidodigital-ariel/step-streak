package com.sentidodigital.stepstreak;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import java.text.NumberFormat;

/**
 * Anillo de progreso con los pasos del día en el centro.
 * Dibujado a mano para no depender de librerías externas.
 */
public class RingView extends View {

    private static final float START_ANGLE = 135f;
    private static final float SWEEP_ANGLE = 270f;

    private static final int COL_TEXT = 0xFFE8EEF4;
    private static final int COL_MUTED = 0xFF7A8794;
    private static final int COL_TRACK = 0xFF232D38;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint goalPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();

    private final NumberFormat numbers = NumberFormat.getIntegerInstance(Dates.ES);

    private int steps = 0;
    private int goal = 8000;
    private float density;
    private float scaledDensity;
    private int accent = 0xFFA3E635;
    private int accentSoft = 0xFFC6F082;
    private float centerX;
    private float centerY;
    private float radius;

    public RingView(Context context) {
        super(context);
        init();
    }

    public RingView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public RingView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        init();
    }

    private void init() {
        density = getResources().getDisplayMetrics().density;
        scaledDensity = getResources().getDisplayMetrics().scaledDensity;

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(dp(18));
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setColor(COL_TRACK);

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(dp(18));
        ringPaint.setStrokeCap(Paint.Cap.ROUND);

        valuePaint.setColor(COL_TEXT);
        valuePaint.setTextSize(sp(58));
        valuePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        valuePaint.setTextAlign(Paint.Align.CENTER);

        labelPaint.setColor(COL_MUTED);
        labelPaint.setTextSize(sp(14));
        labelPaint.setTextAlign(Paint.Align.CENTER);

        goalPaint.setColor(COL_MUTED);
        goalPaint.setTextSize(sp(12));
        goalPaint.setLetterSpacing(0.06f);
        goalPaint.setTextAlign(Paint.Align.CENTER);

        applyPalette();
    }

    /** Relee el color de acento guardado y repinta el anillo. */
    public void refreshPalette() {
        applyPalette();
        invalidate();
    }

    private void applyPalette() {
        accent = Palette.accent(getContext());
        accentSoft = Palette.soft(getContext());
        if (radius > 0) {
            ringPaint.setShader(new LinearGradient(
                    centerX - radius, centerY + radius,
                    centerX + radius, centerY - radius,
                    new int[]{accent, Palette.blend(accent, accentSoft, 0.45f), accentSoft},
                    new float[]{0f, 0.55f, 1f},
                    Shader.TileMode.CLAMP));
        }
    }

    public void setSteps(int steps, int goal) {
        if (this.steps == steps && this.goal == goal) {
            return;
        }
        this.steps = steps;
        this.goal = Math.max(1, goal);
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        if (width <= 0) {
            width = (int) (320 * density);
        }
        int height = (int) Math.min(width, 330 * density);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        centerX = w / 2f;
        centerY = h / 2f;
        radius = Math.min(w, h) / 2f - dp(18) / 2f - dp(6);
        oval.set(centerX - radius, centerY - radius, centerX + radius, centerY + radius);
        applyPalette();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        canvas.drawArc(oval, START_ANGLE, SWEEP_ANGLE, false, trackPaint);

        float progress = Math.min(1f, steps / (float) goal);
        if (progress > 0.002f) {
            canvas.drawArc(oval, START_ANGLE, SWEEP_ANGLE * progress, false, ringPaint);
        }

        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float base = cy + valuePaint.getTextSize() * 0.34f;

        canvas.drawText(numbers.format(steps), cx, base, valuePaint);
        canvas.drawText("pasos hoy", cx, base + sp(22), labelPaint);
        canvas.drawText("meta " + numbers.format(goal), cx,
                base - valuePaint.getTextSize() - dp(2), goalPaint);
    }

    private float dp(float value) {
        return value * density;
    }

    private float sp(float value) {
        return value * scaledDensity;
    }
}
