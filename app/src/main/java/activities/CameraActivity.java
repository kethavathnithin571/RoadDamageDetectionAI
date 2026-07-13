package com.example.roaddamagedetectionai.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory; // Required for gallery processing
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.example.roaddamagedetectionai.R;
import com.example.roaddamagedetectionai.utils.Detection;
import com.example.roaddamagedetectionai.utils.YOLODetector;
import com.example.roaddamagedetectionai.utils.YuvToRgbConverter;
import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.io.IOException;
import java.io.InputStream; // Required for gallery processing
import java.util.List;

public class CameraActivity extends AppCompatActivity {

    private PreviewView previewView;
    private TextView txtDetection;
    private ImageButton btnCapture, btnGallery;
    private YOLODetector yoloDetector;
    private ImageCapture imageCapture;
    private CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;
    private YuvToRgbConverter yuvToRgbConverter;

    private final ActivityResultLauncher<String> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) processImageAndNavigate(uri);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_camera);

        previewView = findViewById(R.id.previewView);
        txtDetection = findViewById(R.id.txtDetection);
        btnCapture = findViewById(R.id.btnCapture);
        btnGallery = findViewById(R.id.btnGallery);

        yuvToRgbConverter = new YuvToRgbConverter(this);

        try {
            yoloDetector = new YOLODetector(this);
        } catch (IOException e) {
            Toast.makeText(this, "AI Model Init Failed", Toast.LENGTH_LONG).show();
        }

        btnCapture.setOnClickListener(v -> takePhoto());
        btnGallery.setOnClickListener(v -> galleryLauncher.launch("image/*"));

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) startCamera();
            }).launch(Manifest.permission.CAMERA);
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                imageCapture = new ImageCapture.Builder().build();

                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setTargetRotation(previewView.getDisplay().getRotation())
                        .build();

                imageAnalysis.setAnalyzer(ContextCompat.getMainExecutor(this), image -> {
                    Bitmap rawBitmap = Bitmap.createBitmap(image.getWidth(), image.getHeight(), Bitmap.Config.ARGB_8888);
                    yuvToRgbConverter.yuvToRgb(image.getImage(), rawBitmap);
                    Matrix matrix = new Matrix();
                    matrix.postRotate(image.getImageInfo().getRotationDegrees());
                    Bitmap rotated = Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.getWidth(), rawBitmap.getHeight(), matrix, true);
                    Bitmap finalBitmap = Bitmap.createScaledBitmap(rotated, 640, 640, false);

                    if (yoloDetector != null) updateUI(yoloDetector.detect(finalBitmap));
                    image.close();
                });

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalysis, imageCapture);
            } catch (Exception e) {
                Log.e("CameraActivity", "Binding failed", e);
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void takePhoto() {
        File file = new File(getCacheDir(), "capture.jpg");
        ImageCapture.OutputFileOptions options = new ImageCapture.OutputFileOptions.Builder(file).build();
        imageCapture.takePicture(options, ContextCompat.getMainExecutor(this), new ImageCapture.OnImageSavedCallback() {
            @Override public void onImageSaved(@NonNull ImageCapture.OutputFileResults r) { processImageAndNavigate(Uri.fromFile(file)); }
            @Override public void onError(@NonNull ImageCaptureException e) { Toast.makeText(CameraActivity.this, "Capture Failed", Toast.LENGTH_SHORT).show(); }
        });
    }

    private void processImageAndNavigate(Uri imageUri) {
        try {
            //  Take permanent access permission
            final int takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION;
            getContentResolver().takePersistableUriPermission(imageUri, takeFlags);

            InputStream inputStream = getContentResolver().openInputStream(imageUri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            if (inputStream != null) inputStream.close();

            if (bitmap != null) {
                Bitmap resizedBitmap = Bitmap.createScaledBitmap(bitmap, 640, 640, false);
                List<Detection> detections = yoloDetector.detect(resizedBitmap);

                Intent intent = new Intent(this, com.example.roaddamagedetectionai.activities.DetectionResultActivity.class);
                intent.putExtra("imageUri", imageUri.toString());

                if (!detections.isEmpty()) {
                    Detection top = detections.get(0);
                    intent.putExtra("EXTRA_DAMAGE_TYPE", top.getLabel());
                    intent.putExtra("EXTRA_CONFIDENCE", top.getConfidence());
                    intent.putExtra("EXTRA_SEVERITY", top.getConfidence() > 0.75f ? "High" : "Medium");
                } else {
                    intent.putExtra("EXTRA_DAMAGE_TYPE", "No Damage Detected");
                    intent.putExtra("EXTRA_CONFIDENCE", 0.0f);
                    intent.putExtra("EXTRA_SEVERITY", "Safe");
                }
                startActivity(intent);
            }
        } catch (Exception e) {
            Log.e("GalleryProcess", "Error: " + e.getMessage());
            Toast.makeText(this, "Failed to process image", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateUI(List<Detection> detections) {
        runOnUiThread(() -> txtDetection.setText(!detections.isEmpty() ? detections.get(0).getLabel() : "Scanning..."));
    }

    @Override protected void onDestroy() { super.onDestroy(); if (yoloDetector != null) yoloDetector.close(); }
}