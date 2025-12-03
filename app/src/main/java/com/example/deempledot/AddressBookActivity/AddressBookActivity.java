package com.example.deempledot.AddressBookActivity;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.deempledot.R;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AddressBookActivity extends AppCompatActivity {

    // UI Components
    private MaterialToolbar toolbar;
    private LinearLayout btnUseCurrentLocation;
    private TextView tvLocationStatus;
    private TextView tvDisplayAddress; // Top bar address display

    private TextInputEditText etPincode, etCity, etHouse, etRoad;
    private ChipGroup chipGroupType;
    private MaterialButton btnSaveAddress;

    // Firebase
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private String currentUserId;

    // Location
    private FusedLocationProviderClient fusedLocationClient;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    // Store coordinates
    private double currentLatitude = 0.0;
    private double currentLongitude = 0.0;

    // Permission Launcher
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    getCurrentLocation();
                } else {
                    updateStatus("Permission denied");
                    Toast.makeText(this, "Permission required to fetch location", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_address_book);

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
            mDatabase = FirebaseDatabase.getInstance().getReference("Users").child(currentUserId).child("Addresses");
        } else {
            // Optional: Handle guest user or redirect
            Toast.makeText(this, "Not Logged In", Toast.LENGTH_SHORT).show();
        }

        // Initialize Location Client
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        initViews();
        setupListeners();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbarAddress);

        // New Components
        btnUseCurrentLocation = findViewById(R.id.btnUseCurrentLocation);
        tvLocationStatus = findViewById(R.id.tvLocationStatus);
        tvDisplayAddress = findViewById(R.id.tvDisplayAddress);

        etPincode = findViewById(R.id.etPincode);
        etCity = findViewById(R.id.etCity);
        etHouse = findViewById(R.id.etHouse);
        etRoad = findViewById(R.id.etRoad);

        chipGroupType = findViewById(R.id.chipGroupType);
        btnSaveAddress = findViewById(R.id.btnSaveAddress);
    }

    private void setupListeners() {
        toolbar.setNavigationOnClickListener(v -> onBackPressed());

        btnUseCurrentLocation.setOnClickListener(v -> checkPermissionAndGetLocation());

        btnSaveAddress.setOnClickListener(v -> validateAndSaveAddress());
    }

    // --- LOCATION LOGIC ---

    private void checkPermissionAndGetLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            getCurrentLocation();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }

    @SuppressLint("MissingPermission")
    private void getCurrentLocation() {
        updateStatus("Fetching location...");
        tvDisplayAddress.setText("Locating...");

        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        currentLatitude = location.getLatitude();
                        currentLongitude = location.getLongitude();
                        updateStatus("Location found!");
                        decodeLocation(location.getLatitude(), location.getLongitude());
                    } else {
                        updateStatus("GPS unavailable");
                        tvDisplayAddress.setText("Could not determine location");
                    }
                })
                .addOnFailureListener(e -> {
                    updateStatus("Error fetching location");
                    tvDisplayAddress.setText("Error");
                });
    }

    private void decodeLocation(double latitude, double longitude) {
        executorService.execute(() -> {
            Geocoder geocoder = new Geocoder(AddressBookActivity.this, Locale.getDefault());
            try {
                List<Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);
                if (addresses != null && !addresses.isEmpty()) {
                    Address address = addresses.get(0);
                    runOnUiThread(() -> populateAddressFields(address));
                }
            } catch (IOException e) {
                runOnUiThread(() -> {
                    updateStatus("Network error");
                    Toast.makeText(this, "Check internet connection", Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void populateAddressFields(Address address) {
        updateStatus("Address Detected");

        // 1. Update Top Address Bar (The "Professional" display)
        StringBuilder fullAddress = new StringBuilder();
        if (address.getMaxAddressLineIndex() >= 0) {
            fullAddress.append(address.getAddressLine(0));
        } else {
            // Fallback if full line is empty
            if (address.getSubThoroughfare() != null) fullAddress.append(address.getSubThoroughfare()).append(", ");
            if (address.getThoroughfare() != null) fullAddress.append(address.getThoroughfare()).append(", ");
            if (address.getLocality() != null) fullAddress.append(address.getLocality());
        }
        tvDisplayAddress.setText(fullAddress.toString());

        // 2. Auto-fill Form Fields
        if (address.getPostalCode() != null) etPincode.setText(address.getPostalCode());
        if (address.getLocality() != null) etCity.setText(address.getLocality());

        // Smart fill for Road/Area
        String road = "";
        if (address.getSubLocality() != null) road = address.getSubLocality();
        else if (address.getThoroughfare() != null) road = address.getThoroughfare();
        etRoad.setText(road);

        // Smart fill for House (Often null, but try)
        if (address.getSubThoroughfare() != null) etHouse.setText(address.getSubThoroughfare());
    }

    private void updateStatus(String status) {
        if (tvLocationStatus != null) {
            tvLocationStatus.setText(status);
        }
    }

    // --- SAVE LOGIC ---

    private void validateAndSaveAddress() {
        String pincode = Objects.requireNonNull(etPincode.getText()).toString().trim();
        String city = Objects.requireNonNull(etCity.getText()).toString().trim();
        String house = Objects.requireNonNull(etHouse.getText()).toString().trim();
        String road = Objects.requireNonNull(etRoad.getText()).toString().trim();

        if (TextUtils.isEmpty(house)) { etHouse.setError("Required"); return; }
        if (TextUtils.isEmpty(road)) { etRoad.setError("Required"); return; }
        if (TextUtils.isEmpty(city)) { etCity.setError("Required"); return; }
        if (TextUtils.isEmpty(pincode)) { etPincode.setError("Required"); return; }

        String type = "Home"; // Default
        int selectedChipId = chipGroupType.getCheckedChipId();
        if (selectedChipId != View.NO_ID) {
            Chip chip = findViewById(selectedChipId);
            type = chip.getText().toString();
        }

        Map<String, Object> addressMap = new HashMap<>();
        addressMap.put("pincode", pincode);
        addressMap.put("city", city);
        addressMap.put("houseNo", house);
        addressMap.put("roadName", road);
        addressMap.put("type", type);
        addressMap.put("latitude", currentLatitude);
        addressMap.put("longitude", currentLongitude);
        addressMap.put("timestamp", System.currentTimeMillis());
        addressMap.put("fullAddress", tvDisplayAddress.getText().toString()); // Store the formatted string too

        if (mDatabase != null) {
            saveToFirebase(addressMap);
        } else {
            Toast.makeText(this, "Database not initialized (Login required)", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveToFirebase(Map<String, Object> addressMap) {
        String addressId = mDatabase.push().getKey();
        if (addressId != null) {
            btnSaveAddress.setEnabled(false); // Prevent double click
            btnSaveAddress.setText("Saving...");

            mDatabase.child(addressId).setValue(addressMap)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(AddressBookActivity.this, "Address Saved Successfully", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        btnSaveAddress.setEnabled(true);
                        btnSaveAddress.setText("Save Address");
                        Toast.makeText(AddressBookActivity.this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        }
    }
}