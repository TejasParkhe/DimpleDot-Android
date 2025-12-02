package com.example.deempledot.SigninandSignup;

import static android.content.ContentValues.TAG;

import android.annotation.SuppressLint;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.deempledot.MainActivity;
import com.example.deempledot.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private EditText etFirstName, etLastName, etEmail, etBirthdate, etPhone, etPassword, etConfirmPassword;
    private Button btnRegister;
    private TextView tvBackToLogin;

    // Firebase
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize Firebase instances
        mAuth = FirebaseAuth.getInstance();
        // Ensure you have enabled Realtime Database in your Firebase Console
        mDatabase = FirebaseDatabase.getInstance().getReference("Users");

        // Initialize UI components
        etFirstName = findViewById(R.id.et_first_name);
        etLastName = findViewById(R.id.et_last_name);
        etEmail = findViewById(R.id.et_reg_email);
        etBirthdate = findViewById(R.id.et_birthdate);
        etPhone = findViewById(R.id.et_phone);
        etPassword = findViewById(R.id.et_reg_password);
        etConfirmPassword = findViewById(R.id.et_confirm_password);
        btnRegister = findViewById(R.id.btn_register);
        tvBackToLogin = findViewById(R.id.tv_back_to_login);

        // Set up listeners
        btnRegister.setOnClickListener(v -> registerUser());
        tvBackToLogin.setOnClickListener(v -> finish()); // Go back to Login
        etBirthdate.setOnClickListener(v -> showDatePickerDialog());
        etBirthdate.setFocusable(false); // Disable typing for date field
    }

    // --- Date Picker for Birthdate ---
    private void showDatePickerDialog() {
        final Calendar c = Calendar.getInstance();
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    // Month is 0-indexed, so add 1
                    String selectedDate = selectedDay + "/" + (selectedMonth + 1) + "/" + selectedYear;
                    etBirthdate.setText(selectedDate);
                }, year, month, day);

        datePickerDialog.show();
    }

    // --- Validation and Registration ---
    private void registerUser() {
        String firstName = etFirstName.getText().toString().trim();
        String lastName = etLastName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String birthdate = etBirthdate.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String confirmPassword = etConfirmPassword.getText().toString().trim();

        if (!validateInput(firstName, lastName, email, birthdate, phone, password, confirmPassword)) {
            return;
        }

        // Show loading (Optional: Add a ProgressBar in XML and show it here)

        // 1. Create user in Firebase Authentication
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "createUserWithEmail:success");
                        FirebaseUser user = mAuth.getCurrentUser();

                        // 2. Store additional details in Realtime Database
                        if (user != null) {
                            storeUserDetails(user.getUid(), firstName, lastName, birthdate, phone);
                        }
                    } else {
                        Log.w(TAG, "createUserWithEmail:failure", task.getException());
                        Toast.makeText(RegisterActivity.this, "Registration failed: " + task.getException().getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    // --- Store additional data in Realtime Database ---
    private void storeUserDetails(String userId, String firstName, String lastName, String birthdate, String phone) {
        Map<String, Object> userDetails = new HashMap<>();
        userDetails.put("firstName", firstName);
        userDetails.put("lastName", lastName);
        userDetails.put("birthdate", birthdate);
        userDetails.put("phone", phone);
        userDetails.put("email", mAuth.getCurrentUser().getEmail());

        // Store data under the user's unique Firebase ID (UID)
        // FIXED: Added listeners to ensure DB write succeeds before navigating
        mDatabase.child(userId).setValue(userDetails)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "User data saved to Realtime DB");
                    Toast.makeText(RegisterActivity.this, "Registration successful!", Toast.LENGTH_SHORT).show();
                    goToHome();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to save user data: " + e.getMessage());
                    Toast.makeText(RegisterActivity.this, "Account created, but failed to save details. Check internet.", Toast.LENGTH_LONG).show();
                    // Even if DB fails, Auth succeeded, so we usually still let them in:
                    goToHome();
                });
    }

    // --- Input Validation Utility ---
    private boolean validateInput(String fName, String lName, String email, String bdate, String phone, String pass, String confPass) {
        if (fName.isEmpty() || lName.isEmpty() || email.isEmpty() || bdate.isEmpty() || phone.isEmpty() || pass.isEmpty() || confPass.isEmpty()) {
            Toast.makeText(this, "All fields are required.", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Invalid email address");
            etEmail.requestFocus();
            return false;
        }
        if (pass.length() < 6) {
            etPassword.setError("Password must be at least 6 characters");
            etPassword.requestFocus();
            return false;
        }
        if (!pass.equals(confPass)) {
            etConfirmPassword.setError("Passwords do not match");
            etConfirmPassword.requestFocus();
            return false;
        }
        return true;
    }

    // --- Navigation ---
    private void goToHome() {
        Intent intent = new Intent(RegisterActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK); // Clear back stack
        startActivity(intent);
        finish();
    }
}