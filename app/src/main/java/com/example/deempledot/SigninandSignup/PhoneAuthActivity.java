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

import com.example.deempledot.MainActivity.MainActivity;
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
    private TextView tvResendOtp, tvMaskedPhone, tvTitle;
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
        tvMaskedPhone = findViewById(R.id.tv_masked_phone);
        tvTitle = findViewById(R.id.tv_phone_title);
        layoutOtpVerify = findViewById(R.id.layout_otp_verify);
        progressBar = findViewById(R.id.progressBarPhone);

        // --- AUTO START LOGIC ---
        // Check if phone number was passed from Login/Register
        String passedPhone = getIntent().getStringExtra("PHONE_NUMBER");

        if (passedPhone != null && !passedPhone.isEmpty()) {
            // Auto-format for India if needed
            if (!passedPhone.startsWith("+")) {
                passedPhone = "+91" + passedPhone;
            }

            // Set text and lock the field
            etPhone.setText(passedPhone);
            etPhone.setEnabled(false); // Lock it so user knows it's automatic
            btnGetOtp.setVisibility(View.GONE); // Hide the manual button

            // Start verification immediately
            startPhoneNumberVerification(passedPhone);
        }

        // --- BUTTON LISTENERS (For Manual Flow or Resend) ---

        btnGetOtp.setOnClickListener(v -> {
            String phone = etPhone.getText().toString().trim();
            if (validatePhone(phone)) {
                if (!phone.startsWith("+")) phone = "+91" + phone;
                startPhoneNumberVerification(phone);
            }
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
            if (!phone.startsWith("+")) phone = "+91" + phone;
            resendVerificationCode(phone, mResendToken);
        });
    }

    private boolean validatePhone(String phone) {
        if (TextUtils.isEmpty(phone)) {
            etPhone.setError("Enter phone number");
            return false;
        }
        if (phone.length() < 10) {
            etPhone.setError("Invalid number");
            return false;
        }
        return true;
    }

    private void startPhoneNumberVerification(String phoneNumber) {
        progressBar.setVisibility(View.VISIBLE);

        // Setup Firebase Phone Auth options
        PhoneAuthOptions options =
                PhoneAuthOptions.newBuilder(mAuth)
                        .setPhoneNumber(phoneNumber)
                        .setTimeout(60L, TimeUnit.SECONDS)
                        .setActivity(this)
                        .setCallbacks(mCallbacks)
                        .build();
        PhoneAuthProvider.verifyPhoneNumber(options);
    }

    private void resendVerificationCode(String phoneNumber, PhoneAuthProvider.ForceResendingToken token) {
        progressBar.setVisibility(View.VISIBLE);
        Toast.makeText(this, "Resending OTP...", Toast.LENGTH_SHORT).show();

        PhoneAuthOptions options =
                PhoneAuthOptions.newBuilder(mAuth)
                        .setPhoneNumber(phoneNumber)
                        .setTimeout(60L, TimeUnit.SECONDS)
                        .setActivity(this)
                        .setCallbacks(mCallbacks)
                        .setForceResendingToken(token)
                        .build();
        PhoneAuthProvider.verifyPhoneNumber(options);
    }

    // --- FIREBASE CALLBACKS ---
    private PhoneAuthProvider.OnVerificationStateChangedCallbacks mCallbacks =
            new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {

                @Override
                public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {
                    // This happens if Google Play Services automatically reads the SMS
                    progressBar.setVisibility(View.GONE);
                    String code = credential.getSmsCode();

                    if (code != null) {
                        etOtp.setText(code); // Auto-fill the OTP box
                        verifyPhoneNumberWithCode(mVerificationId, code);
                    } else {
                        // Instant verification (Device verification)
                        signInWithPhoneAuthCredential(credential);
                    }
                }

                @Override
                public void onVerificationFailed(@NonNull FirebaseException e) {
                    progressBar.setVisibility(View.GONE);
                    // Enable manual editing if auto-verify fails
                    etPhone.setEnabled(true);
                    btnGetOtp.setVisibility(View.VISIBLE);

                    String msg = e.getMessage();
                    if (msg != null && msg.contains("invalid")) {
                        msg = "Invalid Phone Number format.";
                    }
                    Toast.makeText(PhoneAuthActivity.this, "Verification Failed: " + msg, Toast.LENGTH_LONG).show();
                }

                @Override
                public void onCodeSent(@NonNull String verificationId,
                                       @NonNull PhoneAuthProvider.ForceResendingToken token) {
                    progressBar.setVisibility(View.GONE);
                    mVerificationId = verificationId;
                    mResendToken = token;

                    // Update UI to show OTP Entry
                    tvTitle.setText("Enter OTP");
                    layoutOtpVerify.setVisibility(View.VISIBLE);
                    btnGetOtp.setVisibility(View.GONE);

                    // Show Masked Number for privacy
                    String fullPhone = etPhone.getText().toString().trim();
                    tvMaskedPhone.setText("OTP sent to " + getMaskedPhoneNumber(fullPhone));

                    Toast.makeText(PhoneAuthActivity.this, "OTP Sent!", Toast.LENGTH_SHORT).show();
                }
            };

    private String getMaskedPhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.length() < 6) return phoneNumber;
        // Keep first 3 chars (+91) and last 4 digits
        String start = phoneNumber.substring(0, 3);
        String end = phoneNumber.substring(phoneNumber.length() - 4);
        return start + " ****** " + end;
    }

    private void verifyPhoneNumberWithCode(String verificationId, String code) {
        if (verificationId == null) return;

        progressBar.setVisibility(View.VISIBLE);
        PhoneAuthCredential credential = PhoneAuthProvider.getCredential(verificationId, code);
        signInWithPhoneAuthCredential(credential);
    }

    private void signInWithPhoneAuthCredential(PhoneAuthCredential credential) {
        // Current user is expected to be logged in (from Login/Register step)
        if (mAuth.getCurrentUser() != null) {
            mAuth.getCurrentUser().linkWithCredential(credential)
                    .addOnCompleteListener(this, task -> {
                        progressBar.setVisibility(View.GONE);
                        if (task.isSuccessful()) {
                            goToHome();
                        } else {
                            // If user is already linked or error occurs, try just entering the app
                            if (task.getException() != null &&
                                    task.getException().getMessage().contains("already linked")) {
                                goToHome();
                            } else {
                                Toast.makeText(PhoneAuthActivity.this, "Linking Error: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
        } else {
            // Fallback: If session was lost, try standard sign-in
            mAuth.signInWithCredential(credential)
                    .addOnCompleteListener(this, task -> {
                        progressBar.setVisibility(View.GONE);
                        if (task.isSuccessful()) {
                            goToHome();
                        } else {
                            Toast.makeText(PhoneAuthActivity.this, "Authentication Failed", Toast.LENGTH_SHORT).show();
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