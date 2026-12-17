package com.sentidodigital.stepstreak;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

/**
 * Gráfico de barras simple: sirve para las 24 horas del día,
 * los 7 días de la semana o los días del mes.
 * Al tocar una barra queda marcada y se avisa qué posición se eligió.
 */
public class BarChartView extends View {

    public interface OnPickListener {
        void onPick(int index);
    }

    private static final int COL_GRID = 0xFF1F2831;
    private static final int COL_EMPTY = 0xFF232D38;
    private static final int COL_MUTED = 0xFF7A8794;
    private static final int COL_SELECTED = 0xFFE8EEF4;

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint emptyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selectedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private int[] values = new int[0];
    private String[] labels = new String[0];
    private int selected = -1;
    private OnPickListener pickListener;

    private float density;
    private float scaledDensity;
    private int accent = 0xFFA3E635;
    private int accentSoft = 0xFFC6F082;

    public BarChartView(Context context) {
        super(context);
        init();
    }

    public BarChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public BarChartView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        init();
    }

    private void init() {
        density = getResources().getDisplayMetrics().density;
        scaledDensity = getResources().getDisplayMetrics().scaledDensity;

        gridPaint.setColor(COL_GRID);
        gridPaint.setStrokeWidth(dp(1));

        emptyPaint.setColor(COL_EMPTY);

        labelPaint.setColor(COL_MUTED);
        labelPaint.setTextSize(sp(10));
        labelPaint.setTextAlign(Paint.Align.CENTER);

        selectedPaint.setStyle(Paint.Style.STROKE);
        selectedPaint.setStrokeWidth(dp(1.6f));
        selectedPaint.setColor(COL_SELECTED);

        applyPalette();
    }

    /** Relee el color de acento guardado y repinta las barras. */
    public void refreshPalette() {
        applyPalette();
        invalidate();
    }

    private void applyPalette() {
        accent = Palette.accent(getContext());
        accentSoft = Palette.soft(getContext());
        int height = getHeight();
        if (height > 0) {
            buildShader(height);
        }
    }

    private void buildShader(int height) {
        barPaint.setShader(new LinearGradient(
                0, 0, 0, height,
                accent, accentSoft,
                Shader.TileMode.CLAMP));
    }

    public void setData(int[] values, String[] labels) {
        this.values = values == null ? new int[0] : values;
        this.labels = labels == null ? new String[0] : labels;
        this.selected = -1;
        requestLayout();
        invalidate();
    }

    public void setOnPickListener(OnPickListener listener) {
        this.pickListener = listener;
    }

    public void clearSelection() {
        if (selected != -1) {
            selected = -1;
            invalidate();
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        if (height <= 0 || height == Integer.MAX_VALUE) {
            height = (int) dp(190);
        }
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        buildShader(h);
    }

    private int indexAt(float x) {
        int n = values.length;
        if (n == 0 || getWidth() == 0) {
            return -1;
        }
        float padH = dp(2);
        float slot = (getWidth() - padH * 2) / n;
        if (slot <= 0) {
            return -1;
        }
        int index = (int) ((x - padH) / slot);
        if (index < 0) {
            index = 0;
        }
        if (index >= n) {
            index = n - 1;
        }
        return index;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            int index = indexAt(event.getX());
            if (index >= 0 && index != selected) {
                selected = index;
                invalidate();
                if (pickListener != null) {
                    pickListener.onPick(index);
                }
            }
            return true;
        }
        if (action == MotionEvent.ACTION_UP) {
            performClick();
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int n = values.length;
        if (n == 0) {
            return;
        }

        float width = getWidth();
        float height = getHeight();
        float padH = dp(2);
        float top = dp(8);
        float bottom = height - dp(20);

        int max = 1;
        for (int v : values) {
            if (v > max) {
                max = v;
            }
        }

        for (int i = 0; i <= 3; i++) {
            float y = bottom - (bottom - top) * i / 3f;
            canvas.drawLine(padH, y, width - padH, y, gridPaint);
        }

        float slot = (width - padH * 2) / n;
        float barWidth = Math.min(slot * 0.62f, dp(26));
        float radius = barWidth / 3f;

        for (int i = 0; i < n; i++) {
            float cx = padH + slot * i + slot / 2f;

            if (values[i] <= 0) {
                rect.set(cx - barWidth / 2f, bottom - dp(2), cx + barWidth / 2f, bottom);
                canvas.drawRoundRect(rect, dp(1), dp(1), emptyPaint);
                rect.set(cx - barWidth / 2f, bottom - dp(6), cx + barWidth / 2f, bottom);
                if (i == selected) {
                    canvas.drawRoundRect(rect, dp(1), dp(1), selectedPaint);
                }
                continue;
            }

            float barHeight = (bottom - top) * Math.min(1f, values[i] / (float) max);
            if (barHeight < radius) {
                barHeight = radius;
            }
            rect.set(cx - barWidth / 2f, bottom - barHeight, cx + barWidth / 2f, bottom);
            canvas.drawRoundRect(rect, radius, radius, barPaint);

            if (i == selected) {
                canvas.drawRoundRect(rect, radius, radius, selectedPaint);
            }
        }

        boolean dense = true;
        for (String label : labels) {
            if (label == null || label.length() == 0) {
                dense = false;
                break;
            }
        }
        int skip = (dense && slot < dp(16)) ? 2 : 1;

        for (int i = 0; i < n && i < labels.length; i++) {
            String label = labels[i];
            if (label == null || label.length() == 0) {
                continue;
            }
            if (i % skip != 0 && i != selected) {
                continue;
            }
            float cx = padH + slot * i + slot / 2f;
            labelPaint.setColor(i == selected ? COL_SELECTED : COL_MUTED);
            canvas.drawText(label, cx, height - dp(4), labelPaint);
        }
        labelPaint.setColor(COL_MUTED);
    }

    private float dp(float value) {
        return value * density;
    }

    private float sp(float value) {
        return value * scaledDensity;
    }
}
