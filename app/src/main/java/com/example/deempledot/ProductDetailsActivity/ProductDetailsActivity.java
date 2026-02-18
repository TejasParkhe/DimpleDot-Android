package com.example.deempledot.ProductDetailsActivity;

import android.content.Intent;
import android.graphics.Paint;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
import com.example.deempledot.CardItemsActivity.AddToCartAnimation;
import com.example.deempledot.CardItemsActivity.CartActivity;
import com.example.deempledot.FullScreenImageActivity.FullScreenImageActivity;
import com.example.deempledot.R;
import com.example.deempledot.WishlistActivity.Wishlist;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.DecimalFormat;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ProductDetailsActivity extends AppCompatActivity {

    private String productId;
    private Product currentProduct;
    private FirebaseAuth auth;
    private DatabaseReference databaseReference, cartReference, wishlistReference;

    private ViewPager2 viewPager;
    private TabLayout tabLayoutIndicator, tabLayoutInfo;
    private ImageView btnBack, btnShare, btnWishlist;
    private View btnCartContainer;

    // Floating Cart
    private View layoutCartBar;
    private TextView tvCartCountText;
    private DatabaseReference cartRef;
    private ValueEventListener cartListener;

    private TextView tvBrandName, tvProductName, tvShortDesc, tvRating, tvReviewCount, tvSoldCount;
    private TextView tvPrice, tvOriginalPrice, tvDiscountBadge;

    // Changed: Single text view for switching content
    private TextView tvTabContent;
    private TextView tvIngredients;

    private LinearLayout layoutSizeContainer, layoutTags;
    private TextView tvSizeValue;
    private ChipGroup chipGroupTags;

    private View cardIngredients;

    private MaterialButton btnAddToCart, btnBuyNow;
    private RecyclerView rvRelatedProducts;
    private ProductAdapter relatedAdapter;
    private List<Product> relatedList;
    private ImageSliderAdapter imageSliderAdapter;
    private boolean isInWishlist = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_product_details);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            androidx.core.graphics.Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, 0, 0, systemBars.bottom);
            return insets;
        });

        productId = getIntent().getStringExtra("productId");
        if (productId == null) {
            finish();
            return;
        }

        initFirebase();
        initViews();
        setupListeners();
        setupFloatingCart();
        loadProductData();
        loadRelatedProducts();
    }

    private void initFirebase() {
        auth = FirebaseAuth.getInstance();
        databaseReference = FirebaseDatabase.getInstance().getReference("Products");
        if (auth.getCurrentUser() != null) {
            String uid = auth.getCurrentUser().getUid();
            cartReference = FirebaseDatabase.getInstance().getReference("Users").child(uid).child("Cart");
            wishlistReference = FirebaseDatabase.getInstance().getReference("Users").child(uid).child("Wishlist");
        }
    }

    private void initViews() {
        viewPager = findViewById(R.id.viewPager);
        tabLayoutIndicator = findViewById(R.id.tabLayout_indicator);
        tabLayoutInfo = findViewById(R.id.tab_layout_info);
        btnBack = findViewById(R.id.btn_back);
        btnShare = findViewById(R.id.btn_share);
        btnCartContainer = findViewById(R.id.btn_cart_container);

        layoutCartBar = findViewById(R.id.layout_cart_bar);
        tvCartCountText = findViewById(R.id.tv_cart_count_text);

        tvBrandName = findViewById(R.id.tv_brand_name);
        tvProductName = findViewById(R.id.tv_product_name);
        tvShortDesc = findViewById(R.id.tv_short_desc);
        tvRating = findViewById(R.id.tv_rating);
        tvReviewCount = findViewById(R.id.tv_review_count);
        tvSoldCount = findViewById(R.id.tv_sold_count);

        tvPrice = findViewById(R.id.tv_price);
        tvOriginalPrice = findViewById(R.id.tv_original_price);
        tvDiscountBadge = findViewById(R.id.tv_discount_badge);

        tvTabContent = findViewById(R.id.tv_tab_content);
        tvIngredients = findViewById(R.id.tv_ingredients);

        cardIngredients = findViewById(R.id.card_ingredients);

        layoutSizeContainer = findViewById(R.id.layout_size_container);
        tvSizeValue = findViewById(R.id.tv_size_value);
        layoutTags = findViewById(R.id.layout_tags);
        chipGroupTags = findViewById(R.id.chip_group_tags);

        btnWishlist = findViewById(R.id.btn_wishlist);
        btnAddToCart = findViewById(R.id.btn_add_to_cart);
        btnBuyNow = findViewById(R.id.btn_buy_now);

        rvRelatedProducts = findViewById(R.id.rv_related_products);
        rvRelatedProducts.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        relatedList = new ArrayList<>();
        relatedAdapter = new ProductAdapter(relatedList, new ProductAdapter.OnProductClickListener() {
            @Override
            public void onProductClick(Product product) {
                Intent intent = new Intent(ProductDetailsActivity.this, ProductDetailsActivity.class);
                intent.putExtra("productId", product.getId());
                startActivity(intent);
            }

            @Override
            public void onAddToCartClick(Product product, ImageView sourceImage) {
                runAddToCartAnimation(sourceImage);
            }

            @Override
            public void onCartUpdated() { }

            @Override
            public void onWishlistUpdated() { }
        });
        rvRelatedProducts.setAdapter(relatedAdapter);

        imageSliderAdapter = new ImageSliderAdapter(new ArrayList<>());
        viewPager.setAdapter(imageSliderAdapter);
    }

    private void setupFloatingCart() {
        if (auth.getCurrentUser() == null) return;
        layoutCartBar.setOnClickListener(v -> startActivity(new Intent(this, CartActivity.class)));

        cartRef = FirebaseDatabase.getInstance().getReference("Users")
                .child(auth.getCurrentUser().getUid()).child("Cart");

        cartListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists() || snapshot.getChildrenCount() == 0) {
                    if (layoutCartBar.getVisibility() == View.VISIBLE) {
                        layoutCartBar.animate().alpha(0f).scaleY(0f).setDuration(300)
                                .withEndAction(() -> layoutCartBar.setVisibility(View.GONE)).start();
                    }
                } else {
                    int totalItems = 0;
                    double totalPrice = 0;
                    for (DataSnapshot item : snapshot.getChildren()) {
                        Product p = item.getValue(Product.class);
                        if (p != null) {
                            totalItems += p.getQuantity();
                            totalPrice += (p.getDiscountedPrice() * p.getQuantity());
                        }
                    }
                    String priceFormatted = String.format(Locale.getDefault(), "₹%.0f", totalPrice);
                    String text = totalItems + (totalItems == 1 ? " item | " : " items | ") + priceFormatted;
                    tvCartCountText.setText(text);

                    if (layoutCartBar.getVisibility() != View.VISIBLE) {
                        layoutCartBar.setVisibility(View.VISIBLE);
                        layoutCartBar.setAlpha(0f);
                        layoutCartBar.setScaleY(0.8f);
                        layoutCartBar.animate().alpha(1f).scaleY(1f).setDuration(300).start();
                    }
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        };
    }

    private void runAddToCartAnimation(View sourceView) {
        if (layoutCartBar.getVisibility() == View.VISIBLE) {
            AddToCartAnimation.animate(this, sourceView, layoutCartBar);
        } else {
            layoutCartBar.setVisibility(View.VISIBLE);
            layoutCartBar.setAlpha(0f);
            layoutCartBar.animate().alpha(1f).setDuration(200).start();
            AddToCartAnimation.animate(this, sourceView, layoutCartBar);
        }
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnCartContainer.setOnClickListener(v -> startActivity(new Intent(this, CartActivity.class)));

        btnAddToCart.setOnClickListener(v -> {
            addToCart(false);
            runAddToCartAnimation(btnAddToCart);
        });

        btnBuyNow.setOnClickListener(v -> addToCart(true));
        btnWishlist.setOnClickListener(v -> toggleWishlist());
        btnShare.setOnClickListener(v -> { /* Share Logic */ });

        setupInfoTabs();
    }

    // Logic to handle tab switching
    private void setupInfoTabs() {
        tabLayoutInfo.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (currentProduct == null) return;

                switch (tab.getPosition()) {
                    case 0: // Description
                        String desc = currentProduct.getDescription();
                        tvTabContent.setText((desc != null && !desc.isEmpty()) ? desc : "No description available.");
                        break;
                    case 1: // Benefits
                        String ben = currentProduct.getBenefits();
                        tvTabContent.setText((ben != null && !ben.isEmpty()) ? ben : "No benefits listed.");
                        break;
                    case 2: // How to Use
                        String use = currentProduct.getHowToUse();
                        tvTabContent.setText((use != null && !use.isEmpty()) ? use : "Usage instructions not available.");
                        break;
                }
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void loadProductData() {
        databaseReference.child(productId).addValueEventListener(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    currentProduct = snapshot.getValue(Product.class);
                    if (currentProduct != null) {
                        currentProduct.setId(snapshot.getKey());
                        updateUI(currentProduct);
                        checkIfInWishlist();

                        // Add this line to save to recently viewed
                        addToRecentlyViewed(currentProduct.getId());

                        Log.d("ProductDetails", "Product loaded and added to recently viewed: " + currentProduct.getId());
                    }
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {
                Log.e("ProductDetails", "Error loading product: " + error.getMessage());
            }
        });
    }

    private void loadRelatedProducts() {
        databaseReference.limitToFirst(6).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                relatedList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Product p = ds.getValue(Product.class);
                    if (p != null) {
                        p.setId(ds.getKey());
                        if (!p.getId().equals(productId)) relatedList.add(p);
                    }
                }
                relatedAdapter.notifyDataSetChanged();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
    private void addToRecentlyViewed(String productId) {
        if (auth.getCurrentUser() == null) {
            Log.d("ProductDetails", "User not logged in, not saving to recently viewed");
            return;
        }

        DatabaseReference recentRef = FirebaseDatabase.getInstance().getReference("Users")
                .child(auth.getCurrentUser().getUid())
                .child("RecentlyViewed");

        // Store current timestamp
        long currentTime = System.currentTimeMillis();
        recentRef.child(productId).setValue(currentTime)
                .addOnSuccessListener(aVoid -> {
                    Log.d("ProductDetails", "Added to recently viewed: " + productId);
                    // After adding, check and maintain only 20 items
                    maintainRecentViewsLimit(recentRef);
                })
                .addOnFailureListener(e -> {
                    Log.e("ProductDetails", "Failed to add to recently viewed: " + e.getMessage());
                });
    }

    private void maintainRecentViewsLimit(DatabaseReference recentRef) {
        recentRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.getChildrenCount() > 20) {
                    // Convert to list for sorting
                    List<Map.Entry<String, Long>> entries = new ArrayList<>();
                    for (DataSnapshot ds : snapshot.getChildren()) {
                        String productId = ds.getKey();
                        Long timestamp = ds.getValue(Long.class);
                        if (productId != null && timestamp != null) {
                            entries.add(new AbstractMap.SimpleEntry<>(productId, timestamp));
                        }
                    }

                    // Sort by timestamp (oldest first)
                    Collections.sort(entries, new Comparator<Map.Entry<String, Long>>() {
                        @Override
                        public int compare(Map.Entry<String, Long> o1, Map.Entry<String, Long> o2) {
                            return o1.getValue().compareTo(o2.getValue());
                        }
                    });

                    // Remove oldest items until only 20 remain
                    int itemsToRemove = entries.size() - 20;
                    for (int i = 0; i < itemsToRemove; i++) {
                        recentRef.child(entries.get(i).getKey()).removeValue();
                        Log.d("ProductDetails", "Removed old recently viewed: " + entries.get(i).getKey());
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("ProductDetails", "Error maintaining recent views limit: " + error.getMessage());
            }
        });
    }

    private void updateUI(Product product) {
        tvProductName.setText(product.getName());

        // Dynamic Brand Name
        if (product.getBrandId() != null && !product.getBrandId().isEmpty()) {
            tvBrandName.setText(product.getBrandId().toUpperCase());
            tvBrandName.setVisibility(View.VISIBLE);
        } else {
            tvBrandName.setVisibility(View.GONE);
        }

        if (product.getShortDescription() != null && !product.getShortDescription().isEmpty()) {
            tvShortDesc.setText(product.getShortDescription());
            tvShortDesc.setVisibility(View.VISIBLE);
        } else {
            tvShortDesc.setVisibility(View.GONE);
        }
        tvRating.setText(String.valueOf(product.getRating()));
        tvReviewCount.setText("(" + product.getReviewCount() + " reviews)");

        if (product.getSize() != null && !product.getSize().isEmpty()) {
            tvSizeValue.setText(product.getSize());
            layoutSizeContainer.setVisibility(View.VISIBLE);
        } else {
            layoutSizeContainer.setVisibility(View.GONE);
        }



        // Default to showing description in the tab content area
        String desc = product.getDescription();
        tvTabContent.setText((desc != null && !desc.isEmpty()) ? desc : "No description available.");
        // Reset tab selection to 0
        if(tabLayoutInfo.getTabCount() > 0) {
            TabLayout.Tab tab = tabLayoutInfo.getTabAt(0);
            if(tab != null) tab.select();
        }

        if (product.getIngredients() != null && !product.getIngredients().isEmpty()) {
            tvIngredients.setText(product.getIngredients());
            cardIngredients.setVisibility(View.VISIBLE);
        } else {
            cardIngredients.setVisibility(View.GONE);
        }

        chipGroupTags.removeAllViews();
        if (product.getTags() != null && !product.getTags().isEmpty()) {
            layoutTags.setVisibility(View.VISIBLE);
            for (String tagValue : product.getTags().values()) {
                Chip chip = new Chip(this);
                chip.setText(tagValue);
                chip.setCheckable(false);
                chip.setClickable(false);
                chip.setChipBackgroundColorResource(R.color.material_on_surface_stroke);
                chipGroupTags.addView(chip);
            }
        } else {
            layoutTags.setVisibility(View.GONE);
        }

        DecimalFormat df = new DecimalFormat("#,##0");
        tvPrice.setText("₹" + df.format(product.getDiscountedPrice()));
        if (product.getDiscount() > 0) {
            tvPrice.setText("₹" + df.format(product.getDiscountedPrice()));
            tvOriginalPrice.setVisibility(View.VISIBLE);
            tvOriginalPrice.setText("₹" + df.format(product.getOriginalPrice()));
            tvOriginalPrice.setPaintFlags(tvOriginalPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            tvDiscountBadge.setVisibility(View.VISIBLE);
            tvDiscountBadge.setText((int) product.getDiscount() + "% OFF");
        } else {
            tvPrice.setText("₹" + df.format(product.getPrice()));
            tvOriginalPrice.setVisibility(View.GONE);
            tvDiscountBadge.setVisibility(View.GONE);
        }

        List<String> images = new ArrayList<>();
        if (product.getMainImage() != null) images.add(product.getMainImage());
        if (product.getImages() != null && product.getImages().getGallery() != null) {
            images.addAll(product.getImages().getGallery().values());
        }
        imageSliderAdapter.updateImages(images);
        new TabLayoutMediator(tabLayoutIndicator, viewPager, (tab, position) -> {}).attach();
        if (images.size() <= 1) tabLayoutIndicator.setVisibility(View.GONE);
    }

    private void checkIfInWishlist() {
        if (auth.getCurrentUser() == null) {
            updateWishlistIcon();
            return;
        }
        wishlistReference.child(productId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                isInWishlist = snapshot.exists();
                updateWishlistIcon();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void updateWishlistIcon() {
        if (isInWishlist) {
            btnWishlist.setImageResource(R.drawable.ic_favorite);
            btnWishlist.setColorFilter(android.graphics.Color.RED);
        } else {
            btnWishlist.setImageResource(R.drawable.ic_favorite_outline);
            btnWishlist.setColorFilter(ContextCompat.getColor(this, R.color.material_on_surface_variant));
        }
    }

    private void toggleWishlist() {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }
        if (currentProduct == null) {
            Toast.makeText(this, "Product not loaded yet", Toast.LENGTH_SHORT).show();
            return;
        }
        if (isInWishlist) {
            wishlistReference.child(productId).removeValue().addOnSuccessListener(aVoid -> {
                isInWishlist = false;
                updateWishlistIcon();
                Toast.makeText(this, "Removed from Wishlist", Toast.LENGTH_SHORT).show();
            });
        } else {
            Wishlist item = new Wishlist(currentProduct.getId(), currentProduct.getName(), currentProduct.getMainImage(), currentProduct.getOriginalPrice(), currentProduct.getDiscount());
            wishlistReference.child(productId).setValue(item).addOnSuccessListener(aVoid -> {
                isInWishlist = true;
                updateWishlistIcon();
                Toast.makeText(this, "Added to Wishlist", Toast.LENGTH_SHORT).show();
            });
        }
    }

    private void addToCart(boolean isBuyNow) {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }
        if (currentProduct == null) {
            Toast.makeText(this, "Product not loaded yet", Toast.LENGTH_SHORT).show();
            return;
        }
        cartReference.child(productId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Product existing = snapshot.getValue(Product.class);
                    if (existing != null) {
                        existing.incrementQuantity();
                        cartReference.child(productId).setValue(existing);
                    }
                } else {
                    currentProduct.setQuantity(1);
                    cartReference.child(productId).setValue(currentProduct);
                }
                if (isBuyNow) startActivity(new Intent(ProductDetailsActivity.this, CartActivity.class));
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (cartRef != null && cartListener != null) cartRef.addValueEventListener(cartListener);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (cartRef != null && cartListener != null) cartRef.removeEventListener(cartListener);
    }

    private static class ImageSliderAdapter extends RecyclerView.Adapter<ImageSliderAdapter.SliderViewHolder> {
        private List<String> imageUrls;
        ImageSliderAdapter(List<String> imageUrls) { this.imageUrls = imageUrls; }
        void updateImages(List<String> newImages) { this.imageUrls = newImages; notifyDataSetChanged(); }
        @NonNull @Override public SliderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ImageView imageView = new ImageView(parent.getContext());
            imageView.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            return new SliderViewHolder(imageView);
        }
        // Inside your ImageSliderAdapter class, update onBindViewHolder:
        @Override
        public void onBindViewHolder(@NonNull SliderViewHolder holder, int position) {
            String url = imageUrls.get(position);
            Glide.with(holder.itemView.getContext())
                    .load(url)
                    .placeholder(R.drawable.placeholder_image)
                    .into((ImageView) holder.itemView);

            // ADD THIS CLICK LISTENER
            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(v.getContext(), FullScreenImageActivity.class);
                intent.putStringArrayListExtra("images", new ArrayList<>(imageUrls));
                intent.putExtra("position", position);
                v.getContext().startActivity(intent);
            });
        }
        @Override public int getItemCount() { return imageUrls.size(); }
        static class SliderViewHolder extends RecyclerView.ViewHolder { SliderViewHolder(@NonNull View itemView) { super(itemView); } }
    }
}