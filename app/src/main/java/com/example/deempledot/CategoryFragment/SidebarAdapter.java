package com.example.deempledot.CategoryFragment;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.deempledot.R;
import com.google.android.material.color.MaterialColors;
import java.util.List;

public class SidebarAdapter extends RecyclerView.Adapter<SidebarAdapter.ViewHolder> {

    private final Context context;
    private List<SidebarModel> items;
    private final OnSidebarClickListener listener;
    private int selectedPosition = 0;

    public interface OnSidebarClickListener {
        void onSidebarClick(SidebarModel item, int position);
    }

    public SidebarAdapter(Context context, List<SidebarModel> items, OnSidebarClickListener listener) {
        this.context = context;
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_sidebar_category, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SidebarModel item = items.get(position);
        boolean isSelected = selectedPosition == position;

        holder.tvName.setText(item.getName());

        Glide.with(context)
                .load(item.getIcon())
                .placeholder(R.drawable.logoo)
                .into(holder.imgIcon);

        // --- DARK MODE COMPATIBLE COLORS ---

        // Get dynamic colors from the theme
        int colorSurface = MaterialColors.getColor(holder.itemView, com.google.android.material.R.attr.colorSurface);
        int colorSurfaceContainer = MaterialColors.getColor(holder.itemView, com.google.android.material.R.attr.colorSurfaceContainer); // or colorSurfaceVariant
        int colorOnSurface = MaterialColors.getColor(holder.itemView, com.google.android.material.R.attr.colorOnSurface);
        int colorOnSurfaceVariant = MaterialColors.getColor(holder.itemView, com.google.android.material.R.attr.colorOnSurfaceVariant);

        if (isSelected) {
            // Selected: Bright/Main background, bold text, indicator visible
            holder.rootLayout.setBackgroundColor(colorSurface);
            holder.indicator.setVisibility(View.VISIBLE);
            holder.tvName.setTextColor(colorOnSurface);
            holder.tvName.setTypeface(null, Typeface.BOLD);
        } else {
            // Unselected: Dimmed/Container background, normal text, indicator hidden
            holder.rootLayout.setBackgroundColor(colorSurfaceContainer);
            holder.indicator.setVisibility(View.INVISIBLE);
            holder.tvName.setTextColor(colorOnSurfaceVariant);
            holder.tvName.setTypeface(null, Typeface.NORMAL);
        }

        holder.itemView.setOnClickListener(v -> {
            int previous = selectedPosition;
            selectedPosition = holder.getAdapterPosition();
            notifyItemChanged(previous);
            notifyItemChanged(selectedPosition);
            listener.onSidebarClick(item, selectedPosition);
        });
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    public void updateList(List<SidebarModel> newItems) {
        this.items = newItems;
        this.selectedPosition = 0;
        notifyDataSetChanged();
    }

    public void setSelectedPosition(int position) {
        int previous = selectedPosition;
        selectedPosition = position;
        notifyItemChanged(previous);
        notifyItemChanged(selectedPosition);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        View rootLayout, indicator;
        ImageView imgIcon;
        TextView tvName;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            rootLayout = itemView.findViewById(R.id.rootLayout);
            indicator = itemView.findViewById(R.id.selectionIndicator);
            imgIcon = itemView.findViewById(R.id.imgSidebarIcon);
            tvName = itemView.findViewById(R.id.tvSidebarName);
        }
    }
}