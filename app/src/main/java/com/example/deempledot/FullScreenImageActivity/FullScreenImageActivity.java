package com.example.deempledot.FullScreenImageActivity;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
import com.bumptech.glide.Glide;
import com.example.deempledot.R;
import com.github.chrisbanes.photoview.PhotoView;
import java.util.ArrayList;
import java.util.List;

public class FullScreenImageActivity extends AppCompatActivity {

    private ViewPager2 viewPager;
    private RecyclerView rvThumbnails;
    private List<String> imageUrls;
    private int initialPosition;
    private ThumbnailAdapter thumbAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_full_screen_image);

        imageUrls = getIntent().getStringArrayListExtra("images");
        initialPosition = getIntent().getIntExtra("position", 0);

        viewPager = findViewById(R.id.viewPagerFullScreen);
        rvThumbnails = findViewById(R.id.rv_thumbnails);
        ImageView btnClose = findViewById(R.id.btn_close_fullscreen);

        btnClose.setOnClickListener(v -> finish());

        // Main Slider
        FullScreenImageAdapter adapter = new FullScreenImageAdapter(imageUrls);
        viewPager.setAdapter(adapter);
        viewPager.setCurrentItem(initialPosition, false);

        // Thumbnails
        thumbAdapter = new ThumbnailAdapter(imageUrls, position -> viewPager.setCurrentItem(position, true));
        rvThumbnails.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvThumbnails.setAdapter(thumbAdapter);
        thumbAdapter.setSelected(initialPosition);

        // Sync ViewPager with Thumbnails
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                thumbAdapter.setSelected(position);
                rvThumbnails.smoothScrollToPosition(position);
            }
        });
    }

    // --- Adapter for Zoomable Images ---
    private static class FullScreenImageAdapter extends RecyclerView.Adapter<FullScreenImageAdapter.ViewHolder> {
        private final List<String> images;
        FullScreenImageAdapter(List<String> images) { this.images = images; }

        @NonNull @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            PhotoView photoView = new PhotoView(parent.getContext());
            photoView.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            return new ViewHolder(photoView);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Glide.with(holder.itemView.getContext()).load(images.get(position)).into(holder.photoView);
        }

        @Override
        public int getItemCount() { return images.size(); }

        static class ViewHolder extends RecyclerView.ViewHolder {
            PhotoView photoView;
            ViewHolder(@NonNull View itemView) { super(itemView); photoView = (PhotoView) itemView; }
        }
    }

    // --- Adapter for bottom thumbnails ---
    private class ThumbnailAdapter extends RecyclerView.Adapter<ThumbnailAdapter.ThumbViewHolder> {
        private final List<String> images;
        private final OnThumbClickListener listener;
        private int selectedPos = 0;

        ThumbnailAdapter(List<String> images, OnThumbClickListener listener) {
            this.images = images;
            this.listener = listener;
        }

        void setSelected(int pos) {
            int oldPos = selectedPos;
            selectedPos = pos;
            notifyItemChanged(oldPos);
            notifyItemChanged(selectedPos);
        }

        @NonNull @Override
        public ThumbViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_image_thumbnail, parent, false);
            return new ThumbViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ThumbViewHolder holder, int position) {
            Glide.with(holder.itemView.getContext()).load(images.get(position)).centerCrop().into(holder.img);
            holder.itemView.setAlpha(selectedPos == position ? 1.0f : 0.5f);
            holder.itemView.setScaleX(selectedPos == position ? 1.1f : 1.0f);
            holder.itemView.setScaleY(selectedPos == position ? 1.1f : 1.0f);
            holder.itemView.setOnClickListener(v -> listener.onClick(position));
        }

        @Override
        public int getItemCount() { return images.size(); }

        class ThumbViewHolder extends RecyclerView.ViewHolder {
            ImageView img;
            ThumbViewHolder(View v) { super(v); img = v.findViewById(R.id.img_thumb); }
        }
    }

    interface OnThumbClickListener { void onClick(int position); }
}