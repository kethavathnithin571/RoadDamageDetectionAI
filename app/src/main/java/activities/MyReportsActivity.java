package com.example.roaddamagedetectionai.activities;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.roaddamagedetectionai.R;
import com.example.roaddamagedetectionai.Report; // Matches your root file structure location
import com.example.roaddamagedetectionai.AppDatabase;
import com.example.roaddamagedetectionai.adapters.ReportAdapter; // Matches your adapters package folder

import java.util.List;
import java.util.concurrent.Executors;

public class MyReportsActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ReportAdapter reportAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_reports);

        // This binds to the RecyclerView inside your activity_my_reports.xml layout
        recyclerView = findViewById(R.id.recyclerViewReports);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        loadReportsFromDatabase();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadReportsFromDatabase(); // Automatically refreshes the screen when returning here
    }

    private void loadReportsFromDatabase() {
        Executors.newSingleThreadExecutor().execute(() -> {
            // Read saved entries in the background layer
            List<Report> savedReports = AppDatabase.getInstance(this).reportDao().getAllReports();

            runOnUiThread(() -> {
                if (reportAdapter == null) {
                    reportAdapter = new ReportAdapter(MyReportsActivity.this, savedReports);
                    recyclerView.setAdapter(reportAdapter);
                } else {
                    // Refreshes the adapter with the latest data list
                    reportAdapter.updateData(savedReports);
                }
            });
        });
    }
}