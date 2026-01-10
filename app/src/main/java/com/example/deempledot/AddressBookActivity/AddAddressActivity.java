package com.example.deempledot.AddressBookActivity;

import android.Manifest;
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
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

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
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AddAddressActivity extends AppCompatActivity {

    private TextInputEditText etHouse, etRoad, etCity, etPincode;
    private TextView tvDetectedAddress;
    private ChipGroup chipGroup;
    private MaterialButton btnSave, btnUseLocation;
    private MaterialToolbar toolbar;

    private FusedLocationProviderClient fusedLocationClient;
    // Default to 0, will be overwritten by Intent (Edit mode) or GPS (Live fetch)
    private double currentLat = 0.0;
    private double currentLng = 0.0;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    // This variable determines if we Update or Create
    private String editingAddressId = null;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) checkGps();
                else Toast.makeText(this, "Permission Required to detect location", Toast.LENGTH_SHORT).show();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_address);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        initViews();
        checkForEditMode();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbarAdd);
        toolbar.setNavigationOnClickListener(v -> finish());

        etHouse = findViewById(R.id.etHouse);
        etRoad = findViewById(R.id.etRoad);
        etCity = findViewById(R.id.etCity);
        etPincode = findViewById(R.id.etPincode);
        tvDetectedAddress = findViewById(R.id.tvDetectedAddress);
        chipGroup = findViewById(R.id.chipGroupType);

        btnSave = findViewById(R.id.btnSaveAddress);
        btnUseLocation = findViewById(R.id.btnUseCurrentLocation);

        btnUseLocation.setOnClickListener(v -> checkPermission());
        btnSave.setOnClickListener(v -> saveAddress());
    }

    private void checkForEditMode() {
        // If we received an ID, we are UPDATING, not creating
        if (getIntent().hasExtra("addressId")) {
            editingAddressId = getIntent().getStringExtra("addressId");

            toolbar.setTitle("Update Address");
            btnSave.setText("Update Address");

            // Fill text fields
            etHouse.setText(getIntent().getStringExtra("house"));
            etRoad.setText(getIntent().getStringExtra("road"));
            etCity.setText(getIntent().getStringExtra("city"));
            etPincode.setText(getIntent().getStringExtra("pincode"));
            tvDetectedAddress.setText(getIntent().getStringExtra("fullAddress"));

            // IMPORTANT: Load the OLD coordinates first
            // If user doesn't click "Use Current Location", these keep the old value.
            // If they DO click it, these get overwritten by GPS.
            currentLat = getIntent().getDoubleExtra("lat", 0.0);
            currentLng = getIntent().getDoubleExtra("lng", 0.0);

            // Set Chip
            String type = getIntent().getStringExtra("type");
            if (type != null) {
                if (type.equalsIgnoreCase("Work")) chipGroup.check(R.id.chipWork);
                else if (type.equalsIgnoreCase("Other")) chipGroup.check(R.id.chipOther);
                else chipGroup.check(R.id.chipHome);
            }
        }
    }

    private void checkPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            checkGps();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }

    private void checkGps() {
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            getLocation();
        } else {
            Toast.makeText(this, "Please Enable GPS", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
        }
    }

    @SuppressWarnings("MissingPermission")
    private void getLocation() {
        tvDetectedAddress.setText("Fetching live location...");
        btnUseLocation.setEnabled(false); // Prevent double clicks

        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(location -> {
                    btnUseLocation.setEnabled(true);
                    if (location != null) {
                        // HERE IS THE KEY: We overwrite the coordinates with new Live Data
                        currentLat = location.getLatitude();
                        currentLng = location.getLongitude();

                        // We also update the text address to match the new coordinates
                        decodeAddress(currentLat, currentLng);
                    } else {
                        tvDetectedAddress.setText("Could not fetch location. Try moving outside.");
                    }
                })
                .addOnFailureListener(e -> {
                    btnUseLocation.setEnabled(true);
                    tvDetectedAddress.setText("Error: " + e.getMessage());
                });
    }

    private void decodeAddress(double lat, double lng) {
        executor.execute(() -> {
            Geocoder geocoder = new Geocoder(this, Locale.getDefault());
            try {
                List<Address> list = geocoder.getFromLocation(lat, lng, 1);
                if (list != null && !list.isEmpty()) {
                    Address addr = list.get(0);
                    runOnUiThread(() -> fillFields(addr));
                }
            } catch (IOException e) {
                runOnUiThread(() -> tvDetectedAddress.setText("Lat: " + lat + ", Lng: " + lng));
            }
        });
    }

    private void fillFields(Address addr) {
        tvDetectedAddress.setText(addr.getAddressLine(0));
        if (addr.getPostalCode() != null) etPincode.setText(addr.getPostalCode());
        if (addr.getLocality() != null) etCity.setText(addr.getLocality());

        // Smart logic for Road/Area
        String road = "";
        if (addr.getSubLocality() != null) road = addr.getSubLocality();
        else if (addr.getThoroughfare() != null) road = addr.getThoroughfare();
        etRoad.setText(road);

        // Smart logic for House
        if (addr.getSubThoroughfare() != null) etHouse.setText(addr.getSubThoroughfare());

        etHouse.requestFocus();
    }

    private void saveAddress() {
        String house = etHouse.getText().toString().trim();
        String road = etRoad.getText().toString().trim();
        String city = etCity.getText().toString().trim();
        String pin = etPincode.getText().toString().trim();

        if (TextUtils.isEmpty(house) || TextUtils.isEmpty(road) || TextUtils.isEmpty(pin)) {
            Toast.makeText(this, "Please fill all details", Toast.LENGTH_SHORT).show();
            return;
        }

        String type = "Home";
        Chip chip = findViewById(chipGroup.getCheckedChipId());
        if (chip != null) type = chip.getText().toString();

        String fullAddr = tvDetectedAddress.getText().toString();
        // Fallback if detection failed or wasn't used
        if (fullAddr.contains("Fetching") || fullAddr.contains("Tap")) {
            fullAddr = house + ", " + road + ", " + city + " - " + pin;
        }

        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) return;

        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("Users")
                .child(auth.getCurrentUser().getUid()).child("Addresses");

        // --- KEY LOGIC FOR UPDATE VS CREATE ---
        // If editingAddressId is NOT null, we use it (Update).
        // If it IS null, we generate a new key (Create).
        String id;
        if (editingAddressId != null) {
            id = editingAddressId;
        } else {
            id = ref.push().getKey();
        }

        // Create the model using the potentially updated currentLat/currentLng
        AddressModel model = new AddressModel(id, fullAddr, house, road, city, pin, type, currentLat, currentLng);

        btnSave.setEnabled(false);
        btnSave.setText("Saving...");

        // .setValue(model) will REPLACE the data at this ID.
        // If the ID existed, it updates it. If not, it creates it.
        ref.child(id).setValue(model).addOnSuccessListener(aVoid -> {
            String msg = (editingAddressId != null) ? "Address Updated" : "Address Saved";
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            finish();
        }).addOnFailureListener(e -> {
            btnSave.setEnabled(true);
            btnSave.setText(editingAddressId != null ? "Update Address" : "Save Address");
            Toast.makeText(this, "Error saving to Firebase", Toast.LENGTH_SHORT).show();
        });
    }
}