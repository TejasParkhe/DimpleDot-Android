package com.example.deempledot.OrderTrackingFragment;

import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.view.animation.LinearInterpolator;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.example.deempledot.R;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.CameraPosition;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

public class TrackOrderActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private Marker deliveryMarker;
    private LatLng userLocation = new LatLng(19.9900, 73.7800); // User (Destination)
    private LatLng startLocation = new LatLng(19.9975, 73.7898); // Driver Start

    // Simulate path points (In a real app, this comes from Directions API)
    private List<LatLng> pathPoints = new ArrayList<>();
    private int currentPathIndex = 0;
    private Polyline routePolyline;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_track_order);

        // Initialize Map
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        // Setup UI
        setupBottomSheet();
        setupButtons();

        // Generate dummy path for simulation
        generateDummyPath();
    }

    private void setupButtons() {
        CardView btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        FloatingActionButton btnCall = findViewById(R.id.btnCall);
        btnCall.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_DIAL);
            intent.setData(Uri.parse("tel:9022092046"));
            startActivity(intent);
        });
    }

    private void setupBottomSheet() {
        LinearLayout bottomSheetLayout = findViewById(R.id.bottomSheet);
        BottomSheetBehavior<LinearLayout> behavior = BottomSheetBehavior.from(bottomSheetLayout);
        behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
    }

    private void generateDummyPath() {
        // Create a simple interpolated path between Start and User for simulation
        pathPoints.add(startLocation);
        pathPoints.add(new LatLng(19.9960, 73.7880));
        pathPoints.add(new LatLng(19.9940, 73.7860));
        pathPoints.add(new LatLng(19.9920, 73.7830));
        pathPoints.add(userLocation);
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        mMap.getUiSettings().setZoomControlsEnabled(false);
        mMap.getUiSettings().setCompassEnabled(false);

        // 1. Add User Marker (Destination)
        mMap.addMarker(new MarkerOptions()
                .position(userLocation)
                .title("Delivery Address")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));

        // 2. Add Delivery Marker (Start)
        deliveryMarker = mMap.addMarker(new MarkerOptions()
                .position(startLocation)
                .title("Delivery Partner")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN))
                .anchor(0.5f, 0.5f) // Center anchor for rotation
                .flat(true)); // Flattens marker against map

        // 3. Draw Route Line
        PolylineOptions polyOptions = new PolylineOptions()
                .addAll(pathPoints)
                .width(10f)
                .color(Color.DKGRAY)
                .geodesic(true);
        routePolyline = mMap.addPolyline(polyOptions);

        // 4. Move Camera to fit bounds
        LatLngBounds.Builder builder = new LatLngBounds.Builder();
        builder.include(startLocation);
        builder.include(userLocation);
        int padding = 200; // Offset from edges
        mMap.moveCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), padding));

        // 5. Start Simulation
        startLiveTrackingSimulation();
    }

    private void startLiveTrackingSimulation() {
        final Handler handler = new Handler();
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (currentPathIndex < pathPoints.size() - 1) {
                    LatLng start = pathPoints.get(currentPathIndex);
                    LatLng end = pathPoints.get(currentPathIndex + 1);
                    animateMarker(deliveryMarker, start, end);
                    currentPathIndex++;
                    handler.postDelayed(this, 3000); // Move to next point every 3 seconds
                } else {
                    Toast.makeText(TrackOrderActivity.this, "Order Delivered!", Toast.LENGTH_LONG).show();
                }
            }
        }, 1000);
    }

    // Smoothly animate marker from A to B
    private void animateMarker(final Marker marker, final LatLng startPosition, final LatLng finalPosition) {
        final ValueAnimator valueAnimator = ValueAnimator.ofFloat(0, 1);
        valueAnimator.setDuration(3000); // Duration of travel between two points
        valueAnimator.setInterpolator(new LinearInterpolator());

        valueAnimator.addUpdateListener(animation -> {
            float v = animation.getAnimatedFraction();
            double lng = v * finalPosition.longitude + (1 - v) * startPosition.longitude;
            double lat = v * finalPosition.latitude + (1 - v) * startPosition.latitude;
            LatLng newPos = new LatLng(lat, lng);

            marker.setPosition(newPos);

            // Calculate Bearing (Rotation)
            marker.setRotation(getBearing(startPosition, finalPosition));

            // Optional: Animate Camera along with driver
            // mMap.animateCamera(CameraUpdateFactory.newLatLng(newPos));
        });
        valueAnimator.start();
    }

    private float getBearing(LatLng begin, LatLng end) {
        double lat = Math.abs(begin.latitude - end.latitude);
        double lng = Math.abs(begin.longitude - end.longitude);

        if (begin.latitude < end.latitude && begin.longitude < end.longitude)
            return (float) (Math.toDegrees(Math.atan(lng / lat)));
        else if (begin.latitude >= end.latitude && begin.longitude < end.longitude)
            return (float) ((90 - Math.toDegrees(Math.atan(lng / lat))) + 90);
        else if (begin.latitude >= end.latitude && begin.longitude >= end.longitude)
            return (float) (Math.toDegrees(Math.atan(lng / lat)) + 180);
        else if (begin.latitude < end.latitude && begin.longitude >= end.longitude)
            return (float) ((90 - Math.toDegrees(Math.atan(lng / lat))) + 270);
        return -1;
    }
}