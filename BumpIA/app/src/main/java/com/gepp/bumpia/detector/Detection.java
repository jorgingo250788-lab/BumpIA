package com.gepp.bumpia.detector;

import android.graphics.Bitmap;

public class Detection {

    public float x1;
    public float y1;
    public float x2;
    public float y2;

    public float confidence;

    public double latitude;
    public double longitude;

    public long timestamp;

    public Bitmap image;

    public Detection(
            float x1,
            float y1,
            float x2,
            float y2,
            float confidence,
            double latitude,
            double longitude,
            long timestamp,
            Bitmap image
    ) {

        this.x1 = x1;
        this.y1 = y1;

        this.x2 = x2;
        this.y2 = y2;

        this.confidence = confidence;

        this.latitude = latitude;
        this.longitude = longitude;

        this.timestamp = timestamp;

        this.image = image;
    }
}
