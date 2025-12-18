package com.example.deempledot.Banner;

// ... existing imports ...

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.deempledot.R;

import org.jspecify.annotations.NonNull;

import java.util.List;

public class BannerAdapter extends RecyclerView.Adapter<BannerAdapter.BannerVH> {

    public interface OnItemClick {
        void onClick(Banner banner);
    }

    private final Context context;
    private final List<Banner> bannerList;
    private final OnItemClick clickListener;

    public BannerAdapter(Context context, List<Banner> bannerList, OnItemClick clickListener) {
        this.context = context;
        this.bannerList = bannerList;
        this.clickListener = clickListener;
    }

    @NonNull
    @Override
    public BannerVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_banner, parent, false);
        return new BannerVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull BannerVH holder, int position) {
        Banner banner = bannerList.get(position);

        String title = banner.getTitle();
        holder.tvTitle.setText(title != null ? title : "");
        holder.tvTitle.setVisibility(title == null || title.isEmpty() ? View.GONE : View.VISIBLE);

        // Load image with Glide
        Glide.with(context)
                .load(banner.getImageUrl())
                .placeholder(android.R.color.darker_gray)
                .error(android.R.color.darker_gray)
                .into(holder.imgBanner);

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onClick(banner);
            }
        });
    }

    @Override
    public int getItemCount() {
        return bannerList.size();
    }

    static class BannerVH extends RecyclerView.ViewHolder {
        ImageView imgBanner;
        TextView tvTitle;

        public BannerVH(@NonNull View itemView) {
            super(itemView);
            imgBanner = itemView.findViewById(R.id.img_banner);
            tvTitle = itemView.findViewById(R.id.tv_banner_title);
        }
    }
}