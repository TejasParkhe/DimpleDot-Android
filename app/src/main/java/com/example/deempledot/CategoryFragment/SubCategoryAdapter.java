package com.example.deempledot.CategoryFragment;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.example.deempledot.R;
import java.util.List;

public class SubCategoryAdapter extends RecyclerView.Adapter<SubCategoryAdapter.ViewHolder> {

    private final Context context;
    private final List<SubCategory> subCategories;
    private final OnSubCategoryClickListener listener;

    public interface OnSubCategoryClickListener {
        void onSubCategoryClick(SubCategory subCategory);
    }

    public SubCategoryAdapter(Context context, List<SubCategory> subCategories, OnSubCategoryClickListener listener) {
        this.context = context;
        this.subCategories = subCategories;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Inflate the grid layout item
        View view = LayoutInflater.from(context).inflate(R.layout.item_subcategory, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SubCategory subCategory = subCategories.get(position);

        // Set Name
        holder.subcategoryName.setText(subCategory.getName());

        // Removed itemCount logic as it doesn't exist in the new grid layout

        // Set Icon
        if (subCategory.getIcon() != null && !subCategory.getIcon().isEmpty()) {
            Glide.with(context)
                    .load(subCategory.getIcon())
                    .transition(DrawableTransitionOptions.withCrossFade())
                    .placeholder(R.drawable.ic_subcategory_default)
                    .error(R.drawable.ic_subcategory_default)
                    .into(holder.subcategoryIcon);
        } else {
            holder.subcategoryIcon.setImageResource(R.drawable.ic_subcategory_default);
        }

        holder.itemView.setOnClickListener(v -> listener.onSubCategoryClick(subCategory));
    }

    @Override
    public int getItemCount() {
        return subCategories != null ? subCategories.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView subcategoryIcon;
        TextView subcategoryName;
        // TextView itemCount; // REMOVED to match XML

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            subcategoryIcon = itemView.findViewById(R.id.subcategoryIcon);
            subcategoryName = itemView.findViewById(R.id.subcategoryName);
            // itemCount = itemView.findViewById(R.id.itemCount); // REMOVED
        }
    }
}