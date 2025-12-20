package com.example.deempledot.VideoImageModel;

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

public class VideoImageAdapter extends RecyclerView.Adapter<VideoImageAdapter.VH> {
    private final List<VideoImageModel> list;
    private final OnItemClickListener listener;

    public interface OnItemClickListener { void onClick(VideoImageModel model); }

    public VideoImageAdapter(List<VideoImageModel> list, OnItemClickListener listener) {
        this.list = list;
        this.listener = listener;
    }

    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
        View v = LayoutInflater.from(p.getContext()).inflate(R.layout.item_video_image, p, false);
        return new VH(v);
    }

    @Override public void onBindViewHolder(@NonNull VH h, int p) {
        VideoImageModel item = list.get(p);
        Glide.with(h.itemView).load(item.imageUrl).centerCrop().into(h.img);
        h.txt.setText(item.title);
        h.itemView.setOnClickListener(v -> listener.onClick(item));
    }

    @Override public int getItemCount() { return list.size(); }

    static class VH extends RecyclerView.ViewHolder {
        ImageView img; TextView txt;
        VH(View v) { super(v); img = v.findViewById(R.id.img); txt = v.findViewById(R.id.txt); }
    }
}