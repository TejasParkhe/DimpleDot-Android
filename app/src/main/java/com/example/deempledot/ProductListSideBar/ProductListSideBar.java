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
import java.util.List;
import java.util.Map;

public class ProductListSideBar extends AppCompatActivity implements
        SidebarAdapter.OnSidebarClickListener,
        ProductAdapter.OnProductClickListener {

    private RecyclerView rvSidebar, rvProducts;
    private ProgressBar loadingIndicator;
    private View emptyState, layoutToolbarNormal, layoutToolbarSearch;
    private TextView tvToolbarTitle, tvCartCountText;
    private EditText etSearchQuery;

    // FIXED: Changed from CardView to View to match LinearLayout in XML
    private View layoutFloatingCart;

    private Chip chipSort, chipDiscount, chipRating;

    private SidebarAdapter sidebarAdapter;
    private ProductAdapter productAdapter;

    private List<SidebarModel> sidebarItemsList = new ArrayList<>();
    private List<Product> allLoadedProducts = new ArrayList<>();
    private List<Product> displayedProducts = new ArrayList<>();

    private DatabaseReference categoriesRef, productsRef, cartRef;
    private FirebaseAuth auth;
    private String categoryId, mode, subCategoryId, itemId;
    private ValueEventListener cartListener;
    private String currentSortType = "DEFAULT";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_list_side_bar);

        Intent intent = getIntent();
        categoryId = intent.getStringExtra("CAT_ID");
        String title = intent.getStringExtra("title");
        mode = intent.getStringExtra("mode");
        subCategoryId = intent.getStringExtra("SUB_ID");
        itemId = intent.getStringExtra("ITEM_ID");

        initFirebase();
        initViews();
        setupSearch();
        setupFilters();

        if (title != null) tvToolbarTitle.setText(title);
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
        layoutToolbarNormal = findViewById(R.id.layoutToolbarNormal);
        layoutToolbarSearch = findViewById(R.id.layoutToolbarSearch);
        tvToolbarTitle = findViewById(R.id.tvToolbarTitle);
        etSearchQuery = findViewById(R.id.etSearchQuery);

        rvSidebar = findViewById(R.id.rvSidebar);
        rvProducts = findViewById(R.id.rvProducts);
        loadingIndicator = findViewById(R.id.loadingIndicator);
        emptyState = findViewById(R.id.emptyState);

        // FIXED: Finding the LinearLayout container correctly
        layoutFloatingCart = findViewById(R.id.layout_floating_cart);
        tvCartCountText = findViewById(R.id.tv_cart_count_text);

        rvSidebar.setLayoutManager(new LinearLayoutManager(this));
        sidebarAdapter = new SidebarAdapter(this, sidebarItemsList, this);
        rvSidebar.setAdapter(sidebarAdapter);

        rvProducts.setLayoutManager(new GridLayoutManager(this, 2));
        productAdapter = new ProductAdapter(displayedProducts, this);
        rvProducts.setAdapter(productAdapter);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSidebarBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnWishlistIcon).setOnClickListener(v -> startActivity(new Intent(this, WishlistActivity.class)));

        View.OnClickListener openCart = v -> startActivity(new Intent(this, CartActivity.class));
        findViewById(R.id.btnCartIcon).setOnClickListener(openCart);
        layoutFloatingCart.setOnClickListener(openCart);
    }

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
                    finish();
                    return;
                }
                sidebarItemsList.clear();
                if (mode.equals("CATEGORY_WITH_SUBCATEGORIES")) loadSubcategories(category);
                else if (mode.equals("CATEGORY_WITH_ITEMS")) loadDirectItems(category);

                sidebarAdapter.updateList(sidebarItemsList);
                loadingIndicator.setVisibility(View.GONE);
                selectClickedItem();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) { loadingIndicator.setVisibility(View.GONE); }
        });
    }

    private void loadSubcategories(Category category) {
        if (category.getSubcategories() != null) {
            for (Map.Entry<String, SubCategory> entry : category.getSubcategories().entrySet()) {
                SubCategory sub = entry.getValue();
                sub.setId(entry.getKey());
                sidebarItemsList.add(new SidebarModel(sub.getId(), sub.getName(), sub.getIcon(), sub));
            }
        }
    }

    private void loadDirectItems(Category category) {
        if (category.getItems() != null) {
            for (Map.Entry<String, CategoryItem> entry : category.getItems().entrySet()) {
                CategoryItem item = entry.getValue();
                item.setId(entry.getKey());
                sidebarItemsList.add(new SidebarModel(item.getId(), item.getName(), item.getIcon(), item));
            }
        }
    }

    private void selectClickedItem() {
        if (sidebarItemsList.isEmpty()) { emptyState.setVisibility(View.VISIBLE); return; }
        int pos = 0;
        if (mode.equals("CATEGORY_WITH_SUBCATEGORIES") && subCategoryId != null) {
            for (int i = 0; i < sidebarItemsList.size(); i++) if (sidebarItemsList.get(i).getId().equals(subCategoryId)) { pos = i; break; }
        } else if (mode.equals("CATEGORY_WITH_ITEMS") && itemId != null) {
            for (int i = 0; i < sidebarItemsList.size(); i++) if (sidebarItemsList.get(i).getId().equals(itemId)) { pos = i; break; }
        }
        sidebarAdapter.setSelectedPosition(pos);
        onSidebarClick(sidebarItemsList.get(pos), pos);
    }

    @Override
    public void onSidebarClick(SidebarModel model, int position) {
        sidebarAdapter.setSelectedPosition(position);
        if (mode.equals("CATEGORY_WITH_SUBCATEGORIES")) loadProductsForSubCategory((SubCategory) model.getOriginalData());
        else loadProductsForItem((CategoryItem) model.getOriginalData());
    }

    private void loadProductsForSubCategory(SubCategory subCategory) {
        loadingIndicator.setVisibility(View.VISIBLE);
        allLoadedProducts.clear();
        displayedProducts.clear();
        if (subCategory.getItems() == null) { loadingIndicator.setVisibility(View.GONE); emptyState.setVisibility(View.VISIBLE); return; }
        List<String> ids = new ArrayList<>();
        for (CategoryItem item : subCategory.getItems().values()) if (item.getProductList() != null) ids.addAll(item.getProductList().keySet());
        loadProductsByIds(ids);
    }

    private void loadProductsForItem(CategoryItem item) {
        loadingIndicator.setVisibility(View.VISIBLE);
        allLoadedProducts.clear();
        displayedProducts.clear();
        if (item.getProductList() == null) { loadingIndicator.setVisibility(View.GONE); emptyState.setVisibility(View.VISIBLE); return; }
        loadProductsByIds(new ArrayList<>(item.getProductList().keySet()));
    }

    private void loadProductsByIds(List<String> productIds) {
        if (productIds.isEmpty()) { loadingIndicator.setVisibility(View.GONE); emptyState.setVisibility(View.VISIBLE); return; }
        final int total = productIds.size();
        final int[] count = {0};
        for (String pid : productIds) {
            productsRef.child(pid).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    Product p = snapshot.getValue(Product.class);
                    if (p != null) { p.setId(snapshot.getKey()); allLoadedProducts.add(p); }
                    if (++count[0] == total) { loadingIndicator.setVisibility(View.GONE); applyFilters(); }
                }
                @Override public void onCancelled(@NonNull DatabaseError error) { if (++count[0] == total) loadingIndicator.setVisibility(View.GONE); }
            });
        }
    }

    private void setupSearch() {
        findViewById(R.id.btnSearchIcon).setOnClickListener(v -> {
            layoutToolbarNormal.setVisibility(View.GONE);
            layoutToolbarSearch.setVisibility(View.VISIBLE);
            etSearchQuery.requestFocus();
            showKeyboard(etSearchQuery);
        });

        findViewById(R.id.btnCloseSearch).setOnClickListener(v -> {
            etSearchQuery.setText("");
            hideKeyboard(etSearchQuery);
            layoutToolbarSearch.setVisibility(View.GONE);
            layoutToolbarNormal.setVisibility(View.VISIBLE);
            applyFilters();
        });

        findViewById(R.id.btnClearText).setOnClickListener(v -> etSearchQuery.setText(""));
        etSearchQuery.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { applyFilters(); }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void showKeyboard(View v) {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.showSoftInput(v, InputMethodManager.SHOW_IMPLICIT);
    }

    private void hideKeyboard(View v) {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
    }

    private void setupFilters() {
        chipSort = findViewById(R.id.chipSort);
        // FIXED: Removed chipPrice to avoid compile error since it was removed from XML
        chipDiscount = findViewById(R.id.chipDiscount);
        chipRating = findViewById(R.id.chipRating);
        chipSort.setOnClickListener(v -> showSortDialog());
        chipDiscount.setOnCheckedChangeListener((b, checked) -> applyFilters());
        chipRating.setOnCheckedChangeListener((b, checked) -> applyFilters());
    }

    private void showSortDialog() {
        String[] opts = {"Relevance", "Price: Low to High", "Price: High to Low", "Rating", "Discount"};
        new MaterialAlertDialogBuilder(this).setTitle("Sort By").setSingleChoiceItems(opts, -1, (dialog, which) -> {
            switch (which) {
                case 0: currentSortType = "DEFAULT"; break;
                case 1: currentSortType = "LOW_HIGH"; break;
                case 2: currentSortType = "HIGH_LOW"; break;
                case 3: currentSortType = "RATING"; break;
                case 4: currentSortType = "DISCOUNT"; break;
            }
            applyFilters();
            dialog.dismiss();
        }).show();
    }

    private void applyFilters() {
        String query = etSearchQuery.getText().toString().toLowerCase().trim();
        displayedProducts.clear();
        for (Product p : allLoadedProducts) {
            if (p.getName().toLowerCase().contains(query) && (!chipDiscount.isChecked() || p.getDiscount() > 0) && (!chipRating.isChecked() || p.getRating() >= 4.0)) {
                displayedProducts.add(p);
            }
        }
        switch (currentSortType) {
            case "LOW_HIGH": Collections.sort(displayedProducts, (p1, p2) -> Double.compare(p1.getDiscountedPrice(), p2.getDiscountedPrice())); break;
            case "HIGH_LOW": Collections.sort(displayedProducts, (p1, p2) -> Double.compare(p2.getDiscountedPrice(), p1.getDiscountedPrice())); break;
            case "RATING": Collections.sort(displayedProducts, (p1, p2) -> Double.compare(p2.getRating(), p1.getRating())); break;
            case "DISCOUNT": Collections.sort(displayedProducts, (p1, p2) -> Double.compare(p2.getDiscount(), p1.getDiscount())); break;
        }
        productAdapter.notifyDataSetChanged();
        emptyState.setVisibility(displayedProducts.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void setupFloatingCart() {
        if (cartRef == null) return;
        cartListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int count = 0; double total = 0;
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Product p = ds.getValue(Product.class);
                    if (p != null) { count += p.getQuantity(); total += (p.getDiscountedPrice() * p.getQuantity()); }
                }
                if (count > 0) {
                    layoutFloatingCart.setVisibility(View.VISIBLE);
                    String txt = count + (count == 1 ? " item | ₹" : " items | ₹") + (int)total;
                    tvCartCountText.setText(txt);
                } else layoutFloatingCart.setVisibility(View.GONE);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        };
        cartRef.addValueEventListener(cartListener);
    }

    @Override public void onProductClick(Product product) {
        Intent i = new Intent(this, ProductDetailsActivity.class);
        i.putExtra("productId", product.getId());
        startActivity(i);
    }

    @Override public void onAddToCartClick(Product product, ImageView sourceImage) {
        if (layoutFloatingCart.getVisibility() == View.VISIBLE) AddToCartAnimation.animate(this, sourceImage, layoutFloatingCart);
    }

    @Override public void onCartUpdated() {}
    @Override public void onWishlistUpdated() {}

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cartRef != null && cartListener != null) cartRef.removeEventListener(cartListener);
    }
}