package com.gepp.bumpia.overlay;

import static com.gepp.bumpia.utils.ImageUtils.saveBitmap;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import com.gepp.bumpia.detector.Detection;

import java.util.ArrayList;
import java.util.List;

public class DetectionOverlay extends View {

    private final Paint boxPaint = new Paint();
    private final Paint textPaint = new Paint();

    private List<Detection> detections =
            new ArrayList<>();

    public DetectionOverlay(
            Context context,
            AttributeSet attrs
    ) {
        super(context, attrs);

        boxPaint.setColor(Color.RED);
        boxPaint.setStyle(Paint.Style.FILL_AND_STROKE);
        boxPaint.setStrokeWidth(8f);

        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(35f);
    }

    private int imageWidth;
    private int imageHeight;
    public void setDetections(
            List<Detection> detections,
            int imageWidth,
            int imageHeight
    ) {

        this.detections = detections;
        this.imageHeight = imageHeight;
        this.imageWidth = imageWidth;

        postInvalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {

        super.onDraw(canvas);

        if (detections == null ||
                detections.isEmpty()) {
            return;
        }



        int y=50;
        for (Detection det : detections) {
            canvas.drawRect(0, 20, getWidth(), 70, boxPaint);
            canvas.drawText("Detect... Confianza: " + String.format("%.2f", det.confidence)+"\nLat: "+det.latitude+"\nLon: "+det.longitude+"", 60, y, textPaint);
            y += 50;
            //saveBitmap(det.image);
            break;
        }
    }


}