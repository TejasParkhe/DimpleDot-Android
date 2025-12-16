package com.example.deempledot.AboutUsActivity;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.deempledot.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class AboutUsActivity extends AppCompatActivity {

    // UI Components
    private TextView tvAppName, tvTagline, tvDescription, tvMission;
    private TextView tvFeature1, tvFeature2, tvFeature3;
    private TextView tvEmail, tvPhone, tvAddress, tvVersion;
    private ProgressBar progressBar;
    private LinearLayout layoutContent;

    // Firebase
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_about_us);

        // FIX: Only apply bottom padding. Top padding is handled by XML (fitsSystemWindows)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, 0, 0, systemBars.bottom);
            return insets;
        });

        // Initialize Firebase Reference
        mDatabase = FirebaseDatabase.getInstance().getReference("AboutUs");

        initViews();
        fetchAboutUsData();
    }

    private void initViews() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvAppName = findViewById(R.id.tvAppName);
        tvTagline = findViewById(R.id.tvTagline);
        tvDescription = findViewById(R.id.tvDescription);
        tvMission = findViewById(R.id.tvMission);

        tvFeature1 = findViewById(R.id.tvFeature1);
        tvFeature2 = findViewById(R.id.tvFeature2);
        tvFeature3 = findViewById(R.id.tvFeature3);

        tvEmail = findViewById(R.id.tvEmail);
        tvPhone = findViewById(R.id.tvPhone);
        tvAddress = findViewById(R.id.tvAddress);
        tvVersion = findViewById(R.id.tvVersion);

        progressBar = findViewById(R.id.progressBar);
        layoutContent = findViewById(R.id.layoutContent);
    }

    private void fetchAboutUsData() {
        progressBar.setVisibility(View.VISIBLE);
        layoutContent.setVisibility(View.GONE);

        mDatabase.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // Header
                    setText(tvAppName, snapshot.child("appName").getValue(String.class));
                    setText(tvTagline, snapshot.child("tagline").getValue(String.class));

                    // Main Content
                    setText(tvDescription, snapshot.child("description").getValue(String.class));
                    setText(tvMission, snapshot.child("mission").getValue(String.class));

                    // Features
                    setText(tvFeature1, snapshot.child("features").child("feature1").getValue(String.class));
                    setText(tvFeature2, snapshot.child("features").child("feature2").getValue(String.class));
                    setText(tvFeature3, snapshot.child("features").child("feature3").getValue(String.class));

                    // Contact
                    setText(tvEmail, snapshot.child("contact").child("email").getValue(String.class));
                    setText(tvPhone, snapshot.child("contact").child("phone").getValue(String.class));
                    setText(tvAddress, snapshot.child("contact").child("address").getValue(String.class));

                    // Version
                    String ver = snapshot.child("version").getValue(String.class);
                    tvVersion.setText(ver != null ? "Version " + ver : "Version 1.0");

                    // Show content
                    progressBar.setVisibility(View.GONE);
                    layoutContent.setVisibility(View.VISIBLE);
                } else {
                    Toast.makeText(AboutUsActivity.this, "Data not found", Toast.LENGTH_SHORT).show();
                    progressBar.setVisibility(View.GONE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(AboutUsActivity.this, "Failed to load data", Toast.LENGTH_SHORT).show();
                progressBar.setVisibility(View.GONE);
            }
        });
    }

    // Helper to safely set text
    private void setText(TextView view, String text) {
        if (text != null && !text.isEmpty()) {
            view.setText(text);
        } else {
            view.setText("N/A");
        }
    }
}