package com.gepp.bumpia;

import static com.gepp.bumpia.utils.ImageUtils.saveBitmap;

import android.content.Context;
import android.graphics.Bitmap;

import androidx.annotation.NonNull;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;

import com.gepp.bumpia.detector.Detection;
import com.gepp.bumpia.detector.PotholeDetector;
import com.gepp.bumpia.overlay.DetectionOverlay;
import com.gepp.bumpia.utils.ImageUtils;

import java.util.List;

public class FrameAnalyzer
        implements ImageAnalysis.Analyzer {

    private final PotholeDetector detector;

    private final DetectionOverlay overlay;

    private boolean processing = false;

    private Context context;

    public FrameAnalyzer(
            Context context,
            PotholeDetector detector,
            DetectionOverlay overlay
    ) {

        this.detector = detector;
        this.context = context;
        this.overlay = overlay;
    }

    private int frameCounter = 0;
    @Override
    public void analyze(@NonNull ImageProxy imageProxy) {

        frameCounter++;

        if (frameCounter % 3 != 0) {

            imageProxy.close();
            return;
        }

        if (processing) {

            imageProxy.close();
            return;
        }

        processing = true;



        Bitmap bitmap =
                ImageUtils.imageProxyToBitmap(
                        imageProxy
                );

        //saveBitmap(bitmap);

        List<Detection> detections =
                detector.detect(bitmap);

        overlay.setDetections(detections,
                bitmap.getWidth(),
                bitmap.getHeight());



        imageProxy.close();

        processing = false;
    }
}