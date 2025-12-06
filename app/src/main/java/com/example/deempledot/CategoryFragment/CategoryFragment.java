package com.example.deempledot.CategoryFragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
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
    private List<Category> categoryList = new ArrayList<>();

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_category, container, false);

        // Initialize all views
        initializeViews(view);

        // Setup toolbar
        setupToolbar();

        // Setup search
        setupSearch();

        // Setup RecyclerView
        setupRecyclerView();

        // Setup click listeners for retry buttons
        setupRetryButtons();

        // Initialize Firebase
        initializeFirebase();

        // Show loading initially
        showLoading(true);

        // Fetch categories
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

        // Initialize retry buttons
        View btnRetryEmpty = view.findViewById(R.id.btnRetryEmpty);
        View btnRetryError = view.findViewById(R.id.btnRetryError);

        if (btnRetryEmpty != null) {
            btnRetryEmpty.setOnClickListener(v -> retryFetchingCategories());
        }

        if (btnRetryError != null) {
            btnRetryError.setOnClickListener(v -> retryFetchingCategories());
        }
    }

    private void setupToolbar() {
        toolbar.setNavigationOnClickListener(v -> {
            if (subCategoryAdapter != null && subCategoryAdapter.getItemCount() > 0) {
                showCategories();
            }
        });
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
        GridLayoutManager layoutManager = new GridLayoutManager(getContext(), 2);
        rvMainCategories.setLayoutManager(layoutManager);

        categoryAdapter = new CategoryAdapter(getContext(), categoryList, new CategoryAdapter.OnCategoryClickListener() {
            @Override
            public void onCategoryClick(Category category) {
                showSubCategories(category);
            }
        });

        rvMainCategories.setAdapter(categoryAdapter);
    }

    private void setupRetryButtons() {
        // Handled in initializeViews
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
        // Show loading state
        showLoading(true);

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
                        // Set ID from Firebase key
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
        // Update toolbar
        toolbar.setTitle(category.getName());

        // Change layout to LinearLayoutManager for list view
        rvMainCategories.setLayoutManager(new LinearLayoutManager(getContext()));

        // Convert subcategories map to list
        List<SubCategory> subCategories = new ArrayList<>();
        if (category.getSubcategories() != null) {
            for (Map.Entry<String, SubCategory> entry : category.getSubcategories().entrySet()) {
                SubCategory subCategory = entry.getValue();
                if (subCategory.getId() == null || subCategory.getId().isEmpty()) {
                    subCategory.setId(entry.getKey());
                }
                subCategories.add(subCategory);
            }
        }

        if (subCategories.isEmpty()) {
            showEmptyState("No subcategories available");
        } else {
            showContent();
            subCategoryAdapter = new SubCategoryAdapter(getContext(), subCategories,
                    new SubCategoryAdapter.OnSubCategoryClickListener() {
                        @Override
                        public void onSubCategoryClick(SubCategory subCategory) {
                            showProducts(subCategory);
                        }
                    });

            rvMainCategories.setAdapter(subCategoryAdapter);
        }
    }

    private void showProducts(SubCategory subCategory) {
        List<String> productNames = new ArrayList<>();
        if (subCategory.getItems() != null) {
            for (Map.Entry<String, CategoryItem> entry : subCategory.getItems().entrySet()) {
                productNames.add(entry.getValue().getName());
            }
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(subCategory.getName() + " Products")
                .setItems(productNames.toArray(new String[0]), null)
                .setPositiveButton("Close", null)
                .show();
    }

    private void showCategories() {
        toolbar.setTitle("Categories");
        setupRecyclerView();
        showContent();
        categoryAdapter.updateCategories(categoryList);
    }

    // State management methods
    private void showLoading(boolean show) {
        if (loadingIndicator != null) {
            loadingIndicator.setVisibility(show ? View.VISIBLE : View.GONE);
        }
        if (contentScrollView != null) {
            contentScrollView.setVisibility(show ? View.GONE : View.VISIBLE);
        }
        if (emptyStateLayout != null) {
            emptyStateLayout.setVisibility(View.GONE);
        }
        if (errorStateLayout != null) {
            errorStateLayout.setVisibility(View.GONE);
        }
    }

    private void showContent() {
        showLoading(false);
        if (contentScrollView != null) {
            contentScrollView.setVisibility(View.VISIBLE);
        }
        if (emptyStateLayout != null) {
            emptyStateLayout.setVisibility(View.GONE);
        }
        if (errorStateLayout != null) {
            errorStateLayout.setVisibility(View.GONE);
        }
    }

    private void showEmptyState(String message) {
        showLoading(false);
        if (contentScrollView != null) {
            contentScrollView.setVisibility(View.GONE);
        }
        if (emptyStateLayout != null) {
            emptyStateLayout.setVisibility(View.VISIBLE);
            // You can update the message text here if you have a TextView
            TextView emptyMessage = emptyStateLayout.findViewById(R.id.txtEmptyMessage);
            if (emptyMessage != null) {
                emptyMessage.setText(message);
            }
        }
        if (errorStateLayout != null) {
            errorStateLayout.setVisibility(View.GONE);
        }
    }

    private void showErrorState(String error) {
        showLoading(false);
        if (contentScrollView != null) {
            contentScrollView.setVisibility(View.GONE);
        }
        if (emptyStateLayout != null) {
            emptyStateLayout.setVisibility(View.GONE);
        }
        if (errorStateLayout != null && txtErrorMessage != null) {
            errorStateLayout.setVisibility(View.VISIBLE);
            txtErrorMessage.setText(error);
        }

        // Log error for debugging
        android.util.Log.e("CategoryFragment", "Error: " + error);
    }
}