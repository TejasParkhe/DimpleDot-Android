package com.example.deempledot.CategoryFragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.deempledot.ProductListActivity.ProductListActivity;
import com.example.deempledot.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CategoryFragment extends Fragment {

    private MaterialToolbar toolbar;
    private MaterialCardView searchCard;
    private RecyclerView rvMainCategories;
    private View loadingIndicator;
    private View emptyStateLayout;
    private View errorStateLayout;
    private TextView txtErrorMessage;
    private View contentScrollView;
    private DatabaseReference categoriesRef;
    private CategoryAdapter categoryAdapter;
    private SubCategoryAdapter subCategoryAdapter;
    private ProductAdapter productAdapter;
    private List<Category> categoryList = new ArrayList<>();
    private List<SubCategory> subCategoryList = new ArrayList<>();
    private List<Map.Entry<String, CategoryItem>> productList = new ArrayList<>();

    private enum ViewState {
        CATEGORIES, SUBCATEGORIES, PRODUCTS
    }

    private ViewState currentViewState = ViewState.CATEGORIES;
    private String currentCategoryName = "";
    private String currentSubCategoryName = "";
    private String currentCategoryId = ""; // Add this to store category ID
    private String currentSubCategoryId = ""; // Add this to store subcategory ID

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_category, container, false);
        initializeViews(view);
        setupToolbar();
        setupSearch();
        setupRecyclerView();
        setupRetryButtons();
        initializeFirebase();
        showLoading(true);
        fetchCategories();
        return view;
    }

    private void initializeViews(View view) {
        toolbar = view.findViewById(R.id.toolbarCategory);
        searchCard = view.findViewById(R.id.searchCard);
        rvMainCategories = view.findViewById(R.id.rvMainCategories);
        loadingIndicator = view.findViewById(R.id.loadingIndicator);
        emptyStateLayout = view.findViewById(R.id.emptyStateLayout);
        errorStateLayout = view.findViewById(R.id.errorStateLayout);
        txtErrorMessage = view.findViewById(R.id.txtErrorMessage);
        contentScrollView = view.findViewById(R.id.contentScrollView);
    }

    private void setupToolbar() {
        toolbar.setNavigationOnClickListener(v -> {
            handleBackNavigation();
        });

        // Hide back button initially
        toolbar.setNavigationIcon(null);
    }

    private void handleBackNavigation() {
        if (currentViewState == ViewState.SUBCATEGORIES) {
            showCategories();
        } else if (currentViewState == ViewState.PRODUCTS) {
            // Go back to subcategories
            for (Category category : categoryList) {
                if (category.getName().equals(currentCategoryName)) {
                    showSubCategories(category);
                    break;
                }
            }
        }
        // If we're in CATEGORIES state, do nothing - let the system handle back press
    }

    private void setupSearch() {
        searchCard.setOnClickListener(v -> {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Search Categories")
                    .setMessage("Search functionality coming soon!")
                    .setPositiveButton("OK", null)
                    .show();
        });
    }

    private void setupRecyclerView() {
        GridLayoutManager gridLayoutManager = new GridLayoutManager(getContext(), 2);
        rvMainCategories.setLayoutManager(gridLayoutManager);

        categoryAdapter = new CategoryAdapter(getContext(), categoryList, category -> {
            showSubCategories(category);
        });

        rvMainCategories.setAdapter(categoryAdapter);
    }

    private void setupRetryButtons() {
        View btnRetryEmpty = emptyStateLayout.findViewById(R.id.btnRetryEmpty);
        View btnRetryError = errorStateLayout.findViewById(R.id.btnRetryError);

        if (btnRetryEmpty != null) {
            btnRetryEmpty.setOnClickListener(v -> retryFetchingCategories());
        }

        if (btnRetryError != null) {
            btnRetryError.setOnClickListener(v -> retryFetchingCategories());
        }
    }

    private void retryFetchingCategories() {
        showLoading(true);
        fetchCategories();
    }

    private void initializeFirebase() {
        FirebaseDatabase database = FirebaseDatabase.getInstance();
        categoriesRef = database.getReference("Categories");
        categoriesRef.keepSynced(true);
    }

    private void fetchCategories() {
        categoriesRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                categoryList.clear();

                if (!dataSnapshot.exists()) {
                    showEmptyState("No categories available");
                    return;
                }

                for (DataSnapshot categorySnapshot : dataSnapshot.getChildren()) {
                    Category category = categorySnapshot.getValue(Category.class);
                    if (category != null) {
                        if (category.getId() == null || category.getId().isEmpty()) {
                            category.setId(categorySnapshot.getKey());
                        }
                        categoryList.add(category);
                    }
                }

                if (categoryList.isEmpty()) {
                    showEmptyState("No categories found");
                } else {
                    showContent();
                    categoryAdapter.updateCategories(categoryList);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                showErrorState("Failed to load categories: " + databaseError.getMessage());
            }
        });
    }

    private void showSubCategories(Category category) {
        currentViewState = ViewState.SUBCATEGORIES;
        currentCategoryName = category.getName();
        currentCategoryId = category.getId(); // Store category ID
        currentSubCategoryName = ""; // Reset subcategory name
        currentSubCategoryId = ""; // Reset subcategory ID

        // Update toolbar
        toolbar.setTitle(category.getName());
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        toolbar.setNavigationContentDescription("Back to Categories");

        // Change layout to list view
        rvMainCategories.setLayoutManager(new LinearLayoutManager(getContext()));

        // Convert subcategories map to list
        subCategoryList.clear();
        if (category.getSubcategories() != null) {
            for (Map.Entry<String, SubCategory> entry : category.getSubcategories().entrySet()) {
                SubCategory subCategory = entry.getValue();
                if (subCategory.getId() == null || subCategory.getId().isEmpty()) {
                    subCategory.setId(entry.getKey());
                }
                subCategoryList.add(subCategory);
            }
        }

        if (subCategoryList.isEmpty()) {
            showEmptyState("No subcategories available");
        } else {
            showContent();
            subCategoryAdapter = new SubCategoryAdapter(getContext(), subCategoryList,
                    subCategory -> {
                        showProducts(subCategory);
                    });

            rvMainCategories.setAdapter(subCategoryAdapter);
        }
    }

    private void showProducts(SubCategory subCategory) {
        currentViewState = ViewState.PRODUCTS;
        currentSubCategoryName = subCategory.getName();
        currentSubCategoryId = subCategory.getId(); // Store subcategory ID

        // Update toolbar
        toolbar.setTitle(subCategory.getName());
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        toolbar.setNavigationContentDescription("Back to " + currentCategoryName);

        // Change layout to list view
        rvMainCategories.setLayoutManager(new LinearLayoutManager(getContext()));

        // Convert products map to list
        productList.clear();
        if (subCategory.getItems() != null) {
            productList.addAll(subCategory.getItems().entrySet());
        }

        if (productList.isEmpty()) {
            showEmptyState("No products available");
        } else {
            showContent();
            productAdapter = new ProductAdapter(getContext(), productList,
                    product -> {
                        showProductList(product); // Changed to showProductList
                    });

            rvMainCategories.setAdapter(productAdapter);
        }
    }

    private void showProductList(CategoryItem product) {
        // Navigate to ProductListActivity
        Intent intent = new Intent(getActivity(), ProductListActivity.class);

        // Pass the product information to filter products in ProductListActivity
        // You can pass category and subcategory information to filter products
        intent.putExtra("categoryName", currentCategoryName);
        intent.putExtra("subCategoryName", currentSubCategoryName);
        intent.putExtra("productName", product.getName());
        intent.putExtra("categoryId", currentCategoryId);
        intent.putExtra("subCategoryId", currentSubCategoryId);

        startActivity(intent);
    }

    private void showCategories() {
        currentViewState = ViewState.CATEGORIES;
        currentCategoryName = "";
        currentCategoryId = "";
        currentSubCategoryName = "";
        currentSubCategoryId = "";

        toolbar.setTitle("Categories");
        toolbar.setNavigationIcon(null);
        toolbar.setNavigationContentDescription(null);

        GridLayoutManager layoutManager = new GridLayoutManager(getContext(), 2);
        rvMainCategories.setLayoutManager(layoutManager);
        rvMainCategories.setAdapter(categoryAdapter);
        showContent();
    }

    // State management methods
    private void showLoading(boolean show) {
        loadingIndicator.setVisibility(show ? View.VISIBLE : View.GONE);
        contentScrollView.setVisibility(show ? View.GONE : View.VISIBLE);
        emptyStateLayout.setVisibility(View.GONE);
        errorStateLayout.setVisibility(View.GONE);
    }

    private void showContent() {
        loadingIndicator.setVisibility(View.GONE);
        contentScrollView.setVisibility(View.VISIBLE);
        emptyStateLayout.setVisibility(View.GONE);
        errorStateLayout.setVisibility(View.GONE);
    }

    private void showEmptyState(String message) {
        loadingIndicator.setVisibility(View.GONE);
        contentScrollView.setVisibility(View.GONE);
        emptyStateLayout.setVisibility(View.VISIBLE);
        errorStateLayout.setVisibility(View.GONE);

        TextView emptyMessage = emptyStateLayout.findViewById(R.id.txtErrorMessage);
        if (emptyMessage != null) {
            emptyMessage.setText(message);
        }
    }

    private void showErrorState(String error) {
        loadingIndicator.setVisibility(View.GONE);
        contentScrollView.setVisibility(View.GONE);
        emptyStateLayout.setVisibility(View.GONE);
        errorStateLayout.setVisibility(View.VISIBLE);

        if (txtErrorMessage != null) {
            txtErrorMessage.setText(error);
        }
    }

    // Handle device back button press
    @Override
    public void onResume() {
        super.onResume();
        // Enable back press handling
        requireView().setFocusableInTouchMode(true);
        requireView().requestFocus();
        requireView().setOnKeyListener((v, keyCode, event) -> {
            if (keyCode == android.view.KeyEvent.KEYCODE_BACK && event.getAction() == android.view.KeyEvent.ACTION_UP) {
                if (currentViewState == ViewState.SUBCATEGORIES) {
                    showCategories();
                    return true;
                } else if (currentViewState == ViewState.PRODUCTS) {
                    // Go back to subcategories
                    for (Category category : categoryList) {
                        if (category.getName().equals(currentCategoryName)) {
                            showSubCategories(category);
                            break;
                        }
                    }
                    return true;
                }
                // If in categories view, let system handle back press (will go to previous fragment or exit)
            }
            return false;
        });
    }
}