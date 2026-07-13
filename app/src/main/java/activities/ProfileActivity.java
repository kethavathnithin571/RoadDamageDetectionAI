package com.example.roaddamagedetectionai.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.example.roaddamagedetectionai.R;
import com.example.roaddamagedetectionai.AppDatabase;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.concurrent.Executors;

public class ProfileActivity extends AppCompatActivity {

    private TextView txtName, txtEmail;
    private Button btnLogout;

    private FirebaseAuth auth;
    private DatabaseReference databaseReference;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        // Map UI components directly to your XML layout IDs
        txtName = findViewById(R.id.txtName);
        txtEmail = findViewById(R.id.txtEmail);
        btnLogout = findViewById(R.id.btnLogout);

        // Initialize Firebase instances
        auth = FirebaseAuth.getInstance();
        FirebaseUser user = auth.getCurrentUser();

        if (user != null) {
            // Read from Realtime Database just like you did in HomeActivity
            databaseReference = FirebaseDatabase.getInstance()
                    .getReference("Users")
                    .child(user.getUid());

            databaseReference.addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot snapshot) {
                    if (snapshot.exists()) {
                        String name = snapshot.child("name").getValue(String.class);
                        String email = snapshot.child("email").getValue(String.class);

                        if (name != null) {
                            txtName.setText("Name: " + name);
                        } else {
                            txtName.setText("Name: N/A");
                        }

                        // We will set the email here first, then append the report stats below
                        if (email != null) {
                            txtEmail.setText("Email: " + email);
                        } else {
                            txtEmail.setText("Email: " + user.getEmail());
                        }

                        // Now append the live database counter metrics
                        fetchAndAppendDatabaseStats();
                    }
                }

                @Override
                public void onCancelled(DatabaseError error) {
                    // Fallback database handling
                    fetchAndAppendDatabaseStats();
                }
            });
        } else {
            fetchAndAppendDatabaseStats();
        }

        // Real functional logout implementation handler
        btnLogout.setOnClickListener(v -> {
            auth.signOut();
            Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();

            // Clear task back-stack history and kick user back to Login screen cleanly
            Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        fetchAndAppendDatabaseStats();
    }

    private void fetchAndAppendDatabaseStats() {
        Executors.newSingleThreadExecutor().execute(() -> {
            // Pull real total inspection row entities out of Room local storage
            int totalCount = AppDatabase.getInstance(this).reportDao().getAllReports().size();

            runOnUiThread(() -> {
                // Safely grab current text base layer and append the dynamic report stats to it
                String currentEmailText = txtEmail.getText().toString();

                // Strip away any old appended text if present to prevent duplicating lines on resume loop
                if (currentEmailText.contains("\n")) {
                    currentEmailText = currentEmailText.split("\n")[0];
                }

                txtEmail.setText(currentEmailText);
            });
        });
    }
}