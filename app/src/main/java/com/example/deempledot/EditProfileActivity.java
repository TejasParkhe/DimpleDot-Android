package com.example.deempledot;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class EditProfileActivity extends AppCompatActivity {

    // UI Components
    private TextInputEditText etFirstName, etLastName, etPhone, etEmail;
    private MaterialButton btnUpdateProfile;
    private MaterialToolbar toolbar;

    private DatabaseReference mDatabase;
    private String currentUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_edit_profile);

        // Adjust for system bars (Edge to Edge)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize Firebase
        // Firebase
        FirebaseAuth mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference("Users");

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            currentUserId = currentUser.getUid();
        } else {
            // Handle case where user is not logged in
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish(); // Close activity
            return;
        }

        // Initialize Views
        initViews();

        // Load existing data
        fetchUserData();

        // Set Listeners
        btnUpdateProfile.setOnClickListener(v -> updateUserData());

        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void initViews() {
        etFirstName = findViewById(R.id.etFirstName);
        etLastName = findViewById(R.id.etLastName);
        etPhone = findViewById(R.id.etPhone);
        etEmail = findViewById(R.id.etEmail);
        btnUpdateProfile = findViewById(R.id.btnUpdateProfile);
        toolbar = findViewById(R.id.toolbarEditProfile);
    }

    private void fetchUserData() {
        // Show loading state if necessary (optional)

        mDatabase.child(currentUserId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String firstName = snapshot.child("firstName").getValue(String.class);
                    String lastName = snapshot.child("lastName").getValue(String.class);
                    Object phoneObj = snapshot.child("phone").getValue(); // Get as object to be safe
                    String phone = String.valueOf(phoneObj);
                    String email = snapshot.child("email").getValue(String.class);

                    // Populate fields
                    etFirstName.setText(firstName);
                    etLastName.setText(lastName);
                    if (phoneObj != null) etPhone.setText(phone);
                    etEmail.setText(email); // Email is read-only in XML
                } else {
                    Toast.makeText(EditProfileActivity.this, "Profile data not found.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(EditProfileActivity.this, "Failed to load profile: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateUserData() {
        String newFirstName = Objects.requireNonNull(etFirstName.getText()).toString().trim();
        String newLastName = Objects.requireNonNull(etLastName.getText()).toString().trim();
        String newPhone = Objects.requireNonNull(etPhone.getText()).toString().trim();

        // Basic Validation
        if (TextUtils.isEmpty(newFirstName)) {
            etFirstName.setError("First Name is required");
            return;
        }
        if (TextUtils.isEmpty(newLastName)) {
            etLastName.setError("Last Name is required");
            return;
        }
        if (TextUtils.isEmpty(newPhone)) {
            etPhone.setError("Phone is required");
            return;
        }

        // Prepare data for update
        Map<String, Object> updates = new HashMap<>();
        updates.put("firstName", newFirstName);
        updates.put("lastName", newLastName);
        updates.put("phone", newPhone);
        // Note: We do NOT update 'email' here as requested

        // Update in Firebase Realtime Database
        mDatabase.child(currentUserId).updateChildren(updates)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(EditProfileActivity.this, "Profile Updated Successfully", Toast.LENGTH_SHORT).show();
                    // Optional: Finish activity or just stay here
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(EditProfileActivity.this, "Update Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}