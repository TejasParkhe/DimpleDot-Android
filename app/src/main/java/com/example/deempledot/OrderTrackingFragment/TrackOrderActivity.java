package com.example.deempledot.OrderTrackingFragment;

import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.deempledot.R;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TrackOrderActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private Marker deliveryMarker;
    private LatLng userLocation = new LatLng(19.9900, 73.7800);
    private LatLng startLocation = new LatLng(19.9975, 73.7898);
    private List<LatLng> pathPoints = new ArrayList<>();
    private int currentPathIndex = 0;

    // Firebase
    private String orderId;
    private DatabaseReference orderRef;

    // UI
    private TextView tvRiderName, tvRiderVehicle, tvTotalAmount, tvStatusHeader;
    private RecyclerView recyclerOrderItems;
    private OrderItemAdapter adapter;
    private List<Map<String, Object>> orderItemsList;
    private String riderPhoneNumber = ""; // Default empty

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_track_order);

        // 1. Get Intent Data
        orderId = getIntent().getStringExtra("orderId");
        if (orderId == null) {
            Toast.makeText(this, "Order ID missing", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        initMap();
        initFirebase();
    }

    private void initViews() {
        // Back Button
        CardView btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        // Bottom Sheet Setup
        NestedScrollView bottomSheetLayout = findViewById(R.id.bottomSheet);
        BottomSheetBehavior<NestedScrollView> behavior = BottomSheetBehavior.from(bottomSheetLayout);
        behavior.setState(BottomSheetBehavior.STATE_COLLAPSED);

        // Text Views
        tvRiderName = findViewById(R.id.tvRiderName);
        tvRiderVehicle = findViewById(R.id.tvRiderVehicle);
        tvTotalAmount = findViewById(R.id.tvTotalAmount);
        tvStatusHeader = findViewById(R.id.tvStatusHeader);

        // Call Button
        FloatingActionButton btnCall = findViewById(R.id.btnCallRider);
        btnCall.setOnClickListener(v -> {
            if (!riderPhoneNumber.isEmpty()) {
                Intent intent = new Intent(Intent.ACTION_DIAL);
                intent.setData(Uri.parse("tel:" + riderPhoneNumber));
                startActivity(intent);
            } else {
                Toast.makeText(this, "Rider number not available", Toast.LENGTH_SHORT).show();
            }
        });

        // RecyclerView for Items
        recyclerOrderItems = findViewById(R.id.recyclerOrderItems);
        recyclerOrderItems.setLayoutManager(new LinearLayoutManager(this));
        orderItemsList = new ArrayList<>();
        adapter = new OrderItemAdapter(orderItemsList);
        recyclerOrderItems.setAdapter(adapter);
    }

    private void initMap() {
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
        generateDummyPath();
    }

    private void initFirebase() {
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        orderRef = FirebaseDatabase.getInstance().getReference("Users").child(uid).child("Orders").child(orderId);

        orderRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // 1. Get Total Amount
                    Double total = snapshot.child("total").getValue(Double.class);
                    if (total != null) {
                        tvTotalAmount.setText("₹" + new DecimalFormat("#,##0.00").format(total));
                    }

                    // 2. Get Items
                    orderItemsList.clear();
                    // Based on PaymentActivity structure: "items" is a List<Map>
                    for (DataSnapshot itemSnap : snapshot.child("items").getChildren()) {
                        Map<String, Object> itemData = (Map<String, Object>) itemSnap.getValue();
                        orderItemsList.add(itemData);
                    }
                    adapter.notifyDataSetChanged();

                    // 3. Get Rider Info (If assigned)
                    if (snapshot.hasChild("rider")) {
                        String name = snapshot.child("rider").child("name").getValue(String.class);
                        String vehicle = snapshot.child("rider").child("vehicle").getValue(String.class);
                        String phone = snapshot.child("rider").child("phone").getValue(String.class);

                        tvRiderName.setText(name != null ? name : "Unknown Driver");
                        tvRiderVehicle.setText(vehicle != null ? vehicle : "Vehicle details unavailble");
                        riderPhoneNumber = phone != null ? phone : "";
                        tvStatusHeader.setText("RIDER ASSIGNED");
                    } else {
                        // Default / Simulation Data if no real rider backend exists yet
                        tvRiderName.setText("Tejas Parakhe");
                        tvRiderVehicle.setText("Honda Activa • MH-15-AB-1234");
                        riderPhoneNumber = "9022092046";
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    // --- MAP LOGIC (UNCHANGED) ---
    private void generateDummyPath() {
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

        mMap.addMarker(new MarkerOptions().position(userLocation).title("You"));
        deliveryMarker = mMap.addMarker(new MarkerOptions()
                .position(startLocation)
                .title("Delivery Partner")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN))
                .flat(true)
                .anchor(0.5f, 0.5f));

        mMap.addPolyline(new PolylineOptions().addAll(pathPoints).width(10f).color(Color.BLACK).geodesic(true));

        LatLngBounds.Builder builder = new LatLngBounds.Builder();
        builder.include(startLocation);
        builder.include(userLocation);
        mMap.moveCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 200));

        startLiveTrackingSimulation();
    }

    private void startLiveTrackingSimulation() {
        final Handler handler = new Handler();
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (currentPathIndex < pathPoints.size() - 1) {
                    animateMarker(deliveryMarker, pathPoints.get(currentPathIndex), pathPoints.get(currentPathIndex + 1));
                    currentPathIndex++;
                    handler.postDelayed(this, 3000);
                }
            }
        }, 1000);
    }

    private void animateMarker(final Marker marker, final LatLng startPosition, final LatLng finalPosition) {
        final ValueAnimator valueAnimator = ValueAnimator.ofFloat(0, 1);
        valueAnimator.setDuration(3000);
        valueAnimator.setInterpolator(new LinearInterpolator());
        valueAnimator.addUpdateListener(animation -> {
            float v = animation.getAnimatedFraction();
            double lng = v * finalPosition.longitude + (1 - v) * startPosition.longitude;
            double lat = v * finalPosition.latitude + (1 - v) * startPosition.latitude;
            marker.setPosition(new LatLng(lat, lng));
        });
        valueAnimator.start();
    }

    // --- INNER CLASS: ADAPTER FOR ORDER ITEMS ---
    private class OrderItemAdapter extends RecyclerView.Adapter<OrderItemAdapter.ViewHolder> {
        private List<Map<String, Object>> items;

        public OrderItemAdapter(List<Map<String, Object>> items) { this.items = items; }

        @NonNull @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_checkout_product, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Map<String, Object> item = items.get(position);

            // Map keys match PaymentActivity logic
            String name = (String) item.get("name");
            String imageUrl = (String) item.get("imageUrl");

            // Handling Number conversion safely from Firebase
            long quantity = 0;
            double price = 0.0;

            if (item.get("quantity") instanceof Long) quantity = (Long) item.get("quantity");
            if (item.get("price") instanceof Double) price = (Double) item.get("price");
            else if (item.get("price") instanceof Long) price = ((Long) item.get("price")).doubleValue();

            holder.tvName.setText(name);
            holder.tvPrice.setText("₹" + new DecimalFormat("#,##0").format(price));
            holder.tvQuantity.setText("Qty: " + quantity);

            Glide.with(holder.itemView.getContext())
                    .load(imageUrl)
                    .placeholder(R.drawable.placeholder_image)
                    .into(holder.imgProduct);
        }

        @Override public int getItemCount() { return items.size(); }

        class ViewHolder extends RecyclerView.ViewHolder {
            ImageView imgProduct;
            TextView tvName, tvPrice, tvQuantity;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                // Reuse your existing item_cart_product or item_checkout_product layout ID
                // Assuming you have IDs roughly like this:
                imgProduct = itemView.findViewById(R.id.img_product);
                tvName = itemView.findViewById(R.id.tv_product_title);
                tvPrice = itemView.findViewById(R.id.tv_product_price);
                tvQuantity = itemView.findViewById(R.id.tv_quantity); // Make sure your layout has a qty textview
            }
        }
    }
}