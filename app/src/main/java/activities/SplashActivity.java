package com.example.roaddamagedetectionai.activities;

import android.content.Intent;
import android.os.Bundle;
import com.example.roaddamagedetectionai.activities.LoginActivity;

import androidx.appcompat.app.AppCompatActivity;

import com.example.roaddamagedetectionai.R;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        new android.os.Handler().postDelayed(() -> {
            Intent intent = new Intent(SplashActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
        }, 3000);
    }
}