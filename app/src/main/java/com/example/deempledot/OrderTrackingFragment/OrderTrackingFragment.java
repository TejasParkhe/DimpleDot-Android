package com.example.deempledot.OrderTrackingFragment;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.deempledot.MyOrdersActivity.MyOrdersActivity;
import com.example.deempledot.MyOrdersActivity.Order;
import com.example.deempledot.ProductDetailsActivity.Product;
import com.example.deempledot.ProductDetailsActivity.ProductAdapter;
import com.example.deempledot.ProductDetailsActivity.ProductDetailsActivity;
import com.example.deempledot.SupportActivity.SupportActivity;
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
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class OrderTrackingFragment extends Fragment implements OnMapReadyCallback {

    private static final String TAG = "OrderTrackingFragment";

    private RecyclerView rvRecentOrders, rvRecentlyViewed;
    private ActiveOrdersAdapter activeOrdersAdapter;
    private ProductAdapter recentlyViewedAdapter;
    private LinearLayout layoutEmptyState;
    private View btnWishlist, btnOrderHistory, btnSupport;
    private TextView tvActiveCount, tvMapEta, tvRecentlyViewedTitle;

    private List<Order> activeOrdersList;
    private List<Product> recentlyViewedList;
    private List<String> recentProductIds;
    private DatabaseReference ordersRef, recentViewRef, productsRef;
    private GoogleMap mMap;
    private FirebaseAuth auth;

    private ValueEventListener recentViewListener;
    private boolean isFragmentVisible = true;

    public OrderTrackingFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_order_tracking, container, false);

        initViews(view);
        setupRecyclerViews();
        initFirebase();
        setupListeners();

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initializeMap();
    }

    @Override
    public void onResume() {
        super.onResume();
        isFragmentVisible = true;
        if (auth.getCurrentUser() != null) {
            fetchActiveOrders();
            setupRecentlyViewedListener();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        isFragmentVisible = false;
        // Remove listener to prevent memory leaks
        if (recentViewRef != null && recentViewListener != null) {
            recentViewRef.removeEventListener(recentViewListener);
        }
    }

    private void initFirebase() {
        auth = FirebaseAuth.getInstance();
        productsRef = FirebaseDatabase.getInstance().getReference("Products");
    }

    private void initializeMap() {
        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager()
                .findFragmentById(R.id.map_preview);

        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    private void initViews(View view) {
        rvRecentOrders = view.findViewById(R.id.rv_recent_orders);
        rvRecentlyViewed = view.findViewById(R.id.rv_recently_viewed);
        layoutEmptyState = view.findViewById(R.id.layout_empty_state);
        btnWishlist = view.findViewById(R.id.btn_wishlist);
        btnOrderHistory = view.findViewById(R.id.btn_order_history);
        btnSupport = view.findViewById(R.id.btn_support);
        tvActiveCount = view.findViewById(R.id.tv_active_count);
        tvMapEta = view.findViewById(R.id.tv_map_eta);
        tvRecentlyViewedTitle = view.findViewById(R.id.tv_recently_viewed_title);
    }

    private void setupRecyclerViews() {
        // Active Orders RecyclerView (vertical)
        rvRecentOrders.setLayoutManager(new LinearLayoutManager(getContext()));
        rvRecentOrders.setHasFixedSize(false);
        activeOrdersList = new ArrayList<>();
        activeOrdersAdapter = new ActiveOrdersAdapter(activeOrdersList);
        rvRecentOrders.setAdapter(activeOrdersAdapter);

        // Recently Viewed RecyclerView (horizontal)
        rvRecentlyViewed.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        rvRecentlyViewed.setHasFixedSize(true);
        recentlyViewedList = new ArrayList<>();
        recentProductIds = new ArrayList<>();

        recentlyViewedAdapter = new ProductAdapter(recentlyViewedList, new ProductAdapter.OnProductClickListener() {
            @Override
            public void onProductClick(Product product) {
                Intent intent = new Intent(getContext(), ProductDetailsActivity.class);
                intent.putExtra("productId", product.getId());
                startActivity(intent);
            }

            @Override
            public void onAddToCartClick(Product product, ImageView sourceImage) {
                Toast.makeText(getContext(), "Added to cart", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onCartUpdated() { }

            @Override
            public void onWishlistUpdated() { }
        });

        rvRecentlyViewed.setAdapter(recentlyViewedAdapter);
    }

    private void fetchActiveOrders() {
        if (auth.getCurrentUser() == null || !isFragmentVisible) return;

        String uid = auth.getCurrentUser().getUid();
        ordersRef = FirebaseDatabase.getInstance().getReference("Users").child(uid).child("Orders");

        ordersRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded() || !isFragmentVisible) return;

                activeOrdersList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    try {
                        Order order = ds.getValue(Order.class);
                        if (order != null) {
                            String status = order.getStatus();
                            if (status != null &&
                                    !status.equalsIgnoreCase("Delivered") &&
                                    !status.equalsIgnoreCase("Cancelled")) {
                                activeOrdersList.add(order);
                            }
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing order: " + e.getMessage());
                    }
                }
                Collections.reverse(activeOrdersList);
                updateActiveOrdersUI();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error fetching orders: " + error.getMessage());
            }
        });
    }

    private void setupRecentlyViewedListener() {
        if (auth.getCurrentUser() == null) {
            hideRecentlyViewedSection();
            return;
        }

        String uid = auth.getCurrentUser().getUid();
        recentViewRef = FirebaseDatabase.getInstance().getReference("Users")
                .child(uid)
                .child("RecentlyViewed");

        // Remove existing listener if any
        if (recentViewListener != null) {
            recentViewRef.removeEventListener(recentViewListener);
        }

        recentViewListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded() || !isFragmentVisible) return;

                Log.d(TAG, "Recently viewed data changed. Count: " + snapshot.getChildrenCount());

                if (!snapshot.exists() || snapshot.getChildrenCount() == 0) {
                    Log.d(TAG, "No recently viewed items found");
                    hideRecentlyViewedSection();
                    return;
                }

                // Clear previous data
                recentProductIds.clear();

                // Convert to list for sorting
                List<Map.Entry<String, Long>> entries = new ArrayList<>();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    String productId = ds.getKey();
                    Long timestamp = ds.getValue(Long.class);
                    if (productId != null && timestamp != null) {
                        entries.add(new HashMap.SimpleEntry<>(productId, timestamp));
                        Log.d(TAG, "Found product: " + productId + " at " + timestamp);
                    }
                }

                // Sort by timestamp (most recent first)
                Collections.sort(entries, new Comparator<Map.Entry<String, Long>>() {
                    @Override
                    public int compare(Map.Entry<String, Long> o1, Map.Entry<String, Long> o2) {
                        return o2.getValue().compareTo(o1.getValue());
                    }
                });

                // Extract product IDs in order
                for (Map.Entry<String, Long> entry : entries) {
                    recentProductIds.add(entry.getKey());
                }

                // Fetch product details
                fetchProductDetails(recentProductIds);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error fetching recently viewed: " + error.getMessage());
                hideRecentlyViewedSection();
            }
        };

        recentViewRef.addValueEventListener(recentViewListener);
    }

    private void fetchProductDetails(List<String> productIds) {
        if (productIds.isEmpty()) {
            hideRecentlyViewedSection();
            return;
        }

        Log.d(TAG, "Fetching details for " + productIds.size() + " products");

        // Clear the list first
        recentlyViewedList.clear();

        // Use a counter to track loaded products
        final int[] loadedCount = {0};
        final int totalToLoad = productIds.size();

        for (String productId : productIds) {
            productsRef.child(productId).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot productSnapshot) {
                    if (!isAdded() || !isFragmentVisible) return;

                    if (productSnapshot.exists()) {
                        Product product = productSnapshot.getValue(Product.class);
                        if (product != null) {
                            product.setId(productSnapshot.getKey());

                            // Check if product already exists to avoid duplicates
                            boolean exists = false;
                            for (Product p : recentlyViewedList) {
                                if (p.getId().equals(product.getId())) {
                                    exists = true;
                                    break;
                                }
                            }

                            if (!exists) {
                                recentlyViewedList.add(product);
                                Log.d(TAG, "Added product: " + product.getName() + " to recently viewed");
                            }
                        }
                    } else {
                        Log.d(TAG, "Product not found: " + productId);
                    }

                    loadedCount[0]++;

                    // When all products are loaded, sort and update UI
                    if (loadedCount[0] >= totalToLoad) {
                        sortRecentlyViewedByTimestamp();
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Log.e(TAG, "Error fetching product: " + error.getMessage());
                    loadedCount[0]++;

                    if (loadedCount[0] >= totalToLoad) {
                        sortRecentlyViewedByTimestamp();
                    }
                }
            });
        }
    }

    private void sortRecentlyViewedByTimestamp() {
        if (!isAdded() || !isFragmentVisible) return;

        // Sort based on the order in recentProductIds
        Collections.sort(recentlyViewedList, new Comparator<Product>() {
            @Override
            public int compare(Product p1, Product p2) {
                int index1 = recentProductIds.indexOf(p1.getId());
                int index2 = recentProductIds.indexOf(p2.getId());

                // If not found, put at the end
                if (index1 == -1) index1 = Integer.MAX_VALUE;
                if (index2 == -1) index2 = Integer.MAX_VALUE;

                return Integer.compare(index1, index2);
            }
        });

        // Update UI on main thread
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() {
                if (isAdded() && isFragmentVisible) {
                    updateRecentlyViewedUI();
                }
            }
        });
    }

    private void updateRecentlyViewedUI() {
        if (recentlyViewedList.isEmpty()) {
            Log.d(TAG, "Recently viewed list is empty");
            hideRecentlyViewedSection();
        } else {
            Log.d(TAG, "Showing " + recentlyViewedList.size() + " recently viewed items");
            tvRecentlyViewedTitle.setVisibility(View.VISIBLE);
            rvRecentlyViewed.setVisibility(View.VISIBLE);
            recentlyViewedAdapter.notifyDataSetChanged();
        }
    }

    private void hideRecentlyViewedSection() {
        if (tvRecentlyViewedTitle != null) {
            tvRecentlyViewedTitle.setVisibility(View.GONE);
        }
        if (rvRecentlyViewed != null) {
            rvRecentlyViewed.setVisibility(View.GONE);
        }
    }

    private void updateActiveOrdersUI() {
        activeOrdersAdapter.notifyDataSetChanged();

        if (activeOrdersList.isEmpty()) {
            rvRecentOrders.setVisibility(View.GONE);
            layoutEmptyState.setVisibility(View.VISIBLE);
            tvActiveCount.setText("0 Active");
            tvMapEta.setText("No active deliveries");
        } else {
            rvRecentOrders.setVisibility(View.VISIBLE);
            layoutEmptyState.setVisibility(View.GONE);
            int count = activeOrdersList.size();
            tvActiveCount.setText(count + " Active");
            if (activeOrdersList.get(0).getOrderId() != null) {
                String orderId = activeOrdersList.get(0).getOrderId();
                tvMapEta.setText("Order #" + orderId.substring(0, Math.min(6, orderId.length())));
            }
        }
    }

    private void setupListeners() {
        btnOrderHistory.setOnClickListener(v -> startActivity(new Intent(getContext(), MyOrdersActivity.class)));
        btnWishlist.setOnClickListener(v -> startActivity(new Intent(getContext(), WishlistActivity.class)));
        if (btnSupport != null) {
            btnSupport.setOnClickListener(v -> startActivity(new Intent(getContext(), SupportActivity.class)));
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        LatLng defaultLoc = new LatLng(19.0760, 72.8777);
        mMap.addMarker(new MarkerOptions().position(defaultLoc).title("Service Hub"));
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(defaultLoc, 10f));
        mMap.getUiSettings().setAllGesturesEnabled(false);
        mMap.getUiSettings().setMapToolbarEnabled(false);
    }

    // --- ACTIVE ORDERS ADAPTER ---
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
            holder.tvPrice.setText("₹" + df.format(order.getTotal()));

            String status = order.getStatus() != null ? order.getStatus() : "Processing";
            holder.tvStatus.setText(status);

            int statusColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.design_default_color_primary);
            holder.tvStatus.setTextColor(statusColor);
            holder.imgDot.setColorFilter(statusColor);

            if (order.getItems() != null && !order.getItems().isEmpty()) {
                Order.OrderItem firstItem = order.getItems().get(0);
                String name = firstItem.getName();
                if (order.getItems().size() > 1) {
                    name += " (+" + (order.getItems().size() - 1) + " others)";
                }
                holder.tvTitle.setText(name);

                if (firstItem.getImageUrl() != null && !firstItem.getImageUrl().isEmpty()) {
                    Glide.with(holder.itemView.getContext())
                            .load(firstItem.getImageUrl())
                            .placeholder(R.drawable.placeholder_image)
                            .error(R.drawable.placeholder_image)
                            .into(holder.imgThumb);
                } else {
                    holder.imgThumb.setImageResource(R.drawable.placeholder_image);
                }
            } else {
                holder.tvTitle.setText("Order #" + (order.getOrderId() != null ? order.getOrderId() : ""));
                holder.imgThumb.setImageResource(R.drawable.placeholder_image);
            }

            holder.btnTrack.setOnClickListener(v -> {
                // Create TrackOrderActivity if it doesn't exist, or comment out if not needed
                Toast.makeText(getContext(), "Track order: " + order.getOrderId(), Toast.LENGTH_SHORT).show();
                // Intent intent = new Intent(getContext(), TrackOrderActivity.class);
                // intent.putExtra("orderId", order.getOrderId());
                // startActivity(intent);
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