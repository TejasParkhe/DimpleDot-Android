package com.example.deempledot.HomeFragment;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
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

    private Context context;
    private List<HomeSectionModel> sections;

    public HomeSectionAdapter(Context context, List<HomeSectionModel> sections) {
        this.context = context;
        this.sections = sections;
    }

    @NonNull @Override
    public SectionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_home_dynamic_section, parent, false);
        return new SectionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SectionViewHolder holder, int position) {
        HomeSectionModel section = sections.get(position);
        holder.tvSectionTitle.setText(section.getTitle());

        // Use GridLayoutManager with 4 spans (columns)
        SectionItemAdapter itemAdapter = new SectionItemAdapter(context, section.getItems());
        GridLayoutManager gridLayoutManager = new GridLayoutManager(context, 4);

        holder.rvSectionItems.setLayoutManager(gridLayoutManager);
        holder.rvSectionItems.setAdapter(itemAdapter);
        holder.rvSectionItems.setRecycledViewPool(new RecyclerView.RecycledViewPool());
    }

    @Override
    public int getItemCount() { return sections.size(); }

    static class SectionViewHolder extends RecyclerView.ViewHolder {
        TextView tvSectionTitle;
        RecyclerView rvSectionItems;

        public SectionViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSectionTitle = itemView.findViewById(R.id.tvSectionTitle);
            rvSectionItems = itemView.findViewById(R.id.rvSectionItems);
        }
    }

    static class SectionItemAdapter extends RecyclerView.Adapter<SectionItemAdapter.ItemViewHolder> {
        private Context context;
        private List<CategoryItem> items;

        public SectionItemAdapter(Context context, List<CategoryItem> items) {
            this.context = context;
            this.items = items;
        }

        @NonNull @Override
        public ItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_section_element, parent, false);
            return new ItemViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ItemViewHolder holder, int position) {
            CategoryItem item = items.get(position);
            holder.tvName.setText(item.getName());

            if (item.getIcon() != null && !item.getIcon().isEmpty()) {
                Glide.with(context)
                        .load(item.getIcon())
                        .transition(DrawableTransitionOptions.withCrossFade())
                        .placeholder(R.drawable.logoo)
                        .into(holder.imgIcon);
            } else {
                holder.imgIcon.setImageResource(R.drawable.logoo);
            }

            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(context, ProductListActivity.class);
                intent.putExtra("title", item.getName());
                if(item.getProductList() != null && !item.getProductList().isEmpty()){
                    intent.putStringArrayListExtra("productIds", new ArrayList<>(item.getProductList().keySet()));
                }
                context.startActivity(intent);
            });
        }

        @Override public int getItemCount() { return items.size(); }

        static class ItemViewHolder extends RecyclerView.ViewHolder {
            ImageView imgIcon;
            TextView tvName;
            ItemViewHolder(@NonNull View itemView) {
                super(itemView);
                imgIcon = itemView.findViewById(R.id.imgItemIcon);
                tvName = itemView.findViewById(R.id.tvItemName);
            }
        }
    }
}