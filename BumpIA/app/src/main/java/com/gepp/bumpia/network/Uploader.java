package com.gepp.bumpia.network;

import android.graphics.Bitmap;

import com.gepp.bumpia.api.ApiClient;
import com.gepp.bumpia.api.ApiService;

import java.io.File;
import java.io.FileOutputStream;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Response;

public class Uploader {

    public static void uploadDetection(
            Bitmap bitmap,
            double lat,
            double lon,
            float confidence
    ) {

        NetworkExecutor.execute(() -> {

            try {

                File file =
                        File.createTempFile(
                                "pothole_",
                                ".jpg"
                        );

                FileOutputStream fos =
                        new FileOutputStream(file);

                bitmap.compress(
                        Bitmap.CompressFormat.JPEG,
                        90,
                        fos
                );

                fos.flush();

                fos.close();

                RequestBody reqFile =
                        RequestBody.create(
                                file,
                                MediaType.parse("image/jpeg")
                        );

                MultipartBody.Part imagePart =
                        MultipartBody.Part.createFormData(
                                "image",
                                file.getName(),
                                reqFile
                        );

                RequestBody latBody =
                        RequestBody.create(
                                String.valueOf(lat),
                                MultipartBody.FORM
                        );

                RequestBody lonBody =
                        RequestBody.create(
                                String.valueOf(lon),
                                MultipartBody.FORM
                        );

                RequestBody timestampBody =
                        RequestBody.create(
                                String.valueOf(
                                        System.currentTimeMillis()
                                ),
                                MultipartBody.FORM
                        );

                RequestBody confidenceBody =
                        RequestBody.create(
                                String.valueOf(confidence),
                                MultipartBody.FORM
                        );

                ApiService api =
                        ApiClient.getService();

                Response<Void> response =
                        api.uploadPothole(
                                imagePart,
                                latBody,
                                lonBody,
                                timestampBody,
                                confidenceBody
                        ).execute();

                file.delete();

            } catch (Exception e) {

                e.printStackTrace();
            }
        });
    }
}