package com.example.roaddamagedetectionai.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import com.example.roaddamagedetectionai.activities.RegisterActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.example.roaddamagedetectionai.R;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail, etPassword;
    private Button btnLogin;
    private TextView txtForgotPassword, txtCreateAccount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        initializeViews();
        clickListeners();
    }

    private void initializeViews() {

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);

        btnLogin = findViewById(R.id.btnLogin);

        txtForgotPassword = findViewById(R.id.txtForgotPassword);
        txtCreateAccount = findViewById(R.id.txtCreateAccount);

    }

    private void clickListeners() {

        btnLogin.setOnClickListener(v -> loginUser());

        txtCreateAccount.setOnClickListener(v -> {

            Intent intent = new Intent(LoginActivity.this,
                    RegisterActivity.class);
            startActivity(intent);

        });

        txtForgotPassword.setOnClickListener(v ->

                Toast.makeText(LoginActivity.this,
                        "Forgot Password Coming Soon",
                        Toast.LENGTH_SHORT).show());

    }

    private void loginUser() {

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {

            etEmail.setError("Enter Email");
            etEmail.requestFocus();
            return;

        }

        if (TextUtils.isEmpty(password)) {

            etPassword.setError("Enter Password");
            etPassword.requestFocus();
            return;

        }

        // Temporary Login
        Intent intent = new Intent(LoginActivity.this,
                HomeActivity.class);

        startActivity(intent);

        finish();

    }

}