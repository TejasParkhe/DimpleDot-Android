package com.example.deempledot.CategoryFragment;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.deempledot.R;
import java.util.List;

public class CategorySectionAdapter extends RecyclerView.Adapter<CategorySectionAdapter.SectionViewHolder> {

    private Context context;
    private List<CategorySection> sections;
    private CategoryGridAdapter.OnItemClickListener listener;

    public CategorySectionAdapter(Context context, List<CategorySection> sections, CategoryGridAdapter.OnItemClickListener listener) {
        this.context = context;
        this.sections = sections;
        this.listener = listener;
    }

    @NonNull
    @Override
    public SectionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_category_section, parent, false);
        return new SectionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SectionViewHolder holder, int position) {
        CategorySection section = sections.get(position);

        // 1. Set Title
        holder.tvTitle.setText(section.getCategoryName());

        // 2. Set up Inner Recycler View (Grid of 4)
        CategoryGridAdapter gridAdapter = new CategoryGridAdapter(context, section.getItems(), listener);
        holder.rvInner.setLayoutManager(new GridLayoutManager(context, 4)); // 4 items per row
        holder.rvInner.setAdapter(gridAdapter);

        // Optimization for nested recyclerviews
        holder.rvInner.setRecycledViewPool(new RecyclerView.RecycledViewPool());
    }

    @Override
    public int getItemCount() {
        return sections != null ? sections.size() : 0;
    }

    public void updateList(List<CategorySection> newSections) {
        this.sections = newSections;
        notifyDataSetChanged();
    }

    static class SectionViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle;
        RecyclerView rvInner;

        public SectionViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvSectionTitle);
            rvInner = itemView.findViewById(R.id.rvInnerGrid);
        }
    }
}