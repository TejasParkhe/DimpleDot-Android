package com.example.deempledot.CategoryFragment;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.view.animation.LayoutAnimationController;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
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

    private final List<Category> categoryList = new ArrayList<>();
    private final List<SubCategory> subCategoryList = new ArrayList<>();
    private final List<Map.Entry<String, CategoryItem>> productList = new ArrayList<>();

    private enum ViewState {
        CATEGORIES, SUBCATEGORIES, PRODUCTS
    }

    private ViewState currentViewState = ViewState.CATEGORIES;
    private String currentCategoryName = "";
    private String currentSubCategoryName = "";
    private String currentCategoryId = "";
    private String currentSubCategoryId = "";

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Modern back press handling
        requireActivity().getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (currentViewState == ViewState.SUBCATEGORIES) {
                    showCategories();
                } else if (currentViewState == ViewState.PRODUCTS) {
                    // Navigate back to the parent category's subcategories
                    Category parentCategory = null;
                    for (Category cat : categoryList) {
                        if (cat.getId().equals(currentCategoryId)) {
                            parentCategory = cat;
                            break;
                        }
                    }
                    if (parentCategory != null) {
                        showSubCategories(parentCategory);
                    } else {
                        showCategories(); // Fallback
                    }
                } else {
                    setEnabled(false); // Disable this callback to let the default back behavior happen
                    requireActivity().getOnBackPressedDispatcher().onBackPressed();
                    setEnabled(true); // Re-enable for next time
                }
            }
        });
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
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
        // Navigation icon click listener
        toolbar.setNavigationOnClickListener(v -> {
            if (currentViewState == ViewState.SUBCATEGORIES) {
                showCategories();
            } else if (currentViewState == ViewState.PRODUCTS) {
                // Simulate back press to reuse logic
                requireActivity().getOnBackPressedDispatcher().onBackPressed();
            }
        });

        // Initial state
        toolbar.setNavigationIcon(null);
    }

    private void setupSearch() {
        searchCard.setOnClickListener(v -> {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Search")
                    .setMessage("Search functionality coming soon!")
                    .setPositiveButton("OK", null)
                    .show();
        });
    }

    private void setupRecyclerView() {
        // Default to Grid for Categories
        rvMainCategories.setLayoutManager(new GridLayoutManager(getContext(), 2));

        // Initialize adapters
        categoryAdapter = new CategoryAdapter(getContext(), categoryList, this::showSubCategories);
        subCategoryAdapter = new SubCategoryAdapter(getContext(), subCategoryList, this::showProducts);
        productAdapter = new ProductAdapter(getContext(), productList, this::showProductList);

        rvMainCategories.setAdapter(categoryAdapter);
    }

    private void setupRetryButtons() {
        View btnRetryEmpty = emptyStateLayout.findViewById(R.id.btnRetryEmpty);
        View btnRetryError = errorStateLayout.findViewById(R.id.btnRetryError);

        if (btnRetryEmpty != null) btnRetryEmpty.setOnClickListener(v -> retryFetchingCategories());
        if (btnRetryError != null) btnRetryError.setOnClickListener(v -> retryFetchingCategories());
    }

    private void retryFetchingCategories() {
        showLoading(true);
        fetchCategories();
    }

    private void initializeFirebase() {
        categoriesRef = FirebaseDatabase.getInstance().getReference("Categories");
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
                        if (category.getId() == null) category.setId(categorySnapshot.getKey());
                        categoryList.add(category);
                    }
                }

                if (categoryList.isEmpty()) {
                    showEmptyState("No categories found");
                } else {
                    showContent();
                    // If we are currently viewing categories, refresh the list
                    if (currentViewState == ViewState.CATEGORIES) {
                        categoryAdapter.updateCategories(categoryList);
                        runLayoutAnimation();
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                showErrorState("Failed to load: " + databaseError.getMessage());
            }
        });
    }

    private void showSubCategories(Category category) {
        currentViewState = ViewState.SUBCATEGORIES;
        currentCategoryName = category.getName();
        currentCategoryId = category.getId();
        currentSubCategoryName = "";
        currentSubCategoryId = "";

        toolbar.setTitle(category.getName());
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back);

        subCategoryList.clear();
        if (category.getSubcategories() != null) {
            for (Map.Entry<String, SubCategory> entry : category.getSubcategories().entrySet()) {
                SubCategory sub = entry.getValue();
                if (sub.getId() == null) sub.setId(entry.getKey());
                subCategoryList.add(sub);
            }
        }

        if (subCategoryList.isEmpty()) {
            showEmptyState("No subcategories available");
        } else {
            showContent();
            rvMainCategories.setLayoutManager(new LinearLayoutManager(getContext()));
            rvMainCategories.setAdapter(subCategoryAdapter);
            subCategoryAdapter.notifyDataSetChanged();
            runLayoutAnimation();
        }
    }

    private void showProducts(SubCategory subCategory) {
        currentViewState = ViewState.PRODUCTS;
        currentSubCategoryName = subCategory.getName();
        currentSubCategoryId = subCategory.getId();

        toolbar.setTitle(subCategory.getName());
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back);

        productList.clear();
        if (subCategory.getItems() != null) {
            productList.addAll(subCategory.getItems().entrySet());
        }

        if (productList.isEmpty()) {
            showEmptyState("No items available");
        } else {
            showContent();
            rvMainCategories.setLayoutManager(new LinearLayoutManager(getContext()));
            rvMainCategories.setAdapter(productAdapter);
            productAdapter.notifyDataSetChanged();
            runLayoutAnimation();
        }
    }

    private void showProductList(CategoryItem product) {
        Intent intent = new Intent(getActivity(), ProductListActivity.class);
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

        toolbar.setTitle("Categories");
        toolbar.setNavigationIcon(null);

        rvMainCategories.setLayoutManager(new GridLayoutManager(getContext(), 2));
        rvMainCategories.setAdapter(categoryAdapter);
        showContent();
        runLayoutAnimation();
    }

    private void runLayoutAnimation() {
        final Context context = rvMainCategories.getContext();
        final LayoutAnimationController controller =
                AnimationUtils.loadLayoutAnimation(context, R.anim.layout_animation_fall_down);
        rvMainCategories.setLayoutAnimation(controller);
        rvMainCategories.getAdapter().notifyDataSetChanged();
        rvMainCategories.scheduleLayoutAnimation();
    }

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
        TextView msgView = emptyStateLayout.findViewById(R.id.txtErrorMessage);
        if (msgView != null) msgView.setText(message);
    }

    private void showErrorState(String message) {
        loadingIndicator.setVisibility(View.GONE);
        contentScrollView.setVisibility(View.GONE);
        emptyStateLayout.setVisibility(View.GONE);
        errorStateLayout.setVisibility(View.VISIBLE);
        if (txtErrorMessage != null) txtErrorMessage.setText(message);
    }
}