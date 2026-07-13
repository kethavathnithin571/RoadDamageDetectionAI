package com.example.roaddamagedetectionai.activities;

import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.example.roaddamagedetectionai.R;
import com.example.roaddamagedetectionai.Report;
import com.example.roaddamagedetectionai.AppDatabase;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.Executors;

public class DetectionResultActivity extends AppCompatActivity {

    private ImageView imageViewResult;
    private TextView txtDamageType, txtConfidence, txtSeverity;
    private Button btnSaveReport;

    private String currentImageUri = "";
    private String currentDamageType = "";
    private float currentConfidence = 0.0f;
    private String currentSeverity = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detection_result);

        imageViewResult = findViewById(R.id.imageViewResult);
        txtDamageType = findViewById(R.id.txtDamageType);
        txtConfidence = findViewById(R.id.txtConfidence);
        txtSeverity = findViewById(R.id.txtSeverity);
        btnSaveReport = findViewById(R.id.btnSaveReport);

        currentImageUri = getIntent().getStringExtra("imageUri");
        if (currentImageUri != null) {
            imageViewResult.setImageURI(Uri.parse(currentImageUri));
        }

        currentDamageType = getIntent().getStringExtra("EXTRA_DAMAGE_TYPE");
        currentConfidence = getIntent().getFloatExtra("EXTRA_CONFIDENCE", 0.0f);
        currentSeverity = getIntent().getStringExtra("EXTRA_SEVERITY");

        txtDamageType.setText(currentDamageType != null ? currentDamageType : "No Damage Detected");
        txtSeverity.setText(currentSeverity != null ? currentSeverity : "N/A");
        txtConfidence.setText(String.format("%.1f%%", currentConfidence * 100));

        btnSaveReport.setOnClickListener(v -> {
            btnSaveReport.setEnabled(false); // Prevent double clicks
            saveReportAndNavigate();
        });
    }

    private void saveReportAndNavigate() {
        Executors.newSingleThreadExecutor().execute(() -> {
            // 1. Copy image to internal storage to avoid SecurityException
            String localPath = saveImageToInternalStorage(Uri.parse(currentImageUri));

            // 2. Save to database using the stable local path
            Report newReport = new Report(currentDamageType, currentConfidence, currentSeverity, localPath);
            AppDatabase.getInstance(this).reportDao().insertReport(newReport);

            runOnUiThread(() -> {
                Toast.makeText(this, "Report Saved Successfully!", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    private String saveImageToInternalStorage(Uri uri) {
        try {
            InputStream is = getContentResolver().openInputStream(uri);
            File file = new File(getFilesDir(), "report_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream fos = new FileOutputStream(file);
            byte[] buffer = new byte[1024];
            int len;
            while ((is != null) && (len = is.read(buffer)) > 0) {
                fos.write(buffer, 0, len);
            }
            fos.close();
            if (is != null) is.close();
            return file.getAbsolutePath(); // This is the safe path to store in Room
        } catch (IOException e) {
            e.printStackTrace();
            return currentImageUri; // Fallback to original URI if copy fails
        }
    }
}