package com.example.deempledot.WishlistActivity;

import android.content.Context;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.deempledot.ProductDetailsActivity.Product;
import com.example.deempledot.R;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.DecimalFormat;
import java.util.List;

public class WishlistAdapter extends RecyclerView.Adapter<WishlistAdapter.ViewHolder> {

    private Context context;
    private List<Wishlist> wishlistItems;
    private OnWishlistActionListener listener;

    public interface OnWishlistActionListener {
        void onItemRemoved(); // Notify activity to check if list is empty
    }

    public WishlistAdapter(Context context, List<Wishlist> wishlistItems, OnWishlistActionListener listener) {
        this.context = context;
        this.wishlistItems = wishlistItems;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_wishlist_product, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Wishlist item = wishlistItems.get(position);
        DecimalFormat df = new DecimalFormat("#,##0.00");

        // Bind Data
        holder.tvName.setText(item.getName());

        // Price Logic
        double originalPrice = item.getPrice();
        double discount = item.getDiscount();
        double discountedPrice = originalPrice - (originalPrice * discount / 100);

        holder.tvPrice.setText("₹" + df.format(discountedPrice));

        if (discount > 0) {
            holder.tvOriginal.setText("₹" + df.format(originalPrice));
            holder.tvOriginal.setPaintFlags(holder.tvOriginal.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            holder.tvOriginal.setVisibility(View.VISIBLE);
        } else {
            holder.tvOriginal.setVisibility(View.GONE);
        }

        // Image
        Glide.with(context)
                .load(item.getImageUrl())
                .placeholder(R.drawable.ic_product_default)
                .into(holder.imgProduct);

        // Move to Cart Logic
        holder.btnAddToCart.setOnClickListener(v -> moveToCart(item, position));

        // Delete Logic (Icon Click)
        holder.btnDelete.setOnClickListener(v -> removeItem(position));
    }

    private void moveToCart(Wishlist item, int position) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) return;

        String uid = auth.getCurrentUser().getUid();
        DatabaseReference cartRef = FirebaseDatabase.getInstance().getReference("Users").child(uid).child("Cart");

        // 1. Create product object
        Product cartProduct = new Product();
        cartProduct.setId(item.getProductId());
        cartProduct.setName(item.getName());
        cartProduct.setPrice(item.getPrice());
        cartProduct.setDiscount(item.getDiscount());
        cartProduct.setQuantity(1); // Ensure quantity is initialized

        // 2. FIX: Initialize and set the Images object so Glide can find the URL
        Product.Images images = new Product.Images();
        images.setMain(item.getImageUrl()); // Map the wishlist image back to 'main'
        cartProduct.setImages(images);

        // 3. Save to Firebase
        cartRef.child(item.getProductId()).setValue(cartProduct).addOnSuccessListener(aVoid -> {
            Toast.makeText(context, "Moved to Cart", Toast.LENGTH_SHORT).show();
            removeItem(position);
        }).addOnFailureListener(e -> {
            Toast.makeText(context, "Failed to move: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }
    // Helper to remove item from Firebase and List
    public void removeItem(int position) {
        if (position >= 0 && position < wishlistItems.size()) {
            Wishlist item = wishlistItems.get(position);
            FirebaseAuth auth = FirebaseAuth.getInstance();

            if(auth.getCurrentUser() != null) {
                DatabaseReference ref = FirebaseDatabase.getInstance().getReference("Users")
                        .child(auth.getCurrentUser().getUid())
                        .child("Wishlist")
                        .child(item.getProductId());

                ref.removeValue(); // Remove from DB
            }

            wishlistItems.remove(position);
            notifyItemRemoved(position);
            notifyItemRangeChanged(position, wishlistItems.size());

            if (listener != null) listener.onItemRemoved();
        }
    }

    @Override
    public int getItemCount() {
        return wishlistItems.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgProduct, btnDelete;
        TextView tvName, tvPrice, tvOriginal;
        MaterialButton btnAddToCart;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgProduct = itemView.findViewById(R.id.imgProduct);
            tvName = itemView.findViewById(R.id.tvProductName);
            tvPrice = itemView.findViewById(R.id.tvPrice);
            tvOriginal = itemView.findViewById(R.id.tvOriginalPrice);
            btnDelete = itemView.findViewById(R.id.btnDelete);
            btnAddToCart = itemView.findViewById(R.id.btnAddToCart);
        }
    }
}