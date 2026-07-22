package com.gepp.bumpia.detector;

import static com.gepp.bumpia.utils.ImageUtils.saveBitmap;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.util.Log;

import com.gepp.bumpia.MainActivity;
import com.gepp.bumpia.network.Uploader;
import com.gepp.bumpia.utils.ImageUtils;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;

public class PotholeDetector {

    private static final int INPUT_SIZE = 640;

    private static final float CONF_THRESHOLD = 0.8f;

    private final OrtEnvironment env;

    private final OrtSession session;

    Context context;
    public PotholeDetector(
            Context context
    ) {
        this.context=context;

        try {

            env =
                    OrtEnvironment.getEnvironment();

            OrtSession.SessionOptions options =
                    new OrtSession.SessionOptions();

            options.setOptimizationLevel(
                    OrtSession.SessionOptions
                            .OptLevel
                            .ALL_OPT
            );

            byte[] modelBytes =
                    context
                            .getAssets()
                            .open("models/best.onnx")
                            .readAllBytes();

            session =
                    env.createSession(
                            modelBytes,
                            options
                    );

        } catch (Exception e) {

            throw new RuntimeException(e);
        }
    }

    private long lastUploadTime = 0;
    private static final long UPLOAD_INTERVAL = 3000; // 3s

    public List<Detection> detect(
            Bitmap bitmap
    ) {

        try {

            float scale =
                    Math.min(
                            INPUT_SIZE /
                                    (float) bitmap.getWidth(),

                            INPUT_SIZE /
                                    (float) bitmap.getHeight()
                    );

            int resizedWidth =
                    Math.round(
                            bitmap.getWidth() * scale
                    );

            int resizedHeight =
                    Math.round(
                            bitmap.getHeight() * scale
                    );

            int padX =
                    (INPUT_SIZE - resizedWidth) / 2;

            int padY =
                    (INPUT_SIZE - resizedHeight) / 2;

            Bitmap resizedBitmap =
                    Bitmap.createScaledBitmap(
                            bitmap,
                            resizedWidth,
                            resizedHeight,
                            true
                    );

            Bitmap paddedBitmap =
                    Bitmap.createBitmap(
                            INPUT_SIZE,
                            INPUT_SIZE,
                            Bitmap.Config.ARGB_8888
                    );

            Canvas canvas =
                    new Canvas(paddedBitmap);


            canvas.drawColor(
                    Color.rgb(114, 114, 114)
            );

            canvas.drawBitmap(
                    resizedBitmap,
                    padX,
                    padY,
                    null
            );


            FloatBuffer buffer =
                    convertBitmapToBuffer(
                            paddedBitmap
                    );

            OnnxTensor tensor =
                    OnnxTensor.createTensor(
                            env,
                            buffer,
                            new long[]{
                                    1,
                                    3,
                                    INPUT_SIZE,
                                    INPUT_SIZE
                            }
                    );

            OrtSession.Result results =
                    session.run(
                            Collections.singletonMap(
                                    "images",
                                    tensor
                            )
                    );

            OnnxTensor outputTensor =
                    (OnnxTensor) results.get(0);

            long[] shape =
                    outputTensor.getInfo().getShape();



            float[][][] output =
                    (float[][][]) outputTensor.getValue();

            List<Detection> detections =
                    processOutput(
                            output,
                            bitmap.getWidth(),
                            bitmap.getHeight(),
                            scale,
                            padX,
                            padY,
                            bitmap
                    );

            tensor.close();

            outputTensor.close();

            results.close();

            if(detections.size()>0) {
                //ImageUtils.saveBitmap(bitmap);
                //Los mandamos

                long now = System.currentTimeMillis();


                if (now - lastUploadTime > UPLOAD_INTERVAL) {

                    lastUploadTime = now;

                    for (int x = 0; x < detections.size(); x++) {

                        Bitmap snapshot = detections.get(x).image.copy(
                                Bitmap.Config.ARGB_8888,
                                false
                        );

                        Uploader.uploadDetection(
                                snapshot,
                                detections.get(x).latitude,
                                detections.get(x).longitude,
                                detections.get(x).confidence
                        );
                    }
                }

            }

            return detections;

        } catch (Exception e) {

            e.printStackTrace();

            return new ArrayList<>();
        }
    }

