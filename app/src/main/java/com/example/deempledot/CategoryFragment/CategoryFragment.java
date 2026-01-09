package com.example.deempledot.CategoryFragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.deempledot.ProductListActivity.ProductListActivity;
import com.example.deempledot.R;
import com.google.android.material.appbar.MaterialToolbar;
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
    private SearchView searchView;
    private RecyclerView recyclerView;
    private ProgressBar loadingIndicator;
    private TextView txtErrorMessage;

    private DatabaseReference categoriesRef;

    // Adapters
    private CategoryAdapter categoryAdapter;
    private SubCategoryAdapter subCategoryAdapter;
    private ItemsAdapter itemsAdapter;
    private SearchResultsAdapter searchAdapter;

    // Data Lists
    private final List<Category> categoryList = new ArrayList<>();
    private final List<SubCategory> subCategoryList = new ArrayList<>();
    private final List<Map.Entry<String, CategoryItem>> productList = new ArrayList<>();

    // Search Data
    private final List<SearchResult> allSearchableItems = new ArrayList<>();
    private final List<SearchResult> currentSearchResults = new ArrayList<>();

    // State Management
    private enum ViewState { CATEGORIES, SUBCATEGORIES, PRODUCTS, SEARCH }
    private ViewState currentViewState = ViewState.CATEGORIES;
    private String lastCategoryId = "";

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Handle Back Button
        requireActivity().getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                handleBackNavigation();
            }
        });
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_category, container, false);

        initializeViews(view);
        setupRecyclerViews();
        setupSearch();

        // Load Data
        categoriesRef = FirebaseDatabase.getInstance().getReference("Categories");
        fetchCategories();

        return view;
    }

    private void initializeViews(View view) {
        toolbar = view.findViewById(R.id.toolbarCategory);
        searchView = view.findViewById(R.id.searchView);
        recyclerView = view.findViewById(R.id.rvMainCategories);
        loadingIndicator = view.findViewById(R.id.loadingIndicator);
        txtErrorMessage = view.findViewById(R.id.txtErrorMessage);
    }

    private void setupRecyclerViews() {
        // Initialize all adapters
        categoryAdapter = new CategoryAdapter(getContext(), categoryList, this::showSubCategories);
        subCategoryAdapter = new SubCategoryAdapter(getContext(), subCategoryList, this::showProducts);
        itemsAdapter = new ItemsAdapter(getContext(), productList, this::showProductListActivity);
        searchAdapter = new SearchResultsAdapter(currentSearchResults, this::handleSearchResultClick);

        // Default View
        showCategories();
    }

    private void setupSearch() {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                performSearch(query);
                searchView.clearFocus();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                performSearch(newText);
                return true;
            }
        });

        searchView.setOnCloseListener(() -> {
            showCategories();
            return false;
        });
    }

    // --- DATA FETCHING ---
    private void fetchCategories() {
        loadingIndicator.setVisibility(View.VISIBLE);
        categoriesRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                categoryList.clear();
                allSearchableItems.clear(); // Clear search cache

                for (DataSnapshot ds : snapshot.getChildren()) {
                    Category cat = ds.getValue(Category.class);
                    if (cat != null) {
                        if (cat.getId() == null) cat.setId(ds.getKey());
                        categoryList.add(cat);

                        // Add to Global Search Index
                        allSearchableItems.add(new SearchResult(cat.getId(), cat.getName(), cat.getIcon(), SearchResult.TYPE_CATEGORY, cat));

                        // Index Subcategories
                        if (cat.getSubcategories() != null) {
                            for (Map.Entry<String, SubCategory> subEntry : cat.getSubcategories().entrySet()) {
                                SubCategory sub = subEntry.getValue();
                                if (sub.getId() == null) sub.setId(subEntry.getKey());
                                allSearchableItems.add(new SearchResult(sub.getId(), sub.getName(), sub.getIcon(), SearchResult.TYPE_SUBCATEGORY, sub));

                                // Index Items (Products)
                                if (sub.getItems() != null) {
                                    for (Map.Entry<String, CategoryItem> itemEntry : sub.getItems().entrySet()) {
                                        CategoryItem item = itemEntry.getValue();
                                        allSearchableItems.add(new SearchResult(itemEntry.getKey(), item.getName(), item.getIcon(), SearchResult.TYPE_ITEM, item));
                                    }
                                }
                            }
                        }
                    }
                }
                loadingIndicator.setVisibility(View.GONE);

                // Update UI if we are on the main screen
                if (currentViewState == ViewState.CATEGORIES) {
                    categoryAdapter.updateCategories(categoryList);
                    categoryAdapter.notifyDataSetChanged();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                loadingIndicator.setVisibility(View.GONE);
                Toast.makeText(getContext(), "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    // --- NAVIGATION & VIEWS ---

    private void showCategories() {
        currentViewState = ViewState.CATEGORIES;
        toolbar.setTitle("Categories");
        toolbar.setNavigationIcon(null); // No back arrow on root

        recyclerView.setLayoutManager(new GridLayoutManager(getContext(), 2));
        recyclerView.setAdapter(categoryAdapter);
        txtErrorMessage.setVisibility(View.GONE);
    }

    private void showSubCategories(Category category) {
        currentViewState = ViewState.SUBCATEGORIES;
        lastCategoryId = category.getId();
        toolbar.setTitle(category.getName());
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        toolbar.setNavigationOnClickListener(v -> handleBackNavigation());

        subCategoryList.clear();
        if (category.getSubcategories() != null) {
            for (Map.Entry<String, SubCategory> entry : category.getSubcategories().entrySet()) {
                SubCategory sub = entry.getValue();
                sub.setId(entry.getKey());
                subCategoryList.add(sub);
            }
        }

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(subCategoryAdapter);
    }

    private void showProducts(SubCategory subCategory) {
        currentViewState = ViewState.PRODUCTS;
        toolbar.setTitle(subCategory.getName());
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back);

        productList.clear();
        if (subCategory.getItems() != null) {
            productList.addAll(subCategory.getItems().entrySet());
        }

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(itemsAdapter);
    }

    private void showProductListActivity(CategoryItem item) {
        Intent intent = new Intent(getContext(), ProductListActivity.class);
        intent.putExtra("title", item.getName());

        if (item.getProductList() != null && !item.getProductList().isEmpty()) {
            ArrayList<String> ids = new ArrayList<>(item.getProductList().keySet());
            intent.putStringArrayListExtra("productIds", ids);
        } else {
            intent.putStringArrayListExtra("productIds", new ArrayList<>());
        }
        startActivity(intent);
    }

    // --- SEARCH LOGIC ---

    private void performSearch(String query) {
        if (query == null || query.isEmpty()) {
            if (currentViewState == ViewState.SEARCH) showCategories();
            return;
        }

        currentViewState = ViewState.SEARCH;
        currentSearchResults.clear();
        String lowerQuery = query.toLowerCase();

        for (SearchResult item : allSearchableItems) {
            if (item.getName() != null && item.getName().toLowerCase().contains(lowerQuery)) {
                currentSearchResults.add(item);
            }
        }

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(searchAdapter);
        searchAdapter.notifyDataSetChanged();

        if (currentSearchResults.isEmpty()) {
            txtErrorMessage.setVisibility(View.VISIBLE);
            txtErrorMessage.setText("No results for '" + query + "'");
        } else {
            txtErrorMessage.setVisibility(View.GONE);
        }
    }

    private void handleSearchResultClick(SearchResult result) {
        if (result.getType() == SearchResult.TYPE_CATEGORY) {
            showSubCategories((Category) result.getSourceObject());
        } else if (result.getType() == SearchResult.TYPE_SUBCATEGORY) {
            showProducts((SubCategory) result.getSourceObject());
        } else if (result.getType() == SearchResult.TYPE_ITEM) {
            showProductListActivity((CategoryItem) result.getSourceObject());
        }
        // Clear search focus to hide keyboard
        searchView.clearFocus();
    }

    private void handleBackNavigation() {
        if (!searchView.isIconified()) {
            searchView.setQuery("", false);
            searchView.setIconified(true);
            showCategories();
            return;
        }

        if (currentViewState == ViewState.SEARCH || currentViewState == ViewState.SUBCATEGORIES) {
            showCategories();
        } else if (currentViewState == ViewState.PRODUCTS) {
            // Find parent category to go back to SubCategories
            for (Category cat : categoryList) {
                if (cat.getId().equals(lastCategoryId)) {
                    showSubCategories(cat);
                    return;
                }
            }
            showCategories(); // Fallback
        } else {
            // Default Android Back behavior (Exit app or go to Home)
            setEnabled(false);
            requireActivity().getOnBackPressedDispatcher().onBackPressed();
            setEnabled(true);
        }
    }

    // Helper to toggle callback for final back press
    private void setEnabled(boolean enabled) {
        // Implementation depends on how you want to exit the fragment
    }
}