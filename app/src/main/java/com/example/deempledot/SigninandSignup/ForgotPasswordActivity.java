package com.example.deempledot.SigninandSignup;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.deempledot.R;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;

public class ForgotPasswordActivity extends AppCompatActivity {

    private EditText etEmail;
    private Button btnReset;
    private TextView tvBackLogin;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        etEmail = findViewById(R.id.et_fp_email);
        btnReset = findViewById(R.id.btn_reset_password);
        tvBackLogin = findViewById(R.id.tv_back_login);

        // initialize firebase auth
        mAuth = FirebaseAuth.getInstance();

        btnReset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                // read and trim email
                String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";

                // basic empty check
                if (TextUtils.isEmpty(email)) {
                    etEmail.setError("Email is required");
                    etEmail.requestFocus();
                    return;
                }

                // email format validation
                if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    etEmail.setError("Please enter a valid email address");
                    etEmail.requestFocus();
                    return;
                }

                // proceed to reset
                resetPassword(email);
            }
        });

        tvBackLogin.setOnClickListener(v -> finish()); // Go back to Login Activity
    }

    private void resetPassword(String email) {
        // disable button and show sending state
        btnReset.setEnabled(false);
        String previousText = btnReset.getText().toString();
        btnReset.setText("Sending...");

        // ensure mAuth is available
        if (mAuth == null) {
            Toast.makeText(this, "Authentication service not available. Try again later.", Toast.LENGTH_LONG).show();
            btnReset.setEnabled(true);
            btnReset.setText(previousText);
            return;
        }

        mAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(new OnCompleteListener<Void>() {
                    @Override
                    public void onComplete(Task<Void> task) {
                        // restore button state
                        btnReset.setEnabled(true);
                        btnReset.setText(previousText);

                        if (task.isSuccessful()) {
                            Toast.makeText(ForgotPasswordActivity.this,
                                    "Reset link sent to your email. Check your inbox (or spam).",
                                    Toast.LENGTH_LONG).show();

                            // optionally clear the email field
                            etEmail.setText("");

                            // finish activity so user can go back to login
                            finish();
                        } else {
                            // provide a helpful error message
                            String error = "Failed to send reset email. Please try again.";
                            if (task.getException() != null && task.getException().getMessage() != null) {
                                String ex = task.getException().getMessage();
                                // simplify some common messages (optional)
                                if (ex.contains("There is no user record corresponding")) {
                                    error = "No account exists with this email.";
                                } else {
                                    error = ex;
                                }
                            }
                            Toast.makeText(ForgotPasswordActivity.this, error, Toast.LENGTH_LONG).show();
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    // This catches network / permission failures etc.
                    btnReset.setEnabled(true);
                    btnReset.setText(previousText);
                    String msg = e.getMessage() != null ? e.getMessage() : "Error while sending reset email.";
                    Toast.makeText(ForgotPasswordActivity.this, msg, Toast.LENGTH_LONG).show();
                });
    }
}