    private FloatBuffer convertBitmapToBuffer(
            Bitmap bitmap
    ) {

        FloatBuffer buffer =
                FloatBuffer.allocate(
                        1 * 3 *
                                INPUT_SIZE *
                                INPUT_SIZE
                );

        int[] pixels =
                new int[
                        INPUT_SIZE *
                                INPUT_SIZE
                        ];

        bitmap.getPixels(
                pixels,
                0,
                INPUT_SIZE,
                0,
                0,
                INPUT_SIZE,
                INPUT_SIZE
        );

        for (int i = 0; i < pixels.length; i++) {

            int pixel = pixels[i];

            float r =
                    ((pixel >> 16) & 0xFF)
                            / 255f;

            float g =
                    ((pixel >> 8) & 0xFF)
                            / 255f;

            float b =
                    (pixel & 0xFF)
                            / 255f;

            buffer.put(i, r);

            buffer.put(
                    INPUT_SIZE *
                            INPUT_SIZE + i,
                    g
            );

            buffer.put(
                    2 *
                            INPUT_SIZE *
                            INPUT_SIZE + i,
                    b
            );
        }

        buffer.rewind();

        return buffer;
    }

    private List<Detection> processOutput(
            float[][][] output,
            int originalWidth,
            int originalHeight,
            float scale,
            int padX,
            int padY,
            Bitmap image
    ) {

        List<Detection> detections =
                new ArrayList<>();

        float[][] rows = output[0];

        for (float[] row : rows) {

            float confidence = row[4];

            if (confidence < CONF_THRESHOLD) {
                continue;
            }

            float xc = row[0];
            float yc = row[1];

            float w = row[2];
            float h = row[3];

            float x1 =
                    ((xc - w / 2f) - padX)
                            / scale;

            float y1 =
                    ((yc - h / 2f) - padY)
                            / scale;

            float x2 =
                    ((xc + w / 2f) - padX)
                            / scale;

            float y2 =
                    ((yc + h / 2f) - padY)
                            / scale;

            x1 = Math.max(0, x1);
            y1 = Math.max(0, y1);

            x2 = Math.min(originalWidth, x2);
            y2 = Math.min(originalHeight, y2);

            detections.add(
                    new Detection(
                            x1,
                            y1,
                            x2,
                            y2,
                            confidence,
                            MainActivity.currentLat,
                            MainActivity.currentLon,
                            System.currentTimeMillis(),
                            image
                    )
            );


        }

        detections = applyNMS(detections,.45f);

        return detections;
    }

    public void close() {

        try {

            session.close();

            env.close();

        } catch (Exception e) {

            e.printStackTrace();
        }
    }

    private List<Detection> applyNMS(
            List<Detection> detections,
            float iouThreshold
    ) {

        List<Detection> result =
                new ArrayList<>();

        // Ordenar por confianza DESC
        detections.sort(
                (a, b) ->
                        Float.compare(
                                b.confidence,
                                a.confidence
                        )
        );

        boolean[] removed =
                new boolean[detections.size()];

        for (int i = 0;
             i < detections.size();
             i++) {

            if (removed[i]) {
                continue;
            }

            Detection a =
                    detections.get(i);

            result.add(a);

            for (int j = i + 1;
                 j < detections.size();
                 j++) {

                if (removed[j]) {
                    continue;
                }

                Detection b =
                        detections.get(j);

                float iou =
                        calculateIoU(a, b);

                if (iou > iouThreshold) {

                    removed[j] = true;
                }
            }
        }

        return result;
    }

    private float calculateIoU(
            Detection a,
            Detection b
    ) {

        float left =
                Math.max(a.x1, b.x1);

        float top =
                Math.max(a.y1, b.y1);

        float right =
                Math.min(a.x2, b.x2);

        float bottom =
                Math.min(a.y2, b.y2);

        float intersectionWidth =
                Math.max(0, right - left);

        float intersectionHeight =
                Math.max(0, bottom - top);

        float intersectionArea =
                intersectionWidth
                        * intersectionHeight;

        float areaA =
                (a.x2 - a.x1)
                        * (a.y2 - a.y1);

        float areaB =
                (b.x2 - b.x1)
                        * (b.y2 - b.y1);

        float unionArea =
                areaA
                        + areaB
                        - intersectionArea;

        if (unionArea <= 0) {
            return 0;
        }

        return intersectionArea / unionArea;
    }

}