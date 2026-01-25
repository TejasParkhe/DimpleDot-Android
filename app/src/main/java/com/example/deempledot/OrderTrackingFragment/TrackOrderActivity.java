package com.example.deempledot.OrderTrackingFragment;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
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

    private GoogleMap mMap;
    private DatabaseReference orderRef, riderRef;
    private String orderId;
    private ValueEventListener orderListener, riderLocationListener;
    private Marker riderMarker;

    // UI Components
    private TextView tvStatus, tvOrderId, tvTotalAmount, tvETA;
    private RecyclerView rvOrderItems;
    private CardView btnBack;

    // Bottom Sheet
    private BottomSheetBehavior<NestedScrollView> bottomSheetBehavior;
    private NestedScrollView bottomSheetLayout;

    // Rider Details UI
    private MaterialCardView cardRiderInfo;
    private TextView tvRiderName, tvRiderBikeDetails;
    private FloatingActionButton btnCallRider;
    private String riderPhoneNumber;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_track_order);

        orderId = getIntent().getStringExtra("orderId");
        if (orderId == null) {
            Toast.makeText(this, "Order ID missing", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initializeViews();
        setupBottomSheet();
        setupMap();
        loadOrderDetails();
    }

    private void initializeViews() {
        tvStatus = findViewById(R.id.tvStatus);
        tvOrderId = findViewById(R.id.tvOrderId);
        tvTotalAmount = findViewById(R.id.tvTotalAmount);
        tvETA = findViewById(R.id.tvETA);
        rvOrderItems = findViewById(R.id.rvOrderItems);
        btnBack = findViewById(R.id.btnBack);

        bottomSheetLayout = findViewById(R.id.bottom_sheet_layout);

        cardRiderInfo = findViewById(R.id.card_rider_info);
        tvRiderName = findViewById(R.id.tv_rider_name);
        tvRiderBikeDetails = findViewById(R.id.tv_rider_bike_no);
        btnCallRider = findViewById(R.id.btn_call_rider);

        tvOrderId.setText("Order #" + orderId);

        rvOrderItems.setLayoutManager(new LinearLayoutManager(this));
        btnBack.setOnClickListener(v -> finish());

        btnCallRider.setOnClickListener(v -> {
            if (riderPhoneNumber != null && !riderPhoneNumber.isEmpty() && !riderPhoneNumber.equals("Unavailable")) {
                Intent intent = new Intent(Intent.ACTION_DIAL);
                intent.setData(Uri.parse("tel:" + riderPhoneNumber));
                startActivity(intent);
            } else {
                Toast.makeText(this, "Phone number unavailable", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupBottomSheet() {
        bottomSheetBehavior = BottomSheetBehavior.from(bottomSheetLayout);
        bottomSheetBehavior.setPeekHeight(380);
        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
    }

    private void setupMap() {
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    private void loadOrderDetails() {
        String userId = FirebaseAuth.getInstance().getUid();
        if (userId == null) return;

        orderRef = FirebaseDatabase.getInstance().getReference("Users")
                .child(userId).child("Orders").child(orderId);

        orderListener = orderRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) return;

                String status = snapshot.child("status").getValue(String.class);
                Double total = snapshot.child("total").getValue(Double.class);

                tvStatus.setText(status != null ? status : "Processing");
                tvTotalAmount.setText("₹" + (total != null ? new DecimalFormat("#,##0.00").format(total) : "0.00"));

                // Check assignment
                boolean isAssigned = false;
                String deliveryBoyId = null;

                if (snapshot.hasChild("delivery")) {
                    Boolean assignedVal = snapshot.child("delivery").child("assigned").getValue(Boolean.class);
                    isAssigned = (assignedVal != null && assignedVal);
                    deliveryBoyId = snapshot.child("delivery").child("deliveryBoyId").getValue(String.class);
                }

                if (isAssigned && deliveryBoyId != null && !deliveryBoyId.isEmpty()) {
                    loadRiderInfo(deliveryBoyId);
                    trackRiderLocation(deliveryBoyId);
                    tvETA.setVisibility(View.VISIBLE);
                } else {
                    cardRiderInfo.setVisibility(View.GONE);
                    tvETA.setVisibility(View.INVISIBLE);
                }

                loadItems(snapshot.child("items"));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void loadRiderInfo(String riderId) {
        if (riderId == null) return;

        Log.d("TrackOrder", "Fetching details for Rider ID: " + riderId);

        DatabaseReference riderDb = FirebaseDatabase.getInstance().getReference("delivery_men").child(riderId);

        riderDb.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // Default values
                    String name = "Delivery Partner";
                    riderPhoneNumber = "Unavailable";
                    String bikeNo = "";
                    String vehicleType = "Vehicle";

                    // --- STRATEGY 1: Try nested objects (personal_details/vehicle_details) ---
                    if (snapshot.hasChild("personal_details")) {
                        DataSnapshot personal = snapshot.child("personal_details");
                        String fName = personal.child("full_name").getValue(String.class);
                        String phone = personal.child("mobile_number").getValue(String.class);

                        if (fName != null) name = fName;
                        if (phone != null) riderPhoneNumber = phone;
                    }
                    // --- STRATEGY 2: Fallback to direct children (if data is flat) ---
                    else {
                        String fName = snapshot.child("name").getValue(String.class); // check 'name'
                        if (fName == null) fName = snapshot.child("full_name").getValue(String.class); // check 'full_name'

                        String phone = snapshot.child("phone").getValue(String.class); // check 'phone'
                        if (phone == null) phone = snapshot.child("mobile_number").getValue(String.class); // check 'mobile_number'

                        if (fName != null) name = fName;
                        if (phone != null) riderPhoneNumber = phone;
                    }

                    // --- Vehicle Details Logic ---
                    if (snapshot.hasChild("vehicle_details")) {
                        DataSnapshot vehicle = snapshot.child("vehicle_details");
                        String vNum = vehicle.child("vehicle_number").getValue(String.class);
                        String vType = vehicle.child("vehicle_type").getValue(String.class);

                        if (vNum != null) bikeNo = vNum;
                        if (vType != null) vehicleType = vType;
                    } else {
                        // Fallback for flat vehicle data
                        String vNum = snapshot.child("vehicle_number").getValue(String.class);
                        if (vNum != null) bikeNo = vNum;
                    }

                    // --- UI Updates ---
                    tvRiderName.setText(name);

                    if (!bikeNo.isEmpty()) {
                        tvRiderBikeDetails.setText(vehicleType + " • " + bikeNo);
                        tvRiderBikeDetails.setVisibility(View.VISIBLE);
                    } else {
                        tvRiderBikeDetails.setVisibility(View.GONE);
                    }

                    cardRiderInfo.setVisibility(View.VISIBLE);
                    Log.d("TrackOrder", "Rider Info Loaded: " + name);

                } else {
                    Log.e("TrackOrder", "Rider ID not found: " + riderId);
                    cardRiderInfo.setVisibility(View.GONE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("TrackOrder", "Database Error: " + error.getMessage());
            }
        });
    }

    private void trackRiderLocation(String riderId) {
        if (riderLocationListener != null && riderRef != null) {
            riderRef.removeEventListener(riderLocationListener);
        }

        riderRef = FirebaseDatabase.getInstance().getReference("delivery_men").child(riderId).child("live_status");

        riderLocationListener = riderRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Double lat = snapshot.child("current_latitude").getValue(Double.class);
                Double lng = snapshot.child("current_longitude").getValue(Double.class);

                if (lat != null && lng != null && mMap != null) {
                    LatLng riderPos = new LatLng(lat, lng);
                    if (riderMarker == null) {
                        riderMarker = mMap.addMarker(new MarkerOptions()
                                .position(riderPos)
                                .title("Delivery Partner")
                                .icon(bitmapDescriptorFromVector(TrackOrderActivity.this, R.drawable.ic_delivery_bike)));
                    } else {
                        riderMarker.setPosition(riderPos);
                    }
                    mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(riderPos, 16f));
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private com.google.android.gms.maps.model.BitmapDescriptor bitmapDescriptorFromVector(android.content.Context context, int vectorResId) {
        android.graphics.drawable.Drawable vectorDrawable = androidx.core.content.ContextCompat.getDrawable(context, vectorResId);
        if (vectorDrawable == null) return null;
        vectorDrawable.setBounds(0, 0, vectorDrawable.getIntrinsicWidth(), vectorDrawable.getIntrinsicHeight());
        android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(vectorDrawable.getIntrinsicWidth(), vectorDrawable.getIntrinsicHeight(), android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas = new android.graphics.Canvas(bitmap);
        vectorDrawable.draw(canvas);
        return com.google.android.gms.maps.model.BitmapDescriptorFactory.fromBitmap(bitmap);
    }

    private void loadItems(DataSnapshot itemsSnapshot) {
        List<Map<String, Object>> itemList = new ArrayList<>();
        for (DataSnapshot itemDs : itemsSnapshot.getChildren()) {
            Map<String, Object> itemMap = (Map<String, Object>) itemDs.getValue();
            if (itemMap != null) itemList.add(itemMap);
        }
        rvOrderItems.setAdapter(new OrderItemsAdapter(itemList));
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        mMap.setPadding(0, 0, 0, 350);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (orderRef != null && orderListener != null) orderRef.removeEventListener(orderListener);
        if (riderRef != null && riderLocationListener != null) riderRef.removeEventListener(riderLocationListener);
    }

    // --- ADAPTER ---
    private static class OrderItemsAdapter extends RecyclerView.Adapter<OrderItemsAdapter.ViewHolder> {
        private final List<Map<String, Object>> items;

        OrderItemsAdapter(List<Map<String, Object>> items) { this.items = items; }

        @NonNull @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_checkout_product, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Map<String, Object> item = items.get(position);
            String name = (String) item.get("name");
            String imageUrl = (String) item.get("imageUrl");

            long quantity = 0;
            if (item.get("quantity") instanceof Long) quantity = (Long) item.get("quantity");
            else if (item.get("quantity") instanceof Integer) quantity = (Integer) item.get("quantity");

            double price = 0.0;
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

        static class ViewHolder extends RecyclerView.ViewHolder {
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