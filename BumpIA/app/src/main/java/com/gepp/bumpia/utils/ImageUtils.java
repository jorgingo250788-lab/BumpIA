package com.gepp.bumpia.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.YuvImage;
import android.os.Environment;
import android.util.Log;

import androidx.camera.core.ImageProxy;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;


public class ImageUtils {


    public static Bitmap imageProxyToBitmap(ImageProxy image) {
        ImageProxy.PlaneProxy plane = image.getPlanes()[0];
        ByteBuffer buffer = plane.getBuffer();

        int width = image.getWidth();
        int height = image.getHeight();
        int rowStride = plane.getRowStride();
        int pixelStride = plane.getPixelStride();

        // Crear bitmap considerando el padding de memoria (rowStride)
        Bitmap bitmap = Bitmap.createBitmap(rowStride / pixelStride, height, Bitmap.Config.ARGB_8888);
        buffer.rewind();
        bitmap.copyPixelsFromBuffer(buffer);

        // Recortar al tamaño real de la imagen (quitando el padding de memoria)
        Bitmap cropped = Bitmap.createBitmap(bitmap, 0, 0, width, height);

        int rotation = image.getImageInfo().getRotationDegrees();
        if (rotation != 0) {
            Matrix matrix = new Matrix();
            matrix.postRotate(rotation);
            return Bitmap.createBitmap(cropped, 0, 0, width, height, matrix, true);
        }
        return cropped;
    }


    public static void saveBitmap(
            Bitmap bitmap
    ) {

        try {

            File pictures =
                    Environment.getExternalStoragePublicDirectory(
                            Environment.DIRECTORY_PICTURES
                    );

            File file =
                    new File(
                            pictures,
                            "debug_input" + System.currentTimeMillis() + ".jpg"
                    );

            FileOutputStream out =
                    new FileOutputStream(file);

            bitmap.compress(
                    Bitmap.CompressFormat.JPEG,
                    100,
                    out
            );

            out.flush();
            out.close();



        } catch (Exception e) {

            e.printStackTrace();
        }
    }

}
