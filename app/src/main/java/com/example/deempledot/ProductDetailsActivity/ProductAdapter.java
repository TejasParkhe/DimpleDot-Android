package com.example.deempledot.ProductDetailsActivity;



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


import java.text.DecimalFormat;
import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ViewHolder> {

    private List<Product> productList;
    private OnProductClickListener listener;
    private Context context;

    public interface OnProductClickListener {
        void onProductClick(Product product);
    }

    public ProductAdapter(List<Product> productList, OnProductClickListener listener) {
        this.productList = productList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        View view = LayoutInflater.from(context).inflate(R.layout.item_products, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Product product = productList.get(position);


        String imageUrl = product.getMainImage();
        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(context)
                    .load(imageUrl)
                    .placeholder(R.drawable.placeholder_image)
                    .error(R.drawable.placeholder_image)
                    .into(holder.imgProduct);
        } else {
            // Set placeholder if no image
            holder.imgProduct.setImageResource(R.drawable.placeholder_image);
        }
        holder.tvProductTitle.setText(product.getName());

        // Set rating
        holder.tvRating.setText(String.format("%.1f ⭐ (%d)", product.getRating(), product.getReviewCount()));

        // Set short description
        holder.tvShortDesc.setText(product.getShortDescription());

        // Calculate and set prices
        DecimalFormat df = new DecimalFormat("#.##");
        double discountedPrice = product.getDiscountedPrice();
        holder.tvProductPrice.setText("$" + df.format(discountedPrice));

        // Show original price if there's a discount
        if (product.getDiscount() > 0) {
            holder.tvOriginalPrice.setText("$" + df.format(product.getPrice()));
            holder.tvOriginalPrice.setVisibility(View.VISIBLE);
            holder.tvOriginalPrice.setPaintFlags(holder.tvOriginalPrice.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);

            holder.tvDiscount.setText(product.getDiscount() + "% OFF");
            holder.tvDiscount.setVisibility(View.VISIBLE);
        } else {
            holder.tvOriginalPrice.setVisibility(View.GONE);
            holder.tvDiscount.setVisibility(View.GONE);
        }

        // Set click listeners
        holder.itemView.setOnClickListener(v -> listener.onProductClick(product));
        holder.btnAddToCart.setOnClickListener(v -> {
            // Handle add to cart
        });
    }

    @Override
    public int getItemCount() {
        return productList.size();
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgProduct;
        TextView tvProductTitle, tvRating, tvShortDesc, tvProductPrice, tvOriginalPrice, tvDiscount;
        com.google.android.material.button.MaterialButton btnAddToCart;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgProduct = itemView.findViewById(R.id.img_product);
            tvProductTitle = itemView.findViewById(R.id.tv_product_title);
            tvRating = itemView.findViewById(R.id.tv_rating);
            tvShortDesc = itemView.findViewById(R.id.tv_short_desc);
            tvProductPrice = itemView.findViewById(R.id.tv_product_price);
            tvOriginalPrice = itemView.findViewById(R.id.tv_original_price);
            tvDiscount = itemView.findViewById(R.id.tv_discount);
            btnAddToCart = itemView.findViewById(R.id.btn_add_to_cart);
        }
    }
}
