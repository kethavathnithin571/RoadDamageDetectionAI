package com.example.roaddamagedetectionai.utils;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

public class OverlayView extends View {

    private final Paint boxPaint = new Paint();
    private final Paint textPaint = new Paint();

    private List<Detection> detections = new ArrayList<>();

    public OverlayView(Context context) {
        super(context);
        init();
    }

    public OverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public OverlayView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {

        boxPaint.setColor(Color.RED);
        boxPaint.setStyle(Paint.Style.STROKE);
        boxPaint.setStrokeWidth(6f);

        textPaint.setColor(Color.YELLOW);
        textPaint.setTextSize(42f);
        textPaint.setStyle(Paint.Style.FILL);
    }

    public void setDetections(List<Detection> detections) {
        this.detections = detections;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (detections == null || detections.isEmpty())
            return;

        for (Detection detection : detections) {

            RectF box = detection.getBoundingBox();

            canvas.drawRect(box, boxPaint);

            String text = detection.getLabel() + "  "
                    + String.format("%.1f%%", detection.getConfidence() * 100);

            canvas.drawText(
                    text,
                    box.left,
                    box.top - 10,
                    textPaint
            );
        }
    }
}