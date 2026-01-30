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
    private OnCartUpdateListener cartUpdateListener;

    // New: Cart items map to track which products are in cart
    private List<String> cartProductIds = new ArrayList<>();

    // --- UPDATED INTERFACES ---
    public interface OnProductClickListener {
        void onProductClick(Product product);

        // NEW: This triggers the flying animation
        void onAddToCartClick(Product product, ImageView sourceImage);

        // NEW: For quantity changes
        void onCartUpdated();
    }

    public interface OnCartUpdateListener {
        void onCartUpdated();
    }

    // --- CONSTRUCTORS ---

    // Standard Constructor (Product List / Related Products)
    public ProductAdapter(List<Product> productList, OnProductClickListener listener) {
        this.productList = productList;
        this.listener = listener;
        loadCartItems(); // Load cart items on initialization
    }

    // Cart Constructor
    public ProductAdapter(List<Product> productList, OnProductClickListener listener,
                          boolean isCartView, OnCartUpdateListener cartUpdateListener) {
        this.productList = productList;
        this.listener = listener;
        this.isCartView = isCartView;
        this.cartUpdateListener = cartUpdateListener;
        if (!isCartView) {
            loadCartItems(); // Load cart items for product list view
        }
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

        // --- 1. IMAGE LOADING (Common for both views) ---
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

        // --- 2. VIEW SPECIFIC LOGIC ---
        if (isCartView) {
            handleCartBinding(holder, product, df);
        } else {
            handleProductListBinding(holder, product, df, position);
        }

        // --- 3. GLOBAL ITEM CLICK ---
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onProductClick(product);
        });
    }

    // --- LOGIC FOR PRODUCT LIST (Grid/Home) ---
    private void handleProductListBinding(ViewHolder holder, Product product, DecimalFormat df, int position) {
        // Short Description
        if (holder.tvShortDesc != null) {
            holder.tvShortDesc.setText(product.getShortDescription());
            holder.tvShortDesc.setVisibility(View.VISIBLE);
        }

        // Price & Discount Logic
        if (product.getDiscount() > 0) {
            // Selling Price
            holder.tvProductPrice.setText("₹" + df.format(product.getDiscountedPrice()));

            // Original Price (Strikethrough)
            holder.tvOriginalPrice.setText("₹" + df.format(product.getOriginalPrice()));
            holder.tvOriginalPrice.setVisibility(View.VISIBLE);
            holder.tvOriginalPrice.setPaintFlags(holder.tvOriginalPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);

            // Discount Badge
            holder.tvDiscount.setText((int) product.getDiscount() + "%");
            holder.tvDiscount.setVisibility(View.VISIBLE);

            if (holder.cardDiscount != null) holder.cardDiscount.setVisibility(View.VISIBLE);
        } else {
            // No Discount
            holder.tvProductPrice.setText("₹" + df.format(product.getPrice()));
            holder.tvOriginalPrice.setVisibility(View.GONE);
            holder.tvDiscount.setVisibility(View.GONE);
            if (holder.cardDiscount != null) holder.cardDiscount.setVisibility(View.GONE);
        }

        // Wishlist Logic
        if (holder.btnWishlistImageView != null) {
            updateHeartIcon(holder.btnWishlistImageView, false);
            checkIfInWishlist(product.getId(), holder.btnWishlistImageView);
        }

        // Check if product is in cart
        boolean isInCart = cartProductIds.contains(product.getId());

        if (isInCart) {
            // Show quantity controls
            holder.btnAddToCart.setVisibility(View.GONE);
            holder.layoutQuantityControls.setVisibility(View.VISIBLE);

            // Get current quantity from Firebase
            loadCartQuantity(product.getId(), holder.tvQuantity);

            // Set up quantity button listeners
            holder.btnIncreaseList.setOnClickListener(v -> {
                updateCartQuantity(product.getId(), holder.tvQuantity, true);
            });

            holder.btnDecreaseList.setOnClickListener(v -> {
                updateCartQuantity(product.getId(), holder.tvQuantity, false);
            });

        } else {
            // Show add to cart button
            holder.btnAddToCart.setVisibility(View.VISIBLE);
            holder.layoutQuantityControls.setVisibility(View.GONE);

            // --- ADD TO CART CLICK (With Animation) ---
            holder.btnAddToCart.setOnClickListener(v -> {
                // 1. Add to Firebase
                addToCart(product);

                // 2. Update UI to show quantity controls
                cartProductIds.add(product.getId());
                notifyItemChanged(holder.getAdapterPosition());

                // 3. Trigger Animation Callback
                if (listener != null) {
                    // Pass the product image view as the starting point for the animation
                    listener.onAddToCartClick(product, holder.imgProduct);
                }

                // 4. Notify cart updated
                if (listener != null) {
                    listener.onCartUpdated();
                }
            });
        }

        // Update wishlist click listener
        if (holder.btnWishlistImageView != null) {
            holder.btnWishlistImageView.setOnClickListener(v -> {
                boolean isCurrentlyLiked = "true".equals(holder.btnWishlistImageView.getTag());
                updateHeartIcon(holder.btnWishlistImageView, !isCurrentlyLiked);
                toggleWishlist(product, holder.btnWishlistImageView);
            });
        }
    }

    // --- LOGIC FOR CART SCREEN ---
    private void handleCartBinding(ViewHolder holder, Product product, DecimalFormat df) {
        double itemPrice = product.getDiscountedPrice();
        double itemTotal = itemPrice * product.getQuantity();

        holder.tvProductPrice.setText("₹" + df.format(itemPrice));
        holder.tvItemTotal.setText("₹" + df.format(itemTotal));
        holder.tvQuantityCart.setText(String.valueOf(product.getQuantity()));

        holder.btnIncreaseCart.setOnClickListener(v -> {
            product.incrementQuantity();
            holder.tvQuantityCart.setText(String.valueOf(product.getQuantity()));
            updateCartItem(product);
        });

        holder.btnDecreaseCart.setOnClickListener(v -> {
            if (product.getQuantity() > 1) {
                product.decrementQuantity();
                holder.tvQuantityCart.setText(String.valueOf(product.getQuantity()));
                updateCartItem(product);
            } else {
                removeFromCart(product);
                cartProductIds.remove(product.getId());
            }
        });

        holder.btnRemove.setOnClickListener(v -> {
            removeFromCart(product);
            cartProductIds.remove(product.getId());
        });
    }

    // --- HELPER METHODS ---

    private void loadCartItems() {
        FirebaseAuth auth = FirebaseAuth.getInstance();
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
            }
        });
    }

    private void loadCartQuantity(String productId, TextView quantityView) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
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
            }
        });
    }

    private void updateCartQuantity(String productId, TextView quantityView, boolean increase) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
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
                                if (listener != null) {
                                    listener.onCartUpdated();
                                }
                                return;
                            }
                        }
                        cartRef.setValue(product);
                        quantityView.setText(String.valueOf(product.getQuantity()));

                        if (listener != null) {
                            listener.onCartUpdated();
                        }
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }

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

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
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
                    Wishlist wishlistItem = new Wishlist(
                            product.getId(),
                            product.getName(),
                            product.getMainImage(),
                            product.getOriginalPrice(),
                            product.getDiscount()
                    );
                    wishlistRef.setValue(wishlistItem);
                    updateHeartIcon(view, true);
                    Toast.makeText(context, "Added to Wishlist", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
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
                // Note: We don't show Toast here if animation is running to avoid clutter,
                // but you can keep it if you prefer.
                // Toast.makeText(context, "Added to cart", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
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
                cartProductIds.remove(product.getId());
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

    // --- VIEW HOLDER ---
    public class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgProduct;
        TextView tvProductTitle, tvShortDesc, tvProductPrice, tvOriginalPrice, tvDiscount;
        View cardDiscount;

        // Common Views
        MaterialButton btnAddToCart;
        LinearLayout layoutQuantityControls;
        TextView tvQuantity, tvItemTotal;
        View btnRemove;

        // Cart-specific Views
        View btnIncreaseCart, btnDecreaseCart;
        TextView tvQuantityCart;

        // Product List-specific Views
        TextView btnIncreaseList, btnDecreaseList;
        ImageView btnWishlistImageView;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgProduct = itemView.findViewById(R.id.img_product);
            tvProductTitle = itemView.findViewById(R.id.tv_product_title);

            if (isCartView) {
                // Cart Layout Bindings
                tvProductPrice = itemView.findViewById(R.id.tv_product_price);
                tvQuantityCart = itemView.findViewById(R.id.tv_quantity);
                tvItemTotal = itemView.findViewById(R.id.tv_item_total);
                btnIncreaseCart = itemView.findViewById(R.id.btn_increase);
                btnDecreaseCart = itemView.findViewById(R.id.btn_decrease);
                btnRemove = itemView.findViewById(R.id.btn_remove);
            } else {
                // Product List Layout Bindings
                tvShortDesc = itemView.findViewById(R.id.tv_short_desc);
                tvProductPrice = itemView.findViewById(R.id.tv_product_price);
                tvOriginalPrice = itemView.findViewById(R.id.tv_original_price);
                tvDiscount = itemView.findViewById(R.id.tv_discount);
                cardDiscount = itemView.findViewById(R.id.card_discount);

                btnAddToCart = itemView.findViewById(R.id.btn_add_to_cart);
                layoutQuantityControls = itemView.findViewById(R.id.layout_quantity_controls);
                tvQuantity = itemView.findViewById(R.id.tv_quantity);
                btnIncreaseList = itemView.findViewById(R.id.btn_increase);
                btnDecreaseList = itemView.findViewById(R.id.btn_decrease);
                btnWishlistImageView = itemView.findViewById(R.id.btn_wishlist);
            }
        }
    }
}