package com.example.deempledot.NotificationPrefActivity;

import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.deempledot.R;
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

    private MaterialToolbar toolbar;
    private SwitchMaterial switchOrderStatus, switchSmsUpdates, switchDiscounts, switchEmail;
    private MaterialButton btnSavePrefs;

    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_notification_pref);

        // FIX: Proper Insets handling to prevent "Half Shown" layout
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            androidx.core.graphics.Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            // Only apply BOTTOM padding. Top padding is handled by fitsSystemWindows in XML.
            v.setPadding(0, 0, 0, systemBars.bottom);
            return insets;
        });

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        if (mAuth.getCurrentUser() != null) {
            String uid = mAuth.getCurrentUser().getUid();
            mDatabase = FirebaseDatabase.getInstance().getReference("Users")
                    .child(uid).child("Settings").child("Notifications");
        } else {
            Toast.makeText(this, "Please Login First", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        setupListeners();
        loadPreferences();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbarNotifications);
        switchOrderStatus = findViewById(R.id.switchOrderStatus);
        switchSmsUpdates = findViewById(R.id.switchSmsUpdates);
        switchDiscounts = findViewById(R.id.switchDiscounts);
        switchEmail = findViewById(R.id.switchEmail);
        btnSavePrefs = findViewById(R.id.btnSavePrefs);
    }

    private void setupListeners() {
        toolbar.setNavigationOnClickListener(v -> finish());
        btnSavePrefs.setOnClickListener(v -> savePreferences());
    }

    private void loadPreferences() {
        btnSavePrefs.setEnabled(false);
        btnSavePrefs.setText("Loading...");

        mDatabase.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    switchOrderStatus.setChecked(getBool(snapshot, "orderStatus", true));
                    switchSmsUpdates.setChecked(getBool(snapshot, "smsUpdates", true));
                    switchDiscounts.setChecked(getBool(snapshot, "discounts", true));
                    switchEmail.setChecked(getBool(snapshot, "emailNewsletter", false));
                }
                btnSavePrefs.setEnabled(true);
                btnSavePrefs.setText("Save Preferences");
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(NotificationPrefActivity.this, "Failed to load settings", Toast.LENGTH_SHORT).show();
                btnSavePrefs.setEnabled(true);
                btnSavePrefs.setText("Retry");
            }
        });
    }

    private boolean getBool(DataSnapshot snapshot, String key, boolean defaultValue) {
        Boolean value = snapshot.child(key).getValue(Boolean.class);
        return value != null ? value : defaultValue;
    }

    private void savePreferences() {
        btnSavePrefs.setEnabled(false);
        btnSavePrefs.setText("Saving...");

        Map<String, Object> prefs = new HashMap<>();
        prefs.put("orderStatus", switchOrderStatus.isChecked());
        prefs.put("smsUpdates", switchSmsUpdates.isChecked());
        prefs.put("discounts", switchDiscounts.isChecked());
        prefs.put("emailNewsletter", switchEmail.isChecked());
        prefs.put("securityAlerts", true);
        prefs.put("lastUpdated", System.currentTimeMillis());

        mDatabase.updateChildren(prefs)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(NotificationPrefActivity.this, "Preferences Saved!", Toast.LENGTH_SHORT).show();
                    btnSavePrefs.setText("Save Preferences");
                    btnSavePrefs.setEnabled(true);
                    finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(NotificationPrefActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    btnSavePrefs.setText("Save Preferences");
                    btnSavePrefs.setEnabled(true);
                });
    }
}