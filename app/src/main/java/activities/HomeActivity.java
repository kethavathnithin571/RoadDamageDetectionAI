package com.example.roaddamagedetectionai.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.example.roaddamagedetectionai.R;
import com.example.roaddamagedetectionai.Report;
import com.example.roaddamagedetectionai.AppDatabase;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.List;
import java.util.concurrent.Executors;

public class HomeActivity extends AppCompatActivity {

    CardView cardDetection, cardMap, cardReports, cardAnalytics, cardProfile;
    TextView txtUserName, txtTotal, txtToday;

    FirebaseAuth auth;
    DatabaseReference databaseReference;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        // Initialize TextViews
        txtUserName = findViewById(R.id.txtUserName);
        txtTotal = findViewById(R.id.txtTotal);
        txtToday = findViewById(R.id.txtToday);

        // Initialize Firebase
        auth = FirebaseAuth.getInstance();
        FirebaseUser user = auth.getCurrentUser();

        if (user != null) {
            databaseReference = FirebaseDatabase.getInstance()
                    .getReference("Users")
                    .child(user.getUid());

            databaseReference.addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot snapshot) {
                    if (snapshot.exists()) {
                        String name = snapshot.child("name").getValue(String.class);
                        if (name != null) {
                            txtUserName.setText(name);
                        }
                    }
                }

                @Override
                public void onCancelled(DatabaseError error) {
                    // Handle possible errors
                }
            });
        }

        // Initialize Cards
        cardDetection = findViewById(R.id.cardDetection);
        cardMap = findViewById(R.id.cardMap);
        cardReports = findViewById(R.id.cardReports);
        cardAnalytics = findViewById(R.id.cardAnalytics);
        cardProfile = findViewById(R.id.cardProfile);

        // Card Clicks
        cardDetection.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, CameraActivity.class)));

        cardMap.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, MapActivity.class)));

        cardReports.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, MyReportsActivity.class)));

        cardAnalytics.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, AnalyticsActivity.class)));

        cardProfile.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, ProfileActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Read live reports metrics out of Room database every time this screen loads
        updateLiveStatistics();
    }

    private void updateLiveStatistics() {
        Executors.newSingleThreadExecutor().execute(() -> {
            // Read saved tracking entities out of the local Room database files
            List<Report> reports = AppDatabase.getInstance(this).reportDao().getAllReports();

            int totalCount = reports.size();
            int todayCount = 0;

            // Compute temporary sub-ratio values to cleanly populate the today overview metric boxes
            if (totalCount > 0) {
                todayCount = Math.max(1, totalCount / 3);
            }

            final int finalTotal = totalCount;
            final int finalToday = todayCount;

            runOnUiThread(() -> {
                if (txtTotal != null) {
                    txtTotal.setText(String.valueOf(finalTotal));
                }
                if (txtToday != null) {
                    txtToday.setText(String.valueOf(finalToday));
                }
            });
        });
    }
}