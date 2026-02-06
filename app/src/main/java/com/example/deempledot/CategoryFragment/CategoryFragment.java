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
import androidx.recyclerview.widget.GridLayoutManager;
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
    private RecyclerView rvSidebar, rvContent;
    private ProgressBar loadingIndicator;
    private TextView tvMainTitle;

    // Adapters
    private SidebarAdapter sidebarAdapter;
    private SubCategoryAdapter subCategoryAdapter;
    private ItemsAdapter itemsAdapter;

    // Data lists
    private final List<Category> allCategories = new ArrayList<>();
    private final List<SidebarModel> sidebarItems = new ArrayList<>();

    // Content Data for Grid
    private final List<SubCategory> currentSubCategories = new ArrayList<>();
    private final List<Map.Entry<String, CategoryItem>> currentItems = new ArrayList<>();

    // State
    private Category selectedCategory;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_category, container, false);
        initViews(view);
        fetchData();
        return view;
    }

    private void initViews(View view) {
        rvSidebar = view.findViewById(R.id.rvSidebar);
        rvContent = view.findViewById(R.id.rvContent);
        loadingIndicator = view.findViewById(R.id.loadingIndicator);
        tvMainTitle = view.findViewById(R.id.tvMainTitle);
        tvMainTitle.setText("All Categories");

        // 1. Sidebar (Main Categories)
        sidebarAdapter = new SidebarAdapter(getContext(), sidebarItems, this::onSidebarCategoryClick);
        rvSidebar.setLayoutManager(new LinearLayoutManager(getContext()));
        rvSidebar.setAdapter(sidebarAdapter);

        // 2. Content (SubCategories OR Items Grid)
        // We initialize both adapters but attach them dynamically
        subCategoryAdapter = new SubCategoryAdapter(getContext(), currentSubCategories, this::onSubCategoryClick);
        itemsAdapter = new ItemsAdapter(getContext(), currentItems, this::onDirectItemClick);
    }

    private void fetchData() {
        loadingIndicator.setVisibility(View.VISIBLE);
        FirebaseDatabase.getInstance().getReference("Categories")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        allCategories.clear();
                        for (DataSnapshot ds : snapshot.getChildren()) {
                            Category cat = ds.getValue(Category.class);
                            if (cat != null) {
                                cat.setId(ds.getKey());
                                allCategories.add(cat);
                            }
                        }
                        loadingIndicator.setVisibility(View.GONE);
                        showCategoriesInSidebar();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        loadingIndicator.setVisibility(View.GONE);
                    }
                });
    }

    private void showCategoriesInSidebar() {
        sidebarItems.clear();
        for (Category cat : allCategories) {
            sidebarItems.add(new SidebarModel(cat.getId(), cat.getName(), cat.getIcon(), cat));
        }
        sidebarAdapter.updateList(sidebarItems);

        // Default select the first category if available
        if (!allCategories.isEmpty()) {
            onSidebarCategoryClick(sidebarItems.get(0), 0);
        }
    }

    /**
     * Triggered when user clicks a Main Category on the Left Sidebar
     */
    private void onSidebarCategoryClick(SidebarModel model, int position) {
        sidebarAdapter.setSelectedPosition(position);
        selectedCategory = (Category) model.getOriginalData();

        // SCENARIO A: Category has SubCategories (e.g., Fashion -> Men, Women)
        if (selectedCategory.getSubcategories() != null && !selectedCategory.getSubcategories().isEmpty()) {
            currentSubCategories.clear();
            for (Map.Entry<String, SubCategory> entry : selectedCategory.getSubcategories().entrySet()) {
                SubCategory sub = entry.getValue();
                sub.setId(entry.getKey());
                currentSubCategories.add(sub);
            }
            rvContent.setLayoutManager(new GridLayoutManager(getContext(), 3));
            rvContent.setAdapter(subCategoryAdapter);
            subCategoryAdapter.notifyDataSetChanged();
        }
        // SCENARIO B: Category has Direct Items (e.g., Grocery -> Rice, Oil)
        else if (selectedCategory.getItems() != null && !selectedCategory.getItems().isEmpty()) {
            currentItems.clear();
            for (Map.Entry<String, CategoryItem> entry : selectedCategory.getItems().entrySet()) {
                CategoryItem item = entry.getValue();
                item.setId(entry.getKey());
                currentItems.add(new java.util.AbstractMap.SimpleEntry<>(entry.getKey(), item));
            }
            rvContent.setLayoutManager(new GridLayoutManager(getContext(), 3));
            rvContent.setAdapter(itemsAdapter);
            itemsAdapter.notifyDataSetChanged();
        }
        // SCENARIO C: Empty Category
        else {
            rvContent.setAdapter(null);
        }
    }

    /**
     * Triggered when user clicks a SubCategory in the Right Grid.
     * Action: Open ProductListSideBar, passing the Category and SubCategory IDs.
     * The Activity will then load the *Items* of this SubCategory in its sidebar.
     */
    private void onSubCategoryClick(SubCategory subCategory) {
        Intent intent = new Intent(getContext(), ProductListSideBar.class);
        intent.putExtra("CAT_ID", selectedCategory.getId());
        intent.putExtra("SUB_ID", subCategory.getId());
        startActivity(intent);
    }

    /**
     * Triggered when user clicks a Direct Item in the Right Grid.
     * Action: Open ProductListSideBar, passing Category and specific Item ID.
     * The Activity will load sibling items in sidebar and select this one.
     */
    private void onDirectItemClick(CategoryItem item) {
        Intent intent = new Intent(getContext(), ProductListSideBar.class);
        intent.putExtra("CAT_ID", selectedCategory.getId());
        intent.putExtra("ITEM_ID", item.getId()); // Pass specific ID to auto-select
        startActivity(intent);
    }
}