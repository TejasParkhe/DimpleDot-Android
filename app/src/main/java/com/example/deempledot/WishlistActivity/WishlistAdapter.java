package com.example.deempledot.WishlistActivity;



import android.content.Context;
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
import com.example.deempledot.ProductDetailsActivity.ProductDetailsActivity;
import com.example.deempledot.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.DecimalFormat;
import java.util.List;

public class WishlistAdapter extends RecyclerView.Adapter<WishlistAdapter.ViewHolder> {

    private List<Wishlist> wishlistItems;
    private Context context;
    private OnWishlistUpdateListener listener;

    public interface OnWishlistUpdateListener {
        void onWishlistUpdated();
    }

    public WishlistAdapter(List<Wishlist> wishlistItems, OnWishlistUpdateListener listener) {
        this.wishlistItems = wishlistItems;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        View view = LayoutInflater.from(context).inflate(R.layout.item_wishlist_product, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Wishlist wishlistItem = wishlistItems.get(position);

        // Load product image
        if (wishlistItem.getImageUrl() != null && !wishlistItem.getImageUrl().isEmpty()) {
            Glide.with(context)
                    .load(wishlistItem.getImageUrl())
                    .placeholder(R.drawable.placeholder_image)
                    .error(R.drawable.placeholder_image)
                    .into(holder.imgProduct);
        } else {
            holder.imgProduct.setImageResource(R.drawable.placeholder_image);
        }

        holder.tvProductTitle.setText(wishlistItem.getName());

        DecimalFormat df = new DecimalFormat("#.##");
        double discountedPrice = wishlistItem.getDiscountedPrice();
        holder.tvPrice.setText("₹" + df.format(discountedPrice));

        if (wishlistItem.getDiscount() > 0) {
            holder.tvOriginalPrice.setText("₹" + df.format(wishlistItem.getPrice()));
            holder.tvOriginalPrice.setVisibility(View.VISIBLE);
            holder.tvOriginalPrice.setPaintFlags(
                    holder.tvOriginalPrice.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
        } else {
            holder.tvOriginalPrice.setVisibility(View.GONE);
        }

        // Remove from wishlist
        holder.btnRemove.setOnClickListener(v -> {
            removeFromWishlist(wishlistItem.getProductId());
        });

        // Add to cart
        holder.btnAddToCart.setOnClickListener(v -> {
            addToCartFromWishlist(wishlistItem);
        });

        // Open product details
        holder.itemView.setOnClickListener(v -> {
            openProductDetails(wishlistItem.getProductId());
        });
    }

    private void removeFromWishlist(String productId) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) return;

        String userId = auth.getCurrentUser().getUid();
        DatabaseReference wishlistRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(userId)
                .child("Wishlist")
                .child(productId);

        wishlistRef.removeValue().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(context, "Removed from wishlist", Toast.LENGTH_SHORT).show();
                if (listener != null) {
                    listener.onWishlistUpdated();
                }
            }
        });
    }

    private void addToCartFromWishlist(Wishlist wishlistItem) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) {
            Toast.makeText(context, "Please login to add items to cart", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = auth.getCurrentUser().getUid();
        DatabaseReference cartRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(userId)
                .child("Cart")
                .child(wishlistItem.getProductId());

        // Create product object from wishlist item
        Product product = new Product();
        product.setId(wishlistItem.getProductId());
        product.setName(wishlistItem.getName());
        product.setPrice(wishlistItem.getPrice());
        product.setDiscount(wishlistItem.getDiscount());
        product.setQuantity(1);

        // Check if item already exists in cart
        cartRef.addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
            @Override
            public void onDataChange(@NonNull com.google.firebase.database.DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Product existingProduct = snapshot.getValue(Product.class);
                    if (existingProduct != null) {
                        existingProduct.setQuantity(existingProduct.getQuantity() + 1);
                        cartRef.setValue(existingProduct);
                    }
                } else {
                    cartRef.setValue(product);
                }
                Toast.makeText(context, "Added to cart", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {
                Toast.makeText(context, "Failed to add to cart", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void openProductDetails(String productId) {
        android.content.Intent intent = new android.content.Intent(context,
                com.example.deempledot.ProductDetailsActivity.ProductDetailsActivity.class);
        intent.putExtra("productId", productId);
        context.startActivity(intent);
    }

    @Override
    public int getItemCount() {
        return wishlistItems.size();
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgProduct;
        TextView tvProductTitle, tvPrice, tvOriginalPrice;
        com.google.android.material.button.MaterialButton btnRemove, btnAddToCart;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgProduct = itemView.findViewById(R.id.img_product);
            tvProductTitle = itemView.findViewById(R.id.tv_product_title);
            tvPrice = itemView.findViewById(R.id.tv_price);
            tvOriginalPrice = itemView.findViewById(R.id.tv_original_price);
            btnRemove = itemView.findViewById(R.id.btn_remove);
            btnAddToCart = itemView.findViewById(R.id.btn_add_to_cart);
        }
    }
}
