package com.example.deempledot.ProductListActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.deempledot.CardItemsActivity.CartActivity;
import com.example.deempledot.ProductDetailsActivity.Product;
import com.example.deempledot.ProductDetailsActivity.ProductAdapter;
import com.example.deempledot.ProductDetailsActivity.ProductDetailsActivity;
import com.example.deempledot.R;
import com.example.deempledot.WishlistActivity.WishlistActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class ProductListActivity extends AppCompatActivity implements ProductAdapter.OnProductClickListener {

    private RecyclerView recyclerView;
    private ProductAdapter productAdapter;
    private List<Product> productList;
    private List<Product> allProducts; // Store all products for filtering
    private DatabaseReference databaseReference;
    private FirebaseAuth auth;

    // Filter variables
    private String categoryName = "";
    private String subCategoryName = "";
    private String productName = "";
    private String categoryId = "";
    private String subCategoryId = "";
    private ArrayList<String> filteredProductIds; // For banner products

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

        // Get filter parameters from intent
        Intent intent = getIntent();
        if (intent != null) {
            categoryName = intent.getStringExtra("categoryName");
            subCategoryName = intent.getStringExtra("subCategoryName");
            productName = intent.getStringExtra("productName");
            categoryId = intent.getStringExtra("categoryId");
            subCategoryId = intent.getStringExtra("subCategoryId");

            // Get product IDs from banner (if any)
            filteredProductIds = intent.getStringArrayListExtra("productIds");

            // Get banner title
            String bannerTitle = intent.getStringExtra("title");

            // Set toolbar title based on what was clicked
            if (getSupportActionBar() != null) {
                if (bannerTitle != null && !bannerTitle.isEmpty()) {
                    getSupportActionBar().setTitle(bannerTitle);
                } else if (productName != null && !productName.isEmpty()) {
                    getSupportActionBar().setTitle(productName);
                } else if (subCategoryName != null && !subCategoryName.isEmpty()) {
                    getSupportActionBar().setTitle(subCategoryName);
                } else if (categoryName != null && !categoryName.isEmpty()) {
                    getSupportActionBar().setTitle(categoryName);
                } else if (filteredProductIds != null && !filteredProductIds.isEmpty()) {
                    getSupportActionBar().setTitle("Featured Products");
                } else {
                    getSupportActionBar().setTitle("All Products");
                }
            }
        }

        // Initialize Firebase
        databaseReference = FirebaseDatabase.getInstance().getReference("Products");
        auth = FirebaseAuth.getInstance();

        // Initialize views
        recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new GridLayoutManager(this, 2));

        productList = new ArrayList<>();
        allProducts = new ArrayList<>();
        productAdapter = new ProductAdapter(productList, this);
        recyclerView.setAdapter(productAdapter);

        // Load products from Firebase
        loadProducts();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_wishlist, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_wishlist) {
            // Check if user is logged in
            if (auth.getCurrentUser() != null) {
                startActivity(new Intent(this, WishlistActivity.class));
            } else {
                Toast.makeText(this, "Please login to view wishlist", Toast.LENGTH_SHORT).show();
            }
            return true;
        } else if (id == R.id.action_cart) {
            // Check if user is logged in
            if (auth.getCurrentUser() != null) {
                startActivity(new Intent(this, CartActivity.class));
            } else {
                Toast.makeText(this, "Please login to view cart", Toast.LENGTH_SHORT).show();
            }
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    private void loadProducts() {
        databaseReference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                allProducts.clear();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Product product = dataSnapshot.getValue(Product.class);
                    if (product != null) {
                        product.setId(dataSnapshot.getKey()); // Set the product ID
                        allProducts.add(product);
                    }
                }
                // Apply filtering
                filterProducts();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ProductListActivity.this, "Failed to load products", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void filterProducts() {
        productList.clear();

        if (filteredProductIds != null && !filteredProductIds.isEmpty()) {
            // Filter by specific product IDs from banner
            for (Product product : allProducts) {
                if (filteredProductIds.contains(product.getId())) {
                    productList.add(product);
                }
            }
        }
        else if ((categoryName == null || categoryName.isEmpty()) &&
                (subCategoryName == null || subCategoryName.isEmpty()) &&
                (productName == null || productName.isEmpty())) {
            // No filter, show all products
            productList.addAll(allProducts);
        } else {
            // Apply filters
            for (Product product : allProducts) {
                boolean matchesFilter = true;

                // Filter by product name
                if (productName != null && !productName.isEmpty()) {
                    if (!product.getName().toLowerCase().contains(productName.toLowerCase())) {
                        matchesFilter = false;
                    }
                }

                // Filter by category (if you have category field in Product)
                // Example: if (categoryId != null && !categoryId.isEmpty() && !product.getCategoryId().equals(categoryId)) {
                //     matchesFilter = false;
                // }

                if (matchesFilter) {
                    productList.add(product);
                }
            }
        }

        productAdapter.notifyDataSetChanged();

        // Show empty state if no products found
        if (productList.isEmpty()) {
            Toast.makeText(this, "No products found", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onProductClick(Product product) {
        // Navigate to ProductDetailsActivity when a product is clicked
        Intent intent = new Intent(this, ProductDetailsActivity.class);
        intent.putExtra("productId", product.getId());
        startActivity(intent);
    }
}