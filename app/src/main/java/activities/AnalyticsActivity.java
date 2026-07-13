package com.example.roaddamagedetectionai.activities;

import android.os.Bundle;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

import com.example.roaddamagedetectionai.R;
import com.example.roaddamagedetectionai.Report;
import com.example.roaddamagedetectionai.AppDatabase;

import java.util.List;
import java.util.concurrent.Executors;

public class AnalyticsActivity extends AppCompatActivity {

    // Matched exactly to your XML View IDs
    private TextView tvTotalReports, tvPotholes, tvCracks, tvOther;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_analytics);

        tvTotalReports = findViewById(R.id.tvTotalReports);
        tvPotholes = findViewById(R.id.tvPotholes);
        tvCracks = findViewById(R.id.tvCracks);
        tvOther = findViewById(R.id.tvOther);
        progressBar = findViewById(R.id.progressBar);
    }

    @Override
    protected void onResume() {
        super.onResume();
        calculateAnalytics();
    }

    private void calculateAnalytics() {
        Executors.newSingleThreadExecutor().execute(() -> {
            List<Report> reports = AppDatabase.getInstance(this).reportDao().getAllReports();

            int total = reports.size();
            int potholesCount = 0;
            int cracksCount = 0;
            int otherCount = 0;

            // Sort incoming entries by label tags
            for (Report report : reports) {
                String label = report.getDamageType().toLowerCase();
                if (label.contains("pothole")) {
                    potholesCount++;
                } else if (label.contains("crack")) {
                    cracksCount++;
                } else if (!label.contains("no damage")) {
                    otherCount++;
                }
            }

            final int finalTotal = total;
            final int finalPotholes = potholesCount;
            final int finalCracks = cracksCount;
            final int finalOther = otherCount;

            // Calculate percentage for progress bar (capped at 100%)
            // Let's set a target baseline of 20 reports for a filled progress bar
            int progressPercent = Math.min((finalTotal * 100) / 20, 100);

            runOnUiThread(() -> {
                tvTotalReports.setText("Total Reports : " + finalTotal);
                tvPotholes.setText("Potholes : " + finalPotholes);
                tvCracks.setText("Cracks : " + finalCracks);
                tvOther.setText("Other Damage : " + finalOther);
                progressBar.setProgress(progressPercent);
            });
        });
    }
}