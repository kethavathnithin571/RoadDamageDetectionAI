package com.example.roaddamagedetectionai.activities;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import com.example.roaddamagedetectionai.R;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class RegisterActivity extends AppCompatActivity {

    EditText etName, etEmail, etPassword;
    Button btnRegister;

    FirebaseAuth auth;
    DatabaseReference databaseReference;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnRegister = findViewById(R.id.btnRegister);

        auth = FirebaseAuth.getInstance();

        databaseReference = FirebaseDatabase.getInstance()
                .getReference("Users");


        btnRegister.setOnClickListener(v -> {

            String name = etName.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();


            if(name.isEmpty() || email.isEmpty() || password.isEmpty())
            {
                Toast.makeText(RegisterActivity.this,
                        "Please fill all fields",
                        Toast.LENGTH_SHORT).show();
            }
            else
            {
                registerUser(name,email,password);
            }

        });

    }


    private void registerUser(String name, String email, String password)
    {

        auth.createUserWithEmailAndPassword(email,password)
                .addOnCompleteListener(task -> {

                    if(task.isSuccessful())
                    {

                        String userId = auth.getCurrentUser().getUid();


                        User user = new User(name,email);


                        databaseReference.child(userId)
                                .setValue(user);


                        Toast.makeText(RegisterActivity.this,
                                "Registration Successful",
                                Toast.LENGTH_SHORT).show();


                        startActivity(new Intent(
                                RegisterActivity.this,
                                LoginActivity.class));

                        finish();

                    }
                    else
                    {
                        Toast.makeText(RegisterActivity.this,
                                "Registration Failed",
                                Toast.LENGTH_SHORT).show();
                    }

                });

    }
}