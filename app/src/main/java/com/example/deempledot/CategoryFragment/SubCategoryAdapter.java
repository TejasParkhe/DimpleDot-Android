package com.example.deempledot.CategoryFragment;



import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.deempledot.R;

import java.util.List;
import java.util.Map;

public class SubCategoryAdapter extends RecyclerView.Adapter<SubCategoryAdapter.ViewHolder> {

    private Context context;
    private List<SubCategory> subCategories;
    private OnSubCategoryClickListener listener;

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
        View view = LayoutInflater.from(context).inflate(R.layout.item_subcategory, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SubCategory subCategory = subCategories.get(position);

        holder.subcategoryName.setText(subCategory.getName());

        // Set item count
        int itemCount = subCategory.getItems() != null ? subCategory.getItems().size() : 0;
        holder.itemCount.setText(itemCount + " items");

        // Set click listener
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSubCategoryClick(subCategory);
            }
        });
    }

    @Override
    public int getItemCount() {
        return subCategories != null ? subCategories.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView subcategoryName;
        TextView itemCount;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            subcategoryName = itemView.findViewById(R.id.subcategoryName);
            itemCount = itemView.findViewById(R.id.itemCount);
        }
    }
}
