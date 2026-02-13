package com.example.deempledot.CategoryFragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.deempledot.ProductListSideBar.ProductListSideBar;
import com.example.deempledot.R;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CategoryFragment extends Fragment {

    private RecyclerView rvMainCategories;
    private ProgressBar loadingIndicator;
    private TextView tvMainTitle;
    private SearchView searchView;

    private CategorySectionAdapter sectionAdapter;
    private SearchResultsAdapter searchResultsAdapter;

    private final List<CategorySection> sectionList = new ArrayList<>();
    private final List<SearchResult> allSearchResults = new ArrayList<>();
    private final List<SearchResult> filteredResults = new ArrayList<>();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_category, container, false);
        initViews(view);
        setupSearchLogic();
        fetchData();
        return view;
    }

    private void initViews(View view) {
        rvMainCategories = view.findViewById(R.id.rvMainCategories);
        loadingIndicator = view.findViewById(R.id.loadingIndicator);
        tvMainTitle = view.findViewById(R.id.tvMainTitle);
        searchView = view.findViewById(R.id.searchView);

        tvMainTitle.setText("Explore Categories");

        // Normal View Adapter
        sectionAdapter = new CategorySectionAdapter(getContext(), sectionList, this::onGridItemClick);

        // Search Results Adapter
        searchResultsAdapter = new SearchResultsAdapter(filteredResults, result -> {
            // Convert SearchResult to DisplayItem for navigation
            DisplayItem item = new DisplayItem(
                    result.getId(),
                    result.getName(),
                    result.getIcon(),
                    "", // Parent ID handled by logic below if needed
                    result.getType() == SearchResult.TYPE_SUBCATEGORY
            );
            onGridItemClick(item);
        });

        rvMainCategories.setLayoutManager(new LinearLayoutManager(getContext()));
        rvMainCategories.setAdapter(sectionAdapter);
    }

    private void setupSearchLogic() {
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

        // Reset view when search is closed
        searchView.setOnCloseListener(() -> {
            rvMainCategories.setAdapter(sectionAdapter);
            return false;
        });
    }

    private void performSearch(String query) {
        if (query.isEmpty()) {
            rvMainCategories.setAdapter(sectionAdapter);
            return;
        }

        filteredResults.clear();
        for (SearchResult result : allSearchResults) {
            if (result.getName().toLowerCase().contains(query.toLowerCase())) {
                filteredResults.add(result);
            }
        }

        rvMainCategories.setAdapter(searchResultsAdapter);
        searchResultsAdapter.updateList(filteredResults);
    }

    private void fetchData() {
        loadingIndicator.setVisibility(View.VISIBLE);
        FirebaseDatabase.getInstance().getReference("Categories")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        sectionList.clear();
                        allSearchResults.clear();

                        for (DataSnapshot ds : snapshot.getChildren()) {
                            Category cat = ds.getValue(Category.class);
                            if (cat != null) {
                                cat.setId(ds.getKey());

                                // Add Category to searchable pool
                                allSearchResults.add(new SearchResult(cat.getId(), cat.getName(), cat.getIcon(), SearchResult.TYPE_CATEGORY, cat));

                                List<DisplayItem> displayItems = new ArrayList<>();

                                // Case 1: SubCategories
                                if (cat.getSubcategories() != null) {
                                    for (Map.Entry<String, SubCategory> entry : cat.getSubcategories().entrySet()) {
                                        SubCategory sub = entry.getValue();
                                        displayItems.add(new DisplayItem(entry.getKey(), sub.getName(), sub.getIcon(), cat.getId(), true));

                                        // Add Subcategory to searchable pool
                                        allSearchResults.add(new SearchResult(entry.getKey(), sub.getName(), sub.getIcon(), SearchResult.TYPE_SUBCATEGORY, sub));
                                    }
                                }
                                // Case 2: Direct Items
                                else if (cat.getItems() != null) {
                                    for (Map.Entry<String, CategoryItem> entry : cat.getItems().entrySet()) {
                                        CategoryItem item = entry.getValue();
                                        displayItems.add(new DisplayItem(entry.getKey(), item.getName(), item.getIcon(), cat.getId(), false));

                                        // Add Item to searchable pool
                                        allSearchResults.add(new SearchResult(entry.getKey(), item.getName(), item.getIcon(), SearchResult.TYPE_ITEM, item));
                                    }
                                }

                                if (!displayItems.isEmpty()) {
                                    sectionList.add(new CategorySection(cat.getName(), displayItems));
                                }
                            }
                        }

                        sectionAdapter.updateList(sectionList);
                        loadingIndicator.setVisibility(View.GONE);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        loadingIndicator.setVisibility(View.GONE);
                    }
                });
    }

    private void onGridItemClick(DisplayItem item) {
        Intent intent = new Intent(getContext(), ProductListSideBar.class);
        intent.putExtra("CAT_ID", item.getParentCategoryId());
        intent.putExtra("title", item.getName());

        if (item.isSubCategory()) {
            intent.putExtra("mode", "CATEGORY_WITH_SUBCATEGORIES");
            intent.putExtra("SUB_ID", item.getId());
        } else {
            intent.putExtra("mode", "CATEGORY_WITH_ITEMS");
            intent.putExtra("ITEM_ID", item.getId());
        }

        startActivity(intent);
    }
}