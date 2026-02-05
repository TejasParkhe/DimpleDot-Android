package com.example.deempledot.OrderTrackingFragment;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.deempledot.R;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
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

    // Map Elements
    private Marker riderMarker, customerMarker;
    private Polyline routePolyline;
    private LatLng customerLatLng, riderLatLng;
    private boolean isFirstMapUpdate = true;

    // UI Elements
    private TextView tvStatus, tvOrderId, tvTotalAmount, tvETA;
    private RecyclerView rvOrderItems;
    private View btnBack;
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
        btnBack = findViewById(R.id.btnBack);
        tvStatus = findViewById(R.id.tvStatus);
        tvOrderId = findViewById(R.id.tvOrderId);
        tvTotalAmount = findViewById(R.id.tvTotalAmount);
        tvETA = findViewById(R.id.tvETA);
        rvOrderItems = findViewById(R.id.rvOrderItems);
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
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    // --- HELPER: Fixes "Failed to decode image" for Vector Drawables ---
    private BitmapDescriptor bitmapDescriptorFromVector(Context context, int vectorResId) {
        Drawable vectorDrawable = ContextCompat.getDrawable(context, vectorResId);
        if (vectorDrawable == null) return BitmapDescriptorFactory.defaultMarker();

        vectorDrawable.setBounds(0, 0, vectorDrawable.getIntrinsicWidth(), vectorDrawable.getIntrinsicHeight());
        Bitmap bitmap = Bitmap.createBitmap(vectorDrawable.getIntrinsicWidth(), vectorDrawable.getIntrinsicHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        vectorDrawable.draw(canvas);
        return BitmapDescriptorFactory.fromBitmap(bitmap);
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

                // Load Customer Location
                if (customerLatLng == null && snapshot.hasChild("address")) {
                    Double destLat = snapshot.child("address").child("latitude").getValue(Double.class);
                    Double destLng = snapshot.child("address").child("longitude").getValue(Double.class);
                    if (destLat != null && destLng != null) {
                        customerLatLng = new LatLng(destLat, destLng);
                        addCustomerMarker();
                    }
                }

                tvStatus.setText(status != null ? status : "Processing");
                tvTotalAmount.setText("₹" + (total != null ? new DecimalFormat("#,##0.00").format(total) : "0.00"));

                // Check Delivery Assignment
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
                } else {
                    cardRiderInfo.setVisibility(View.GONE);
                    tvETA.setVisibility(View.INVISIBLE);
                    stopTracking();
                }

                loadItems(snapshot.child("items"));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void stopTracking() {
        if (riderRef != null && riderLocationListener != null) {
            riderRef.removeEventListener(riderLocationListener);
        }
        if (riderMarker != null) riderMarker.remove();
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

                        // --- FIX: Handle Long/String Mobile Number Safely ---
                        Object mobileObj = personal.child("mobile_number").getValue();
                        riderPhoneNumber = mobileObj != null ? String.valueOf(mobileObj) : "Unavailable";

                        profileImgUrl = personal.child("profile_image").getValue(String.class);
                    }
                    if (snapshot.hasChild("vehicle_details")) {
                        DataSnapshot vehicle = snapshot.child("vehicle_details");
                        bikeNo = vehicle.child("vehicle_number").getValue(String.class);
                        vehicleType = vehicle.child("vehicle_type").getValue(String.class);
                    }

                    tvRiderName.setText(name != null ? name : "Delivery Partner");
                    tvRiderBikeDetails.setText((vehicleType != null ? vehicleType : "Vehicle") + " • " + (bikeNo != null ? bikeNo : ""));

                    if (profileImgUrl != null && !profileImgUrl.isEmpty()) {
                        Glide.with(TrackOrderActivity.this).load(profileImgUrl)
                                .placeholder(R.drawable.ic_person) // Ensure this exists or change
                                .into(imgRiderProfile);
                    }
                    cardRiderInfo.setVisibility(View.VISIBLE);
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void loadItems(DataSnapshot itemsSnapshot) {
        List<Map<String, Object>> itemList = new ArrayList<>();
        for (DataSnapshot itemDs : itemsSnapshot.getChildren()) {
            try {
                // Safely cast to Map
                Map<String, Object> itemMap = (Map<String, Object>) itemDs.getValue();
                if (itemMap != null) itemList.add(itemMap);
            } catch (Exception e) { e.printStackTrace(); }
        }
        rvOrderItems.setAdapter(new OrderItemsAdapter(itemList));
    }

    // --- REALTIME RIDER TRACKING ---
    private void trackRiderLocation(String riderId) {
        if (riderLocationListener != null && riderRef != null) {
            riderRef.removeEventListener(riderLocationListener);
        }
        riderRef = FirebaseDatabase.getInstance().getReference("delivery_men").child(riderId).child("live_status");

        riderLocationListener = riderRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) return;

                // Get Lat/Lng as Double (Numbers in JSON)
                Double lat = snapshot.child("current_latitude").getValue(Double.class);
                Double lng = snapshot.child("current_longitude").getValue(Double.class);

                if (lat != null && lng != null && mMap != null) {
                    LatLng newPos = new LatLng(lat, lng);
                    riderLatLng = newPos;

                    if (riderMarker == null) {
                        // First time: Add marker and zoom
                        riderMarker = mMap.addMarker(new MarkerOptions()
                                .position(newPos)
                                .title("Rider")
                                .icon(bitmapDescriptorFromVector(TrackOrderActivity.this, R.drawable.ic_delivery_bike)) // Use your Vector Icon
                                .anchor(0.5f, 0.5f)
                                .flat(true));
                        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(newPos, 16f));
                    } else {
                        // Subsequent updates: Animate smooth movement
                        animateMarker(riderMarker, newPos);
                    }

                    updateMapCamera(); // Update route line and camera bounds
                    calculateDistance();
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void animateMarker(final Marker marker, final LatLng toPosition) {
        final Handler handler = new Handler(Looper.getMainLooper());
        final long start = System.currentTimeMillis();
        final long duration = 1000; // Animation duration in ms
        final LatLng startLatLng = marker.getPosition();
        final float startRotation = marker.getRotation();
        final float toRotation = getBearing(startLatLng, toPosition);
        final android.view.animation.Interpolator interpolator = new LinearInterpolator();

        handler.post(new Runnable() {
            @Override
            public void run() {
                long elapsed = System.currentTimeMillis() - start;
                float t = interpolator.getInterpolation((float) elapsed / duration);

                double lng = t * toPosition.longitude + (1 - t) * startLatLng.longitude;
                double lat = t * toPosition.latitude + (1 - t) * startLatLng.latitude;
                marker.setPosition(new LatLng(lat, lng));

                // Smooth rotation
                float rot = t * toRotation + (1 - t) * startRotation;
                marker.setRotation(-rot > 180 ? rot / 2 : rot);

                if (t < 1.0) handler.postDelayed(this, 16);
                else marker.setPosition(toPosition);
            }
        });
    }

    private float getBearing(LatLng begin, LatLng end) {
        double lat = Math.abs(begin.latitude - end.latitude);
        double lng = Math.abs(begin.longitude - end.longitude);
        if (begin.latitude < end.latitude && begin.longitude < end.longitude)
            return (float) Math.toDegrees(Math.atan(lng / lat));
        else if (begin.latitude >= end.latitude && begin.longitude < end.longitude)
            return (float) ((90 - Math.toDegrees(Math.atan(lng / lat))) + 90);
        else if (begin.latitude >= end.latitude && begin.longitude >= end.longitude)
            return (float) (Math.toDegrees(Math.atan(lng / lat)) + 180);
        else if (begin.latitude < end.latitude && begin.longitude >= end.longitude)
            return (float) ((90 - Math.toDegrees(Math.atan(lng / lat))) + 270);
        return -1;
    }

    private void addCustomerMarker() {
        if (mMap != null && customerLatLng != null && customerMarker == null) {
            customerMarker = mMap.addMarker(new MarkerOptions()
                    .position(customerLatLng)
                    .title("Delivery Location")
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));
        }
    }

    private void updateMapCamera() {
        if (riderLatLng == null || customerLatLng == null || mMap == null) return;

        // Draw Route Line
        if (routePolyline != null) routePolyline.remove();
        routePolyline = mMap.addPolyline(new PolylineOptions()
                .add(riderLatLng, customerLatLng)
                .width(12)
                .color(Color.BLUE)
                .geodesic(true)); // Draws straight line (Curved on globe)

        // Adjust Camera to fit both points if this is the first update
        if (isFirstMapUpdate) {
            try {
                LatLngBounds.Builder builder = new LatLngBounds.Builder();
                builder.include(riderLatLng);
                builder.include(customerLatLng);
                LatLngBounds bounds = builder.build();

                int width = getResources().getDisplayMetrics().widthPixels;
                int height = getResources().getDisplayMetrics().heightPixels;
                int padding = (int) (width * 0.20); // 20% padding

                mMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, width, height, padding));
                isFirstMapUpdate = false;
            } catch (Exception e) { e.printStackTrace(); }
        }
    }

    private void calculateDistance() {
        if (riderLatLng == null || customerLatLng == null) return;
        float[] results = new float[1];
        Location.distanceBetween(riderLatLng.latitude, riderLatLng.longitude,
                customerLatLng.latitude, customerLatLng.longitude, results);

        float distanceInMeters = results[0];
        // Avg speed approx 30km/h => ~8.33 m/s
        int timeInSeconds = (int) (distanceInMeters / 8.3);
        int minutes = timeInSeconds / 60;

        if (minutes < 1) tvETA.setText("Arriving Now");
        else tvETA.setText(minutes + " mins away");

        tvETA.setVisibility(View.VISIBLE);
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        // Padding for bottom sheet (Left, Top, Right, Bottom)
        mMap.setPadding(0, 0, 0, 400);
        addCustomerMarker();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (orderRef != null && orderListener != null) orderRef.removeEventListener(orderListener);
        if (riderRef != null && riderLocationListener != null) riderRef.removeEventListener(riderLocationListener);
    }

    // --- INNER ADAPTER CLASS ---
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

            // Robust Price Handling
            Object priceObj = item.get("price");
            double price = 0.0;
            if (priceObj instanceof Double) price = (Double) priceObj;
            else if (priceObj instanceof Long) price = ((Long) priceObj).doubleValue();
            else if (priceObj instanceof String) try { price = Double.parseDouble((String) priceObj); } catch(Exception e){}

            // Robust Quantity Handling
            Object qtyObj = item.get("quantity");
            int quantity = 1;
            if (qtyObj instanceof Long) quantity = ((Long) qtyObj).intValue();
            else if (qtyObj instanceof Integer) quantity = (Integer) qtyObj;

            holder.tvName.setText(name);
            holder.tvPrice.setText("₹" + new DecimalFormat("#,##0").format(price));
            holder.tvQuantity.setText("Qty: " + quantity);

            Glide.with(holder.itemView.getContext())
                    .load(imageUrl)
                    .placeholder(R.drawable.ic_launcher_background) // Ensure this resource exists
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