package com.example.deempledot.DiscountBanner;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView; // Added TextView import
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

        // 1. Load the Image
        Glide.with(context).load(banner.getImage()).into(holder.imageView);

        // 2. Set the Title Text
        if (banner.getTitle() != null) {
            holder.tvTitle.setText(banner.getTitle());
        }
        if(banner.getSubtitle()!=null){
            holder.tvSubtitle.setText(banner.getSubtitle());
        }
        // 3. Set the Subtitle Text (if available)


        holder.itemView.setOnClickListener(v -> listener.onBannerClick(banner));
    }

    @Override
    public int getItemCount() { return list.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;
        TextView tvTitle,tvSubtitle; // Added TextView reference


        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.imgDiscountBanner);
            tvTitle = itemView.findViewById(R.id.tvDiscountTitle); // Initialized TextView
            tvSubtitle = itemView.findViewById(R.id.tvDiscountSubtitle); // Initialized TextView

        }
    }
}