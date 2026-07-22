package com.gepp.bumpia;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Looper;
import android.util.Log;
import android.util.Size;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;


import com.gepp.bumpia.databinding.ActivityMainBinding;
import com.gepp.bumpia.detector.Detection;
import com.gepp.bumpia.detector.PotholeDetector;
import com.gepp.bumpia.overlay.DetectionOverlay;
import com.gepp.bumpia.utils.ImageUtils;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.common.util.concurrent.ListenableFuture;

import java.util.List;
import java.util.concurrent.Executors;

public class MainActivity
        extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 1001;

    private PreviewView previewView;

    private DetectionOverlay overlay;

    private PotholeDetector detector;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        ActivityMainBinding binding =
                ActivityMainBinding.inflate(
                        getLayoutInflater()
                );

        setContentView(binding.getRoot());

        previewView = binding.previewView;

        previewView.setScaleType(
                PreviewView.ScaleType.FILL_CENTER
        );

        overlay = binding.overlay;

        detector = new PotholeDetector(this);

        fusedLocationClient =
                LocationServices.getFusedLocationProviderClient(
                        this
                );

        checkPermissions();
    }

    private void checkPermissions() {

        boolean cameraGranted =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED;

        boolean locationGranted =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        if (!cameraGranted || !locationGranted) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.CAMERA,
                            Manifest.permission.ACCESS_FINE_LOCATION
                    },
                    PERMISSION_REQUEST_CODE
            );

        } else {

            startLocationUpdates();
            startCamera();
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults
    ) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode == PERMISSION_REQUEST_CODE) {

            boolean allGranted = true;

            for (int result : grantResults) {

                if (result != PackageManager.PERMISSION_GRANTED) {

                    allGranted = false;

                    break;
                }
            }

            if (allGranted) {


                startLocationUpdates();
                startCamera();

            } else {

                finish();
            }
        }
    }


    private void startCamera() {

        ListenableFuture<ProcessCameraProvider>
                cameraProviderFuture =
                ProcessCameraProvider
                        .getInstance(this);

        cameraProviderFuture.addListener(() -> {

            try {

                ProcessCameraProvider
                        cameraProvider =
                        cameraProviderFuture.get();

                Preview preview =
                        new Preview.Builder()
                                .build();

                preview.setSurfaceProvider(
                        previewView.getSurfaceProvider()
                );

                ImageAnalysis imageAnalysis =
                        new ImageAnalysis.Builder()
                                .setTargetResolution(
                                        new Size(720, 1280)
                                )
                                .setBackpressureStrategy(
                                        ImageAnalysis
                                                .STRATEGY_KEEP_ONLY_LATEST
                                )
                                .setOutputImageFormat(
                                        ImageAnalysis
                                                .OUTPUT_IMAGE_FORMAT_RGBA_8888
                                )
                                .build();

                imageAnalysis.setAnalyzer(
                        Executors.newSingleThreadExecutor(),
                        new FrameAnalyzer(
                                this,
                                detector,
                                overlay
                        )
                );

                CameraSelector cameraSelector =
                        CameraSelector
                                .DEFAULT_BACK_CAMERA;

                cameraProvider.unbindAll();

                cameraProvider.bindToLifecycle(
                        this,
                        cameraSelector,
                        preview,
                        imageAnalysis
                );

            } catch (Exception e) {

                e.printStackTrace();
            }

        }, ContextCompat.getMainExecutor(this));
    }


    private void startLocationUpdates() {

        LocationRequest locationRequest =
                new LocationRequest.Builder(
                        Priority.PRIORITY_HIGH_ACCURACY,
                        3000 // cada 3 segundos
                )
                        .setMinUpdateIntervalMillis(2000)
                        .build();

        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
        ) != PackageManager.PERMISSION_GRANTED) {

            return;
        }

        fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
        );
    }

    @Override
    protected void onDestroy() {

        detector.close();

        fusedLocationClient.removeLocationUpdates(
                locationCallback
        );

        super.onDestroy();
    }


    // GPS
    private FusedLocationProviderClient fusedLocationClient;

    // Coordenadas globales
    public static volatile double currentLat = 0.0;
    public static volatile double currentLon = 0.0;

    private final LocationCallback locationCallback =
            new LocationCallback() {

                @Override
                public void onLocationResult(
                        @NonNull LocationResult locationResult
                ) {

                    if (locationResult.getLastLocation() != null) {

                        currentLat =
                                locationResult
                                        .getLastLocation()
                                        .getLatitude();

                        currentLon =
                                locationResult
                                        .getLastLocation()
                                        .getLongitude();


                    }
                }
            };


}