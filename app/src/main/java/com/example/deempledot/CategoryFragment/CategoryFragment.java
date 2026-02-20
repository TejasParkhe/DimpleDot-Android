package com.example.deempledot.CategoryFragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.deempledot.ProductDetailsActivity.ProductDetailsActivity;
import com.example.deempledot.ProductListSideBar.ProductListSideBar;
import com.example.deempledot.R;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class CategoryFragment extends Fragment {

    private RecyclerView rvMainCategories, rvSearchResults;
    private ProgressBar loadingIndicator;
    private SearchView searchView;

    private CategorySectionAdapter sectionAdapter;
    private final List<CategorySection> sectionList = new ArrayList<>();

    // Search related
    private SearchResultsAdapter searchResultsAdapter;
    private final List<SearchResult> allSearchableData = new ArrayList<>();
    private final List<SearchResult> filteredResults = new ArrayList<>();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_category, container, false);
        initViews(view);
        setupSearch();
        fetchDataWithRanking();
        return view;
    }

    private void initViews(View view) {
        rvMainCategories = view.findViewById(R.id.rvMainCategories);
        rvSearchResults = view.findViewById(R.id.rvSearchResults);
        loadingIndicator = view.findViewById(R.id.loadingIndicator);
        searchView = view.findViewById(R.id.searchView);

        // Main List Setup
        sectionAdapter = new CategorySectionAdapter(getContext(), sectionList, this::onGridItemClick);
        rvMainCategories.setLayoutManager(new LinearLayoutManager(getContext()));
        rvMainCategories.setAdapter(sectionAdapter);

        // Search List Setup
        searchResultsAdapter = new SearchResultsAdapter(filteredResults, this::onSearchResultClick);
        rvSearchResults.setLayoutManager(new LinearLayoutManager(getContext()));
        rvSearchResults.setAdapter(searchResultsAdapter);
    }

    private void setupSearch() {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                performFilter(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                if (newText.isEmpty()) {
                    rvSearchResults.setVisibility(View.GONE);
                    rvMainCategories.setVisibility(View.VISIBLE);
                } else {
                    rvSearchResults.setVisibility(View.VISIBLE);
                    rvMainCategories.setVisibility(View.GONE);
                    performFilter(newText);
                }
                return true;
            }
        });
    }

    private void performFilter(String query) {
        filteredResults.clear();
        String lowerQuery = query.toLowerCase().trim();

        for (SearchResult item : allSearchableData) {
            if (item.getName().toLowerCase().contains(lowerQuery)) {
                filteredResults.add(item);
            }
        }
        searchResultsAdapter.updateList(filteredResults);
    }

    private void fetchDataWithRanking() {
        loadingIndicator.setVisibility(View.VISIBLE);
        FirebaseDatabase.getInstance().getReference("Categories")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        List<Category> sortedCategories = new ArrayList<>();
                        allSearchableData.clear(); // Clear old search data

                        for (DataSnapshot ds : snapshot.getChildren()) {
                            Category cat = ds.getValue(Category.class);
                            if (cat != null) {
                                cat.setId(ds.getKey());
                                sortedCategories.add(cat);

                                // Add Category to searchable data
                                allSearchableData.add(new SearchResult(cat.getId(), cat.getName(), cat.getIcon(), SearchResult.TYPE_CATEGORY, cat));

                                processSubcategoriesAndItems(cat);
                            }
                        }

                        // Sort Main Categories by Rank for the main UI
                        Collections.sort(sortedCategories, Comparator.comparingInt(Category::getRank));

                        updateMainUI(sortedCategories);
                        fetchProductsForSearch(); // Also include products in search
                    }

                    @Override public void onCancelled(@NonNull DatabaseError error) { loadingIndicator.setVisibility(View.GONE); }
                });
    }

    private void processSubcategoriesAndItems(Category cat) {
        if (cat.getSubcategories() != null) {
            for (Map.Entry<String, SubCategory> entry : cat.getSubcategories().entrySet()) {
                SubCategory s = entry.getValue();
                s.setId(entry.getKey());
                // Add Subcategory to searchable data
                allSearchableData.add(new SearchResult(s.getId(), s.getName(), s.getIcon(), SearchResult.TYPE_SUBCATEGORY, s));
            }
        } else if (cat.getItems() != null) {
            for (Map.Entry<String, CategoryItem> entry : cat.getItems().entrySet()) {
                CategoryItem i = entry.getValue();
                i.setId(entry.getKey());
                // Add Item to searchable data
                allSearchableData.add(new SearchResult(i.getId(), i.getName(), i.getIcon(), SearchResult.TYPE_ITEM, i));
            }
        }
    }

    private void fetchProductsForSearch() {
        FirebaseDatabase.getInstance().getReference("Products")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        for (DataSnapshot ds : snapshot.getChildren()) {
                            String name = ds.child("name").getValue(String.class);
                            String icon = ds.child("mainImage").getValue(String.class);
                            if (name != null) {
                                allSearchableData.add(new SearchResult(ds.getKey(), name, icon, SearchResult.TYPE_PRODUCT, ds.getKey()));
                            }
                        }
                        loadingIndicator.setVisibility(View.GONE);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    private void updateMainUI(List<Category> sortedCategories) {
        sectionList.clear();
        for (Category cat : sortedCategories) {
            List<DisplayItem> displayItems = new ArrayList<>();
            if (cat.getSubcategories() != null) {
                List<SubCategory> subs = new ArrayList<>(cat.getSubcategories().values());
                Collections.sort(subs, Comparator.comparingInt(SubCategory::getRank));
                for (SubCategory s : subs) displayItems.add(new DisplayItem(s.getId(), s.getName(), s.getIcon(), cat.getId(), true));
            } else if (cat.getItems() != null) {
                List<CategoryItem> items = new ArrayList<>(cat.getItems().values());
                Collections.sort(items, Comparator.comparingInt(CategoryItem::getRank));
                for (CategoryItem i : items) displayItems.add(new DisplayItem(i.getId(), i.getName(), i.getIcon(), cat.getId(), false));
            }
            if (!displayItems.isEmpty()) sectionList.add(new CategorySection(cat.getName(), displayItems));
        }
        sectionAdapter.updateList(sectionList);
    }

    private void onGridItemClick(DisplayItem item) {
        Intent intent = new Intent(getContext(), ProductListSideBar.class);
        intent.putExtra("CAT_ID", item.getParentCategoryId());
        intent.putExtra("title", item.getName());
        intent.putExtra("mode", item.isSubCategory() ? "CATEGORY_WITH_SUBCATEGORIES" : "CATEGORY_WITH_ITEMS");
        if (item.isSubCategory()) intent.putExtra("SUB_ID", item.getId());
        else intent.putExtra("ITEM_ID", item.getId());
        startActivity(intent);
    }

    private void onSearchResultClick(SearchResult result) {
        if (result.getType() == SearchResult.TYPE_PRODUCT) {
            Intent intent = new Intent(getContext(), ProductDetailsActivity.class);
            intent.putExtra("productId", result.getId());
            startActivity(intent);
        } else {
            // For Categories/Subcategories, we open the ProductListSideBar
            Intent intent = new Intent(getContext(), ProductListSideBar.class);
            intent.putExtra("title", result.getName());

            if (result.getType() == SearchResult.TYPE_CATEGORY) {
                intent.putExtra("CAT_ID", result.getId());
                intent.putExtra("mode", "CATEGORY_ONLY");
            } else {
                // If it's a subcategory or item, we need the parent ID.
                // Note: Simplified for search.
                intent.putExtra("CAT_ID", result.getId());
                intent.putExtra("mode", "SEARCH_MODE");
            }
            startActivity(intent);
        }
    }
}