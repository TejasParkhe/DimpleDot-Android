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
import java.util.Map;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ViewHolder> {

    private Context context;
    private List<Map.Entry<String, CategoryItem>> products;
    private OnProductClickListener listener;

    public interface OnProductClickListener {
        void onProductClick(CategoryItem product);
    }

    public ProductAdapter(Context context, List<Map.Entry<String, CategoryItem>> products, OnProductClickListener listener) {
        this.context = context;
        this.products = products;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_product, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Map.Entry<String, CategoryItem> entry = products.get(position);
        CategoryItem product = entry.getValue();

        holder.productName.setText(product.getName());

        // Load icon with Glide
        if (product.getIcon() != null && !product.getIcon().isEmpty()) {
            Glide.with(context)
                    .load(product.getIcon())
                    .transition(DrawableTransitionOptions.withCrossFade())
                    .placeholder(R.drawable.ic_product_default)
                    .error(R.drawable.ic_product_default)
                    .into(holder.productIcon);
        } else {
            holder.productIcon.setImageResource(R.drawable.ic_product_default);
        }

        // Set click listener
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onProductClick(product);
            }
        });
    }

    @Override
    public int getItemCount() {
        return products != null ? products.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView productIcon;
        TextView productName;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            productIcon = itemView.findViewById(R.id.productIcon);
            productName = itemView.findViewById(R.id.productName);
        }
    }
}