package com.rrworks.payflo;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

public class RingChartView extends View {
    private float[] values = new float[]{35f, 25f, 20f, 20f};
    private int[] colors = new int[]{0xFFFF2A85, 0xFFB565FF, 0xFF00C4FF, 0xFFE11D74};
    private String centerLabel = "â‚¹24,680";
    private int textColor = 0xFFEDE9FE;

    public RingChartView(Context context) {
        super(context);
    }

    public void setChartData(float[] vals, int[] cols, String label, int txtColor) {
        if (vals != null && vals.length > 0) this.values = vals;
        if (cols != null && cols.length > 0) this.colors = cols;
        this.centerLabel = label;
        this.textColor = txtColor;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float radius = Math.min(w, h) * 0.36f;
        float stroke = radius * 0.28f;

        RectF oval = new RectF(w / 2f - radius, h / 2f - radius, w / 2f + radius, h / 2f + radius);
        Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeWidth(stroke);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);

        float total = 0f;
        for (float v : values) total += v;
        if (total <= 0f) total = 1f;

        float startAngle = -90f;
        for (int i = 0; i < values.length; i++) {
            float sweep = (values[i] / total) * 360f;
            arcPaint.setColor(colors[i % colors.length]);
            float gap = values.length > 1 ? 5f : 0f;
            canvas.drawArc(oval, startAngle + gap / 2f, Math.max(2f, sweep - gap), false, arcPaint);
            startAngle += sweep;
        }

        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(textColor);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(radius * 0.28f);
        textPaint.setFakeBoldText(true);
        canvas.drawText(centerLabel, w / 2f, h / 2f + (textPaint.getTextSize() * 0.35f), textPaint);
    }
}