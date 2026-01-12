package com.example.deempledot.CategoryFragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.deempledot.R;
import java.util.List;

public class SearchResultsAdapter extends RecyclerView.Adapter<SearchResultsAdapter.ViewHolder> {

    private List<SearchResult> results;
    private final OnResultClickListener listener;

    public interface OnResultClickListener {
        void onResultClick(SearchResult result);
    }

    public SearchResultsAdapter(List<SearchResult> results, OnResultClickListener listener) {
        this.results = results;
        this.listener = listener;
    }

    public void updateList(List<SearchResult> newList) {
        this.results = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_search_result, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SearchResult item = results.get(position);
        holder.title.setText(item.getName());

        String typeText = "";
        int iconRes = R.drawable.ic_search;

        if (item.getType() == SearchResult.TYPE_CATEGORY) {
            typeText = "Category";
            iconRes = R.drawable.logoo; // Ensure you have this placeholder or use R.drawable.ic_category
        } else if (item.getType() == SearchResult.TYPE_SUBCATEGORY) {
            typeText = "Subcategory";
            iconRes = R.drawable.ic_subcategory_default;
        } else if (item.getType() == SearchResult.TYPE_PRODUCT) {
            typeText = "Product";
            iconRes = R.drawable.ic_product_default;
        } else {
            typeText = "Item";
            iconRes = R.drawable.ic_product_default;
        }
        holder.subtitle.setText(typeText);

        if (item.getIcon() != null && !item.getIcon().isEmpty()) {
            Glide.with(holder.itemView.getContext())
                    .load(item.getIcon())
                    .placeholder(iconRes)
                    .error(iconRes)
                    .into(holder.icon);
        } else {
            holder.icon.setImageResource(iconRes);
        }

        holder.itemView.setOnClickListener(v -> listener.onResultClick(item));
    }

    @Override
    public int getItemCount() { return results.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView icon;
        TextView title, subtitle;
        ViewHolder(@NonNull View v) {
            super(v);
            icon = v.findViewById(R.id.searchIcon);
            title = v.findViewById(R.id.searchTitle);
            subtitle = v.findViewById(R.id.searchSubtitle);
        }
    }
}