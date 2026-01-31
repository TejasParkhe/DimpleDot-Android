package com.example.deempledot.ProductListActivity;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.deempledot.CardItemsActivity.AddToCartAnimation;
import com.example.deempledot.CardItemsActivity.CartActivity;
import com.example.deempledot.CategoryFragment.Category;
import com.example.deempledot.CategoryFragment.CategoryItem;
import com.example.deempledot.CategoryFragment.ItemsAdapter;
import com.example.deempledot.CategoryFragment.SidebarAdapter;
import com.example.deempledot.CategoryFragment.SidebarModel;
import com.example.deempledot.CategoryFragment.SubCategory;
import com.example.deempledot.CategoryFragment.SubCategoryAdapter;
import com.example.deempledot.ProductDetailsActivity.Product;
import com.example.deempledot.ProductDetailsActivity.ProductAdapter;
import com.example.deempledot.ProductDetailsActivity.ProductDetailsActivity;
import com.example.deempledot.R;
import com.example.deempledot.WishlistActivity.WishlistActivity;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.slider.RangeSlider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class ProductListActivity extends AppCompatActivity implements
        ProductAdapter.OnProductClickListener,
        SidebarAdapter.OnSidebarClickListener,
        SubCategoryAdapter.OnSubCategoryClickListener,
        ItemsAdapter.OnProductClickListener {

    // UI Components
    private AppBarLayout appBarLayout;
    private MaterialToolbar toolbar;
    private RecyclerView recyclerView, sidebarRecyclerView, contentRecyclerView;
    private ProductAdapter productAdapter;
    private SidebarAdapter sidebarAdapter;
    private SubCategoryAdapter subCategoryAdapter;
    private ItemsAdapter itemsAdapter;
    private List<Product> productList, filteredProductList;
    private List<SidebarModel> sidebarItems;
    private List<SubCategory> subCategoryList;
    private List<Map.Entry<String, CategoryItem>> itemsList;
    private DatabaseReference databaseReference, categoriesRef;
    private FirebaseAuth auth;

    // Search & Icons
    private EditText etSearch;
    private ImageView btnSearch, btnClearSearch, btnWishlist, btnCart;
    private TextView cartBadge;

    // Filter & Sort
    private MaterialButton btnFilter, btnSort;
    private MaterialCardView cardFilterDialog;
    private RangeSlider priceSlider;
    private ChipGroup chipGroupBrands;
    private Chip chipPriceRange, chipBrand;
    private TextView tvMinPrice, tvMaxPrice, tvActiveFilters;
    private MaterialButton btnApplyFilter, btnResetFilter;
    private LinearLayout filterBar;
    private ProgressBar loadingIndicator;
    private LinearLayout emptyState, contentEmptyState;
    private TextView txtErrorMessage;

    // Data from intent
    private ArrayList<String> targetProductIds;
    private String pageTitle;

    // Floating Cart
    private View layoutCartBar;
    private TextView tvCartCountText;
    private DatabaseReference cartRef;
    private ValueEventListener cartListener;

    // Filter state
    private double minPrice = 0, maxPrice = 10000;
    private Set<String> selectedBrands = new HashSet<>();
    private String currentSort = "default";

    // Navigation state
    private String currentView = "subcategories"; // "subcategories", "items", "products"
    private String currentCategoryId = null;
    private String currentSubCategoryId = null;
    private String currentItemCategoryId = null;

    // Decimal formatting
    private DecimalFormat df = new DecimalFormat("#,##0");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_list);

        // 1. Get Data
        Intent intent = getIntent();
        if (intent != null) {
            targetProductIds = intent.getStringArrayListExtra("productIds");
            pageTitle = intent.getStringExtra("title");
        }

        // 2. Initialize UI Components
        initUI();

        // 3. Setup Firebase
        auth = FirebaseAuth.getInstance();
        databaseReference = FirebaseDatabase.getInstance().getReference("Products");
        categoriesRef = FirebaseDatabase.getInstance().getReference("Categories");

        // 4. Initialize Lists
        productList = new ArrayList<>();
        filteredProductList = new ArrayList<>();
        sidebarItems = new ArrayList<>();
        subCategoryList = new ArrayList<>();
        itemsList = new ArrayList<>();

        // 5. Setup Adapters
        setupAdapters();

        // 6. Load Data
        if (targetProductIds != null && !targetProductIds.isEmpty()) {
            // Load specific products (e.g., from CategoryItem click)
            loadSpecificProducts(targetProductIds);
            updateToolbarTitle(pageTitle != null ? pageTitle : "Products");
            showProductsView();
        } else {
            // Load categories for sidebar and show subcategories
            loadCategoriesForSidebar();
            updateToolbarTitle("Products");
        }

        // 7. Setup Listeners
        setupListeners();

        // 8. Setup Floating Cart
        setupFloatingCart();
    }

    private void initUI() {
        // Toolbar & AppBar
        appBarLayout = findViewById(R.id.appBarLayout);
        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("");
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());

        // Search Components
        etSearch = findViewById(R.id.etSearch);
        btnSearch = findViewById(R.id.btnSearch);
        btnClearSearch = findViewById(R.id.btnClearSearch);
        btnWishlist = findViewById(R.id.btnWishlist);
        btnCart = findViewById(R.id.btnCart);
        cartBadge = findViewById(R.id.cartBadge);

        // Filter & Sort
        filterBar = findViewById(R.id.filterBar);
        btnFilter = findViewById(R.id.btnFilter);
        btnSort = findViewById(R.id.btnSort);
        chipPriceRange = findViewById(R.id.chipPriceRange);
        chipBrand = findViewById(R.id.chipBrand);
        tvActiveFilters = findViewById(R.id.tvActiveFilters);

        // Filter Dialog
        cardFilterDialog = findViewById(R.id.cardFilterDialog);
        priceSlider = findViewById(R.id.priceSlider);
        chipGroupBrands = findViewById(R.id.chipGroupBrands);
        tvMinPrice = findViewById(R.id.tvMinPrice);
        tvMaxPrice = findViewById(R.id.tvMaxPrice);
        btnApplyFilter = findViewById(R.id.btnApplyFilter);
        btnResetFilter = findViewById(R.id.btnResetFilter);

        // Initialize price slider with default values
        if (priceSlider != null) {
            priceSlider.setValueFrom(0f);
            priceSlider.setValueTo(10000f);
            priceSlider.setValues((float) minPrice, (float) maxPrice);
        }

        // Sidebar
        sidebarRecyclerView = findViewById(R.id.sidebarRecyclerView);

        // Content Area
        contentRecyclerView = findViewById(R.id.contentRecyclerView);
        recyclerView = findViewById(R.id.recyclerView);
        emptyState = findViewById(R.id.emptyState);
        contentEmptyState = findViewById(R.id.contentEmptyState);
        loadingIndicator = findViewById(R.id.loadingIndicator);

        // Floating Cart
        layoutCartBar = findViewById(R.id.layout_cart_bar);
        tvCartCountText = findViewById(R.id.tv_cart_count_text);

        // Initialize price display with safe values
        updatePriceDisplay();
    }

    private void setupAdapters() {
        // Product Adapter for Grid layout
        productAdapter = new ProductAdapter(filteredProductList, this);
        recyclerView.setLayoutManager(new GridLayoutManager(this, 2));
        recyclerView.setAdapter(productAdapter);

        // Sidebar Adapter
        sidebarAdapter = new SidebarAdapter(this, sidebarItems, this);
        sidebarRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        sidebarRecyclerView.setAdapter(sidebarAdapter);

        // SubCategory Adapter
        subCategoryAdapter = new SubCategoryAdapter(this, subCategoryList, this);

        // Items Adapter
        itemsAdapter = new ItemsAdapter(this, itemsList, this);
    }

    private void setupListeners() {
        // Search functionality
        btnSearch.setOnClickListener(v -> etSearch.requestFocus());

        btnClearSearch.setOnClickListener(v -> {
            etSearch.setText("");
            btnClearSearch.setVisibility(View.GONE);
            if (currentView.equals("products")) {
                applyFiltersAndSort();
            }
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString().trim();
                btnClearSearch.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
                if (!query.isEmpty()) {
                    if (currentView.equals("products")) {
                        searchProducts(query);
                    }
                } else {
                    if (currentView.equals("products")) {
                        applyFiltersAndSort();
                    }
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                String query = etSearch.getText().toString().trim();
                if (!query.isEmpty() && currentView.equals("products")) {
                    searchProducts(query);
                }
                return true;
            }
            return false;
        });

        // Wishlist and Cart buttons
        btnWishlist.setOnClickListener(v ->
                startActivity(new Intent(this, WishlistActivity.class)));

        btnCart.setOnClickListener(v ->
                startActivity(new Intent(this, CartActivity.class)));

        // Filter and Sort buttons
        btnFilter.setOnClickListener(v -> {
            if (currentView.equals("products")) {
                toggleFilterDialog();
            }
        });

        btnSort.setOnClickListener(v -> {
            if (currentView.equals("products")) {
                showSortDialog();
            }
        });

        // Filter dialog buttons
        btnApplyFilter.setOnClickListener(v -> {
            applyFiltersFromDialog();
            cardFilterDialog.setVisibility(View.GONE);
        });

        btnResetFilter.setOnClickListener(v -> resetFilters());

        // Price slider listener
        priceSlider.addOnChangeListener((slider, value, fromUser) -> {
            updatePriceDisplay();
        });

        // Filter chips
        chipPriceRange.setOnCloseIconClickListener(v -> {
            minPrice = 0;
            maxPrice = 10000;
            chipPriceRange.setVisibility(View.GONE);
            updateActiveFilters();
            applyFiltersAndSort();
        });

        chipBrand.setOnCloseIconClickListener(v -> {
            selectedBrands.clear();
            chipBrand.setVisibility(View.GONE);
            updateActiveFilters();
            applyFiltersAndSort();
        });
    }

    private void toggleFilterDialog() {
        if (cardFilterDialog.getVisibility() == View.VISIBLE) {
            cardFilterDialog.setVisibility(View.GONE);
        } else {
            // Ensure slider is properly initialized
            if (priceSlider != null) {
                priceSlider.setValueFrom(0f);
                priceSlider.setValueTo(10000f);
                priceSlider.setValues((float) minPrice, (float) maxPrice);
            }

            // Populate brands
            populateBrandChips();

            // Update price display
            updatePriceDisplay();

            cardFilterDialog.setVisibility(View.VISIBLE);
        }
    }

    private void populateBrandChips() {
        chipGroupBrands.removeAllViews();

        Set<String> brands = new HashSet<>();
        for (Product p : productList) {
            if (p.getBrandId() != null && !p.getBrandId().isEmpty()) {
                brands.add(p.getBrandId());
            }
        }

        for (String brand : brands) {
            Chip chip = new Chip(this);
            chip.setText(brand);
            chip.setCheckable(true);
            chip.setChecked(selectedBrands.contains(brand.toLowerCase()));
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    selectedBrands.add(brand.toLowerCase());
                } else {
                    selectedBrands.remove(brand.toLowerCase());
                }
            });
            chipGroupBrands.addView(chip);
        }
    }

    private void updatePriceDisplay() {
        try {
            if (priceSlider != null) {
                List<Float> values = priceSlider.getValues();
                if (values != null && values.size() >= 2) {
                    float min = values.get(0);
                    float max = values.get(1);

                    if (tvMinPrice != null) {
                        tvMinPrice.setText("Min: ₹" + df.format(min));
                    }
                    if (tvMaxPrice != null) {
                        tvMaxPrice.setText("Max: ₹" + df.format(max));
                    }
                    return;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Fallback values
        if (tvMinPrice != null) {
            tvMinPrice.setText("Min: ₹" + df.format(minPrice));
        }
        if (tvMaxPrice != null) {
            tvMaxPrice.setText("Max: ₹" + df.format(maxPrice));
        }
    }

    private void applyFiltersFromDialog() {
        try {
            if (priceSlider != null) {
                List<Float> values = priceSlider.getValues();
                if (values != null && values.size() >= 2) {
                    minPrice = values.get(0);
                    maxPrice = values.get(1);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Update filter chips visibility
        chipPriceRange.setVisibility(minPrice > 0 || maxPrice < 10000 ? View.VISIBLE : View.GONE);
        chipBrand.setVisibility(!selectedBrands.isEmpty() ? View.VISIBLE : View.GONE);

        updateActiveFilters();
        applyFiltersAndSort();
    }

    private void resetFilters() {
        minPrice = 0;
        maxPrice = 10000;
        selectedBrands.clear();

        priceSlider.setValues(0f, 10000f);
        updatePriceDisplay();

        // Uncheck all brand chips
        for (int i = 0; i < chipGroupBrands.getChildCount(); i++) {
            Chip chip = (Chip) chipGroupBrands.getChildAt(i);
            chip.setChecked(false);
        }

        chipPriceRange.setVisibility(View.GONE);
        chipBrand.setVisibility(View.GONE);
        updateActiveFilters();
        applyFiltersAndSort();
    }

    private void updateActiveFilters() {
        StringBuilder activeFilters = new StringBuilder();

        if (minPrice > 0 || maxPrice < 10000) {
            activeFilters.append("Price: ₹").append(df.format(minPrice))
                    .append(" - ₹").append(df.format(maxPrice));
        }

        if (!selectedBrands.isEmpty()) {
            if (activeFilters.length() > 0) activeFilters.append(" • ");
            activeFilters.append("Brands: ").append(selectedBrands.size());
        }

        if (activeFilters.length() > 0) {
            tvActiveFilters.setText(activeFilters.toString());
            tvActiveFilters.setVisibility(View.VISIBLE);
        } else {
            tvActiveFilters.setVisibility(View.GONE);
        }
    }

    private void showSortDialog() {
        String[] sortOptions = {"Default", "Price: Low to High", "Price: High to Low",
                "Rating", "Discount", "Newest"};
        String[] sortValues = {"default", "price_low_high", "price_high_low",
                "rating", "discount", "newest"};

        int currentIndex = 0;
        for (int i = 0; i < sortValues.length; i++) {
            if (sortValues[i].equals(currentSort)) {
                currentIndex = i;
                break;
            }
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Sort By")
                .setSingleChoiceItems(sortOptions, currentIndex, (dialog, which) -> {
                    currentSort = sortValues[which];
                    applyFiltersAndSort();
                    dialog.dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void searchProducts(String query) {
        List<Product> searchResults = new ArrayList<>();
        String queryLower = query.toLowerCase();

        for (Product product : productList) {
            if (product.getName().toLowerCase().contains(queryLower) ||
                    (product.getBrandId() != null &&
                            product.getBrandId().toLowerCase().contains(queryLower))) {
                searchResults.add(product);
            }
        }

        filteredProductList.clear();
        filteredProductList.addAll(searchResults);
        productAdapter.notifyDataSetChanged();
        updateEmptyState();
    }

    private void loadCategoriesForSidebar() {
        loadingIndicator.setVisibility(View.VISIBLE);
        categoriesRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                sidebarItems.clear();
                sidebarItems.add(new SidebarModel("all", "All Products", "", null));

                for (DataSnapshot categorySnap : snapshot.getChildren()) {
                    Category category = categorySnap.getValue(Category.class);
                    if (category != null) {
                        category.setId(categorySnap.getKey());
                        sidebarItems.add(new SidebarModel(
                                category.getId(),
                                category.getName(),
                                category.getIcon(),
                                category
                        ));
                    }
                }
                sidebarAdapter.updateList(sidebarItems);
                loadingIndicator.setVisibility(View.GONE);

                // Select first category by default
                if (!sidebarItems.isEmpty() && sidebarItems.size() > 1) {
                    sidebarAdapter.setSelectedPosition(1); // Skip "All Products"
                    onSidebarClick(sidebarItems.get(1), 1);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                loadingIndicator.setVisibility(View.GONE);
                Toast.makeText(ProductListActivity.this,
                        "Failed to load categories", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onSidebarClick(SidebarModel item, int position) {
        sidebarAdapter.setSelectedPosition(position);

        if (item.getId().equals("all")) {
            // Show all products
            currentCategoryId = null;
            currentSubCategoryId = null;
            currentItemCategoryId = null;
            showProductsView();
            loadAllProducts();
            updateToolbarTitle("All Products");
        } else {
            // Show subcategories for selected category
            Category category = (Category) item.getOriginalData();
            currentCategoryId = category.getId();
            currentView = "subcategories";
            updateToolbarTitle(category.getName());
            loadSubCategories(category);
        }
    }

    private void loadSubCategories(Category category) {
        if (category == null) return;

        loadingIndicator.setVisibility(View.VISIBLE);
        subCategoryList.clear();

        if (category.getSubcategories() != null && !category.getSubcategories().isEmpty()) {
            for (Map.Entry<String, SubCategory> entry : category.getSubcategories().entrySet()) {
                SubCategory subCategory = entry.getValue();
                subCategory.setId(entry.getKey());
                subCategoryList.add(subCategory);
            }

            loadingIndicator.setVisibility(View.GONE);
            showSubCategoriesView();
        } else {
            loadingIndicator.setVisibility(View.GONE);
            // If no subcategories, show items directly
            loadItemsForCategory(category);
        }
    }

    private void showSubCategoriesView() {
        currentView = "subcategories";

        // Hide products UI
        recyclerView.setVisibility(View.GONE);
        emptyState.setVisibility(View.GONE);
        filterBar.setVisibility(View.GONE);
        layoutCartBar.setVisibility(View.GONE);

        // Show content UI
        contentRecyclerView.setVisibility(View.VISIBLE);
        contentRecyclerView.setLayoutManager(new GridLayoutManager(this, 3));
        contentRecyclerView.setAdapter(subCategoryAdapter);
        subCategoryAdapter.notifyDataSetChanged();

        updateContentEmptyState();
    }

    @Override
    public void onSubCategoryClick(SubCategory subCategory) {
        currentSubCategoryId = subCategory.getId();
        currentView = "items";
        updateToolbarTitle(subCategory.getName());
        loadItemsForSubCategory(subCategory);
    }

    private void loadItemsForSubCategory(SubCategory subCategory) {
        if (subCategory == null) return;

        loadingIndicator.setVisibility(View.VISIBLE);
        itemsList.clear();

        if (subCategory.getItems() != null && !subCategory.getItems().isEmpty()) {
            itemsList.addAll(subCategory.getItems().entrySet());

            loadingIndicator.setVisibility(View.GONE);
            showItemsView();
        } else {
            loadingIndicator.setVisibility(View.GONE);
            Toast.makeText(this, "No items in this subcategory", Toast.LENGTH_SHORT).show();
            showContentEmptyState();
        }
    }

    private void loadItemsForCategory(Category category) {
        // This loads items directly if category has no subcategories
        loadingIndicator.setVisibility(View.VISIBLE);
        itemsList.clear();

        // Collect all items from all subcategories
        if (category.getSubcategories() != null) {
            for (Map.Entry<String, SubCategory> subEntry : category.getSubcategories().entrySet()) {
                SubCategory subCategory = subEntry.getValue();
                if (subCategory.getItems() != null) {
                    itemsList.addAll(subCategory.getItems().entrySet());
                }
            }
        }

        loadingIndicator.setVisibility(View.GONE);

        if (!itemsList.isEmpty()) {
            currentView = "items";
            showItemsView();
        } else {
            Toast.makeText(this, "No items in this category", Toast.LENGTH_SHORT).show();
            showContentEmptyState();
        }
    }

    private void showItemsView() {
        currentView = "items";

        // Hide products UI
        recyclerView.setVisibility(View.GONE);
        emptyState.setVisibility(View.GONE);
        filterBar.setVisibility(View.GONE);
        layoutCartBar.setVisibility(View.GONE);

        // Show content UI
        contentRecyclerView.setVisibility(View.VISIBLE);
        contentRecyclerView.setLayoutManager(new GridLayoutManager(this, 3));
        contentRecyclerView.setAdapter(itemsAdapter);
        itemsAdapter.notifyDataSetChanged();

        updateContentEmptyState();
    }

    @Override
    public void onProductClick(CategoryItem item) {
        currentItemCategoryId = item.getId();
        updateToolbarTitle(item.getName());
        loadProductsForItem(item);
    }

    private void loadProductsForItem(CategoryItem item) {
        if (item.getProductList() != null && !item.getProductList().isEmpty()) {
            List<String> productIds = new ArrayList<>(item.getProductList().keySet());
            loadSpecificProducts(productIds);
            showProductsView();
        } else {
            Toast.makeText(this, "No products in this item", Toast.LENGTH_SHORT).show();
        }
    }

    private void showProductsView() {
        currentView = "products";

        // Hide content UI
        contentRecyclerView.setVisibility(View.GONE);
        contentEmptyState.setVisibility(View.GONE);

        // Show products UI
        recyclerView.setVisibility(View.VISIBLE);
        filterBar.setVisibility(View.VISIBLE);

        updateEmptyState();
    }

    private void loadAllProducts() {
        loadingIndicator.setVisibility(View.VISIBLE);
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
                loadingIndicator.setVisibility(View.GONE);
                applyFiltersAndSort();
                updateEmptyState();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                loadingIndicator.setVisibility(View.GONE);
                Toast.makeText(ProductListActivity.this,
                        "Failed to load products", Toast.LENGTH_SHORT).show();
                updateEmptyState();
            }
        });
    }

    private void loadSpecificProducts(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            Toast.makeText(this, "No products to display", Toast.LENGTH_SHORT).show();
            filteredProductList.clear();
            productAdapter.notifyDataSetChanged();
            updateEmptyState();
            return;
        }

        loadingIndicator.setVisibility(View.VISIBLE);
        productList.clear();

        final int totalIds = ids.size();
        final int[] loadedCount = {0};

        for (String id : ids) {
            databaseReference.child(id).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    Product product = snapshot.getValue(Product.class);
                    if (product != null) {
                        product.setId(snapshot.getKey());
                        productList.add(product);
                    }

                    loadedCount[0]++;
                    // Apply filters when all products are loaded
                    if (loadedCount[0] == totalIds) {
                        loadingIndicator.setVisibility(View.GONE);
                        applyFiltersAndSort();
                        updateEmptyState();
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    loadedCount[0]++;
                    if (loadedCount[0] == totalIds) {
                        loadingIndicator.setVisibility(View.GONE);
                        applyFiltersAndSort();
                        updateEmptyState();
                    }
                }
            });
        }
    }

    private void applyFiltersAndSort() {
        filteredProductList.clear();

        // 1. Apply price filter
        for (Product product : productList) {
            double price = product.getDiscountedPrice();
            if (price >= minPrice && price <= maxPrice) {
                filteredProductList.add(product);
            }
        }

        // 2. Apply brand filter
        if (!selectedBrands.isEmpty()) {
            List<Product> brandFiltered = new ArrayList<>();
            for (Product product : filteredProductList) {
                if (product.getBrandId() != null &&
                        selectedBrands.contains(product.getBrandId().toLowerCase())) {
                    brandFiltered.add(product);
                }
            }
            filteredProductList = brandFiltered;
        }

        // 3. Apply sorting
        switch (currentSort) {
            case "price_low_high":
                filteredProductList.sort((p1, p2) ->
                        Double.compare(p1.getDiscountedPrice(), p2.getDiscountedPrice()));
                break;
            case "price_high_low":
                filteredProductList.sort((p1, p2) ->
                        Double.compare(p2.getDiscountedPrice(), p1.getDiscountedPrice()));
                break;
            case "rating":
                filteredProductList.sort((p1, p2) ->
                        Double.compare(p2.getRating(), p1.getRating()));
                break;
            case "discount":
                filteredProductList.sort((p1, p2) ->
                        Double.compare(p2.getDiscount(), p1.getDiscount()));
                break;
            case "newest":
                // Assuming newer products have higher IDs
                filteredProductList.sort((p1, p2) ->
                        p2.getId().compareTo(p1.getId()));
                break;
        }

        // Update UI
        productAdapter.notifyDataSetChanged();
        updateEmptyState();
    }

    private void updateEmptyState() {
        if (currentView.equals("products")) {
            if (filteredProductList.isEmpty()) {
                emptyState.setVisibility(View.VISIBLE);
                recyclerView.setVisibility(View.GONE);
            } else {
                emptyState.setVisibility(View.GONE);
                recyclerView.setVisibility(View.VISIBLE);

                // Show floating cart if user is logged in
                if (auth.getCurrentUser() != null) {
                    layoutCartBar.setVisibility(View.VISIBLE);
                }
            }
        }
    }

    private void updateContentEmptyState() {
        if (currentView.equals("subcategories")) {
            if (subCategoryList.isEmpty()) {
                contentEmptyState.setVisibility(View.VISIBLE);
                contentRecyclerView.setVisibility(View.GONE);
            } else {
                contentEmptyState.setVisibility(View.GONE);
                contentRecyclerView.setVisibility(View.VISIBLE);
            }
        } else if (currentView.equals("items")) {
            if (itemsList.isEmpty()) {
                contentEmptyState.setVisibility(View.VISIBLE);
                contentRecyclerView.setVisibility(View.GONE);
            } else {
                contentEmptyState.setVisibility(View.GONE);
                contentRecyclerView.setVisibility(View.VISIBLE);
            }
        }
    }

    private void showContentEmptyState() {
        contentEmptyState.setVisibility(View.VISIBLE);
        contentRecyclerView.setVisibility(View.GONE);
    }

    private void updateToolbarTitle(String title) {
        if (toolbar != null) {
            toolbar.setTitle(title);
        }
    }

    private void setupFloatingCart() {
        if (auth.getCurrentUser() == null) {
            layoutCartBar.setVisibility(View.GONE);
            return;
        }

        layoutCartBar.setOnClickListener(v ->
                startActivity(new Intent(this, CartActivity.class)));

        String uid = auth.getCurrentUser().getUid();
        cartRef = FirebaseDatabase.getInstance().getReference("Users").child(uid).child("Cart");

        cartListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int totalItems = 0;
                double totalPrice = 0;

                for (DataSnapshot item : snapshot.getChildren()) {
                    Product p = item.getValue(Product.class);
                    if (p != null) {
                        totalItems += p.getQuantity();
                        totalPrice += (p.getDiscountedPrice() * p.getQuantity());
                    }
                }

                // Update cart badge
                if (totalItems > 0) {
                    cartBadge.setText(String.valueOf(totalItems));
                    cartBadge.setVisibility(View.VISIBLE);
                } else {
                    cartBadge.setVisibility(View.GONE);
                }

                // Update floating cart bar (only for products view)
                if (currentView.equals("products")) {
                    if (!snapshot.exists() || totalItems == 0) {
                        layoutCartBar.setVisibility(View.GONE);
                    } else {
                        String priceFormatted = String.format(Locale.getDefault(), "₹%.0f", totalPrice);
                        String text = totalItems + (totalItems == 1 ? " item | " : " items | ") + priceFormatted;
                        tvCartCountText.setText(text);
                        layoutCartBar.setVisibility(View.VISIBLE);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
    }

    @Override
    public void onAddToCartClick(Product product, ImageView sourceImage) {
        if (layoutCartBar.getVisibility() == View.VISIBLE) {
            AddToCartAnimation.animate(this, sourceImage, layoutCartBar);
        } else {
            layoutCartBar.setVisibility(View.VISIBLE);
            layoutCartBar.setAlpha(0f);
            layoutCartBar.animate().alpha(1f).setDuration(200).start();
            AddToCartAnimation.animate(this, sourceImage, layoutCartBar);
        }
    }

    @Override
    public void onCartUpdated() {}

    @Override
    public void onWishlistUpdated() {}

    @Override
    protected void onResume() {
        super.onResume();
        if (cartRef != null && cartListener != null) {
            cartRef.addValueEventListener(cartListener);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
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

    // Handle back button to navigate through hierarchy
    @Override
    public void onBackPressed() {
        if (cardFilterDialog.getVisibility() == View.VISIBLE) {
            // Close filter dialog
            cardFilterDialog.setVisibility(View.GONE);
        } else if (currentView.equals("products")) {
            if (currentItemCategoryId != null) {
                // Go back to items view
                currentView = "items";
                currentItemCategoryId = null;
                showItemsView();
            } else if (currentSubCategoryId != null) {
                // Go back to subcategories view
                currentView = "subcategories";
                currentSubCategoryId = null;
                showSubCategoriesView();
            } else {
                super.onBackPressed();
            }
        } else if (currentView.equals("items")) {
            // Go back to subcategories view
            currentView = "subcategories";
            currentSubCategoryId = null;
            showSubCategoriesView();
        } else if (currentView.equals("subcategories")) {
            // Go back to first category or exit
            if (currentCategoryId != null) {
                // Select "All Products" in sidebar
                sidebarAdapter.setSelectedPosition(0);
                onSidebarClick(sidebarItems.get(0), 0);
            } else {
                super.onBackPressed();
            }
        } else {
            super.onBackPressed();
        }
    }
}