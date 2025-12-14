package com.example.deempledot.OrderTrackingFragment;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.TranslateAnimation;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.constraintlayout.widget.ConstraintLayout;

import com.example.deempledot.R;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

public class TrackOrderActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private CardView btnBack;
    private FloatingActionButton btnCall;
    private ConstraintLayout bottomSheet;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_track_order);

        // Initialize Views
        btnBack = findViewById(R.id.btnBack);
        btnCall = findViewById(R.id.btnCall);
        bottomSheet = findViewById(R.id.bottomSheetLayout);

        // Initialize Map
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        // 1. Back Button Logic
        btnBack.setOnClickListener(v -> {
            // Animates closing
            finish();
        });

        // 2. Call Button Logic
        btnCall.setOnClickListener(v -> {
            String phoneNumber = "9022092046"; // Replace with actual driver number
            Intent intent = new Intent(Intent.ACTION_DIAL);
            intent.setData(Uri.parse("tel:" + phoneNumber));
            startActivity(intent);
        });

        // 3. Start Entry Animation
        slideUpAnimation(bottomSheet);
    }

    private void slideUpAnimation(View view) {
        // Simple animation to slide the bottom sheet up from the bottom
        TranslateAnimation animate = new TranslateAnimation(
                0,                 // fromXDelta
                0,                 // toXDelta
                view.getHeight(),  // fromYDelta
                0);                // toYDelta
        animate.setDuration(800);
        animate.setFillAfter(true);
        view.startAnimation(animate);
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;

        // Custom styling for Map (Optional)
        mMap.getUiSettings().setZoomControlsEnabled(false);
        mMap.getUiSettings().setMapToolbarEnabled(false);

        // Dummy Coordinates (Replace with real Live Location data)
        LatLng deliveryBoyLocation = new LatLng(19.9975, 73.7898); // Example: Nashik
        LatLng userLocation = new LatLng(19.9900, 73.7800);

        // Add Markers
        mMap.addMarker(new MarkerOptions()
                .position(deliveryBoyLocation)
                .title("Delivery Partner")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN))); // Green for delivery

        mMap.addMarker(new MarkerOptions()
                .position(userLocation)
                .title("Your Location")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));

        // Animate Camera to fit
        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(deliveryBoyLocation, 14f));
    }
}