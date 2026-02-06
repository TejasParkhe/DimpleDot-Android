package com.example.deempledot.ProductListSideBar;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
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
import com.google.android.material.bottomsheet.BottomSheetDialog;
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
    private List<Product> allLoadedProducts = new ArrayList<>(); // Master list
    private List<Product> displayedProducts = new ArrayList<>(); // Filtered list

    // --- Firebase ---
    private DatabaseReference categoriesRef, productsRef, cartRef;
    private FirebaseAuth auth;

    // --- State ---
    private String categoryId, subCategoryId, selectedItemId;
    private ValueEventListener cartListener;

    // --- Filters ---
    private String currentSortType = "DEFAULT";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_list_side_bar);

        // Get Intent Data passed from CategoryFragment
        Intent intent = getIntent();
        categoryId = intent.getStringExtra("CAT_ID");
        subCategoryId = intent.getStringExtra("SUB_ID");
        selectedItemId = intent.getStringExtra("ITEM_ID");

        initFirebase();
        initViews();
        setupSearch();
        setupFilters();

        loadSidebarItems();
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

        // Setup Sidebar (Left) - Items
        rvSidebar.setLayoutManager(new LinearLayoutManager(this));
        sidebarAdapter = new SidebarAdapter(this, sidebarItemsList, this);
        rvSidebar.setAdapter(sidebarAdapter);

        // Setup Products (Right) - Grid
        rvProducts.setLayoutManager(new GridLayoutManager(this, 2));
        productAdapter = new ProductAdapter(displayedProducts, this);
        rvProducts.setAdapter(productAdapter);

        // Click Listeners
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSidebarBack).setOnClickListener(v -> finish()); // Top of sidebar acts as back

        findViewById(R.id.btnWishlistIcon).setOnClickListener(v ->
                startActivity(new Intent(this, WishlistActivity.class)));

        View.OnClickListener openCart = v -> startActivity(new Intent(this, CartActivity.class));
        findViewById(R.id.btnCartIcon).setOnClickListener(openCart);
        cardFloatingCart.setOnClickListener(openCart);
    }

    // --- DATA LOADING ---

    /**
     * Loads the Sidebar with "CategoryItems" (e.g., Rice, Oil) based on the passed IDs.
     * 1. If SubCategory ID exists -> Load items from that SubCategory.
     * 2. If only Category ID exists -> Load items directly from Category.
     */
    private void loadSidebarItems() {
        if (categoryId == null) return;
        loadingIndicator.setVisibility(View.VISIBLE);

        DatabaseReference targetRef = categoriesRef.child(categoryId);
        targetRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Category cat = snapshot.getValue(Category.class);
                if (cat == null) {
                    loadingIndicator.setVisibility(View.GONE);
                    return;
                }

                sidebarItemsList.clear();
                String title = cat.getName();
                Map<String, CategoryItem> itemsMap = null;

                // Path 1: User came from a SubCategory (e.g., Fashion -> Men)
                // We need to show items like Shirts, Pants
                if (subCategoryId != null && cat.getSubcategories() != null) {
                    SubCategory sub = cat.getSubcategories().get(subCategoryId);
                    if (sub != null) {
                        title = sub.getName(); // Toolbar title becomes "Men"
                        itemsMap = sub.getItems();
                    }
                }
                // Path 2: User came from direct Category Item (e.g., Grocery -> Rice)
                // We need to show items like Rice, Oil, Dals
                else {
                    itemsMap = cat.getItems();
                }

                // Populate Sidebar List
                if (itemsMap != null) {
                    for (Map.Entry<String, CategoryItem> entry : itemsMap.entrySet()) {
                        CategoryItem item = entry.getValue();
                        item.setId(entry.getKey());
                        sidebarItemsList.add(new SidebarModel(item.getId(), item.getName(), item.getIcon(), item));
                    }
                }

                // Update UI
                tvToolbarTitle.setText(title);
                sidebarAdapter.updateList(sidebarItemsList);
                loadingIndicator.setVisibility(View.GONE);

                // Auto Select Item Logic
                if (!sidebarItemsList.isEmpty()) {
                    int pos = 0; // Default to first item

                    // If a specific item was clicked in the previous screen, find its position
                    if (selectedItemId != null) {
                        for (int i = 0; i < sidebarItemsList.size(); i++) {
                            if (sidebarItemsList.get(i).getId().equals(selectedItemId)) {
                                pos = i;
                                break;
                            }
                        }
                    }

                    // Trigger click to load products for the selected item
                    sidebarAdapter.setSelectedPosition(pos);
                    onSidebarClick(sidebarItemsList.get(pos), pos);
                } else {
                    emptyState.setVisibility(View.VISIBLE);
                }
            }

            @Override public void onCancelled(@NonNull DatabaseError error) {
                loadingIndicator.setVisibility(View.GONE);
            }
        });
    }

    /**
     * Triggered when clicking a Sidebar Item (e.g., "Rice").
     * Loads the products for that specific item.
     */
    @Override
    public void onSidebarClick(SidebarModel model, int position) {
        sidebarAdapter.setSelectedPosition(position);
        CategoryItem item = (CategoryItem) model.getOriginalData();
        loadProductsForItem(item);
    }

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

        List<String> ids = new ArrayList<>(item.getProductList().keySet());
        final int total = ids.size();
        final int[] loaded = {0};

        // Fetch Product details for every product ID in the Item's list
        for (String pid : ids) {
            productsRef.child(pid).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    Product p = snapshot.getValue(Product.class);
                    if (p != null) {
                        p.setId(snapshot.getKey());
                        allLoadedProducts.add(p);
                    }
                    loaded[0]++;
                    if (loaded[0] == total) {
                        loadingIndicator.setVisibility(View.GONE);
                        applyFilters(); // Apply search/sort and display
                    }
                }
                @Override public void onCancelled(@NonNull DatabaseError error) {
                    loaded[0]++;
                    if (loaded[0] == total) loadingIndicator.setVisibility(View.GONE);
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
        Toast.makeText(this, "Price filter functionality", Toast.LENGTH_SHORT).show();
    }

    private void applyFilters() {
        String query = etSearchQuery.getText().toString().toLowerCase().trim();
        displayedProducts.clear();

        for (Product p : allLoadedProducts) {
            // Search Query
            boolean matchesSearch = p.getName().toLowerCase().contains(query);
            // Filters
            boolean matchesDiscount = !chipDiscount.isChecked() || p.getDiscount() > 0;
            boolean matchesRating = !chipRating.isChecked() || p.getRating() >= 4.0;

            if (matchesSearch && matchesDiscount && matchesRating) {
                displayedProducts.add(p);
            }
        }

        // Sorting
        switch (currentSortType) {
            case "LOW_HIGH":
                Collections.sort(displayedProducts, (p1, p2) -> Double.compare(p1.getDiscountedPrice(), p2.getDiscountedPrice()));
                break;
            case "HIGH_LOW":
                Collections.sort(displayedProducts, (p1, p2) -> Double.compare(p2.getDiscountedPrice(), p1.getDiscountedPrice()));
                break;
            case "RATING":
                Collections.sort(displayedProducts, (p1, p2) -> Double.compare(p2.getRating(), p1.getRating()));
                break;
            case "DISCOUNT":
                Collections.sort(displayedProducts, (p1, p2) -> Double.compare(p2.getDiscount(), p1.getDiscount()));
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

    @Override public void onCartUpdated() {}
    @Override public void onWishlistUpdated() {}
}