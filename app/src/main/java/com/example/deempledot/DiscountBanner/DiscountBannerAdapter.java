package com.example.deempledot.DiscountBanner;

import android.content.Context;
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

public class DiscountBannerAdapter extends RecyclerView.Adapter<DiscountBannerAdapter.ViewHolder> {

    private Context context;
    private List<DiscountBanner> list;
    private OnBannerClickListener listener;

    public interface OnBannerClickListener {
        void onBannerClick(DiscountBanner banner);
    }

    public DiscountBannerAdapter(Context context, List<DiscountBanner> list, OnBannerClickListener listener) {
        this.context = context;
        this.list = list;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_discount_banner, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DiscountBanner banner = list.get(position);

        holder.tvTitle.setText(banner.getTitle());
        holder.tvSubtitle.setText(banner.getSubtitle());

        Glide.with(context)
                .load(banner.getImage())
                .placeholder(R.drawable.placeholder_image) // Ensure you have this drawable
                .into(holder.imgBanner);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onBannerClick(banner);
            }
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgBanner;
        TextView tvTitle, tvSubtitle;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            // These IDs must match your item_discount_banner.xml
            imgBanner = itemView.findViewById(R.id.imgDiscountBanner);
            tvTitle = itemView.findViewById(R.id.tvDiscountTitle);
            tvSubtitle = itemView.findViewById(R.id.tvDiscountSubtitle);
        }
    }
}