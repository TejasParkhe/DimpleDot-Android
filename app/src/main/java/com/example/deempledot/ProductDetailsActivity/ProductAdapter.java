package com.example.deempledot.ProductDetailsActivity;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.deempledot.R;
import com.example.deempledot.WishlistActivity.Wishlist;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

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

    // Constructor for Cart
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
        DecimalFormat df = new DecimalFormat("#.##");

        // --- IMAGE LOADING ---
        String imageUrl = product.getMainImage();
        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(context)
                    .load(imageUrl)
                    .placeholder(R.drawable.placeholder_image)
                    .error(R.drawable.placeholder_image)
                    .centerCrop()
                    .into(holder.imgProduct);
        } else {
            holder.imgProduct.setImageResource(R.drawable.placeholder_image);
        }

        holder.tvProductTitle.setText(product.getName());

        if (isCartView) {
            handleCartBinding(holder, product, df);
        } else {
            // --- PRODUCT LIST VIEW ---

            // 1. Short Description
            if (holder.tvShortDesc != null) {
                holder.tvShortDesc.setText(product.getShortDescription());
                holder.tvShortDesc.setVisibility(View.VISIBLE);
            }

            // 2. REVERSED: Price & Discount Logic
            if (product.getDiscount() > 0) {
                // Show selling price (which is already discounted)
                holder.tvProductPrice.setText("₹" + df.format(product.getDiscountedPrice()));

                // Show calculated "original/cut price" with strikethrough
                holder.tvOriginalPrice.setText("₹" + df.format(product.getOriginalPrice()));
                holder.tvOriginalPrice.setVisibility(View.VISIBLE);
                holder.tvOriginalPrice.setPaintFlags(holder.tvOriginalPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);

                // Show discount percentage
                // Cast to (int) to remove decimal
                holder.tvDiscount.setText((int) product.getDiscount() + "%");
                holder.tvDiscount.setVisibility(View.VISIBLE);

                if (holder.cardDiscount != null) holder.cardDiscount.setVisibility(View.VISIBLE);
            } else {
                // No discount, show only selling price
                holder.tvProductPrice.setText("₹" + df.format(product.getPrice()));
                holder.tvOriginalPrice.setVisibility(View.GONE);
                holder.tvDiscount.setVisibility(View.GONE);
                if (holder.cardDiscount != null) holder.cardDiscount.setVisibility(View.GONE);
            }

            // 3. Wishlist Heart Logic
            if (holder.btnWishlistImageView != null) {
                updateHeartIcon(holder.btnWishlistImageView, false);
                checkIfInWishlist(product.getId(), holder.btnWishlistImageView);

                holder.btnWishlistImageView.setOnClickListener(v -> {
                    boolean isCurrentlyLiked = "true".equals(holder.btnWishlistImageView.getTag());
                    updateHeartIcon(holder.btnWishlistImageView, !isCurrentlyLiked);
                    toggleWishlist(product, holder.btnWishlistImageView);
                });
            }

            // 4. Add to Cart Button
            holder.btnAddToCart.setOnClickListener(v -> addToCart(product));
        }

        // Global Click
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onProductClick(product);
        });
    }

    private void handleCartBinding(ViewHolder holder, Product product, DecimalFormat df) {
        // In cart view, show selling price per item
        double itemPrice = product.getDiscountedPrice();
        double itemTotal = itemPrice * product.getQuantity();

        holder.tvProductPrice.setText("₹" + df.format(itemPrice));
        holder.tvItemTotal.setText("₹" + df.format(itemTotal));
        holder.tvQuantity.setText(String.valueOf(product.getQuantity()));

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

        holder.btnRemove.setOnClickListener(v -> removeFromCart(product));
    }

    // --- Helper: Visual Heart Toggle ---
    private void updateHeartIcon(ImageView view, boolean isLiked) {
        if (isLiked) {
            view.setImageResource(R.drawable.ic_favorite);
            view.setColorFilter(Color.RED);
            view.setTag("true");
        } else {
            view.setImageResource(R.drawable.ic_favorite_outline);
            view.setColorFilter(ContextCompat.getColor(context, R.color.material_on_surface_variant));
            view.setTag("false");
        }
    }

    // --- Helper: Check Initial Wishlist State ---
    private void checkIfInWishlist(String productId, ImageView view) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) return;

        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("Users")
                .child(auth.getCurrentUser().getUid()).child("Wishlist").child(productId);

        ref.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    updateHeartIcon(view, true);
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void toggleWishlist(Product product, ImageView view) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) {
            Toast.makeText(context, "Login to use Wishlist", Toast.LENGTH_SHORT).show();
            updateHeartIcon(view, false);
            return;
        }

        String userId = auth.getCurrentUser().getUid();
        DatabaseReference wishlistRef = FirebaseDatabase.getInstance()
                .getReference("Users").child(userId).child("Wishlist").child(product.getId());

        wishlistRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    wishlistRef.removeValue();
                    updateHeartIcon(view, false);
                    Toast.makeText(context, "Removed from Wishlist", Toast.LENGTH_SHORT).show();
                } else {
                    // Pass the original price to Wishlist
                    Wishlist wishlistItem = new Wishlist(
                            product.getId(),
                            product.getName(),
                            product.getMainImage(),
                            product.getOriginalPrice(), // Use original price
                            product.getDiscount()
                    );
                    wishlistRef.setValue(wishlistItem);
                    updateHeartIcon(view, true);
                    Toast.makeText(context, "Added to Wishlist", Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void addToCart(Product product) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) {
            Toast.makeText(context, "Please login", Toast.LENGTH_SHORT).show();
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
                        existingProduct.setQuantity(existingProduct.getQuantity() + 1);
                        cartRef.setValue(existingProduct);
                    }
                } else {
                    product.setQuantity(1);
                    cartRef.setValue(product);
                }
                Toast.makeText(context, "Added to cart", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) { }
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

    // --- ViewHolder ---
    public class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgProduct;
        TextView tvProductTitle, tvShortDesc, tvProductPrice, tvOriginalPrice, tvDiscount, tvRating;
        View cardDiscount;

        // Cart Views
        TextView tvQuantity, tvItemTotal;
        View btnIncrease, btnDecrease, btnRemove;

        // Action Buttons
        View btnAddToCart;
        ImageView btnWishlistImageView;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgProduct = itemView.findViewById(R.id.img_product);
            tvProductTitle = itemView.findViewById(R.id.tv_product_title);

            if (isCartView) {
                // Cart Binding
                tvProductPrice = itemView.findViewById(R.id.tv_product_price);
                tvQuantity = itemView.findViewById(R.id.tv_quantity);
                tvItemTotal = itemView.findViewById(R.id.tv_item_total);
                btnIncrease = itemView.findViewById(R.id.btn_increase);
                btnDecrease = itemView.findViewById(R.id.btn_decrease);
                btnRemove = itemView.findViewById(R.id.btn_remove);
            } else {
                // Product List Binding
                tvShortDesc = itemView.findViewById(R.id.tv_short_desc);
                tvProductPrice = itemView.findViewById(R.id.tv_product_price);
                tvOriginalPrice = itemView.findViewById(R.id.tv_original_price);
                tvDiscount = itemView.findViewById(R.id.tv_discount);
                cardDiscount = itemView.findViewById(R.id.card_discount);

                btnAddToCart = itemView.findViewById(R.id.btn_add_to_cart);
                btnWishlistImageView = itemView.findViewById(R.id.btn_wishlist);
            }
        }
    }
}