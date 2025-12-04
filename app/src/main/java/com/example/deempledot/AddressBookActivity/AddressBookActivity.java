package com.example.deempledot.AddressBookActivity;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.LocationManager;
import android.os.Bundle;
import android.provider.Settings;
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
    private TextView tvDisplayAddress;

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
                    // Permission granted, now check if GPS is actually on
                    checkGpsAndGetLocation();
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
            Toast.makeText(this, "Not Logged In", Toast.LENGTH_SHORT).show();
        }

        // Initialize Location Client
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        initViews();
        setupListeners();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbarAddress);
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
            checkGpsAndGetLocation();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }

    // FIXED: Added GPS Check
    private void checkGpsAndGetLocation() {
        LocationManager locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        boolean isGpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);

        if (isGpsEnabled) {
            getCurrentLocation();
        } else {
            // Ask user to enable GPS
            Toast.makeText(this, "Please enable GPS/Location", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
        }
    }

    @SuppressLint("MissingPermission")
    private void getCurrentLocation() {
        updateStatus("Fetching location...");
        tvDisplayAddress.setText("Locating...");

        // Using Priority High Accuracy for better results
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        currentLatitude = location.getLatitude();
                        currentLongitude = location.getLongitude();
                        updateStatus("Location found!");

                        // Decode Lat/Lng to Address
                        decodeLocation(location.getLatitude(), location.getLongitude());
                    } else {
                        updateStatus("GPS signal weak");
                        tvDisplayAddress.setText("Could not determine location. Try again outside.");
                    }
                })
                .addOnFailureListener(e -> {
                    updateStatus("Error fetching location");
                    tvDisplayAddress.setText("Error: " + e.getMessage());
                });
    }

    private void decodeLocation(double latitude, double longitude) {
        executorService.execute(() -> {
            Geocoder geocoder = new Geocoder(AddressBookActivity.this, Locale.getDefault());
            try {
                List<Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);
                if (addresses != null && !addresses.isEmpty()) {
                    Address address = addresses.get(0);

                    // Switch back to UI thread to update text boxes
                    runOnUiThread(() -> populateAddressFields(address));
                }
            } catch (IOException e) {
                runOnUiThread(() -> {
                    updateStatus("Network error");
                    Toast.makeText(this, "Could not fetch address text. Check Internet.", Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void populateAddressFields(Address address) {
        updateStatus("Address Detected");

        // 1. Fill the Top Display (Read-only view)
        StringBuilder fullAddress = new StringBuilder();
        if (address.getMaxAddressLineIndex() >= 0) {
            fullAddress.append(address.getAddressLine(0));
        }
        tvDisplayAddress.setText(fullAddress.toString());

        // 2. AUTO-FILL THE TEXT EDITORS
        if (address.getPostalCode() != null) etPincode.setText(address.getPostalCode());
        if (address.getLocality() != null) etCity.setText(address.getLocality());

        String road = "";
        if (address.getSubLocality() != null) road = address.getSubLocality();
        else if (address.getThoroughfare() != null) road = address.getThoroughfare();
        etRoad.setText(road);

        if (address.getSubThoroughfare() != null) {
            etHouse.setText(address.getSubThoroughfare());
        } else {
            etHouse.setText("");
            etHouse.requestFocus();
        }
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
        addressMap.put("fullAddress", tvDisplayAddress.getText().toString());

        if (mDatabase != null) {
            saveToFirebase(addressMap);
        } else {
            Toast.makeText(this, "Please login to save address", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveToFirebase(Map<String, Object> addressMap) {
        String addressId = mDatabase.push().getKey();

        if (addressId != null) {
            btnSaveAddress.setEnabled(false);
            btnSaveAddress.setText("Saving...");

            mDatabase.child(addressId).setValue(addressMap)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(AddressBookActivity.this, "Address Saved!", Toast.LENGTH_SHORT).show();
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