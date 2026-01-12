package com.example.deempledot.OrderTrackingFragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.deempledot.MyOrdersActivity.MyOrdersActivity;
import com.example.deempledot.MyOrdersActivity.Order;
import com.example.deempledot.WishlistActivity.WishlistActivity;
import com.example.deempledot.R;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class OrderTrackingFragment extends Fragment implements OnMapReadyCallback {

    private RecyclerView rvRecentOrders;
    private ActiveOrdersAdapter adapter;
    private LinearLayout layoutEmptyState;
    private View btnWishlist, btnOrderHistory;
    private TextView tvActiveCount, tvMapEta;

    private List<Order> activeOrdersList;
    private DatabaseReference ordersRef;
    private GoogleMap mMap;

    public OrderTrackingFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_order_tracking, container, false);

        // Map Setup
        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager()
                .findFragmentById(R.id.map_preview);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        initViews(view);
        setupRecyclerView();
        fetchActiveOrders();
        setupListeners();

        return view;
    }

    private void initViews(View view) {
        rvRecentOrders = view.findViewById(R.id.rv_recent_orders);
        layoutEmptyState = view.findViewById(R.id.layout_empty_state);
        btnWishlist = view.findViewById(R.id.btn_wishlist);
        btnOrderHistory = view.findViewById(R.id.btn_order_history);
        tvActiveCount = view.findViewById(R.id.tv_active_count);
        tvMapEta = view.findViewById(R.id.tv_map_eta);
    }

    private void setupRecyclerView() {
        rvRecentOrders.setLayoutManager(new LinearLayoutManager(getContext()));
        rvRecentOrders.setHasFixedSize(false);
        activeOrdersList = new ArrayList<>();
        adapter = new ActiveOrdersAdapter(activeOrdersList);
        rvRecentOrders.setAdapter(adapter);
    }

    private void fetchActiveOrders() {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) return;

        String uid = auth.getCurrentUser().getUid();
        ordersRef = FirebaseDatabase.getInstance().getReference("Users").child(uid).child("Orders");

        ordersRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                activeOrdersList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    try {
                        Order order = ds.getValue(Order.class);
                        if (order != null) {
                            String status = order.getStatus();
                            // FILTER LOGIC: Only show Active orders
                            if (status != null &&
                                    !status.equalsIgnoreCase("Delivered") &&
                                    !status.equalsIgnoreCase("Cancelled")) {
                                activeOrdersList.add(order);
                            }
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }

                // Show Newest Active Order First
                Collections.reverse(activeOrdersList);

                updateUI();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void updateUI() {
        adapter.notifyDataSetChanged();

        if (activeOrdersList.isEmpty()) {
            rvRecentOrders.setVisibility(View.GONE);
            layoutEmptyState.setVisibility(View.VISIBLE);
            tvActiveCount.setText("0 Active");
            tvMapEta.setText("No active deliveries");
        } else {
            rvRecentOrders.setVisibility(View.VISIBLE);
            layoutEmptyState.setVisibility(View.GONE);
            int count = activeOrdersList.size();
            tvActiveCount.setText(count + (count == 1 ? " Active" : " Active"));

            // Update Map Text to show the top order
            tvMapEta.setText("Order #" + activeOrdersList.get(0).getOrderId().substring(0, 6));
        }
    }

    private void setupListeners() {
        btnOrderHistory.setOnClickListener(v -> startActivity(new Intent(getContext(), MyOrdersActivity.class)));
        btnWishlist.setOnClickListener(v -> startActivity(new Intent(getContext(), WishlistActivity.class)));
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        // Default visualization
        LatLng defaultLoc = new LatLng(19.0760, 72.8777); // Mumbai
        mMap.addMarker(new MarkerOptions().position(defaultLoc).title("Hub"));
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(defaultLoc, 11f));
        mMap.getUiSettings().setAllGesturesEnabled(false);
    }

    // --- ADAPTER ---
    private class ActiveOrdersAdapter extends RecyclerView.Adapter<ActiveOrdersAdapter.ViewHolder> {
        private List<Order> list;
        private DecimalFormat df = new DecimalFormat("#,##0");

        ActiveOrdersAdapter(List<Order> list) { this.list = list; }

        @NonNull @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recent_order, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Order order = list.get(position);

            // Price & Status
            holder.tvPrice.setText("₹" + df.format(order.getTotal()));

            String status = order.getStatus() != null ? order.getStatus() : "Processing";
            holder.tvStatus.setText(status);

            // Styling for Active Orders (Gold/Blue)
            int statusColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.design_default_color_primary); // Or Gold color
            holder.tvStatus.setTextColor(statusColor);
            holder.imgDot.setColorFilter(statusColor);

            // Order Items Info
            if (order.getItems() != null && !order.getItems().isEmpty()) {
                Order.OrderItem firstItem = order.getItems().get(0);
                String name = firstItem.getName();
                if (order.getItems().size() > 1) {
                    name += " (+" + (order.getItems().size() - 1) + " others)";
                }
                holder.tvTitle.setText(name);

                Glide.with(holder.itemView.getContext())
                        .load(firstItem.getImageUrl())
                        .placeholder(R.drawable.ic_launcher_background)
                        .into(holder.imgThumb);
            } else {
                holder.tvTitle.setText("Order #" + order.getOrderId());
            }

            // Track Button
            holder.btnTrack.setOnClickListener(v -> {
                // Open tracking page logic
                Toast.makeText(getContext(), "Tracking Order: " + order.getOrderId(), Toast.LENGTH_SHORT).show();
                 Intent intent = new Intent(getContext(), TrackOrderActivity.class);
                 intent.putExtra("orderId", order.getOrderId());
                 startActivity(intent);
            });
        }

        @Override public int getItemCount() { return list.size(); }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvTitle, tvPrice, tvStatus;
            ImageView imgThumb, imgDot;
            MaterialButton btnTrack;

            ViewHolder(View itemView) {
                super(itemView);
                tvTitle = itemView.findViewById(R.id.tv_order_title);
                tvPrice = itemView.findViewById(R.id.tv_order_price);
                tvStatus = itemView.findViewById(R.id.tv_order_status);
                imgThumb = itemView.findViewById(R.id.img_product_thumb);
                imgDot = itemView.findViewById(R.id.img_status_dot);
                btnTrack = itemView.findViewById(R.id.btn_track_item);
            }
        }
    }
}