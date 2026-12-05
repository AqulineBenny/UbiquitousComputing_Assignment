package com.example.libertieseventsapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;

import java.util.HashMap;
import java.util.Map;

public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";

    private EditText editTextName, editTextEmail, editTextPassword;
    private Button buttonLogin, buttonRegister;

    private FirebaseAuth mAuth;
    private DatabaseReference usersRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Initialise Firebase Authentication
        mAuth = FirebaseAuth.getInstance();

        // Connect to the correct Firebase Realtime Database
        usersRef = FirebaseDatabase.getInstance(
                "https://libertieseventsapp-default-rtdb.europe-west1.firebasedatabase.app"
        ).getReference("users");

        // Connect Java variables to XML views
        editTextName = findViewById(R.id.editTextName);
        editTextEmail = findViewById(R.id.editTextEmail);
        editTextPassword = findViewById(R.id.editTextPassword);

        buttonLogin = findViewById(R.id.buttonLogin);
        buttonRegister = findViewById(R.id.buttonRegister);

        // Set button click listeners
        buttonLogin.setOnClickListener(v -> loginUser());
        buttonRegister.setOnClickListener(v -> registerUser());
    }

    // Check whether a user is already logged in
    @Override
    protected void onStart() {
        super.onStart();

        if (mAuth.getCurrentUser() != null) {
            openMainActivity();
        }
    }

    // Register a new user
    private void registerUser() {

        String name = editTextName.getText().toString().trim();
        String email = editTextEmail.getText().toString().trim();
        String password = editTextPassword.getText().toString();

        // Validate name
        if (TextUtils.isEmpty(name)) {
            editTextName.setError("Please enter your name");
            editTextName.requestFocus();
            return;
        }

        // Validate email
        if (TextUtils.isEmpty(email)) {
            editTextEmail.setError("Please enter your email");
            editTextEmail.requestFocus();
            return;
        }

        // Validate password
        if (TextUtils.isEmpty(password)) {
            editTextPassword.setError("Please enter your password");
            editTextPassword.requestFocus();
            return;
        }

        if (password.length() < 6) {
            editTextPassword.setError(
                    "Password must be at least 6 characters"
            );
            editTextPassword.requestFocus();
            return;
        }

        // Show registration progress
        buttonRegister.setEnabled(false);

        // Create account using Firebase Authentication
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    if (task.isSuccessful()) {

                        FirebaseUser firebaseUser = mAuth.getCurrentUser();

                        if (firebaseUser != null) {

                            Log.d(TAG, "Authentication account created");

                            // Save the user's profile
                            saveUserProfile(firebaseUser, name);

                        } else {

                            buttonRegister.setEnabled(true);

                            Toast.makeText(this,
                                    "Account created but user details unavailable",
                                    Toast.LENGTH_LONG).show();
                        }

                    } else {

                        buttonRegister.setEnabled(true);

                        String error = task.getException() != null
                                ? task.getException().getMessage()
                                : "Unknown error";

                        Log.e(TAG, "Registration failed: " + error);

                        Toast.makeText(this,
                                "Registration failed: " + error,
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    // Save the user's details in Firebase Realtime Database
    private void saveUserProfile(FirebaseUser firebaseUser, String name) {

        String uid = firebaseUser.getUid();
        String email = firebaseUser.getEmail();

        // Create a map containing the user details
        Map<String, Object> userProfile = new HashMap<>();

        userProfile.put("name", name);
        userProfile.put("email", email);
        userProfile.put("role", "user");
        userProfile.put("createdAt", ServerValue.TIMESTAMP);

        // Save the profile under users / UID
        usersRef.child(uid).setValue(userProfile)
                .addOnSuccessListener(unused -> {

                    Log.d(TAG, "User profile saved successfully");

                    Toast.makeText(this,
                            "Account and profile saved successfully!",
                            Toast.LENGTH_LONG).show();

                    buttonRegister.setEnabled(true);

                    openMainActivity();
                })
                .addOnFailureListener(error -> {

                    Log.e(TAG,
                            "Profile saving failed: ",
                            error);

                    buttonRegister.setEnabled(true);

                    Toast.makeText(this,
                            "Profile saving failed: "
                                    + error.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    // Login an existing user
    private void loginUser() {

        String email = editTextEmail.getText().toString().trim();
        String password = editTextPassword.getText().toString();

        if (TextUtils.isEmpty(email)) {
            editTextEmail.setError("Please enter your email");
            editTextEmail.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(password)) {
            editTextPassword.setError("Please enter your password");
            editTextPassword.requestFocus();
            return;
        }

        buttonLogin.setEnabled(false);

        // Sign in using Firebase Authentication
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    buttonLogin.setEnabled(true);

                    if (task.isSuccessful()) {

                        Toast.makeText(this,
                                "Login successful",
                                Toast.LENGTH_SHORT).show();

                        Log.d(TAG, "User login successful");

                        openMainActivity();

                    } else {

                        String error = task.getException() != null
                                ? task.getException().getMessage()
                                : "Unknown error";

                        Log.e(TAG, "Login failed: " + error);

                        Toast.makeText(this,
                                "Login failed: " + error,
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    // Open the main application screen
    private void openMainActivity() {

        Intent intent = new Intent(
                LoginActivity.this,
                MainActivity.class
        );

        startActivity(intent);
        finish();
    }
}
