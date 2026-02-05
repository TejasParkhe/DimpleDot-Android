package com.example.deempledot.OrderTrackingFragment;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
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

    private GoogleMap mMap;
    private DatabaseReference orderRef, riderRef;
    private String orderId;
    private ValueEventListener orderListener, riderLocationListener;
    private Marker riderMarker;

    private TextView tvStatus, tvOrderId, tvTotalAmount, tvETA;
    private RecyclerView rvOrderItems;
    private MaterialCardView btnBack;

    // Bottom Sheet
    private BottomSheetBehavior<NestedScrollView> bottomSheetBehavior;
    private NestedScrollView bottomSheetLayout;

    // Rider UI
    private MaterialCardView cardRiderInfo;
    private TextView tvRiderName, tvRiderBikeDetails;
    private ShapeableImageView imgRiderProfile;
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
        imgRiderProfile = findViewById(R.id.img_rider_profile);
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
        bottomSheetBehavior.setPeekHeight(400);
        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
    }

    private void setupMap() {
        // Correctly retrieving the fragment using SupportFragmentManager
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        } else {
            Toast.makeText(this, "Error initializing map", Toast.LENGTH_SHORT).show();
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
                    // Stop tracking if unassigned
                    if (riderRef != null && riderLocationListener != null) {
                        riderRef.removeEventListener(riderLocationListener);
                    }
                    if (riderMarker != null) riderMarker.remove();
                }

                loadItems(snapshot.child("items"));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void loadRiderInfo(String riderId) {
        DatabaseReference riderDb = FirebaseDatabase.getInstance().getReference("delivery_men").child(riderId);
        riderDb.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String name = "Delivery Partner";
                    riderPhoneNumber = "Unavailable";
                    String bikeNo = "";
                    String vehicleType = "Vehicle";
                    String profileImgUrl = null;

                    if (snapshot.hasChild("personal_details")) {
                        DataSnapshot personal = snapshot.child("personal_details");
                        name = personal.child("full_name").getValue(String.class);
                        riderPhoneNumber = personal.child("mobile_number").getValue(String.class);
                        profileImgUrl = personal.child("profile_image").getValue(String.class);
                    }

                    if (snapshot.hasChild("vehicle_details")) {
                        DataSnapshot vehicle = snapshot.child("vehicle_details");
                        bikeNo = vehicle.child("vehicle_number").getValue(String.class);
                        vehicleType = vehicle.child("vehicle_type").getValue(String.class);
                    }

                    tvRiderName.setText(name != null ? name : "Delivery Partner");
                    if (bikeNo != null && !bikeNo.isEmpty()) {
                        tvRiderBikeDetails.setText((vehicleType != null ? vehicleType : "Vehicle") + " • " + bikeNo);
                        tvRiderBikeDetails.setVisibility(View.VISIBLE);
                    } else {
                        tvRiderBikeDetails.setVisibility(View.GONE);
                    }

                    if (profileImgUrl != null && !profileImgUrl.isEmpty()) {
                        Glide.with(TrackOrderActivity.this).load(profileImgUrl)
                                .placeholder(R.drawable.ic_delivery_man)
                                .into(imgRiderProfile);
                    }
                    cardRiderInfo.setVisibility(View.VISIBLE);
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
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
                                .title("Driver")
                                .icon(BitmapDescriptorFactory.fromResource(R.drawable.ic_delivery_bike))); // Make sure this resource exists
                    } else {
                        riderMarker.setPosition(riderPos);
                    }

                    mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(riderPos, 15f));
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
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
        // Padding for BottomSheet (Left, Top, Right, Bottom)
        // 400 pixels padding at bottom so Google Logo and center point are visible above sheet
        mMap.setPadding(0, 0, 0, 400);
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

            // Safely handle types
            String name = (String) item.get("name");
            String imageUrl = (String) item.get("imageUrl");

            Object priceObj = item.get("price");
            double price = 0.0;
            if (priceObj instanceof Double) price = (Double) priceObj;
            else if (priceObj instanceof Long) price = ((Long) priceObj).doubleValue();
            else if (priceObj instanceof String) try { price = Double.parseDouble((String) priceObj); } catch(Exception e){}

            Object qtyObj = item.get("quantity");
            int quantity = 1;
            if (qtyObj instanceof Long) quantity = ((Long) qtyObj).intValue();
            else if (qtyObj instanceof Integer) quantity = (Integer) qtyObj;

            holder.tvName.setText(name);
            holder.tvPrice.setText("₹" + new DecimalFormat("#,##0").format(price));
            holder.tvQuantity.setText("Qty: " + quantity);

            Glide.with(holder.itemView.getContext())
                    .load(imageUrl)
                    .placeholder(R.drawable.ic_launcher_background)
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