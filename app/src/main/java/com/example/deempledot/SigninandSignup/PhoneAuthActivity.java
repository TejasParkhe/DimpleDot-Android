package com.example.deempledot.SigninandSignup;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.deempledot.MainActivity;
import com.example.deempledot.R;
import com.google.firebase.FirebaseException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;

import java.util.concurrent.TimeUnit;

public class PhoneAuthActivity extends AppCompatActivity {

    private EditText etPhone, etOtp;
    private Button btnGetOtp, btnVerifyOtp;
    private TextView tvResendOtp;
    private LinearLayout layoutOtpVerify;
    private ProgressBar progressBar;

    private FirebaseAuth mAuth;
    private String mVerificationId;
    private PhoneAuthProvider.ForceResendingToken mResendToken;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_phone_auth);

        mAuth = FirebaseAuth.getInstance();

        // Initialize Views
        etPhone = findViewById(R.id.et_phone_auth);
        etOtp = findViewById(R.id.et_otp_digit);
        btnGetOtp = findViewById(R.id.btn_get_otp);
        btnVerifyOtp = findViewById(R.id.btn_verify_otp);
        tvResendOtp = findViewById(R.id.tv_resend_otp);
        layoutOtpVerify = findViewById(R.id.layout_otp_verify);
        progressBar = findViewById(R.id.progressBarPhone);

        // Check if phone number was passed from Login/Register
        String passedPhone = getIntent().getStringExtra("PHONE_NUMBER");
        if (passedPhone != null && !passedPhone.isEmpty()) {
            etPhone.setText(passedPhone);
        }

        btnGetOtp.setOnClickListener(v -> {
            String phone = etPhone.getText().toString().trim();
            if (TextUtils.isEmpty(phone)) {
                etPhone.setError("Enter valid phone number");
                return;
            }
            if (phone.length() < 10) {
                etPhone.setError("Include country code (e.g., +1...)");
                return;
            }
            startPhoneNumberVerification(phone);
        });

        btnVerifyOtp.setOnClickListener(v -> {
            String code = etOtp.getText().toString().trim();
            if (TextUtils.isEmpty(code) || code.length() < 6) {
                etOtp.setError("Enter 6-digit code");
                return;
            }
            verifyPhoneNumberWithCode(mVerificationId, code);
        });

        tvResendOtp.setOnClickListener(v -> {
            String phone = etPhone.getText().toString().trim();
            resendVerificationCode(phone, mResendToken);
        });
    }

    private void startPhoneNumberVerification(String phoneNumber) {
        progressBar.setVisibility(View.VISIBLE);
        btnGetOtp.setEnabled(false);

        PhoneAuthOptions options =
                PhoneAuthOptions.newBuilder(mAuth)
                        .setPhoneNumber(phoneNumber)       // Phone number to verify
                        .setTimeout(60L, TimeUnit.SECONDS) // Timeout and unit
                        .setActivity(this)                 // Activity (for callback binding)
                        .setCallbacks(mCallbacks)          // OnVerificationStateChangedCallbacks
                        .build();
        PhoneAuthProvider.verifyPhoneNumber(options);
    }

    private void resendVerificationCode(String phoneNumber, PhoneAuthProvider.ForceResendingToken token) {
        progressBar.setVisibility(View.VISIBLE);
        PhoneAuthOptions options =
                PhoneAuthOptions.newBuilder(mAuth)
                        .setPhoneNumber(phoneNumber)
                        .setTimeout(60L, TimeUnit.SECONDS)
                        .setActivity(this)
                        .setCallbacks(mCallbacks)
                        .setForceResendingToken(token) // Use the token for resend
                        .build();
        PhoneAuthProvider.verifyPhoneNumber(options);
    }

    private PhoneAuthProvider.OnVerificationStateChangedCallbacks mCallbacks =
            new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {

                @Override
                public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {
                    // This callback will be invoked in two situations:
                    // 1 - Instant verification. In some cases the phone number can be instantly
                    //     verified without needing to send or enter a verification code.
                    // 2 - Auto-retrieval. On some devices Google Play services can automatically
                    //     detect the incoming verification SMS and perform verification without
                    //     user action.
                    progressBar.setVisibility(View.GONE);
                    String code = credential.getSmsCode();
                    if (code != null) {
                        etOtp.setText(code);
                        verifyPhoneNumberWithCode(mVerificationId, code);
                    } else {
                        signInWithPhoneAuthCredential(credential);
                    }
                }

                @Override
                public void onVerificationFailed(@NonNull FirebaseException e) {
                    progressBar.setVisibility(View.GONE);
                    btnGetOtp.setEnabled(true);
                    Toast.makeText(PhoneAuthActivity.this, "Verification Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }

                @Override
                public void onCodeSent(@NonNull String verificationId,
                                       @NonNull PhoneAuthProvider.ForceResendingToken token) {
                    // The SMS verification code has been sent to the provided phone number
                    progressBar.setVisibility(View.GONE);
                    mVerificationId = verificationId;
                    mResendToken = token;

                    // Show OTP fields
                    layoutOtpVerify.setVisibility(View.VISIBLE);
                    btnGetOtp.setVisibility(View.GONE);
                    etPhone.setEnabled(false); // Lock phone field
                    Toast.makeText(PhoneAuthActivity.this, "Code sent!", Toast.LENGTH_SHORT).show();
                }
            };

    private void verifyPhoneNumberWithCode(String verificationId, String code) {
        PhoneAuthCredential credential = PhoneAuthProvider.getCredential(verificationId, code);
        signInWithPhoneAuthCredential(credential);
    }

    private void signInWithPhoneAuthCredential(PhoneAuthCredential credential) {
        progressBar.setVisibility(View.VISIBLE);

        // Link the phone credential to the currently signed-in Email/Password user
        // This makes it a true "2-Step" process
        if (mAuth.getCurrentUser() != null) {
            mAuth.getCurrentUser().linkWithCredential(credential)
                    .addOnCompleteListener(this, task -> {
                        progressBar.setVisibility(View.GONE);
                        if (task.isSuccessful()) {
                            goToHome();
                        } else {
                            // If linking fails (e.g. phone already used), we might still want to let them in
                            // depending on strictness. Here we will show error.
                            if (task.getException() != null && task.getException().getMessage().contains("already linked")) {
                                goToHome(); // It's already fine
                            } else {
                                Toast.makeText(PhoneAuthActivity.this, "Auth Error: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
        } else {
            // Fallback if session was lost
            mAuth.signInWithCredential(credential)
                    .addOnCompleteListener(this, task -> {
                        progressBar.setVisibility(View.GONE);
                        if (task.isSuccessful()) {
                            goToHome();
                        } else {
                            Toast.makeText(PhoneAuthActivity.this, "Auth Failed", Toast.LENGTH_SHORT).show();
                        }
                    });
        }
    }

    private void goToHome() {
        Intent intent = new Intent(PhoneAuthActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}