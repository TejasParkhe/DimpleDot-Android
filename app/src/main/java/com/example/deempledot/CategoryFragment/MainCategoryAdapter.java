package com.example.deempledot.CategoryFragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.deempledot.R;

import java.util.List;

public class MainCategoryAdapter extends RecyclerView.Adapter<MainCategoryAdapter.ViewHolder> {

    private final List<MakeupCategoryFragment.Category> categoryList;
    private final OnCategoryClickListener clickListener;

    public interface OnCategoryClickListener {
        void onCategoryClick(MakeupCategoryFragment.Category category);
    }

    public MainCategoryAdapter(List<MakeupCategoryFragment.Category> categoryList, OnCategoryClickListener clickListener) {
        this.categoryList = categoryList;
        this.clickListener = clickListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_main_category, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MakeupCategoryFragment.Category category = categoryList.get(position);
        holder.categoryName.setText(category.name);

        // NOTE: Dynamic icon loading would require more advanced logic (e.g., getting resource ID by name)
        // For simplicity, we are setting a placeholder.
        // int iconId = holder.itemView.getContext().getResources().getIdentifier(category.iconResName, "drawable", holder.itemView.getContext().getPackageName());
        // if (iconId != 0) holder.categoryIcon.setImageResource(iconId);

        holder.itemView.setOnClickListener(v -> clickListener.onCategoryClick(category));
    }

    @Override
    public int getItemCount() {
        return categoryList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView categoryName;
        final ImageView categoryIcon;

        public ViewHolder(View itemView) {
            super(itemView);
            categoryName = itemView.findViewById(R.id.text_category_name);
            categoryIcon = itemView.findViewById(R.id.icon_category);
        }
    }
}