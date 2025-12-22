package com.example.deempledot.OrderTrackingFragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.deempledot.MyOrdersActivity.MyOrdersActivity;
import com.example.deempledot.MyOrdersActivity.Order; // Using your actual Order model
import com.example.deempledot.WishlistActivity.WishlistActivity;
import com.example.deempledot.R;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.button.MaterialButton;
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
    private RecentOrdersAdapter adapter;
    private View btnWishlist, btnMyOrders;

    // Changed to use your real Order class
    private List<Order> recentOrdersList;
    private DatabaseReference ordersRef;

    public OrderTrackingFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_order_tracking, container, false);

        // 1. Initialize Map
        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager()
                .findFragmentById(R.id.map_preview);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        // 2. Initialize Views
        btnWishlist = view.findViewById(R.id.btn_wishlist);
        btnMyOrders = view.findViewById(R.id.btn_my_orders);
        rvRecentOrders = view.findViewById(R.id.rv_recent_orders);

        // 3. Setup RecyclerView
        rvRecentOrders.setLayoutManager(new LinearLayoutManager(getContext()));
        rvRecentOrders.setHasFixedSize(true);

        recentOrdersList = new ArrayList<>();
        adapter = new RecentOrdersAdapter(recentOrdersList);
        rvRecentOrders.setAdapter(adapter);

        // 4. Load Data from Firebase
        fetchRecentOrders();

        // 5. Setup Navigation
        setupListeners();

        return view;
    }

    private void fetchRecentOrders() {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) return;

        String uid = auth.getCurrentUser().getUid();
        ordersRef = FirebaseDatabase.getInstance().getReference("Users").child(uid).child("Orders");

        // Listen for changes in real-time
        ordersRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                recentOrdersList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    try {
                        Order order = ds.getValue(Order.class);
                        if (order != null) {
                            recentOrdersList.add(order);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }

                // Show newest orders first
                Collections.reverse(recentOrdersList);

                // Optional: Limit to top 5 recent items to keep the dashboard clean
                if (recentOrdersList.size() > 5) {
                    recentOrdersList = recentOrdersList.subList(0, 5);
                }

                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (getContext() != null) {
                    Toast.makeText(getContext(), "Failed to sync orders", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void setupListeners() {
        btnWishlist.setOnClickListener(v -> {
            Intent intent = new Intent(getContext(), WishlistActivity.class);
            startActivity(intent);
        });

        btnMyOrders.setOnClickListener(v -> {
            Intent intent = new Intent(getContext(), MyOrdersActivity.class);
            startActivity(intent);
        });
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        // Simple preview map
        LatLng deliveryLoc = new LatLng(19.0760, 72.8777);
        googleMap.addMarker(new MarkerOptions().position(deliveryLoc).title("Your Location"));
        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(deliveryLoc, 12f));
        googleMap.getUiSettings().setAllGesturesEnabled(false);
    }

    private void openTrackOrderActivity(String orderId) {
        Intent intent = new Intent(getContext(), TrackOrderActivity.class);
        intent.putExtra("orderId", orderId);
        startActivity(intent);
    }

    // --- UPDATED ADAPTER CLASS ---
    private class RecentOrdersAdapter extends RecyclerView.Adapter<RecentOrdersAdapter.ViewHolder> {
        private List<Order> list;
        private DecimalFormat df = new DecimalFormat("#,##0.00");

        RecentOrdersAdapter(List<Order> list) { this.list = list; }

        @NonNull @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recent_order, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Order order = list.get(position);

            // 1. Set Order Basic Details
            holder.tvPrice.setText("₹" + df.format(order.getTotal()));

            String status = order.getStatus() != null ? order.getStatus() : "Processing";
            holder.tvStatus.setText(status);

            // 2. Set Product Name & Image (Take the first item from the order list)
            if (order.getItems() != null && !order.getItems().isEmpty()) {
                Order.OrderItem firstItem = order.getItems().get(0);

                String displayName = firstItem.getName();
                // Add "+ X more" if there are multiple items
                if (order.getItems().size() > 1) {
                    displayName += " (+" + (order.getItems().size() - 1) + " more)";
                }
                holder.tvTitle.setText(displayName);

                Glide.with(holder.itemView.getContext())
                        .load(firstItem.getImageUrl())
                        .placeholder(R.drawable.ic_launcher_background)
                        .into(holder.imgThumb);
            } else {
                holder.tvTitle.setText("Order #" + order.getOrderId());
            }

            // 3. LOGIC: Hide "Track" button if Delivered
            if ("Delivered".equalsIgnoreCase(status)) {
                holder.btnTrack.setVisibility(View.GONE);
                // Change status color to Green for delivered
                holder.tvStatus.setTextColor(holder.itemView.getContext().getColor(android.R.color.holo_green_dark));
            } else {
                holder.btnTrack.setVisibility(View.VISIBLE);
                // Change status color to Primary/Orange for active
                holder.tvStatus.setTextColor(holder.itemView.getContext().getColor(R.color.design_default_color_primary));

                holder.btnTrack.setOnClickListener(v -> openTrackOrderActivity(order.getOrderId()));
            }
        }

        @Override public int getItemCount() { return list.size(); }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvTitle, tvPrice, tvStatus;
            ImageView imgThumb;
            MaterialButton btnTrack;

            ViewHolder(View itemView) {
                super(itemView);
                tvTitle = itemView.findViewById(R.id.tv_order_title);
                tvPrice = itemView.findViewById(R.id.tv_order_price);
                tvStatus = itemView.findViewById(R.id.tv_order_status);
                imgThumb = itemView.findViewById(R.id.img_product_thumb);
                btnTrack = itemView.findViewById(R.id.btn_track_item);
            }
        }
    }
}