package com.example.deempledot.ProductDetailsActivity;

import android.content.Intent;
import android.graphics.Paint;
import android.os.Bundle;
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
import com.example.deempledot.CardItemsActivity.CartActivity;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ProductDetailsActivity extends AppCompatActivity {

    private String productId;
    private Product currentProduct;
    private FirebaseAuth auth;
    private DatabaseReference databaseReference, cartReference, wishlistReference;

    // UI Components
    private ViewPager2 viewPager;
    private TabLayout tabLayout;
    private ImageView btnBack, btnShare, btnWishlist;
    private View btnCartContainer;

    // Texts
    private TextView tvBrandName, tvProductName, tvShortDesc, tvRating, tvReviewCount, tvSoldCount;
    private TextView tvPrice, tvOriginalPrice, tvDiscountBadge;
    private TextView tvDescription, tvBenefits, tvHowToUse, tvIngredients;

    // Size Section
    private LinearLayout layoutSizeContainer;
    private TextView tvSizeValue;

    // Tags Section
    private LinearLayout layoutTags;
    private ChipGroup chipGroupTags;

    // Layout Containers for hiding
    private LinearLayout layoutBenefits, layoutHowToUse;
    private View cardIngredients;

    private MaterialButton btnAddToCart, btnBuyNow;

    // Related Products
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
        tabLayout = findViewById(R.id.tabLayout);

        btnBack = findViewById(R.id.btn_back);
        btnShare = findViewById(R.id.btn_share);
        btnCartContainer = findViewById(R.id.btn_cart_container);

        tvBrandName = findViewById(R.id.tv_brand_name);
        tvProductName = findViewById(R.id.tv_product_name);
        tvShortDesc = findViewById(R.id.tv_short_desc);
        tvRating = findViewById(R.id.tv_rating);
        tvReviewCount = findViewById(R.id.tv_review_count);
        tvSoldCount = findViewById(R.id.tv_sold_count);

        tvPrice = findViewById(R.id.tv_price);
        tvOriginalPrice = findViewById(R.id.tv_original_price);
        tvDiscountBadge = findViewById(R.id.tv_discount_badge);

        // Full Details
        tvDescription = findViewById(R.id.tv_description);
        tvBenefits = findViewById(R.id.tv_benefits);
        tvHowToUse = findViewById(R.id.tv_how_to_use);
        tvIngredients = findViewById(R.id.tv_ingredients);

        layoutBenefits = findViewById(R.id.layout_benefits);
        layoutHowToUse = findViewById(R.id.layout_how_to_use);
        cardIngredients = findViewById(R.id.card_ingredients);

        // Size & Tags
        layoutSizeContainer = findViewById(R.id.layout_size_container);
        tvSizeValue = findViewById(R.id.tv_size_value);
        layoutTags = findViewById(R.id.layout_tags);
        chipGroupTags = findViewById(R.id.chip_group_tags);

        btnWishlist = findViewById(R.id.btn_wishlist);
        btnAddToCart = findViewById(R.id.btn_add_to_cart);
        btnBuyNow = findViewById(R.id.btn_buy_now);

        // Related Products Setup
        rvRelatedProducts = findViewById(R.id.rv_related_products);
        rvRelatedProducts.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        relatedList = new ArrayList<>();
        relatedAdapter = new ProductAdapter(relatedList, product -> {
            Intent intent = new Intent(ProductDetailsActivity.this, ProductDetailsActivity.class);
            intent.putExtra("productId", product.getId());
            startActivity(intent);
        });
        rvRelatedProducts.setAdapter(relatedAdapter);

        imageSliderAdapter = new ImageSliderAdapter(new ArrayList<>());
        viewPager.setAdapter(imageSliderAdapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnCartContainer.setOnClickListener(v -> startActivity(new Intent(this, CartActivity.class)));

        btnWishlist.setOnClickListener(v -> toggleWishlist());
        btnAddToCart.setOnClickListener(v -> addToCart(false));
        btnBuyNow.setOnClickListener(v -> addToCart(true));

        btnShare.setOnClickListener(v -> {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Check this out!");
            shareIntent.putExtra(Intent.EXTRA_TEXT, "Amazing product: " + currentProduct.getName());
            startActivity(Intent.createChooser(shareIntent, "Share"));
        });
    }

    private void loadProductData() {
        databaseReference.child(productId).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    currentProduct = snapshot.getValue(Product.class);
                    if (currentProduct != null) {
                        currentProduct.setId(snapshot.getKey());
                        updateUI(currentProduct);
                        checkIfInWishlist();
                    }
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void loadRelatedProducts() {
        databaseReference.limitToFirst(6).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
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

    private void updateUI(Product product) {
        tvProductName.setText(product.getName());
        tvBrandName.setText("PREMIUM BRAND");

        // Short Desc
        if (product.getShortDescription() != null && !product.getShortDescription().isEmpty()) {
            tvShortDesc.setText(product.getShortDescription());
            tvShortDesc.setVisibility(View.VISIBLE);
        } else {
            tvShortDesc.setVisibility(View.GONE);
        }

        tvRating.setText(String.valueOf(product.getRating()));
        tvReviewCount.setText("(" + product.getReviewCount() + " reviews)");

        // --- SIZE ---
        if (product.getSize() != null && !product.getSize().isEmpty()) {
            tvSizeValue.setText(product.getSize());
            layoutSizeContainer.setVisibility(View.VISIBLE);
        } else {
            layoutSizeContainer.setVisibility(View.GONE);
        }

        // --- DETAILS ---
        tvDescription.setText(product.getDescription());

        // Benefits
        if (product.getBenefits() != null && !product.getBenefits().isEmpty()) {
            tvBenefits.setText(product.getBenefits());
            layoutBenefits.setVisibility(View.VISIBLE);
        } else {
            layoutBenefits.setVisibility(View.GONE);
        }

        // How to Use
        if (product.getHowToUse() != null && !product.getHowToUse().isEmpty()) {
            tvHowToUse.setText(product.getHowToUse());
            layoutHowToUse.setVisibility(View.VISIBLE);
        } else {
            layoutHowToUse.setVisibility(View.GONE);
        }

        // Ingredients
        if (product.getIngredients() != null && !product.getIngredients().isEmpty()) {
            tvIngredients.setText(product.getIngredients());
            cardIngredients.setVisibility(View.VISIBLE);
        } else {
            cardIngredients.setVisibility(View.GONE);
        }

        // --- TAGS ---
        chipGroupTags.removeAllViews();
        if (product.getTags() != null && !product.getTags().isEmpty()) {
            layoutTags.setVisibility(View.VISIBLE);
            for (String tagValue : product.getTags().values()) {
                Chip chip = new Chip(this);
                chip.setText(tagValue);
                chip.setCheckable(false);
                chip.setClickable(false);
                // Style the chip slightly
                chip.setChipBackgroundColorResource(R.color.material_on_surface_stroke); // or transparent grey
                chipGroupTags.addView(chip);
            }
        } else {
            layoutTags.setVisibility(View.GONE);
        }

        // Price formatting
        DecimalFormat df = new DecimalFormat("#,##0");
        tvPrice.setText("₹" + df.format(product.getDiscountedPrice()));

        if (product.getDiscount() > 0) {
            // Show selling price (already discounted)
            tvPrice.setText("₹" + df.format(product.getDiscountedPrice()));

            // Show calculated "original/cut price" with strikethrough
            tvOriginalPrice.setVisibility(View.VISIBLE);
            tvOriginalPrice.setText("₹" + df.format(product.getOriginalPrice()));
            tvOriginalPrice.setPaintFlags(tvOriginalPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);

            // Show discount badge
            tvDiscountBadge.setVisibility(View.VISIBLE);
            // Cast to (int) to remove decimal
            tvDiscountBadge.setText((int) product.getDiscount() + "% OFF");
        } else {
            // No discount, show only selling price
            tvPrice.setText("₹" + df.format(product.getPrice()));
            tvOriginalPrice.setVisibility(View.GONE);
            tvDiscountBadge.setVisibility(View.GONE);
        }

        // Image Slider
        List<String> images = new ArrayList<>();
        if (product.getMainImage() != null) images.add(product.getMainImage());
        if (product.getImages() != null && product.getImages().getGallery() != null) {
            images.addAll(product.getImages().getGallery().values());
        }
        imageSliderAdapter.updateImages(images);

        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {}).attach();
        if (images.size() <= 1) tabLayout.setVisibility(View.GONE);
    }

    // --- HELPERS (Wishlist/Cart/Adapter) ---
    private void checkIfInWishlist() {
        if (auth.getCurrentUser() == null) {
            // User not logged in, show outline heart
            updateWishlistIcon();
            return;
        }

        wishlistReference.child(productId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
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
            // Remove from wishlist
            wishlistReference.child(productId).removeValue()
                    .addOnSuccessListener(aVoid -> {
                        isInWishlist = false;
                        updateWishlistIcon();
                        Toast.makeText(this, "Removed from Wishlist", Toast.LENGTH_SHORT).show();
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Failed to remove from wishlist", Toast.LENGTH_SHORT).show();
                    });
        } else {
            // Add to wishlist - FIXED: Use getOriginalPrice() instead of getPrice()
            Wishlist item = new Wishlist(
                    currentProduct.getId(),
                    currentProduct.getName(),
                    currentProduct.getMainImage(),
                    currentProduct.getOriginalPrice(), // FIXED: Use original price
                    currentProduct.getDiscount()
            );

            wishlistReference.child(productId).setValue(item)
                    .addOnSuccessListener(aVoid -> {
                        isInWishlist = true;
                        updateWishlistIcon();
                        Toast.makeText(this, "Added to Wishlist", Toast.LENGTH_SHORT).show();
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Failed to add to wishlist", Toast.LENGTH_SHORT).show();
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
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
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
                if (isBuyNow) {
                    startActivity(new Intent(ProductDetailsActivity.this, CartActivity.class));
                } else {
                    Toast.makeText(ProductDetailsActivity.this, "Added to Cart", Toast.LENGTH_SHORT).show();
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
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
        @Override public void onBindViewHolder(@NonNull SliderViewHolder holder, int position) {
            Glide.with(holder.itemView.getContext()).load(imageUrls.get(position)).placeholder(R.drawable.placeholder_image).into((ImageView) holder.itemView);
        }
        @Override public int getItemCount() { return imageUrls.size(); }
        static class SliderViewHolder extends RecyclerView.ViewHolder { SliderViewHolder(@NonNull View itemView) { super(itemView); } }
    }
}