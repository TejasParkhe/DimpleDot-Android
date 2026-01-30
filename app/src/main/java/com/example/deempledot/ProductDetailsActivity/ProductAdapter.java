package com.example.deempledot.ProductDetailsActivity;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.deempledot.R;
import com.example.deempledot.WishlistActivity.Wishlist;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ViewHolder> {

    private List<Product> productList;
    private OnProductClickListener listener;
    private Context context;
    private boolean isCartView = false;
    private DecimalFormat df = new DecimalFormat("#,##0");
    private DecimalFormat dfDecimal = new DecimalFormat("#,##0.00");

    // Cart tracking
    private List<String> cartProductIds = new ArrayList<>();
    private List<String> wishlistProductIds = new ArrayList<>();

    // Firebase references
    private DatabaseReference wishlistRef;
    private FirebaseAuth auth;

    // Interfaces
    public interface OnProductClickListener {
        void onProductClick(Product product);
        void onAddToCartClick(Product product, ImageView sourceImage);
        void onCartUpdated();
        void onWishlistUpdated(); // Added for wishlist updates
    }

    // Constructors
    public ProductAdapter(List<Product> productList, OnProductClickListener listener) {
        this.productList = productList;
        this.listener = listener;
        initFirebase();
        loadCartItems();
        loadWishlistItems();
    }

    public ProductAdapter(List<Product> productList, OnProductClickListener listener, boolean isCartView) {
        this.productList = productList;
        this.listener = listener;
        this.isCartView = isCartView;
        initFirebase();
        if (!isCartView) {
            loadCartItems();
            loadWishlistItems();
        }
    }

    private void initFirebase() {
        auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
            String userId = auth.getCurrentUser().getUid();
            wishlistRef = FirebaseDatabase.getInstance()
                    .getReference("Users")
                    .child(userId)
                    .child("Wishlist");
        }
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

        // Load product image
        loadProductImage(holder.imgProduct, product.getMainImage());

        // Bind product data
        bindProductData(holder, product, position);

        // Set click listener for entire item
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onProductClick(product);
        });

        // Set wishlist button click listener
        holder.btnLike.setOnClickListener(v -> {
            toggleWishlist(product, holder);
        });

        // Update wishlist button appearance
        updateWishlistButton(holder, product);

        // Update cart controls based on cart status
        boolean isInCart = cartProductIds.contains(product.getId());
        updateCartControls(holder, product, isInCart);
    }

    private void loadProductImage(ImageView imageView, String imageUrl) {
        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(context)
                    .load(imageUrl)
                    .placeholder(R.drawable.placeholder_image)
                    .error(R.drawable.placeholder_image)
                    .centerCrop()
                    .into(imageView);
        } else {
            imageView.setImageResource(R.drawable.placeholder_image);
        }
    }

    private void bindProductData(ViewHolder holder, Product product, int position) {
        // 1. Brand Name
        if (product.getBrandId() != null && !product.getBrandId().isEmpty()) {
            holder.tvBrandName.setText(product.getBrandId().toUpperCase());
            holder.tvBrandName.setVisibility(View.VISIBLE);
        } else {
            holder.tvBrandName.setVisibility(View.GONE);
        }

        // 2. Product Name
        holder.tvProductName.setText(product.getName());

        // 3. Net Quantity
        if (product.getSize() != null && !product.getSize().isEmpty()) {
            holder.tvNetQuantity.setText(product.getSize());
            holder.tvNetQuantity.setVisibility(View.VISIBLE);
        } else {
            holder.tvNetQuantity.setVisibility(View.GONE);
        }

        // 4. Rating
        double rating = product.getRating();
        holder.tvRating.setText(String.format("%.1f", rating));

        // Set rating visibility
        if (rating > 0) {
            holder.tvRating.setVisibility(View.VISIBLE);
        } else {
            holder.tvRating.setVisibility(View.GONE);
        }

        // 5. Review Count
        int reviewCount = product.getReviewCount();
        if (reviewCount > 0) {
            String reviewText = "(" + formatReviewCount(reviewCount) + ")";
            holder.tvReviewCount.setText(reviewText);
            holder.tvReviewCount.setVisibility(View.VISIBLE);
        } else {
            holder.tvReviewCount.setVisibility(View.GONE);
        }

        // 6. Pricing Information with Saved Amount
        double sellingPrice = product.getDiscountedPrice();
        double originalPrice = product.getOriginalPrice();
        double discountPercent = product.getDiscount();

        // Current Price (Selling Price) - in green
        holder.tvCurrentPrice.setText("₹" + df.format(sellingPrice));
        holder.tvCurrentPrice.setTextColor(Color.parseColor("#FF4081")); // Green color

        // Original Price (MRP) with strikethrough
        if (discountPercent > 0) {
            holder.tvOriginalPrice.setText("₹" + df.format(originalPrice));
            holder.tvOriginalPrice.setPaintFlags(
                    holder.tvOriginalPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
            );
            holder.tvOriginalPrice.setVisibility(View.VISIBLE);

            // Discount Badge
            holder.tvDiscountBadge.setText((int) discountPercent + "% OFF");
            holder.tvDiscountBadge.setVisibility(View.VISIBLE);

            // Calculate and show saved amount
            double savedAmount = originalPrice - sellingPrice;
            if (savedAmount > 0) {
                holder.tvYouSaveBadge.setText("Save ₹" + df.format(savedAmount));
                holder.tvYouSaveBadge.setVisibility(View.VISIBLE);
            } else {
                holder.tvYouSaveBadge.setVisibility(View.GONE);
            }
        } else {
            holder.tvOriginalPrice.setVisibility(View.GONE);
            holder.tvDiscountBadge.setVisibility(View.GONE);
            holder.tvYouSaveBadge.setVisibility(View.GONE);
        }
    }

    private String formatReviewCount(int count) {
        if (count >= 1000000) {
            return String.format("%.1fM", count / 1000000.0);
        } else if (count >= 1000) {
            return String.format("%.1fK", count / 1000.0);
        } else {
            return String.valueOf(count);
        }
    }

    private void updateWishlistButton(ViewHolder holder, Product product) {
        boolean isInWishlist = wishlistProductIds.contains(product.getId());

        if (isInWishlist) {
            holder.btnLike.setImageResource(R.drawable.ic_favorite);
            holder.btnLike.setColorFilter(Color.RED);
        } else {
            holder.btnLike.setImageResource(R.drawable.ic_favorite_outline);
            holder.btnLike.setColorFilter(ContextCompat.getColor(context, R.color.material_on_surface_variant));
        }
    }

    private void toggleWishlist(Product product, ViewHolder holder) {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(context, "Please login to add to wishlist", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean isInWishlist = wishlistProductIds.contains(product.getId());

        if (isInWishlist) {
            // Remove from wishlist
            wishlistRef.child(product.getId()).removeValue()
                    .addOnSuccessListener(aVoid -> {
                        wishlistProductIds.remove(product.getId());
                        updateWishlistButton(holder, product);
                        Toast.makeText(context, "Removed from wishlist", Toast.LENGTH_SHORT).show();
                        if (listener != null) listener.onWishlistUpdated();
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(context, "Failed to remove from wishlist", Toast.LENGTH_SHORT).show();
                    });
        } else {
            // Add to wishlist
            Wishlist wishlistItem = new Wishlist(
                    product.getId(),
                    product.getName(),
                    product.getMainImage(),
                    product.getOriginalPrice(),
                    product.getDiscount()
            );

            wishlistRef.child(product.getId()).setValue(wishlistItem)
                    .addOnSuccessListener(aVoid -> {
                        wishlistProductIds.add(product.getId());
                        updateWishlistButton(holder, product);
                        Toast.makeText(context, "Added to wishlist", Toast.LENGTH_SHORT).show();
                        if (listener != null) listener.onWishlistUpdated();
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(context, "Failed to add to wishlist", Toast.LENGTH_SHORT).show();
                    });
        }
    }

    private void updateCartControls(ViewHolder holder, Product product, boolean isInCart) {
        if (isInCart) {
            // Show quantity controls
            holder.btnAddToCart.setVisibility(View.GONE);
            holder.layoutQuantityControls.setVisibility(View.VISIBLE);

            // Load current quantity
            loadCartQuantity(product.getId(), holder.tvQuantity);

            // Set quantity button listeners
            holder.btnIncrease.setOnClickListener(v -> {
                updateCartQuantity(product.getId(), holder.tvQuantity, true);
            });

            holder.btnDecrease.setOnClickListener(v -> {
                updateCartQuantity(product.getId(), holder.tvQuantity, false);
            });
        } else {
            // Show "ADD TO CART" button
            holder.btnAddToCart.setVisibility(View.VISIBLE);
            holder.layoutQuantityControls.setVisibility(View.GONE);

            holder.btnAddToCart.setOnClickListener(v -> {
                addToCart(product);
                cartProductIds.add(product.getId());
                notifyItemChanged(holder.getAdapterPosition());

                if (listener != null) {
                    listener.onAddToCartClick(product, holder.imgProduct);
                    listener.onCartUpdated();
                }
            });
        }
    }

    // --- FIREBASE METHODS ---

    private void loadCartItems() {
        if (auth.getCurrentUser() == null) return;

        String userId = auth.getCurrentUser().getUid();
        DatabaseReference cartRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(userId)
                .child("Cart");

        cartRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                cartProductIds.clear();
                for (DataSnapshot item : snapshot.getChildren()) {
                    cartProductIds.add(item.getKey());
                }
                notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // Log error if needed
            }
        });
    }

    private void loadWishlistItems() {
        if (auth.getCurrentUser() == null || wishlistRef == null) return;

        wishlistRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                wishlistProductIds.clear();
                for (DataSnapshot item : snapshot.getChildren()) {
                    wishlistProductIds.add(item.getKey());
                }
                notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // Log error if needed
            }
        });
    }

    private void loadCartQuantity(String productId, TextView quantityView) {
        if (auth.getCurrentUser() == null) return;

        String userId = auth.getCurrentUser().getUid();
        DatabaseReference cartRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(userId)
                .child("Cart")
                .child(productId);

        cartRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Product product = snapshot.getValue(Product.class);
                    if (product != null) {
                        quantityView.setText(String.valueOf(product.getQuantity()));
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // Handle error
            }
        });
    }

    private void updateCartQuantity(String productId, TextView quantityView, boolean increase) {
        if (auth.getCurrentUser() == null) return;

        String userId = auth.getCurrentUser().getUid();
        DatabaseReference cartRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(userId)
                .child("Cart")
                .child(productId);

        cartRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Product product = snapshot.getValue(Product.class);
                    if (product != null) {
                        if (increase) {
                            product.incrementQuantity();
                        } else {
                            if (product.getQuantity() > 1) {
                                product.decrementQuantity();
                            } else {
                                // Remove from cart if quantity becomes 0
                                cartRef.removeValue();
                                cartProductIds.remove(productId);
                                notifyDataSetChanged();
                                if (listener != null) listener.onCartUpdated();
                                return;
                            }
                        }
                        cartRef.setValue(product);
                        quantityView.setText(String.valueOf(product.getQuantity()));
                        if (listener != null) listener.onCartUpdated();
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(context, "Failed to update cart", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void addToCart(Product product) {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(context, "Please login to add to cart", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = auth.getCurrentUser().getUid();
        DatabaseReference cartRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(userId)
                .child("Cart")
                .child(product.getId());

        cartRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Product existingProduct = snapshot.getValue(Product.class);
                    if (existingProduct != null) {
                        existingProduct.incrementQuantity();
                        cartRef.setValue(existingProduct);
                        Toast.makeText(context, "Quantity increased", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    product.setQuantity(1);
                    cartRef.setValue(product);
                    Toast.makeText(context, "Added to cart", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(context, "Failed to add to cart", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public int getItemCount() {
        return productList != null ? productList.size() : 0;
    }

    // --- VIEW HOLDER ---
    public static class ViewHolder extends RecyclerView.ViewHolder {

        // Image
        ImageView imgProduct;
        ImageView btnLike; // Wishlist heart button

        // Product Info
        TextView tvBrandName;
        TextView tvProductName;
        TextView tvNetQuantity;
        TextView tvRating;
        TextView tvReviewCount;
        TextView tvDiscountBadge;

        // Pricing
        TextView tvCurrentPrice;
        TextView tvOriginalPrice;
        TextView tvYouSaveBadge; // Saved amount badge

        // Cart Controls
        MaterialButton btnAddToCart;
        LinearLayout layoutQuantityControls;
        TextView tvQuantity;
        TextView btnIncrease;
        TextView btnDecrease;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            // Initialize all views
            imgProduct = itemView.findViewById(R.id.img_product);
            btnLike = itemView.findViewById(R.id.btn_like); // Wishlist button

            // Product Info
            tvBrandName = itemView.findViewById(R.id.tv_brand_name);
            tvProductName = itemView.findViewById(R.id.tv_product_name);
            tvNetQuantity = itemView.findViewById(R.id.tv_net_quantity);
            tvRating = itemView.findViewById(R.id.tv_rating);
            tvReviewCount = itemView.findViewById(R.id.tv_review_count);
            tvDiscountBadge = itemView.findViewById(R.id.tv_discount_badge);

            // Pricing
            tvCurrentPrice = itemView.findViewById(R.id.tv_current_price);
            tvOriginalPrice = itemView.findViewById(R.id.tv_original_price);
            tvYouSaveBadge = itemView.findViewById(R.id.tv_you_save_badge); // Saved amount badge

            // Cart Controls
            btnAddToCart = itemView.findViewById(R.id.btn_add_to_cart);
            layoutQuantityControls = itemView.findViewById(R.id.layout_quantity_controls);
            tvQuantity = itemView.findViewById(R.id.tv_quantity);
            btnIncrease = itemView.findViewById(R.id.btn_increase);
            btnDecrease = itemView.findViewById(R.id.btn_decrease);
        }
    }

    // --- HELPER METHODS ---

    public void updateProductList(List<Product> newList) {
        productList.clear();
        productList.addAll(newList);
        notifyDataSetChanged();
    }

    public void clearData() {
        productList.clear();
        cartProductIds.clear();
        wishlistProductIds.clear();
        notifyDataSetChanged();
    }

    public Product getProductAtPosition(int position) {
        if (position >= 0 && position < productList.size()) {
            return productList.get(position);
        }
        return null;
    }
}