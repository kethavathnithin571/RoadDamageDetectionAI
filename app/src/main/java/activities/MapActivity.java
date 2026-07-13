package com.example.roaddamagedetectionai.activities;

import android.os.Bundle;
import android.widget.Toast;
import androidx.fragment.app.FragmentActivity;

import com.example.roaddamagedetectionai.R;
import com.example.roaddamagedetectionai.Report;
import com.example.roaddamagedetectionai.AppDatabase;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.List;
import java.util.concurrent.Executors;

public class MapActivity extends FragmentActivity implements OnMapReadyCallback {

    private GoogleMap mMap;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map);

        // Initialize the map layout container object linkage
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;

        // Configure default maps UI gestures
        mMap.getUiSettings().setZoomControlsEnabled(true);
        mMap.getUiSettings().setCompassEnabled(true);

        loadPinsFromDatabase();
    }

    private void loadPinsFromDatabase() {
        Executors.newSingleThreadExecutor().execute(() -> {
            // Read saved tracking entities out of local room database files
            List<Report> reports = AppDatabase.getInstance(this).reportDao().getAllReports();

            runOnUiThread(() -> {
                if (reports.isEmpty()) {
                    Toast.makeText(MapActivity.this, "No saved reports found to display on map.", Toast.LENGTH_LONG).show();
                    return;
                }

                // Baseline mock coordinates to display pins across your city map layer grid
                double baseLat = 17.3850;
                double baseLng = 78.4867;

                int index = 0;
                for (Report report : reports) {
                    // Spread coordinates incrementally to visualize each pin separately on the screen
                    LatLng crackLocation = new LatLng(baseLat + (index * 0.006), baseLng + (index * 0.004));

                    // Dynamic color assignment: High severity = Red Pin, everything else = Orange Pin
                    float pinColor = BitmapDescriptorFactory.HUE_ORANGE;
                    if ("High".equalsIgnoreCase(report.getSeverity())) {
                        pinColor = BitmapDescriptorFactory.HUE_RED;
                    }

                    mMap.addMarker(new MarkerOptions()
                            .position(crackLocation)
                            .title(report.getDamageType())
                            .snippet("Severity: " + report.getSeverity() + " (" + String.format("%.1f%%", report.getConfidence() * 100) + ")")
                            .icon(BitmapDescriptorFactory.defaultMarker(pinColor)));

                    // Center camera over the latest captured location point item entry automatically
                    if (index == 0) {
                        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(crackLocation, 13.0f));
                    }
                    index++;
                }
            });
        });
    }
}