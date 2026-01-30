package com.example.deempledot.ProductListActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.deempledot.CardItemsActivity.AddToCartAnimation;
import com.example.deempledot.CardItemsActivity.CartActivity;
import com.example.deempledot.ProductDetailsActivity.Product;
import com.example.deempledot.ProductDetailsActivity.ProductAdapter;
import com.example.deempledot.ProductDetailsActivity.ProductDetailsActivity;
import com.example.deempledot.R;
import com.example.deempledot.WishlistActivity.WishlistActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ProductListActivity extends AppCompatActivity implements ProductAdapter.OnProductClickListener {

    private RecyclerView recyclerView;
    private ProductAdapter productAdapter;
    private List<Product> productList;
    private DatabaseReference databaseReference;
    private FirebaseAuth auth;
    private MaterialToolbar toolbar;

    // Data from intent
    private ArrayList<String> targetProductIds;
    private String pageTitle;

    // Floating Cart Variables
    private View layoutCartBar;
    private TextView tvCartCountText;
    private DatabaseReference cartRef;
    private ValueEventListener cartListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_product_list);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 1. Get Data
        Intent intent = getIntent();
        if (intent != null) {
            targetProductIds = intent.getStringArrayListExtra("productIds");
            pageTitle = intent.getStringExtra("title");
        }

        // 2. Setup UI
        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(pageTitle != null ? pageTitle : "Products");
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        // Init Floating Cart
        layoutCartBar = findViewById(R.id.layout_cart_bar);
        tvCartCountText = findViewById(R.id.tv_cart_count_text);

        recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new GridLayoutManager(this, 2));

        productList = new ArrayList<>();
        productAdapter = new ProductAdapter(productList, this);
        recyclerView.setAdapter(productAdapter);

        // 3. Firebase
        auth = FirebaseAuth.getInstance();
        databaseReference = FirebaseDatabase.getInstance().getReference("Products");

        if (targetProductIds != null && !targetProductIds.isEmpty()) {
            loadSpecificProducts(targetProductIds);
        } else {
            loadAllProducts();
        }

        setupFloatingCart();
    }

    private void setupFloatingCart() {
        if (auth.getCurrentUser() == null) return;

        layoutCartBar.setOnClickListener(v -> startActivity(new Intent(this, CartActivity.class)));

        String uid = auth.getCurrentUser().getUid();
        cartRef = FirebaseDatabase.getInstance().getReference("Users").child(uid).child("Cart");

        cartListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists() || snapshot.getChildrenCount() == 0) {
                    if (layoutCartBar.getVisibility() == View.VISIBLE) {
                        layoutCartBar.animate().alpha(0f).scaleY(0f).setDuration(300)
                                .withEndAction(() -> layoutCartBar.setVisibility(View.GONE)).start();
                    }
                } else {
                    int totalItems = 0;
                    double totalPrice = 0;
                    for (DataSnapshot item : snapshot.getChildren()) {
                        Product p = item.getValue(Product.class);
                        if (p != null) {
                            totalItems += p.getQuantity();
                            totalPrice += (p.getDiscountedPrice() * p.getQuantity());
                        }
                    }
                    String priceFormatted = String.format(Locale.getDefault(), "₹%.0f", totalPrice);
                    String text = totalItems + (totalItems == 1 ? " item | " : " items | ") + priceFormatted;
                    tvCartCountText.setText(text);

                    if (layoutCartBar.getVisibility() != View.VISIBLE) {
                        layoutCartBar.setVisibility(View.VISIBLE);
                        layoutCartBar.setAlpha(0f);
                        layoutCartBar.setScaleY(0.8f);
                        layoutCartBar.animate().alpha(1f).scaleY(1f).setDuration(300).start();
                    }
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        };
    }

    @Override
    public void onAddToCartClick(Product product, ImageView sourceImage) {
        // Use Floating Bar as target
        if (layoutCartBar.getVisibility() == View.VISIBLE) {
            AddToCartAnimation.animate(this, sourceImage, layoutCartBar);
        } else {
            // Momentarily show invisible target if hidden, or use fallback
            layoutCartBar.setVisibility(View.VISIBLE);
            layoutCartBar.setAlpha(0f);
            layoutCartBar.animate().alpha(1f).setDuration(200).start();
            AddToCartAnimation.animate(this, sourceImage, layoutCartBar);
        }
    }

    @Override
    public void onCartUpdated() {

    }

    @Override
    public void onWishlistUpdated() {

    }

    private void loadSpecificProducts(ArrayList<String> ids) {
        productList.clear();
        productAdapter.notifyDataSetChanged();
        for (String id : ids) {
            databaseReference.child(id).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    Product product = snapshot.getValue(Product.class);
                    if (product != null) {
                        product.setId(snapshot.getKey());
                        productList.add(product);
                        productAdapter.notifyItemInserted(productList.size() - 1);
                    }
                }
                @Override public void onCancelled(@NonNull DatabaseError error) {}
            });
        }
    }

    private void loadAllProducts() {
        databaseReference.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                productList.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    Product product = data.getValue(Product.class);
                    if (product != null) {
                        product.setId(data.getKey());
                        productList.add(product);
                    }
                }
                productAdapter.notifyDataSetChanged();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (cartRef != null && cartListener != null) cartRef.addValueEventListener(cartListener);
    }
    @Override
    protected void onPause() {
        super.onPause();
        if (cartRef != null && cartListener != null) cartRef.removeEventListener(cartListener);
    }
    @Override
    public boolean onCreateOptionsMenu(Menu menu) { getMenuInflater().inflate(R.menu.menu_wishlist, menu); return true; }
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_wishlist) startActivity(new Intent(this, WishlistActivity.class));
        else if (id == R.id.action_cart) startActivity(new Intent(this, CartActivity.class));
        return super.onOptionsItemSelected(item);
    }
    @Override
    public void onProductClick(Product product) {
        Intent intent = new Intent(this, ProductDetailsActivity.class);
        intent.putExtra("productId", product.getId());
        startActivity(intent);
    }
}