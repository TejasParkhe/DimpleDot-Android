package com.example.deempledot.HomeFragment;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.example.deempledot.CategoryFragment.CategoryItem;
import com.example.deempledot.ProductListActivity.ProductListActivity;
import com.example.deempledot.R;

import java.util.ArrayList;
import java.util.List;

public class HomeSectionAdapter extends RecyclerView.Adapter<HomeSectionAdapter.SectionViewHolder> {

    private final Context context;
    private final List<HomeSectionModel> sectionList;
    private final RecyclerView.RecycledViewPool viewPool = new RecyclerView.RecycledViewPool();

    public HomeSectionAdapter(Context context, List<HomeSectionModel> sectionList) {
        this.context = context;
        this.sectionList = sectionList;
    }

    @NonNull
    @Override
    public SectionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_home_dynamic_section, parent, false);
        return new SectionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SectionViewHolder holder, int position) {
        HomeSectionModel section = sectionList.get(position);
        holder.tvTitle.setText(section.getTitle());

        // Setup Inner RecyclerView (The Grid)
        SectionItemAdapter itemAdapter = new SectionItemAdapter(context, section.getItems());

        // Use GridLayoutManager with 4 spans (columns)
        GridLayoutManager gridLayoutManager = new GridLayoutManager(context, 4);
        holder.rvItems.setLayoutManager(gridLayoutManager);
        holder.rvItems.setAdapter(itemAdapter);

        // Performance Optimization: Share the view pool
        holder.rvItems.setRecycledViewPool(viewPool);
    }

    @Override
    public int getItemCount() {
        return sectionList.size();
    }

    // --- Outer ViewHolder ---
    public static class SectionViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle;
        RecyclerView rvItems;

        public SectionViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvSectionTitle);
            rvItems = itemView.findViewById(R.id.rvSectionItems);
        }
    }

    // --- INNER ADAPTER (For the items inside the grid) ---
    private class SectionItemAdapter extends RecyclerView.Adapter<SectionItemAdapter.ItemViewHolder> {
        private final Context context;
        private final List<CategoryItem> items;

        public SectionItemAdapter(Context context, List<CategoryItem> items) {
            this.context = context;
            this.items = items;
        }

        @NonNull
        @Override
        public ItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_section_element, parent, false);
            return new ItemViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ItemViewHolder holder, int position) {
            CategoryItem item = items.get(position);
            holder.tvName.setText(item.getName());

            // Load Image with Fade Animation for smoothness
            Glide.with(context)
                    .load(item.getIcon())
                    .transition(DrawableTransitionOptions.withCrossFade())
                    .placeholder(R.drawable.placeholder_image) // Make sure you have a placeholder
                    .into(holder.imgIcon);

            holder.itemView.setOnClickListener(v -> {
                if (item.getProductList() != null && !item.getProductList().isEmpty()) {
                    Intent intent = new Intent(context, ProductListActivity.class);
                    intent.putExtra("title", item.getName());
                    intent.putStringArrayListExtra("productIds", new ArrayList<>(item.getProductList().keySet()));
                    context.startActivity(intent);
                } else {
                    Toast.makeText(context, "No products available", Toast.LENGTH_SHORT).show();
                }
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class ItemViewHolder extends RecyclerView.ViewHolder {
            ImageView imgIcon;
            TextView tvName;

            public ItemViewHolder(@NonNull View itemView) {
                super(itemView);
                imgIcon = itemView.findViewById(R.id.imgItemIcon);
                tvName = itemView.findViewById(R.id.tvItemName);
            }
        }
    }
}