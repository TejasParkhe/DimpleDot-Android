package com.example.deempledot.CategoryFragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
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

    // UI
    private RecyclerView rvMainCategories;
    private ProgressBar loadingIndicator;
    private TextView tvMainTitle;

    // Adapters
    private CategorySectionAdapter sectionAdapter;

    // Data
    private final List<CategorySection> sectionList = new ArrayList<>();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_category, container, false);
        initViews(view);
        fetchData();
        return view;
    }

    private void initViews(View view) {
        rvMainCategories = view.findViewById(R.id.rvMainCategories);
        loadingIndicator = view.findViewById(R.id.loadingIndicator);
        tvMainTitle = view.findViewById(R.id.tvMainTitle);
        tvMainTitle.setText("Explore Categories");

        // Setup Main Recycler (Vertical List)
        sectionAdapter = new CategorySectionAdapter(getContext(), sectionList, this::onGridItemClick);
        rvMainCategories.setLayoutManager(new LinearLayoutManager(getContext()));
        rvMainCategories.setAdapter(sectionAdapter);
    }

    private void fetchData() {
        loadingIndicator.setVisibility(View.VISIBLE);
        FirebaseDatabase.getInstance().getReference("Categories")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        sectionList.clear();

                        // Loop through Main Categories
                        for (DataSnapshot ds : snapshot.getChildren()) {
                            Category cat = ds.getValue(Category.class);
                            if (cat != null) {
                                cat.setId(ds.getKey());

                                // Flatten data: Check for SubCategories OR Items
                                List<DisplayItem> displayItems = new ArrayList<>();

                                // Case 1: Has SubCategories
                                if (cat.getSubcategories() != null && !cat.getSubcategories().isEmpty()) {
                                    for (Map.Entry<String, SubCategory> entry : cat.getSubcategories().entrySet()) {
                                        SubCategory sub = entry.getValue();
                                        displayItems.add(new DisplayItem(
                                                entry.getKey(),
                                                sub.getName(),
                                                sub.getIcon(),
                                                cat.getId(),
                                                true // Is SubCategory
                                        ));
                                    }
                                }
                                // Case 2: No SubCategories, but has Direct Items
                                else if (cat.getItems() != null && !cat.getItems().isEmpty()) {
                                    for (Map.Entry<String, CategoryItem> entry : cat.getItems().entrySet()) {
                                        CategoryItem item = entry.getValue();
                                        displayItems.add(new DisplayItem(
                                                entry.getKey(),
                                                item.getName(),
                                                item.getIcon(),
                                                cat.getId(),
                                                false // Is Product/Item
                                        ));
                                    }
                                }

                                // Only add section if it has items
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

    /**
     * Handle Click on Grid Item
     */
    private void onGridItemClick(DisplayItem item) {
        Intent intent = new Intent(getContext(), ProductListSideBar.class);
        intent.putExtra("CAT_ID", item.getParentCategoryId());
        intent.putExtra("title", item.getName());

        if (item.isSubCategory()) {
            // Clicked a SubCategory - Show items from this subcategory
            intent.putExtra("mode", "CATEGORY_WITH_SUBCATEGORIES");
            intent.putExtra("SUB_ID", item.getId());
        } else {
            // Clicked a Direct Item - Show products from this item
            intent.putExtra("mode", "CATEGORY_WITH_ITEMS");
            intent.putExtra("ITEM_ID", item.getId());
        }

        startActivity(intent);
    }
}