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
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class TrackOrderActivity extends AppCompatActivity implements OnMapReadyCallback {

    // Map Variables
    private GoogleMap mMap;
    private Marker deliveryMarker;
    private LatLng userLocation = new LatLng(19.9900, 73.7800);
    private LatLng startLocation = new LatLng(19.9975, 73.7898);
    private List<LatLng> pathPoints = new ArrayList<>();
    private int currentPathIndex = 0;

    // Firebase Variables
    private String orderId;
    private DatabaseReference orderRef;
    private DatabaseReference deliveryManRef;

    // UI Variables
    private TextView tvRiderName, tvRiderVehicle, tvTotalAmount, tvStatusHeader, tvLiveStatus;
    private ShapeableImageView imgRider;
    private FloatingActionButton btnCallRider;
    private RecyclerView recyclerOrderItems;
    private OrderItemAdapter adapter;
    private List<Map<String, Object>> orderItemsList;

    // Initialize with empty string to prevent NullPointerException
    private String riderPhoneNumber = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_track_order);

        // 1. Validate Intent Data
        orderId = getIntent().getStringExtra("orderId");
        if (orderId == null) {
            Toast.makeText(this, "Error: Order ID missing", Toast.LENGTH_SHORT).show();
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

        // UI References
        tvRiderName = findViewById(R.id.tvRiderName);
        tvRiderVehicle = findViewById(R.id.tvRiderVehicle);
        tvTotalAmount = findViewById(R.id.tvTotalAmount);
        tvStatusHeader = findViewById(R.id.tvStatusHeader);
        tvLiveStatus = findViewById(R.id.tvLiveStatus);
        imgRider = findViewById(R.id.imgRider);
        btnCallRider = findViewById(R.id.btnCallRider);

        // --- FIXED CRASH HERE ---
        // Added check for null AND isEmpty
        btnCallRider.setOnClickListener(v -> {
            if (riderPhoneNumber != null && !riderPhoneNumber.isEmpty()) {
                Intent intent = new Intent(Intent.ACTION_DIAL);
                intent.setData(Uri.parse("tel:" + riderPhoneNumber));
                startActivity(intent);
            } else {
                Toast.makeText(this, "Rider number not available yet", Toast.LENGTH_SHORT).show();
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
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) return;

        String uid = auth.getCurrentUser().getUid();

        // Reference to the specific Order
        orderRef = FirebaseDatabase.getInstance().getReference("Users").child(uid).child("Orders").child(orderId);

        orderRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // 1. Get Basic Order Details (Safely)
                    Double total = snapshot.child("total").getValue(Double.class);
                    if (total != null) {
                        tvTotalAmount.setText("₹" + new DecimalFormat("#,##0.00").format(total));
                    }

                    // 2. Get Order Status
                    String status = snapshot.child("status").getValue(String.class);
                    updateStatusUI(status);

                    // 3. Get Items
                    orderItemsList.clear();
                    for (DataSnapshot itemSnap : snapshot.child("items").getChildren()) {
                        try {
                            Map<String, Object> itemData = (Map<String, Object>) itemSnap.getValue();
                            if (itemData != null) {
                                orderItemsList.add(itemData);
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                    adapter.notifyDataSetChanged();

                    // 4. CHECK IF DELIVERY MAN ASSIGNED
                    // Checking path: delivery -> assigned (boolean)
                    if (snapshot.child("delivery").exists()) {
                        Boolean isAssigned = snapshot.child("delivery").child("assigned").getValue(Boolean.class);
                        String deliveryBoyId = snapshot.child("delivery").child("deliveryBoyId").getValue(String.class);

                        if (Boolean.TRUE.equals(isAssigned) && deliveryBoyId != null && !deliveryBoyId.isEmpty()) {
                            // Fetch driver details
                            fetchDeliveryManDetails(deliveryBoyId);
                        } else {
                            // Not assigned yet
                            setSearchingForDriverUI();
                        }
                    } else {
                        setSearchingForDriverUI();
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void fetchDeliveryManDetails(String deliveryBoyId) {
        deliveryManRef = FirebaseDatabase.getInstance().getReference("delivery_men").child(deliveryBoyId);

        deliveryManRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // --- SAFETY CHECKS ADDED HERE ---

                    // 1. Get Name safely
                    String name = "Delivery Partner"; // Default
                    if (snapshot.child("personal_details").child("full_name").getValue() != null) {
                        name = snapshot.child("personal_details").child("full_name").getValue(String.class);
                    }

                    // 2. Get Phone safely
                    String phone = "";
                    if (snapshot.child("personal_details").child("mobile_number").getValue() != null) {
                        phone = snapshot.child("personal_details").child("mobile_number").getValue(String.class);
                    }
                    riderPhoneNumber = phone; // Assign to global variable

                    // 3. Get Vehicle Info
                    String vehicleInfo = "Vehicle Details";
                    String vType = snapshot.child("vehicle_details").child("vehicle_name").getValue(String.class);
                    String vReg = snapshot.child("vehicle_details").child("registration_number").getValue(String.class);

                    if (vType != null) vehicleInfo = vType;
                    if (vReg != null) vehicleInfo += " • " + vReg;

                    // 4. Get Profile Image
                    String profileImg = snapshot.child("personal_details").child("profile_image").getValue(String.class);

                    // --- UPDATE UI ---
                    tvRiderName.setText(name);
                    tvRiderVehicle.setText(vehicleInfo);

                    // Show call button only if we have a number
                    if (riderPhoneNumber != null && !riderPhoneNumber.isEmpty()) {
                        btnCallRider.setVisibility(View.VISIBLE);
                    } else {
                        btnCallRider.setVisibility(View.GONE);
                    }

                    if (profileImg != null && !profileImg.equals("default") && !profileImg.isEmpty()) {
                        Glide.with(TrackOrderActivity.this)
                                .load(profileImg)
                                .placeholder(R.drawable.placeholder_image)
                                .into(imgRider);
                    } else {
                        imgRider.setImageResource(R.drawable.placeholder_image);
                    }

                    tvStatusHeader.setText("RIDER ASSIGNED");
                    tvStatusHeader.setTextColor(Color.parseColor("#00C853")); // Green
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void setSearchingForDriverUI() {
        tvRiderName.setText("Searching for driver...");
        tvRiderVehicle.setText("Connecting to nearby partners");
        imgRider.setImageResource(R.drawable.placeholder_image); // Default icon
        btnCallRider.setVisibility(View.GONE); // Hide call button
        riderPhoneNumber = ""; // Reset number

        tvStatusHeader.setText("FINDING DRIVER...");
        tvStatusHeader.setTextColor(Color.parseColor("#FF9800")); // Orange
    }

    private void updateStatusUI(String status) {
        if (status == null) status = "Processing";

        if (status.equalsIgnoreCase("Picked Up")) {
            tvLiveStatus.setText("Order Picked Up");
        } else if (status.equalsIgnoreCase("Delivered")) {
            tvLiveStatus.setText("Order Delivered");
            tvStatusHeader.setText("ARRIVED");
            tvStatusHeader.setTextColor(Color.parseColor("#00C853"));
        } else {
            tvLiveStatus.setText("Order Processing");
        }
    }

    // --- MAP LOGIC ---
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

        try {
            mMap.moveCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 200));
        } catch (Exception e) {
            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(userLocation, 15f));
        }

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
            // Using your existing item layout
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_checkout_product, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Map<String, Object> item = items.get(position);

            // Safer data extraction
            String name = (item.get("name") != null) ? (String) item.get("name") : "Product";
            String imageUrl = (String) item.get("imageUrl");

            long quantity = 0;
            double price = 0.0;

            if (item.get("quantity") instanceof Long) quantity = (Long) item.get("quantity");
            else if (item.get("quantity") instanceof Integer) quantity = ((Integer) item.get("quantity")).longValue();

            if (item.get("price") instanceof Double) price = (Double) item.get("price");
            else if (item.get("price") instanceof Long) price = ((Long) item.get("price")).doubleValue();

            holder.tvName.setText(name);
            holder.tvPrice.setText("₹" + new DecimalFormat("#,##0").format(price));
            holder.tvQuantity.setText("Qty: " + quantity);

            if (imageUrl != null && !imageUrl.isEmpty()) {
                Glide.with(holder.itemView.getContext())
                        .load(imageUrl)
                        .placeholder(R.drawable.placeholder_image)
                        .into(holder.imgProduct);
            }
        }

        @Override public int getItemCount() { return items.size(); }

        class ViewHolder extends RecyclerView.ViewHolder {
            ImageView imgProduct;
            TextView tvName, tvPrice, tvQuantity;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                imgProduct = itemView.findViewById(R.id.img_product);
                tvName = itemView.findViewById(R.id.tv_product_title);
                tvPrice = itemView.findViewById(R.id.tv_product_price);
                tvQuantity = itemView.findViewById(R.id.tv_quantity);
            }
        }
    }
}