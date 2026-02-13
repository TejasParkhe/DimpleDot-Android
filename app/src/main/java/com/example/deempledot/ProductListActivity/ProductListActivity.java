package com.example.deempledot.ProductListActivity;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.deempledot.CardItemsActivity.AddToCartAnimation;
import com.example.deempledot.CardItemsActivity.CartActivity;
import com.example.deempledot.ProductDetailsActivity.Product;
import com.example.deempledot.ProductDetailsActivity.ProductAdapter;
import com.example.deempledot.ProductDetailsActivity.ProductDetailsActivity;
import com.example.deempledot.R;
import com.example.deempledot.WishlistActivity.WishlistActivity;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ProductListActivity extends AppCompatActivity implements ProductAdapter.OnProductClickListener {

    // UI
    private RecyclerView rvProducts;
    private ProgressBar progressBarTop;
    private LinearLayout layoutEmptyState, layoutSearch;
    private TextView tvToolbarTitle, tvCartCountText;
    private EditText etSearchQuery;
    private View layoutFloatingCart;
    private Chip chipSort, chipDiscount, chipRating;

    // Data
    private ProductAdapter productAdapter;
    private final List<Product> allProducts = new ArrayList<>();
    private final List<Product> displayedProducts = new ArrayList<>();

    // Firebase
    private DatabaseReference productsRef, cartRef;
    private ValueEventListener cartListener;

    // Intent Data
    private String intentCategoryId, intentSubCategoryId, intentItemId, intentViewType;
    private ArrayList<String> intentProductIds; // Added to capture specific IDs

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_list);

        // Retrieve Intent Extras
        Intent intent = getIntent();
        String title = intent.getStringExtra("title");
        intentCategoryId = intent.getStringExtra("CAT_ID");
        intentSubCategoryId = intent.getStringExtra("SUB_ID");
        intentItemId = intent.getStringExtra("ITEM_ID");
        intentViewType = intent.getStringExtra("VIEW_TYPE");
        intentProductIds = intent.getStringArrayListExtra("productIds"); // Matches HomeFragment call

        initFirebase();
        initViews(title);
        setupListeners();
        setupFloatingCart();

        fetchProducts();
    }

    private void initFirebase() {
        productsRef = FirebaseDatabase.getInstance().getReference("Products");
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            cartRef = FirebaseDatabase.getInstance().getReference("Users")
                    .child(FirebaseAuth.getInstance().getCurrentUser().getUid())
                    .child("Cart");
        }
    }

    private void initViews(String title) {
        rvProducts = findViewById(R.id.rvProducts);
        progressBarTop = findViewById(R.id.progressBarTop);
        layoutEmptyState = findViewById(R.id.layoutEmptyState);
        layoutSearch = findViewById(R.id.layoutSearch);
        tvToolbarTitle = findViewById(R.id.tvToolbarTitle);
        etSearchQuery = findViewById(R.id.etSearchQuery);

        layoutFloatingCart = findViewById(R.id.layout_floating_cart);
        tvCartCountText = findViewById(R.id.tv_cart_count_text);

        chipSort = findViewById(R.id.chipSort);
        chipDiscount = findViewById(R.id.chipDiscount);
        chipRating = findViewById(R.id.chipRating);

        // Set Toolbar Title dynamically
        if (title != null && !title.isEmpty()) {
            tvToolbarTitle.setText(title);
        } else if (intentViewType != null) {
            tvToolbarTitle.setText(intentViewType.equals("NEW") ? "New Arrivals" : "Products");
        } else {
            tvToolbarTitle.setText("Products");
        }

        // Standard 3-Column Grid for Products
        rvProducts.setLayoutManager(new GridLayoutManager(this, 3));
        productAdapter = new ProductAdapter(displayedProducts, this);
        rvProducts.setAdapter(productAdapter);
    }

    private void setupListeners() {
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnWishlist).setOnClickListener(v -> startActivity(new Intent(this, WishlistActivity.class)));

        findViewById(R.id.btnSearch).setOnClickListener(v -> {
            if (layoutSearch.getVisibility() == View.VISIBLE) {
                layoutSearch.setVisibility(View.GONE);
                etSearchQuery.setText("");
            } else {
                layoutSearch.setVisibility(View.VISIBLE);
                etSearchQuery.requestFocus();
            }
        });

        etSearchQuery.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        chipSort.setOnClickListener(v -> showSortDialog());
        chipDiscount.setOnCheckedChangeListener((b, c) -> applyFilters(etSearchQuery.getText().toString()));
        chipRating.setOnCheckedChangeListener((b, c) -> applyFilters(etSearchQuery.getText().toString()));
    }

    private void fetchProducts() {
        progressBarTop.setVisibility(View.VISIBLE);
        allProducts.clear();

        // CASE 1: Fetch SPECIFIC products if IDs were passed
        if (intentProductIds != null && !intentProductIds.isEmpty()) {
            final int total = intentProductIds.size();
            final int[] count = {0};

            for (String pid : intentProductIds) {
                productsRef.child(pid).addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Product p = snapshot.getValue(Product.class);
                        if (p != null) {
                            p.setId(snapshot.getKey());
                            allProducts.add(p);
                        }
                        count[0]++;
                        if (count[0] == total) finishLoading();
                    }

                    @Override public void onCancelled(@NonNull DatabaseError error) {
                        count[0]++;
                        if (count[0] == total) finishLoading();
                    }
                });
            }
        }
        // CASE 2: Fetch ALL products and apply category/view filters
        else {
            productsRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    for (DataSnapshot ds : snapshot.getChildren()) {
                        Product p = ds.getValue(Product.class);
                        if (p != null) {
                            p.setId(ds.getKey());
                            if (shouldIncludeProduct(p)) allProducts.add(p);
                        }
                    }
                    finishLoading();
                }

                @Override public void onCancelled(@NonNull DatabaseError error) { finishLoading(); }
            });
        }
    }

    private boolean shouldIncludeProduct(Product p) {
        // Simple filter logic for categories and tags
        if (intentItemId != null) return p.getTags() != null && p.getTags().containsValue(intentItemId);
        if (intentSubCategoryId != null) return p.getTags() != null && p.getTags().containsValue(intentSubCategoryId);
        if (intentCategoryId != null) return p.getTags() != null && p.getTags().containsValue(intentCategoryId);
        return true; // Default: show all
    }

    private void finishLoading() {
        progressBarTop.setVisibility(View.INVISIBLE);
        applyFilters(etSearchQuery.getText().toString());
    }

    private void applyFilters(String query) {
        displayedProducts.clear();
        String lowerQuery = query.toLowerCase().trim();
        boolean filterDiscount = chipDiscount.isChecked();
        boolean filterRating = chipRating.isChecked();

        for (Product p : allProducts) {
            boolean matchesSearch = p.getName().toLowerCase().contains(lowerQuery);
            boolean matchesDiscount = !filterDiscount || p.getDiscount() > 0;
            boolean matchesRating = !filterRating || p.getRating() >= 4.0;

            if (matchesSearch && matchesDiscount && matchesRating) {
                displayedProducts.add(p);
            }
        }

        layoutEmptyState.setVisibility(displayedProducts.isEmpty() ? View.VISIBLE : View.GONE);
        rvProducts.setVisibility(displayedProducts.isEmpty() ? View.GONE : View.VISIBLE);
        productAdapter.notifyDataSetChanged();
    }

    private void showSortDialog() {
        String[] options = {"Price: Low to High", "Price: High to Low", "Best Rating", "Best Discount"};
        new MaterialAlertDialogBuilder(this)
                .setTitle("Sort By")
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0: Collections.sort(displayedProducts, (p1, p2) -> Double.compare(p1.getDiscountedPrice(), p2.getDiscountedPrice())); break;
                        case 1: Collections.sort(displayedProducts, (p1, p2) -> Double.compare(p2.getDiscountedPrice(), p1.getDiscountedPrice())); break;
                        case 2: Collections.sort(displayedProducts, (p1, p2) -> Double.compare(p2.getRating(), p1.getRating())); break;
                        case 3: Collections.sort(displayedProducts, (p1, p2) -> Double.compare(p2.getDiscount(), p1.getDiscount())); break;
                    }
                    productAdapter.notifyDataSetChanged();
                })
                .show();
    }

    private void setupFloatingCart() {
        if (cartRef == null) return;
        layoutFloatingCart.setOnClickListener(v -> startActivity(new Intent(this, CartActivity.class)));

        cartListener = cartRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                double total = 0;
                int count = 0;
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Product p = ds.getValue(Product.class);
                    if (p != null) {
                        count += p.getQuantity();
                        total += (p.getDiscountedPrice() * p.getQuantity());
                    }
                }
                if (count > 0) {
                    layoutFloatingCart.setVisibility(View.VISIBLE);
                    tvCartCountText.setText(String.format("%d Items | ₹%.0f", count, total));
                } else {
                    layoutFloatingCart.setVisibility(View.GONE);
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    @Override public void onProductClick(Product product) {
        Intent intent = new Intent(this, ProductDetailsActivity.class);
        intent.putExtra("productId", product.getId());
        startActivity(intent);
    }

    @Override public void onAddToCartClick(Product product, ImageView sourceImage) {
        if (layoutFloatingCart.getVisibility() == View.VISIBLE) {
            AddToCartAnimation.animate(this, sourceImage, layoutFloatingCart);
        }
    }

    @Override public void onCartUpdated() {}
    @Override public void onWishlistUpdated() {}

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cartRef != null && cartListener != null) cartRef.removeEventListener(cartListener);
    }
}