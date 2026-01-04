package com.example.deempledot.SigninandSignup;

import static android.content.ContentValues.TAG;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.deempledot.MainActivity;
import com.example.deempledot.R;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private EditText etFirstName, etLastName, etEmail, etBirthdate, etPhone, etPassword, etConfirmPassword;
    private MaterialButton btnRegister, btnGoogleSignUp;
    private TextView tvBackToLogin;

    // UI Containers to hide/show fields
    private TextInputLayout tilPassword, tilConfirmPassword;

    // Firebase & Google
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private GoogleSignInClient mGoogleSignInClient;

    // Flag to track if we are in the middle of a Google Signup flow
    private boolean isGoogleSignupInProgress = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, systemBars.top, 0, systemBars.bottom);
            return insets;
        });

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference("Users");

        initViews();
        setupGoogleAuth();
        setupListeners();
    }

    private void initViews() {
        etFirstName = findViewById(R.id.et_first_name);
        etLastName = findViewById(R.id.et_last_name);
        etEmail = findViewById(R.id.et_reg_email);
        etBirthdate = findViewById(R.id.et_birthdate);
        etPhone = findViewById(R.id.et_phone);
        etPassword = findViewById(R.id.et_reg_password);
        etConfirmPassword = findViewById(R.id.et_confirm_password);

        // We need parent layouts to hide passwords during Google signup
        tilPassword = (TextInputLayout) etPassword.getParent().getParent();
        tilConfirmPassword = (TextInputLayout) etConfirmPassword.getParent().getParent();

        btnRegister = findViewById(R.id.btn_register);
        btnGoogleSignUp = findViewById(R.id.btn_google_signup);
        tvBackToLogin = findViewById(R.id.tv_back_to_login);
    }

    private void setupGoogleAuth() {
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);
    }

    private void setupListeners() {
        // Dynamic click listener based on mode
        btnRegister.setOnClickListener(v -> {
            if (isGoogleSignupInProgress) {
                completeGoogleRegistration();
            } else {
                registerManually();
            }
        });

        btnGoogleSignUp.setOnClickListener(v -> signUpWithGoogle());
        tvBackToLogin.setOnClickListener(v -> finish());
        etBirthdate.setOnClickListener(v -> showDatePickerDialog());
    }

    // --- 1. Google Sign Up Flow ---

    private void signUpWithGoogle() {
        Intent signInIntent = mGoogleSignInClient.getSignInIntent();
        googleSignInLauncher.launch(signInIntent);
    }

    private final ActivityResultLauncher<Intent> googleSignInLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                    try {
                        GoogleSignInAccount account = task.getResult(ApiException.class);
                        firebaseAuthWithGoogle(account);
                    } catch (ApiException e) {
                        Toast.makeText(this, "Google sign up failed.", Toast.LENGTH_SHORT).show();
                    }
                }
            });

    private void firebaseAuthWithGoogle(GoogleSignInAccount acct) {
        AuthCredential credential = GoogleAuthProvider.getCredential(acct.getIdToken(), null);
        mAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            checkUserExistsOrPromptDetails(user, acct);
                        }
                    } else {
                        Toast.makeText(RegisterActivity.this, "Authentication Failed.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // --- 2. Intelligent Check: Exists? or Need Phone? ---

    private void checkUserExistsOrPromptDetails(FirebaseUser user, GoogleSignInAccount acct) {
        mDatabase.child(user.getUid()).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // CASE A: User already has data (and likely a phone number). Login immediately.
                    Toast.makeText(RegisterActivity.this, "Welcome back!", Toast.LENGTH_SHORT).show();
                    goToMain();
                } else {
                    // CASE B: New User. Google doesn't give phone. WE MUST ASK FOR IT.
                    setupFormForGoogleCompletion(acct);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(RegisterActivity.this, "Database Error", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupFormForGoogleCompletion(GoogleSignInAccount acct) {
        // 1. Pre-fill Name and Email from Google
        String fullName = acct.getDisplayName();
        String firstName = "User";
        String lastName = "";

        if (fullName != null) {
            String[] parts = fullName.split(" ");
            if (parts.length > 0) firstName = parts[0];
            if (parts.length > 1) lastName = parts[parts.length - 1];
        }

        etFirstName.setText(firstName);
        etLastName.setText(lastName);
        etEmail.setText(acct.getEmail());

        // 2. Lock fields that don't need changing
        etEmail.setEnabled(false); // Validated by Google already

        // 3. Hide Password fields (Not needed for Google Auth)
        tilPassword.setVisibility(View.GONE);
        tilConfirmPassword.setVisibility(View.GONE);

        // 4. Update UI to prompt for Phone
        isGoogleSignupInProgress = true; // Switch mode
        btnGoogleSignUp.setVisibility(View.GONE); // Hide Google button
        tvBackToLogin.setVisibility(View.GONE);

        btnRegister.setText("Complete Registration");

        Toast.makeText(this, "Sign-in successful! Please enter your Phone Number to finish.", Toast.LENGTH_LONG).show();
        etPhone.requestFocus();
    }

    private void completeGoogleRegistration() {
        // Only validate the fields we need
        String fName = etFirstName.getText().toString().trim();
        String lName = etLastName.getText().toString().trim();
        String bDate = etBirthdate.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String email = etEmail.getText().toString().trim();

        if (fName.isEmpty() || lName.isEmpty() || bDate.isEmpty() || phone.isEmpty()) {
            Toast.makeText(this, "Phone Number and Birthdate are compulsory!", Toast.LENGTH_SHORT).show();
            return;
        }

        // Save to Database directly (User is already Auth'd via Google)
        saveUserToDatabase(mAuth.getCurrentUser().getUid(), fName, lName, bDate, phone, email);
    }

    // --- 3. Manual Registration Flow ---

    private void registerManually() {
        String fName = etFirstName.getText().toString().trim();
        String lName = etLastName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String bDate = etBirthdate.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String pass = etPassword.getText().toString().trim();
        String confPass = etConfirmPassword.getText().toString().trim();

        if (!validateInput(fName, lName, email, bDate, phone, pass, confPass)) return;

        mAuth.createUserWithEmailAndPassword(email, pass)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            saveUserToDatabase(user.getUid(), fName, lName, bDate, phone, email);
                        }
                    } else {
                        Toast.makeText(RegisterActivity.this, "Registration failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    // --- 4. Database Save (Common for both flows) ---

    private void saveUserToDatabase(String uid, String fName, String lName, String bDate, String phone, String email) {
        Map<String, Object> userMap = new HashMap<>();
        userMap.put("firstName", fName);
        userMap.put("lastName", lName);
        userMap.put("birthdate", bDate);
        userMap.put("phone", phone); // Now guaranteed to be filled
        userMap.put("email", email);

        mDatabase.child(uid).setValue(userMap)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(RegisterActivity.this, "Account Created Successfully!", Toast.LENGTH_SHORT).show();
                    goToMain();
                })
                .addOnFailureListener(e -> Toast.makeText(RegisterActivity.this, "Failed to save profile.", Toast.LENGTH_SHORT).show());
    }

    // --- Utilities ---

    private void goToMain() {
        Intent intent = new Intent(RegisterActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private boolean validateInput(String fName, String lName, String email, String bdate, String phone, String pass, String confPass) {
        if (fName.isEmpty() || lName.isEmpty() || email.isEmpty() || bdate.isEmpty() || phone.isEmpty() || pass.isEmpty()) {
            Toast.makeText(this, "Please fill all fields.", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Invalid Email");
            return false;
        }
        if (pass.length() < 6) {
            etPassword.setError("Min 6 chars required");
            return false;
        }
        if (!pass.equals(confPass)) {
            etConfirmPassword.setError("Passwords do not match");
            return false;
        }
        return true;
    }

    private void showDatePickerDialog() {
        final Calendar c = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, day) -> {
            etBirthdate.setText(day + "/" + (month + 1) + "/" + year);
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }
}