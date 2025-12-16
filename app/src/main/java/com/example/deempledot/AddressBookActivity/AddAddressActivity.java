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
    private MaterialButton btnSave;
    private MaterialToolbar toolbar;

    private FusedLocationProviderClient fusedLocationClient;
    private double currentLat = 0.0, currentLng = 0.0;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    // Variable to store ID if we are editing
    private String editingAddressId = null;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) checkGps();
                else Toast.makeText(this, "Permission Required", Toast.LENGTH_SHORT).show();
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

        findViewById(R.id.btnUseCurrentLocation).setOnClickListener(v -> checkPermission());
        btnSave.setOnClickListener(v -> saveAddress());
    }

    private void checkForEditMode() {
        if (getIntent().hasExtra("addressId")) {
            // EDIT MODE ENABLED
            editingAddressId = getIntent().getStringExtra("addressId");

            // Update UI
            toolbar.setTitle("Update Address");
            btnSave.setText("Update Address");

            // Pre-fill Data
            etHouse.setText(getIntent().getStringExtra("house"));
            etRoad.setText(getIntent().getStringExtra("road"));
            etCity.setText(getIntent().getStringExtra("city"));
            etPincode.setText(getIntent().getStringExtra("pincode"));
            tvDetectedAddress.setText(getIntent().getStringExtra("fullAddress"));

            // Set Coordinates if they exist
            currentLat = getIntent().getDoubleExtra("lat", 0.0);
            currentLng = getIntent().getDoubleExtra("lng", 0.0);

            // Select Chip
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
            Toast.makeText(this, "Enable GPS", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
        }
    }

    @SuppressWarnings("MissingPermission")
    private void getLocation() {
        tvDetectedAddress.setText("Detecting location...");
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        currentLat = location.getLatitude();
                        currentLng = location.getLongitude();
                        decodeAddress(currentLat, currentLng);
                    } else {
                        tvDetectedAddress.setText("Unable to fetch location. Try again.");
                    }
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
                runOnUiThread(() -> tvDetectedAddress.setText("Network error fetching address."));
            }
        });
    }

    private void fillFields(Address addr) {
        tvDetectedAddress.setText(addr.getAddressLine(0));

        if (addr.getPostalCode() != null) etPincode.setText(addr.getPostalCode());
        if (addr.getLocality() != null) etCity.setText(addr.getLocality());
        if (addr.getSubLocality() != null) etRoad.setText(addr.getSubLocality());
        else if (addr.getThoroughfare() != null) etRoad.setText(addr.getThoroughfare());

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
        // Fallback if detection failed
        if (fullAddr.contains("Detecting") || fullAddr.contains("Tap")) {
            fullAddr = house + ", " + road + ", " + city;
        }

        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) return;

        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("Users")
                .child(auth.getCurrentUser().getUid()).child("Addresses");

        // Determine ID: Use existing if editing, create new if adding
        String id = (editingAddressId != null) ? editingAddressId : ref.push().getKey();

        AddressModel model = new AddressModel(id, fullAddr, house, road, city, pin, type, currentLat, currentLng);

        btnSave.setEnabled(false);
        btnSave.setText("Saving...");

        ref.child(id).setValue(model).addOnSuccessListener(aVoid -> {
            String msg = (editingAddressId != null) ? "Address Updated" : "Address Saved";
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            finish();
        }).addOnFailureListener(e -> {
            btnSave.setEnabled(true);
            btnSave.setText("Save Address");
            Toast.makeText(this, "Error saving", Toast.LENGTH_SHORT).show();
        });
    }
}