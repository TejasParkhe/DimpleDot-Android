package com.example.deempledot.ProductDetailsActivity;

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
import com.example.deempledot.R;
import com.example.deempledot.WishlistActivity.Wishlist;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.DecimalFormat;
import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ViewHolder> {

    private List<Product> productList;
    private OnProductClickListener listener;
    private Context context;
    private boolean isCartView = false;
    private OnCartUpdateListener cartUpdateListener;

    public interface OnProductClickListener {
        void onProductClick(Product product);
    }

    public interface OnCartUpdateListener {
        void onCartUpdated();
    }

    public ProductAdapter(List<Product> productList, OnProductClickListener listener) {
        this.productList = productList;
        this.listener = listener;
    }

    public ProductAdapter(List<Product> productList, OnProductClickListener listener,
                          boolean isCartView, OnCartUpdateListener cartUpdateListener) {
        this.productList = productList;
        this.listener = listener;
        this.isCartView = isCartView;
        this.cartUpdateListener = cartUpdateListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        int layoutRes = isCartView ? R.layout.item_cart_product : R.layout.item_products;
        View view = LayoutInflater.from(context).inflate(layoutRes, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Product product = productList.get(position);

        // Load product image
        String imageUrl = product.getMainImage();
        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(context)
                    .load(imageUrl)
                    .placeholder(R.drawable.placeholder_image)
                    .error(R.drawable.placeholder_image)
                    .into(holder.imgProduct);
        } else {
            holder.imgProduct.setImageResource(R.drawable.placeholder_image);
        }

        holder.tvProductTitle.setText(product.getName());

        if (isCartView) {
            // Cart item layout
            DecimalFormat df = new DecimalFormat("#.##");
            double itemTotal = product.getTotalPrice();

            holder.tvProductPrice.setText("₹" + df.format(product.getDiscountedPrice()));
            holder.tvItemTotal.setText("₹" + df.format(itemTotal));
            holder.tvQuantity.setText(String.valueOf(product.getQuantity()));

            // Quantity button listeners
            holder.btnIncrease.setOnClickListener(v -> {
                product.incrementQuantity();
                holder.tvQuantity.setText(String.valueOf(product.getQuantity()));
                updateCartItem(product);
            });

            holder.btnDecrease.setOnClickListener(v -> {
                if (product.getQuantity() > 1) {
                    product.decrementQuantity();
                    holder.tvQuantity.setText(String.valueOf(product.getQuantity()));
                    updateCartItem(product);
                } else {
                    removeFromCart(product);
                }
            });

            holder.btnRemove.setOnClickListener(v -> {
                removeFromCart(product);
            });

        } else {
            // Product list layout
            holder.tvRating.setText(String.format("%.1f ⭐ (%d)", product.getRating(), product.getReviewCount()));
            holder.tvShortDesc.setText(product.getShortDescription());

            DecimalFormat df = new DecimalFormat("#.##");
            double discountedPrice = product.getDiscountedPrice();
            holder.tvProductPrice.setText("₹" + df.format(discountedPrice));

            if (product.getDiscount() > 0) {
                holder.tvOriginalPrice.setText("₹" + df.format(product.getPrice()));
                holder.tvOriginalPrice.setVisibility(View.VISIBLE);
                holder.tvOriginalPrice.setPaintFlags(holder.tvOriginalPrice.getPaintFlags() |
                        android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
                holder.tvDiscount.setText(product.getDiscount() + "% OFF");
                holder.tvDiscount.setVisibility(View.VISIBLE);
            } else {
                holder.tvOriginalPrice.setVisibility(View.GONE);
                holder.tvDiscount.setVisibility(View.GONE);
            }

            // Add to cart button listener
            holder.btnAddToCart.setOnClickListener(v -> {
                addToCart(product);
            });

            // Wishlist button listener
            if (holder.btnWishlist != null) {
                holder.btnWishlist.setOnClickListener(v -> {
                    toggleWishlist(product);
                });
            }
        }

        // Item click listener
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onProductClick(product);
            }
        });
    }

    private void toggleWishlist(Product product) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) {
            Toast.makeText(context, "Please login to add to wishlist", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = auth.getCurrentUser().getUid();
        DatabaseReference wishlistRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(userId)
                .child("Wishlist")
                .child(product.getId());

        // Check if already in wishlist
        wishlistRef.addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
            @Override
            public void onDataChange(@NonNull com.google.firebase.database.DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // Remove from wishlist
                    wishlistRef.removeValue().addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(context, "Removed from wishlist", Toast.LENGTH_SHORT).show();
                        }
                    });
                } else {
                    // Add to wishlist
                    Wishlist wishlistItem = new Wishlist(
                            product.getId(),
                            product.getName(),
                            product.getMainImage(),
                            product.getPrice(),
                            product.getDiscount()
                    );
                    wishlistRef.setValue(wishlistItem).addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(context, "Added to wishlist", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }

            @Override
            public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {
                Toast.makeText(context, "Failed to update wishlist", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void addToCart(Product product) {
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
                .child(product.getId());

        // Check if item already exists in cart
        cartRef.addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
            @Override
            public void onDataChange(@NonNull com.google.firebase.database.DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // Update quantity
                    Product existingProduct = snapshot.getValue(Product.class);
                    if (existingProduct != null) {
                        existingProduct.setQuantity(existingProduct.getQuantity() + 1);
                        cartRef.setValue(existingProduct);
                    }
                } else {
                    // Add new item
                    product.setQuantity(1);
                    cartRef.setValue(product);
                }
                Toast.makeText(context, product.getName() + " added to cart", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {
                Toast.makeText(context, "Failed to add to cart", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateCartItem(Product product) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) return;

        String userId = auth.getCurrentUser().getUid();
        DatabaseReference cartRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(userId)
                .child("Cart")
                .child(product.getId());

        cartRef.setValue(product);

        if (cartUpdateListener != null) {
            cartUpdateListener.onCartUpdated();
        }
    }

    private void removeFromCart(Product product) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) return;

        String userId = auth.getCurrentUser().getUid();
        DatabaseReference cartRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(userId)
                .child("Cart")
                .child(product.getId());

        cartRef.removeValue().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(context, product.getName() + " removed from cart", Toast.LENGTH_SHORT).show();
                if (cartUpdateListener != null) {
                    cartUpdateListener.onCartUpdated();
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return productList.size();
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgProduct;
        TextView tvProductTitle, tvRating, tvShortDesc, tvProductPrice, tvOriginalPrice, tvDiscount;
        TextView tvQuantity, tvItemTotal; // For cart view
        com.google.android.material.button.MaterialButton btnAddToCart;
        com.google.android.material.button.MaterialButton btnIncrease, btnDecrease, btnRemove;
        com.google.android.material.button.MaterialButton btnWishlist;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgProduct = itemView.findViewById(R.id.img_product);
            tvProductTitle = itemView.findViewById(R.id.tv_product_title);

            if (isCartView) {
                tvProductPrice = itemView.findViewById(R.id.tv_product_price);
                tvQuantity = itemView.findViewById(R.id.tv_quantity);
                tvItemTotal = itemView.findViewById(R.id.tv_item_total);
                btnIncrease = itemView.findViewById(R.id.btn_increase);
                btnDecrease = itemView.findViewById(R.id.btn_decrease);
                btnRemove = itemView.findViewById(R.id.btn_remove);
            } else {
                tvRating = itemView.findViewById(R.id.tv_rating);
                tvShortDesc = itemView.findViewById(R.id.tv_short_desc);
                tvProductPrice = itemView.findViewById(R.id.tv_product_price);
                tvOriginalPrice = itemView.findViewById(R.id.tv_original_price);
                tvDiscount = itemView.findViewById(R.id.tv_discount);
                btnAddToCart = itemView.findViewById(R.id.btn_add_to_cart);
                btnWishlist = itemView.findViewById(R.id.btn_wishlist); // Initialize wishlist button
            }
        }
    }
}