package com.example.deempledot.CategoryFragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.deempledot.ProductListActivity.ProductListActivity;
import com.example.deempledot.R;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CategoryFragment extends Fragment {

    // UI
    private RecyclerView rvSidebar, rvContent;
    private SearchView searchView;
    private ProgressBar loadingIndicator;
    private TextView txtErrorMessage, tvMainTitle, tvSidebarBackTitle;
    private LinearLayout sidebarHeaderLayout;

    // Adapters
    private SidebarAdapter sidebarAdapter;
    private SubCategoryAdapter subCategoryAdapter; // For Level 1 Content (Grid)
    private ItemsAdapter itemsAdapter;             // For Level 2 Content (Grid)
    private SearchResultsAdapter searchAdapter;

    // Data
    private final List<Category> allCategories = new ArrayList<>();

    // Sidebar Display Lists
    private final List<SidebarModel> sidebarItems = new ArrayList<>();

    // Content Display Lists
    private final List<SubCategory> currentSubCategories = new ArrayList<>();
    private final List<Map.Entry<String, CategoryItem>> currentItems = new ArrayList<>();
    private final List<SearchResult> searchResults = new ArrayList<>();
    private final List<SearchResult> allSearchableIndex = new ArrayList<>();

    // State
    private static final int LEVEL_CATEGORIES = 1;
    private static final int LEVEL_SUBCATEGORIES = 2;
    private int currentLevel = LEVEL_CATEGORIES;
    private Category selectedCategory; // Parent of current subcategories view

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_category, container, false);
        initViews(view);
        setupBackPress();
        fetchData();
        return view;
    }

    private void initViews(View view) {
        rvSidebar = view.findViewById(R.id.rvSidebar);
        rvContent = view.findViewById(R.id.rvContent);
        searchView = view.findViewById(R.id.searchView);
        loadingIndicator = view.findViewById(R.id.loadingIndicator);
        txtErrorMessage = view.findViewById(R.id.txtErrorMessage);
        tvMainTitle = view.findViewById(R.id.tvMainTitle);

        // Sidebar Header (Back button logic)
        sidebarHeaderLayout = view.findViewById(R.id.sidebarHeaderLayout);
        tvSidebarBackTitle = view.findViewById(R.id.tvSidebarBackTitle);

        sidebarHeaderLayout.setOnClickListener(v -> navigateBackToCategories());

        // Initialize Sidebar Adapter
        sidebarAdapter = new SidebarAdapter(getContext(), sidebarItems, this::onSidebarItemClick);
        rvSidebar.setLayoutManager(new LinearLayoutManager(getContext()));
        rvSidebar.setAdapter(sidebarAdapter);

        // Initialize Content Adapter (Starts with SubCategoryAdapter)
        subCategoryAdapter = new SubCategoryAdapter(getContext(), currentSubCategories, this::onSubCategoryContentClick);
        itemsAdapter = new ItemsAdapter(getContext(), currentItems, this::onItemContentClick);

        // Setup Search (FIXED: Added 'public' modifier)
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                performSearch(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                performSearch(newText);
                return true;
            }
        });

        searchView.setOnCloseListener(() -> { stopSearch(); return false; });
    }

    private void setupBackPress() {
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!searchView.isIconified() && searchView.getQuery().length() > 0) {
                    stopSearch();
                } else if (currentLevel == LEVEL_SUBCATEGORIES) {
                    navigateBackToCategories();
                } else {
                    setEnabled(false);
                    requireActivity().getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    // --- DATA FETCHING ---
    private void fetchData() {
        loadingIndicator.setVisibility(View.VISIBLE);
        FirebaseDatabase.getInstance().getReference("Categories")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        allCategories.clear();
                        allSearchableIndex.clear();
                        for (DataSnapshot ds : snapshot.getChildren()) {
                            Category cat = ds.getValue(Category.class);
                            if (cat != null) {
                                cat.setId(ds.getKey());
                                allCategories.add(cat);
                                buildSearchIndex(cat);
                            }
                        }
                        loadingIndicator.setVisibility(View.GONE);

                        // Initial State: Show Categories in Sidebar
                        if (currentLevel == LEVEL_CATEGORIES) {
                            showCategoriesInSidebar();
                        }
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        loadingIndicator.setVisibility(View.GONE);
                        Toast.makeText(getContext(), "Error loading data", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // --- LEVEL 1: SHOW CATEGORIES IN SIDEBAR ---
    private void showCategoriesInSidebar() {
        currentLevel = LEVEL_CATEGORIES;
        sidebarHeaderLayout.setVisibility(View.GONE); // Hide back button
        tvMainTitle.setText("All Categories");

        sidebarItems.clear();
        for (Category cat : allCategories) {
            sidebarItems.add(new SidebarModel(cat.getId(), cat.getName(), cat.getIcon(), cat));
        }
        sidebarAdapter.updateList(sidebarItems); // This resets selection to 0
        sidebarAdapter.notifyDataSetChanged();

        // Automatically select first category
        if (!allCategories.isEmpty()) {
            updateContentForCategory(allCategories.get(0));
        }
    }

    private void updateContentForCategory(Category category) {
        selectedCategory = category;
        currentSubCategories.clear();

        if (category.getSubcategories() != null) {
            for (Map.Entry<String, SubCategory> entry : category.getSubcategories().entrySet()) {
                SubCategory sub = entry.getValue();
                sub.setId(entry.getKey());
                currentSubCategories.add(sub);
            }
        }

        // Show SubCategories in Grid
        rvContent.setLayoutManager(new GridLayoutManager(getContext(), 3));
        rvContent.setAdapter(subCategoryAdapter);
        subCategoryAdapter.notifyDataSetChanged();

        toggleEmptyState(currentSubCategories.isEmpty());
    }

    // --- LEVEL 2: SHOW SUBCATEGORIES IN SIDEBAR ---
    private void showSubCategoriesInSidebar(Category parent, SubCategory selectedSub) {
        currentLevel = LEVEL_SUBCATEGORIES;
        selectedCategory = parent;

        // Update Header to allow going back
        sidebarHeaderLayout.setVisibility(View.VISIBLE);
        tvSidebarBackTitle.setText(parent.getName()); // "Back to Fashion" logic
        tvMainTitle.setText(parent.getName());

        // Fill Sidebar with Sibling Subcategories
        sidebarItems.clear();
        int targetIndex = 0;
        int i = 0;
        if (parent.getSubcategories() != null) {
            for (Map.Entry<String, SubCategory> entry : parent.getSubcategories().entrySet()) {
                SubCategory sub = entry.getValue();
                sub.setId(entry.getKey());
                sidebarItems.add(new SidebarModel(sub.getId(), sub.getName(), sub.getIcon(), sub));
                if (sub.getId().equals(selectedSub.getId())) {
                    targetIndex = i;
                }
                i++;
            }
        }

        sidebarAdapter.updateList(sidebarItems); // Resets to 0
        sidebarAdapter.setSelectedPosition(targetIndex); // Select the clicked one
        sidebarAdapter.notifyDataSetChanged();

        // Load Items for the selected subcategory
        updateContentForItems(selectedSub);
    }

    private void updateContentForItems(SubCategory subCategory) {
        currentItems.clear();
        if (subCategory.getItems() != null) {
            currentItems.addAll(subCategory.getItems().entrySet());
        }

        // Show Items in Grid
        rvContent.setLayoutManager(new GridLayoutManager(getContext(), 3));
        rvContent.setAdapter(itemsAdapter);
        itemsAdapter.notifyDataSetChanged();

        toggleEmptyState(currentItems.isEmpty());
    }

    // --- CLICK HANDLERS ---

    // 1. Sidebar Click
    private void onSidebarItemClick(SidebarModel model, int position) {
        if (currentLevel == LEVEL_CATEGORIES) {
            // User clicked a Category -> Just update right side
            Category cat = (Category) model.getOriginalData();
            updateContentForCategory(cat);
        } else {
            // User clicked a SubCategory (Level 2) -> Update right side to Items
            SubCategory sub = (SubCategory) model.getOriginalData();
            updateContentForItems(sub);
        }
    }

    // 2. Content Click (Drill Down)
    // Click on Right Side Subcategory -> Go Deeper
    private void onSubCategoryContentClick(SubCategory subCategory) {
        // Transition from Level 1 to Level 2
        showSubCategoriesInSidebar(selectedCategory, subCategory);
    }

    // 3. Content Click (Final Item)
    // Click on Right Side Item -> Open Product Activity
    private void onItemContentClick(CategoryItem item) {
        Intent intent = new Intent(getContext(), ProductListActivity.class);
        intent.putExtra("title", item.getName());
        if(item.getProductList() != null) {
            intent.putStringArrayListExtra("productIds", new ArrayList<>(item.getProductList().keySet()));
        }
        startActivity(intent);
    }

    // --- NAVIGATION ---
    private void navigateBackToCategories() {
        showCategoriesInSidebar();
        // Try to re-select the category we were just in
        if (selectedCategory != null) {
            for (int i = 0; i < sidebarItems.size(); i++) {
                if (sidebarItems.get(i).getId().equals(selectedCategory.getId())) {
                    sidebarAdapter.setSelectedPosition(i);
                    updateContentForCategory(selectedCategory);
                    rvSidebar.scrollToPosition(i);
                    break;
                }
            }
        }
    }

    // --- SEARCH LOGIC ---
    private void performSearch(String query) {
        if (query.isEmpty()) { stopSearch(); return; }

        searchResults.clear();
        String lower = query.toLowerCase().trim();
        for (SearchResult res : allSearchableIndex) {
            if (res.getName().toLowerCase().contains(lower)) searchResults.add(res);
        }

        if (searchAdapter == null) {
            searchAdapter = new SearchResultsAdapter(searchResults, this::handleSearchResult);
        }

        rvContent.setLayoutManager(new LinearLayoutManager(getContext()));
        rvContent.setAdapter(searchAdapter);
        searchAdapter.notifyDataSetChanged();
        toggleEmptyState(searchResults.isEmpty());
    }

    private void stopSearch() {
        searchView.setQuery("", false);
        searchView.clearFocus();
        if (searchView.isIconified()) searchView.setIconified(true);

        // Restore previous view
        if (currentLevel == LEVEL_CATEGORIES && selectedCategory != null) {
            updateContentForCategory(selectedCategory);
        } else if (currentLevel == LEVEL_SUBCATEGORIES) {
            // Restore last items view logic if needed, or just go back to categories
            navigateBackToCategories();
        } else {
            showCategoriesInSidebar();
        }
    }

    private void handleSearchResult(SearchResult res) {
        if (res.getType() == SearchResult.TYPE_ITEM) {
            onItemContentClick((CategoryItem) res.getSourceObject());
        } else if (res.getType() == SearchResult.TYPE_SUBCATEGORY) {
            stopSearch();
            // Complex navigation omitted for simplicity
        }
    }

    private void toggleEmptyState(boolean isEmpty) {
        txtErrorMessage.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        rvContent.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }

    private void buildSearchIndex(Category cat) {
        allSearchableIndex.add(new SearchResult(cat.getId(), cat.getName(), cat.getIcon(), SearchResult.TYPE_CATEGORY, cat));
        if (cat.getSubcategories() != null) {
            for (Map.Entry<String, SubCategory> subEntry : cat.getSubcategories().entrySet()) {
                SubCategory sub = subEntry.getValue();
                sub.setId(subEntry.getKey());
                allSearchableIndex.add(new SearchResult(sub.getId(), sub.getName(), sub.getIcon(), SearchResult.TYPE_SUBCATEGORY, sub));
                if (sub.getItems() != null) {
                    for (Map.Entry<String, CategoryItem> itemEntry : sub.getItems().entrySet()) {
                        CategoryItem item = itemEntry.getValue();
                        item.setId(itemEntry.getKey());
                        allSearchableIndex.add(new SearchResult(item.getId(), item.getName(), item.getIcon(), SearchResult.TYPE_ITEM, item));
                    }
                }
            }
        }
    }
}