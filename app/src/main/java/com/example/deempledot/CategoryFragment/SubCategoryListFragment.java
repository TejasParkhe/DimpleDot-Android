package com.example.deempledot.CategoryFragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.deempledot.R;
import java.util.ArrayList;

public class SubCategoryListFragment extends Fragment {

    private static final String ARG_CATEGORY_TITLE = "category_title";
    private static final String ARG_SUB_CATEGORIES = "sub_categories";

    private String categoryTitle;
    private ArrayList<String> subCategories;

    public static SubCategoryListFragment newInstance(String title, ArrayList<String> subCategories) {
        SubCategoryListFragment fragment = new SubCategoryListFragment();
        Bundle args = new Bundle();
        args.putString(ARG_CATEGORY_TITLE, title);
        args.putString(ARG_SUB_CATEGORIES, subCategories);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            categoryTitle = getArguments().getString(ARG_CATEGORY_TITLE);
            subCategories = getArguments().getStringArrayList(ARG_SUB_CATEGORIES);
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_sub_category_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Set the title
        TextView titleTextView = view.findViewById(R.id.text_sub_category_title);
        titleTextView.setText(categoryTitle);

        // Setup RecyclerView for sub-categories (Grid View for better visual design)
        RecyclerView recyclerView = view.findViewById(R.id.recycler_sub_categories);
        recyclerView.setLayoutManager(new GridLayoutManager(getContext(), 3)); // 3 items per row
        SubCategoryAdapter adapter = new SubCategoryAdapter(subCategories);
        recyclerView.setAdapter(adapter);
    }
}