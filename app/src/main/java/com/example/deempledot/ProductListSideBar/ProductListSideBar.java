package com.example.deempledot.ProductListSideBar;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.deempledot.CardItemsActivity.AddToCartAnimation;
import com.example.deempledot.CardItemsActivity.CartActivity;
import com.example.deempledot.CategoryFragment.Category;
import com.example.deempledot.CategoryFragment.CategoryItem;
import com.example.deempledot.CategoryFragment.SidebarAdapter;
import com.example.deempledot.CategoryFragment.SidebarModel;
import com.example.deempledot.CategoryFragment.SubCategory;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProductListSideBar extends AppCompatActivity implements
        SidebarAdapter.OnSidebarClickListener,
        ProductAdapter.OnProductClickListener {

    // --- UI Components ---
    private RecyclerView rvSidebar, rvProducts;
    private ProgressBar loadingIndicator;
    private View emptyState, layoutToolbarNormal, layoutToolbarSearch;
    private TextView tvToolbarTitle, tvCartCountText;
    private EditText etSearchQuery;
    private CardView cardFloatingCart;
    private Chip chipSort, chipPrice, chipDiscount, chipRating;

    // --- Adapters ---
    private SidebarAdapter sidebarAdapter;
    private ProductAdapter productAdapter;

    // --- Data ---
    private List<SidebarModel> sidebarItemsList = new ArrayList<>();
    private List<Product> allLoadedProducts = new ArrayList<>();
    private List<Product> displayedProducts = new ArrayList<>();

    // --- Firebase ---
    private DatabaseReference categoriesRef, productsRef, cartRef;
    private FirebaseAuth auth;

    // --- State ---
    private String categoryId, mode, subCategoryId, itemId;
    private ValueEventListener cartListener;

    // --- Filters ---
    private String currentSortType = "DEFAULT";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_list_side_bar);

        // Get Intent Data
        Intent intent = getIntent();
        categoryId = intent.getStringExtra("CAT_ID");
        String title = intent.getStringExtra("title");
        mode = intent.getStringExtra("mode"); // "CATEGORY_WITH_SUBCATEGORIES" or "CATEGORY_WITH_ITEMS"
        subCategoryId = intent.getStringExtra("SUB_ID");
        itemId = intent.getStringExtra("ITEM_ID");

        initFirebase();
        initViews();
        setupSearch();
        setupFilters();

        // Set toolbar title
        if (title != null) {
            tvToolbarTitle.setText(title);
        }

        // Load content based on mode
        loadContent();

        setupFloatingCart();
    }

    private void initFirebase() {
        auth = FirebaseAuth.getInstance();
        categoriesRef = FirebaseDatabase.getInstance().getReference("Categories");
        productsRef = FirebaseDatabase.getInstance().getReference("Products");

        if (auth.getCurrentUser() != null) {
            cartRef = FirebaseDatabase.getInstance().getReference("Users")
                    .child(auth.getCurrentUser().getUid()).child("Cart");
        }
    }

    private void initViews() {
        // Toolbar Views
        layoutToolbarNormal = findViewById(R.id.layoutToolbarNormal);
        layoutToolbarSearch = findViewById(R.id.layoutToolbarSearch);
        tvToolbarTitle = findViewById(R.id.tvToolbarTitle);
        etSearchQuery = findViewById(R.id.etSearchQuery);

        // Main Recycler Views
        rvSidebar = findViewById(R.id.rvSidebar);
        rvProducts = findViewById(R.id.rvProducts);
        loadingIndicator = findViewById(R.id.loadingIndicator);
        emptyState = findViewById(R.id.emptyState);

        // Floating Cart
        cardFloatingCart = findViewById(R.id.layout_floating_cart);
        tvCartCountText = findViewById(R.id.tv_cart_count_text);

        // Setup Sidebar
        rvSidebar.setLayoutManager(new LinearLayoutManager(this));
        sidebarAdapter = new SidebarAdapter(this, sidebarItemsList, this);
        rvSidebar.setAdapter(sidebarAdapter);

        // Setup Products Grid
        rvProducts.setLayoutManager(new GridLayoutManager(this, 2));
        productAdapter = new ProductAdapter(displayedProducts, this);
        rvProducts.setAdapter(productAdapter);

        // Click Listeners
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSidebarBack).setOnClickListener(v -> finish());

        findViewById(R.id.btnWishlistIcon).setOnClickListener(v ->
                startActivity(new Intent(this, WishlistActivity.class)));

        View.OnClickListener openCart = v -> startActivity(new Intent(this, CartActivity.class));
        findViewById(R.id.btnCartIcon).setOnClickListener(openCart);
        cardFloatingCart.setOnClickListener(openCart);
    }

    // --- CONTENT LOADING ---

    /**
     * Load content based on the mode
     */
    private void loadContent() {
        if (categoryId == null || mode == null) {
            Toast.makeText(this, "Error loading category", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadingIndicator.setVisibility(View.VISIBLE);

        categoriesRef.child(categoryId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Category category = snapshot.getValue(Category.class);
                if (category == null) {
                    loadingIndicator.setVisibility(View.GONE);
                    Toast.makeText(ProductListSideBar.this, "Category not found", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }

                sidebarItemsList.clear();

                if (mode.equals("CATEGORY_WITH_SUBCATEGORIES")) {
                    // Load subcategories in sidebar (e.g., Makeup -> Face, Eyes, Lips, etc.)
                    loadSubcategories(category);
                } else if (mode.equals("CATEGORY_WITH_ITEMS")) {
                    // Load direct items in sidebar (e.g., Skincare -> Cleansers, Serums, etc.)
                    loadDirectItems(category);
                }

                sidebarAdapter.updateList(sidebarItemsList);
                loadingIndicator.setVisibility(View.GONE);

                // Auto-select the item that was clicked from CategoryFragment
                selectClickedItem();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                loadingIndicator.setVisibility(View.GONE);
                Toast.makeText(ProductListSideBar.this, "Error loading category", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Select the item that was clicked from CategoryFragment
     */
    private void selectClickedItem() {
        if (sidebarItemsList.isEmpty()) {
            emptyState.setVisibility(View.VISIBLE);
            return;
        }

        int selectedPosition = 0;

        if (mode.equals("CATEGORY_WITH_SUBCATEGORIES") && subCategoryId != null) {
            // Find the clicked subcategory
            for (int i = 0; i < sidebarItemsList.size(); i++) {
                if (sidebarItemsList.get(i).getId().equals(subCategoryId)) {
                    selectedPosition = i;
                    break;
                }
            }
        } else if (mode.equals("CATEGORY_WITH_ITEMS") && itemId != null) {
            // Find the clicked item
            for (int i = 0; i < sidebarItemsList.size(); i++) {
                if (sidebarItemsList.get(i).getId().equals(itemId)) {
                    selectedPosition = i;
                    break;
                }
            }
        }

        sidebarAdapter.setSelectedPosition(selectedPosition);
        onSidebarClick(sidebarItemsList.get(selectedPosition), selectedPosition);
    }

    /**
     * Load subcategories (for categories like Makeup)
     */
    private void loadSubcategories(Category category) {
        if (category.getSubcategories() != null && !category.getSubcategories().isEmpty()) {
            for (Map.Entry<String, SubCategory> entry : category.getSubcategories().entrySet()) {
                SubCategory subCategory = entry.getValue();
                subCategory.setId(entry.getKey());
                sidebarItemsList.add(new SidebarModel(
                        subCategory.getId(),
                        subCategory.getName(),
                        subCategory.getIcon(),
                        subCategory
                ));
            }
        }
    }

    /**
     * Load direct items (for categories like Skincare)
     */
    private void loadDirectItems(Category category) {
        if (category.getItems() != null && !category.getItems().isEmpty()) {
            for (Map.Entry<String, CategoryItem> entry : category.getItems().entrySet()) {
                CategoryItem item = entry.getValue();
                item.setId(entry.getKey());
                sidebarItemsList.add(new SidebarModel(
                        item.getId(),
                        item.getName(),
                        item.getIcon(),
                        item
                ));
            }
        }
    }

    /**
     * Handle sidebar item click
     */
    @Override
    public void onSidebarClick(SidebarModel model, int position) {
        sidebarAdapter.setSelectedPosition(position);

        if (mode.equals("CATEGORY_WITH_SUBCATEGORIES")) {
            // Sidebar item is a SubCategory
            SubCategory subCategory = (SubCategory) model.getOriginalData();
            loadProductsForSubCategory(subCategory);
        } else if (mode.equals("CATEGORY_WITH_ITEMS")) {
            // Sidebar item is a direct CategoryItem
            CategoryItem item = (CategoryItem) model.getOriginalData();
            loadProductsForItem(item);
        }
    }

    /**
     * Load products for a subcategory (like Face -> Foundation, Concealer, etc.)
     */
    private void loadProductsForSubCategory(SubCategory subCategory) {
        loadingIndicator.setVisibility(View.VISIBLE);
        allLoadedProducts.clear();
        displayedProducts.clear();
        productAdapter.notifyDataSetChanged();
        emptyState.setVisibility(View.GONE);

        if (subCategory.getItems() == null || subCategory.getItems().isEmpty()) {
            loadingIndicator.setVisibility(View.GONE);
            emptyState.setVisibility(View.VISIBLE);
            return;
        }

        // Get all product IDs from all items in this subcategory
        List<String> allProductIds = new ArrayList<>();
        Map<String, CategoryItem> items = subCategory.getItems();

        for (Map.Entry<String, CategoryItem> entry : items.entrySet()) {
            CategoryItem item = entry.getValue();
            if (item.getProductList() != null) {
                allProductIds.addAll(item.getProductList().keySet());
            }
        }

        if (allProductIds.isEmpty()) {
            loadingIndicator.setVisibility(View.GONE);
            emptyState.setVisibility(View.VISIBLE);
            return;
        }

        loadProductsByIds(allProductIds);
    }

    /**
     * Load products for a specific item (like Skincare -> Serums)
     */
    private void loadProductsForItem(CategoryItem item) {
        loadingIndicator.setVisibility(View.VISIBLE);
        allLoadedProducts.clear();
        displayedProducts.clear();
        productAdapter.notifyDataSetChanged();
        emptyState.setVisibility(View.GONE);

        if (item.getProductList() == null || item.getProductList().isEmpty()) {
            loadingIndicator.setVisibility(View.GONE);
            emptyState.setVisibility(View.VISIBLE);
            return;
        }

        List<String> productIds = new ArrayList<>(item.getProductList().keySet());
        loadProductsByIds(productIds);
    }

    /**
     * Load products by their IDs
     */
    private void loadProductsByIds(List<String> productIds) {
        final int total = productIds.size();
        if (total == 0) {
            loadingIndicator.setVisibility(View.GONE);
            emptyState.setVisibility(View.VISIBLE);
            return;
        }

        final int[] loaded = {0};
        allLoadedProducts.clear();

        for (String pid : productIds) {
            productsRef.child(pid).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    Product product = snapshot.getValue(Product.class);
                    if (product != null) {
                        product.setId(snapshot.getKey());
                        allLoadedProducts.add(product);
                    }
                    loaded[0]++;

                    if (loaded[0] == total) {
                        loadingIndicator.setVisibility(View.GONE);
                        applyFilters();
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    loaded[0]++;
                    if (loaded[0] == total) {
                        loadingIndicator.setVisibility(View.GONE);
                        applyFilters();
                    }
                }
            });
        }
    }

    // --- SEARCH LOGIC ---
    private void setupSearch() {
        ImageView btnSearchIcon = findViewById(R.id.btnSearchIcon);
        ImageView btnCloseSearch = findViewById(R.id.btnCloseSearch);
        ImageView btnClearText = findViewById(R.id.btnClearText);

        btnSearchIcon.setOnClickListener(v -> {
            layoutToolbarNormal.setVisibility(View.GONE);
            layoutToolbarSearch.setVisibility(View.VISIBLE);
            etSearchQuery.requestFocus();
            showKeyboard(etSearchQuery);
        });

        btnCloseSearch.setOnClickListener(v -> {
            etSearchQuery.setText("");
            hideKeyboard(etSearchQuery);
            layoutToolbarSearch.setVisibility(View.GONE);
            layoutToolbarNormal.setVisibility(View.VISIBLE);
            applyFilters();
        });

        btnClearText.setOnClickListener(v -> etSearchQuery.setText(""));

        etSearchQuery.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void showKeyboard(View view) {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT);
    }

    private void hideKeyboard(View view) {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
    }

    // --- FILTER & SORT LOGIC ---
    private void setupFilters() {
        chipSort = findViewById(R.id.chipSort);
        chipPrice = findViewById(R.id.chipPrice);
        chipDiscount = findViewById(R.id.chipDiscount);
        chipRating = findViewById(R.id.chipRating);

        chipSort.setOnClickListener(v -> showSortDialog());
        chipPrice.setOnClickListener(v -> showPriceFilterDialog());
        chipDiscount.setOnCheckedChangeListener((button, isChecked) -> applyFilters());
        chipRating.setOnCheckedChangeListener((button, isChecked) -> applyFilters());
    }

    private void showSortDialog() {
        String[] options = {"Relevance (Default)", "Price: Low to High", "Price: High to Low", "Rating", "Discount"};
        new MaterialAlertDialogBuilder(this)
                .setTitle("Sort By")
                .setSingleChoiceItems(options, -1, (dialog, which) -> {
                    switch (which) {
                        case 0: currentSortType = "DEFAULT"; break;
                        case 1: currentSortType = "LOW_HIGH"; break;
                        case 2: currentSortType = "HIGH_LOW"; break;
                        case 3: currentSortType = "RATING"; break;
                        case 4: currentSortType = "DISCOUNT"; break;
                    }
                    applyFilters();
                    dialog.dismiss();
                })
                .show();
    }

    private void showPriceFilterDialog() {
        // Implement price filter dialog
        new MaterialAlertDialogBuilder(this)
                .setTitle("Filter by Price")
                .setMessage("Price filter functionality will be implemented soon")
                .setPositiveButton("OK", null)
                .show();
    }

    private void applyFilters() {
        String query = etSearchQuery.getText().toString().toLowerCase().trim();
        displayedProducts.clear();

        for (Product product : allLoadedProducts) {
            boolean matchesSearch = product.getName().toLowerCase().contains(query);
            boolean matchesDiscount = !chipDiscount.isChecked() || product.getDiscount() > 0;
            boolean matchesRating = !chipRating.isChecked() || product.getRating() >= 4.0;

            if (matchesSearch && matchesDiscount && matchesRating) {
                displayedProducts.add(product);
            }
        }

        // Apply sorting
        switch (currentSortType) {
            case "LOW_HIGH":
                Collections.sort(displayedProducts, (p1, p2) ->
                        Double.compare(p1.getDiscountedPrice(), p2.getDiscountedPrice()));
                break;
            case "HIGH_LOW":
                Collections.sort(displayedProducts, (p1, p2) ->
                        Double.compare(p2.getDiscountedPrice(), p1.getDiscountedPrice()));
                break;
            case "RATING":
                Collections.sort(displayedProducts, (p1, p2) ->
                        Double.compare(p2.getRating(), p1.getRating()));
                break;
            case "DISCOUNT":
                Collections.sort(displayedProducts, (p1, p2) ->
                        Double.compare(p2.getDiscount(), p1.getDiscount()));
                break;
        }

        productAdapter.notifyDataSetChanged();
        emptyState.setVisibility(displayedProducts.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // --- FLOATING CART ---
    private void setupFloatingCart() {
        if (cartRef == null) return;
        cartListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int count = 0;
                double total = 0;
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Product p = ds.getValue(Product.class);
                    if (p != null) {
                        count += p.getQuantity();
                        total += (p.getDiscountedPrice() * p.getQuantity());
                    }
                }
                if (count > 0) {
                    cardFloatingCart.setVisibility(View.VISIBLE);
                    String txt = count + (count == 1 ? " item | ₹" : " items | ₹") + (int)total;
                    tvCartCountText.setText(txt);
                } else {
                    cardFloatingCart.setVisibility(View.GONE);
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        };
        cartRef.addValueEventListener(cartListener);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cartRef != null && cartListener != null) {
            cartRef.removeEventListener(cartListener);
        }
    }

    // --- PRODUCT CLICK LISTENERS ---
    @Override
    public void onProductClick(Product product) {
        Intent intent = new Intent(this, ProductDetailsActivity.class);
        intent.putExtra("productId", product.getId());
        startActivity(intent);
    }

    @Override
    public void onAddToCartClick(Product product, ImageView sourceImage) {
        if (cardFloatingCart.getVisibility() == View.VISIBLE) {
            AddToCartAnimation.animate(this, sourceImage, cardFloatingCart);
        }
    }

    @Override
    public void onCartUpdated() {
        // Handle cart updates if needed
    }

    @Override
    public void onWishlistUpdated() {
        // Handle wishlist updates if needed
    }
}