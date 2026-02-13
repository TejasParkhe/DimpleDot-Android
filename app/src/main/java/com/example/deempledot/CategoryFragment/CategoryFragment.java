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
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class CategoryFragment extends Fragment {

    private RecyclerView rvMainCategories;
    private ProgressBar loadingIndicator;
    private SearchView searchView;

    private CategorySectionAdapter sectionAdapter;
    private final List<CategorySection> sectionList = new ArrayList<>();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_category, container, false);
        initViews(view);
        fetchDataWithRanking();
        return view;
    }

    private void initViews(View view) {
        rvMainCategories = view.findViewById(R.id.rvMainCategories);
        loadingIndicator = view.findViewById(R.id.loadingIndicator);
        searchView = view.findViewById(R.id.searchView);

        sectionAdapter = new CategorySectionAdapter(getContext(), sectionList, this::onGridItemClick);
        rvMainCategories.setLayoutManager(new LinearLayoutManager(getContext()));
        rvMainCategories.setAdapter(sectionAdapter);
    }

    private void fetchDataWithRanking() {
        loadingIndicator.setVisibility(View.VISIBLE);
        FirebaseDatabase.getInstance().getReference("Categories")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        List<Category> sortedCategories = new ArrayList<>();
                        for (DataSnapshot ds : snapshot.getChildren()) {
                            Category cat = ds.getValue(Category.class);
                            if (cat != null) {
                                cat.setId(ds.getKey());
                                sortedCategories.add(cat);
                            }
                        }

                        // 1. Sort Main Categories by Rank
                        Collections.sort(sortedCategories, Comparator.comparingInt(Category::getRank));

                        sectionList.clear();
                        for (Category cat : sortedCategories) {
                            List<DisplayItem> displayItems = new ArrayList<>();

                            // 2. Handle SubCategories with Internal Ranking
                            if (cat.getSubcategories() != null) {
                                List<SubCategory> subs = new ArrayList<>();
                                for (Map.Entry<String, SubCategory> entry : cat.getSubcategories().entrySet()) {
                                    SubCategory s = entry.getValue();
                                    s.setId(entry.getKey());
                                    subs.add(s);
                                }
                                // Sort Subcategories by Rank
                                Collections.sort(subs, Comparator.comparingInt(SubCategory::getRank));
                                for (SubCategory s : subs) {
                                    displayItems.add(new DisplayItem(s.getId(), s.getName(), s.getIcon(), cat.getId(), true));
                                }
                            }
                            // 3. Handle Direct Items with Internal Ranking
                            else if (cat.getItems() != null) {
                                List<CategoryItem> items = new ArrayList<>();
                                for (Map.Entry<String, CategoryItem> entry : cat.getItems().entrySet()) {
                                    CategoryItem i = entry.getValue();
                                    i.setId(entry.getKey());
                                    items.add(i);
                                }
                                // Sort Items by Rank
                                Collections.sort(items, Comparator.comparingInt(CategoryItem::getRank));
                                for (CategoryItem i : items) {
                                    displayItems.add(new DisplayItem(i.getId(), i.getName(), i.getIcon(), cat.getId(), false));
                                }
                            }

                            if (!displayItems.isEmpty()) {
                                sectionList.add(new CategorySection(cat.getName(), displayItems));
                            }
                        }

                        sectionAdapter.updateList(sectionList);
                        loadingIndicator.setVisibility(View.GONE);
                    }

                    @Override public void onCancelled(@NonNull DatabaseError error) { loadingIndicator.setVisibility(View.GONE); }
                });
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
}