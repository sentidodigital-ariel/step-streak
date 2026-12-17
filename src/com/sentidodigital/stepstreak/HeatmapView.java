package com.sentidodigital.stepstreak;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Calendario del mes con la intensidad de cada día según los pasos.
 * Cada celda se pinta más brillante cuanto mejor fue el día.
 */
public class HeatmapView extends View {

    public interface OnPickListener {
        void onPick(int index);
    }

    private static final String[] HEADERS = {"L", "M", "M", "J", "V", "S", "D"};

    private static final int COL_EMPTY = 0xFF1A222B;
    private static final int COL_INK = 0xFF0B0F14;
    private static final int COL_MUTED = 0xFF7A8794;
    private static final int COL_SELECTED = 0xFFE8EEF4;

    private final Paint cellPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint headPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint todayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selectedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private List<String> days = new ArrayList<>();
    private Map<String, Integer> data = new HashMap<>();
    private String today = Dates.todayKey();

    private int selected = -1;
    private int leading = 0;
    private OnPickListener pickListener;

    private int rows = 5;
    private int maxSteps = 1;

    private float cell;
    private float density;
    private float scaledDensity;
    private int accent = 0xFFA3E635;
    private int accentDark = 0xFF34421F;

    public HeatmapView(Context context) {
        super(context);
        init();
    }

    public HeatmapView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public HeatmapView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        init();
    }

    private void init() {
        density = getResources().getDisplayMetrics().density;
        scaledDensity = getResources().getDisplayMetrics().scaledDensity;

        dayPaint.setTextSize(sp(11));
        dayPaint.setTextAlign(Paint.Align.CENTER);

        headPaint.setTextSize(sp(10));
        headPaint.setTextAlign(Paint.Align.CENTER);
        headPaint.setColor(COL_MUTED);
        headPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        todayPaint.setStyle(Paint.Style.STROKE);
        todayPaint.setStrokeWidth(dp(1.6f));
        selectedPaint.setStyle(Paint.Style.STROKE);
        selectedPaint.setStrokeWidth(dp(2f));
        selectedPaint.setColor(COL_SELECTED);

        applyPalette();
    }

    /** Relee el color de acento guardado y repinta el calendario. */
    public void refreshPalette() {
        applyPalette();
        invalidate();
    }

    private void applyPalette() {
        accent = Palette.accent(getContext());
        accentDark = Palette.deep(getContext());
        todayPaint.setColor(accent);
    }

    public void setData(List<String> days, Map<String, Integer> data) {
        this.days = days == null ? new ArrayList<String>() : days;
        this.data = data == null ? new HashMap<String, Integer>() : data;
        this.today = Dates.todayKey();
        this.selected = -1;

        maxSteps = 1;
        for (Integer value : this.data.values()) {
            if (value != null && value > maxSteps) {
                maxSteps = value;
            }
        }
        leading = this.days.isEmpty() ? 0 : Dates.weekdayIndexMondayFirst(this.days.get(0));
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

    private int computeRows() {
        if (days.isEmpty()) {
            return 5;
        }
        int total = leading + days.size();
        return (total + 6) / 7;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        if (width <= 0) {
            width = (int) (300 * density);
        }
        rows = computeRows();
        cell = width / 7f;
        int height = (int) (cell * (rows + 1));
        setMeasuredDimension(width, height);
    }

    private int dayIndexAt(float x, float y) {
        if (cell <= 0 || days.isEmpty()) {
            return -1;
        }
        int col = (int) (x / cell);
        int row = (int) (y / cell) - 1;
        if (col < 0 || col > 6 || row < 0) {
            return -1;
        }
        int index = row * 7 + col - leading;
        return index >= 0 && index < days.size() ? index : -1;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            int index = dayIndexAt(event.getX(), event.getY());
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

        float headerBaseline = cell * 0.72f;
        for (int i = 0; i < 7; i++) {
            canvas.drawText(HEADERS[i], cell * i + cell / 2f, headerBaseline, headPaint);
        }

        if (days.isEmpty()) {
            return;
        }

        int totalCells = leading + days.size();
        float inset = dp(2.6f);
        float radius = dp(7);

        for (int index = 0; index < totalCells; index++) {
            int dayIndex = index - leading;
            if (dayIndex < 0 || dayIndex >= days.size()) {
                continue;
            }
            String key = days.get(dayIndex);
            Integer value = data.get(key);
            int steps = value == null ? 0 : value;

            int row = index / 7;
            int col = index % 7;

            float left = col * cell + inset;
            float top = (row + 1) * cell + inset;
            rect.set(left, top, left + cell - inset * 2, top + cell - inset * 2);

            cellPaint.setColor(colorFor(steps));
            cellPaint.setStyle(Paint.Style.FILL);
            canvas.drawRoundRect(rect, radius, radius, cellPaint);

            if (key.equals(today)) {
                canvas.drawRoundRect(rect, radius, radius, todayPaint);
            }
            if (dayIndex == selected) {
                canvas.drawRoundRect(rect, radius, radius, selectedPaint);
            }

            dayPaint.setColor(steps > 0 ? COL_INK : COL_MUTED);
            dayPaint.setTypeface(Typeface.create(Typeface.DEFAULT,
                    steps > 0 ? Typeface.BOLD : Typeface.NORMAL));
            float baseline = rect.centerY() + dayPaint.getTextSize() * 0.36f;
            canvas.drawText(String.valueOf(Dates.dayOfMonth(key)),
                    rect.centerX(), baseline, dayPaint);
        }
    }

    private int colorFor(int steps) {
        if (steps <= 0) {
            return COL_EMPTY;
        }
        float ratio = steps / (float) maxSteps;
        ratio = 0.22f + 0.78f * Math.min(1f, ratio);
        return blend(accentDark, accent, ratio);
    }

    private static int blend(int from, int to, float t) {
        int r1 = (from >> 16) & 0xFF;
        int g1 = (from >> 8) & 0xFF;
        int b1 = from & 0xFF;

        int r2 = (to >> 16) & 0xFF;
        int g2 = (to >> 8) & 0xFF;
        int b2 = to & 0xFF;

        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);

        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private float dp(float value) {
        return value * density;
    }

    private float sp(float value) {
        return value * scaledDensity;
    }
}
