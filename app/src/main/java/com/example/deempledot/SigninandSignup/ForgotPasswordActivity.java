package com.example.deempledot.SigninandSignup;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.deempledot.R;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;

public class ForgotPasswordActivity extends AppCompatActivity {

    private EditText etEmail;
    private MaterialButton btnReset;
    private LinearLayout btnBackLogin; // Changed to layout for bigger click area
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 1. Enable Edge-to-Edge for premium look
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_forgot_password);

        // 2. Handle System Bars padding
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, systemBars.top, 0, systemBars.bottom);
            return insets;
        });

        // Initialize UI
        etEmail = findViewById(R.id.et_fp_email);
        btnReset = findViewById(R.id.btn_reset_password);
        btnBackLogin = findViewById(R.id.layout_back_login);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();

        btnReset.setOnClickListener(v -> handleResetClick());
        btnBackLogin.setOnClickListener(v -> finish());
    }

    private void handleResetClick() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";

        if (TextUtils.isEmpty(email)) {
            etEmail.setError("Email is required");
            etEmail.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Please enter a valid email address");
            etEmail.requestFocus();
            return;
        }

        resetPassword(email);
    }

    private void resetPassword(String email) {
        // Disable button to prevent double clicks
        btnReset.setEnabled(false);
        String originalText = btnReset.getText().toString();
        btnReset.setText("Sending...");

        if (mAuth == null) {
            Toast.makeText(this, "Authentication service error.", Toast.LENGTH_SHORT).show();
            resetButtonState(originalText);
            return;
        }

        mAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {
                    resetButtonState(originalText);

                    if (task.isSuccessful()) {
                        // Success Feedback
                        Toast.makeText(ForgotPasswordActivity.this,
                                "Reset link sent! Check your inbox.",
                                Toast.LENGTH_LONG).show();
                        etEmail.setText("");

                        // Optional: Navigate back to login automatically after delay
                        finish();
                    } else {
                        // Error Handling
                        String errorMsg = "Failed to send email.";
                        if (task.getException() != null) {
                            String ex = task.getException().getMessage();
                            if (ex != null && ex.contains("no user record")) {
                                errorMsg = "No account found with this email.";
                            } else {
                                errorMsg = ex;
                            }
                        }
                        Toast.makeText(ForgotPasswordActivity.this, errorMsg, Toast.LENGTH_LONG).show();
                    }
                })
                .addOnFailureListener(e -> {
                    resetButtonState(originalText);
                    Toast.makeText(ForgotPasswordActivity.this, "Network Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void resetButtonState(String originalText) {
        btnReset.setEnabled(true);
        btnReset.setText(originalText);
    }
}