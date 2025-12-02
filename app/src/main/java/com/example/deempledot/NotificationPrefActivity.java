package com.example.deempledot;

import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

public class NotificationPrefActivity extends AppCompatActivity {

    // UI Components
    private MaterialToolbar toolbar;
    private SwitchMaterial switchOrderStatus, switchSmsUpdates, switchDiscounts, switchEmail;
    private MaterialButton btnSavePrefs;

    // Firebase
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private String currentUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_notification_pref);

        // Adjust for system bars
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        if (mAuth.getCurrentUser() != null) {
            currentUserId = mAuth.getCurrentUser().getUid();
            // Path: Users/{uid}/Settings/Notifications
            mDatabase = FirebaseDatabase.getInstance().getReference("Users")
                    .child(currentUserId).child("Settings").child("Notifications");
        } else {
            Toast.makeText(this, "Please Login First", Toast.LENGTH_SHORT).show();
            // In a real app, you might finish() here or redirect to login
        }

        initViews();
        setupListeners();

        // Fetch existing settings if logged in
        if (mDatabase != null) {
            loadPreferences();
        }
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbarNotifications);

        switchOrderStatus = findViewById(R.id.switchOrderStatus);
        switchSmsUpdates = findViewById(R.id.switchSmsUpdates);
        switchDiscounts = findViewById(R.id.switchDiscounts);
        switchEmail = findViewById(R.id.switchEmail);

        // Note: switchSecurity is static/disabled in XML, so we don't necessarily need to bind it
        // unless we want to change it programmatically later.

        btnSavePrefs = findViewById(R.id.btnSavePrefs);
    }

    private void setupListeners() {
        toolbar.setNavigationOnClickListener(v -> onBackPressed());

        btnSavePrefs.setOnClickListener(v -> savePreferences());
    }

    private void loadPreferences() {
        // Disable button while loading
        btnSavePrefs.setEnabled(false);
        btnSavePrefs.setText("Loading...");

        mDatabase.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // Get boolean values, defaulting to true if null (or whatever default you prefer)
                    Boolean orderStatus = snapshot.child("orderStatus").getValue(Boolean.class);
                    Boolean smsUpdates = snapshot.child("smsUpdates").getValue(Boolean.class);
                    Boolean discounts = snapshot.child("discounts").getValue(Boolean.class);
                    Boolean email = snapshot.child("emailNewsletter").getValue(Boolean.class);

                    // Apply to switches (Default to true if data is missing)
                    switchOrderStatus.setChecked(orderStatus != null ? orderStatus : true);
                    switchSmsUpdates.setChecked(smsUpdates != null ? smsUpdates : true);
                    switchDiscounts.setChecked(discounts != null ? discounts : true);
                    switchEmail.setChecked(email != null ? email : false); // Email default false often
                }

                // Re-enable button
                btnSavePrefs.setEnabled(true);
                btnSavePrefs.setText("Save Preferences");
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(NotificationPrefActivity.this, "Failed to load settings", Toast.LENGTH_SHORT).show();
                btnSavePrefs.setEnabled(true);
                btnSavePrefs.setText("Save Preferences");
            }
        });
    }

    private void savePreferences() {
        if (mDatabase == null) return;

        btnSavePrefs.setText("Saving...");
        btnSavePrefs.setEnabled(false);

        // Gather Data
        Map<String, Object> prefs = new HashMap<>();
        prefs.put("orderStatus", switchOrderStatus.isChecked());
        prefs.put("smsUpdates", switchSmsUpdates.isChecked());
        prefs.put("discounts", switchDiscounts.isChecked());
        prefs.put("emailNewsletter", switchEmail.isChecked());

        // Security is always true
        prefs.put("securityAlerts", true);
        prefs.put("lastUpdated", System.currentTimeMillis());

        // Save to Firebase
        mDatabase.setValue(prefs)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(NotificationPrefActivity.this, "Preferences Saved!", Toast.LENGTH_SHORT).show();
                    btnSavePrefs.setText("Save Preferences");
                    btnSavePrefs.setEnabled(true);
                    finish(); // Go back
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(NotificationPrefActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    btnSavePrefs.setText("Save Preferences");
                    btnSavePrefs.setEnabled(true);
                });
    }
}