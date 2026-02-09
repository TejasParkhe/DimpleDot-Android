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
import com.example.deempledot.CardItemsActivity.AddToCartAnimation;
import com.example.deempledot.CategoryFragment.CategoryItem;
import com.example.deempledot.ProductDetailsActivity.Product;
import com.example.deempledot.ProductDetailsActivity.ProductDetailsActivity;
import com.example.deempledot.ProductListActivity.ProductListActivity;
import com.example.deempledot.ProductListSideBar.ProductListSideBar;
import com.example.deempledot.R;

import java.util.ArrayList;
import java.util.List;

public class HomeSectionAdapter extends RecyclerView.Adapter<HomeSectionAdapter.SectionViewHolder> {

    private final Context context;
    private final List<HomeSectionModel> sectionList;
    private final RecyclerView.RecycledViewPool viewPool = new RecyclerView.RecycledViewPool();
    private OnSectionItemClickListener itemClickListener;

    // Define the interface
    public interface OnSectionItemClickListener {
        void onCategoryItemClick(CategoryItem categoryItem);
        void onProductClick(Product product);
    }

    public HomeSectionAdapter(Context context, List<HomeSectionModel> sectionList, OnSectionItemClickListener listener) {
        this.context = context;
        this.sectionList = sectionList;
        this.itemClickListener = listener;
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

        if (section.isProductSection()) {
            // Setup product grid
            SectionProductAdapter productAdapter = new SectionProductAdapter(context, section.getProducts(), itemClickListener);
            GridLayoutManager gridLayoutManager = new GridLayoutManager(context, 4);
            holder.rvItems.setLayoutManager(gridLayoutManager);
            holder.rvItems.setAdapter(productAdapter);
        } else {
            // Setup category item grid
            SectionItemAdapter itemAdapter = new SectionItemAdapter(context, section.getItems(), itemClickListener);
            GridLayoutManager gridLayoutManager = new GridLayoutManager(context, 4);
            holder.rvItems.setLayoutManager(gridLayoutManager);
            holder.rvItems.setAdapter(itemAdapter);
        }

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

    // --- INNER ADAPTER FOR CATEGORY ITEMS ---
    private class SectionItemAdapter extends RecyclerView.Adapter<SectionItemAdapter.ItemViewHolder> {
        private final Context context;
        private final List<CategoryItem> items;
        private final OnSectionItemClickListener clickListener;

        public SectionItemAdapter(Context context, List<CategoryItem> items, OnSectionItemClickListener listener) {
            this.context = context;
            this.items = items;
            this.clickListener = listener;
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

            // Load Image with Fade Animation
            Glide.with(context)
                    .load(item.getIcon())
                    .transition(DrawableTransitionOptions.withCrossFade())
                    .placeholder(R.drawable.placeholder_image)
                    .into(holder.imgIcon);

            holder.itemView.setOnClickListener(v -> {
                if (clickListener != null) {
                    clickListener.onCategoryItemClick(item);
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

    // --- INNER ADAPTER FOR PRODUCTS ---
    private class SectionProductAdapter extends RecyclerView.Adapter<SectionProductAdapter.ProductViewHolder> {
        private final Context context;
        private final List<Product> products;
        private final OnSectionItemClickListener clickListener;

        public SectionProductAdapter(Context context, List<Product> products, OnSectionItemClickListener listener) {
            this.context = context;
            this.products = products;
            this.clickListener = listener;
        }

        @NonNull
        @Override
        public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_section_element, parent, false);
            return new ProductViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
            Product product = products.get(position);
            holder.tvName.setText(product.getName());

            // Load Image with Fade Animation
            Glide.with(context)
                    .load(product.getMainImage())
                    .transition(DrawableTransitionOptions.withCrossFade())
                    .placeholder(R.drawable.placeholder_image)
                    .into(holder.imgIcon);

            holder.itemView.setOnClickListener(v -> {
                if (clickListener != null) {
                    clickListener.onProductClick(product);
                }
            });
        }

        @Override
        public int getItemCount() {
            return products.size();
        }

        class ProductViewHolder extends RecyclerView.ViewHolder {
            ImageView imgIcon;
            TextView tvName;

            public ProductViewHolder(@NonNull View itemView) {
                super(itemView);
                imgIcon = itemView.findViewById(R.id.imgItemIcon);
                tvName = itemView.findViewById(R.id.tvItemName);
            }
        }
    }
}