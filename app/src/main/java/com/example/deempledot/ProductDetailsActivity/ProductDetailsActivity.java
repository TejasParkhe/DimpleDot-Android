package com.example.deempledot.ProductDetailsActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
import com.example.deempledot.CardItemsActivity.CartActivity;
import com.example.deempledot.R;
import com.example.deempledot.WishlistActivity.Wishlist;
import com.example.deempledot.WishlistActivity.WishlistActivity;
import com.google.android.flexbox.FlexboxLayout;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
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

public class ProductDetailsActivity extends AppCompatActivity implements ProductAdapter.OnProductClickListener {

    private DatabaseReference databaseReference;
    private DatabaseReference cartReference;
    private DatabaseReference wishlistReference;
    private String productId;
    private Product currentProduct;
    private FirebaseAuth auth;

    // Views
    private ViewPager2 viewPager;
    private TabLayout tabLayout;
    private ImageSliderAdapter imageSliderAdapter;
    private TextView tvProductName, tvRating, tvSize, tvPrice, tvOriginalPrice, tvDiscountBadge;
    private TextView tvDescription, tvBenefits, tvHowToUse, tvIngredients;
    private FlexboxLayout flexboxTags;
    private MaterialButton btnAddToCart, btnBuyNow;
    private FloatingActionButton fabBack, fabCart, fabWishlist;
    private RecyclerView recyclerRelated;
    private View relatedProductsSection;
    public ProductAdapter relatedProductsAdapter;
    private List<Product> relatedProductsList;

    // Wishlist state
    private boolean isInWishlist = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_product_details);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Get product ID from intent
        productId = getIntent().getStringExtra("productId");
        if (productId == null) {
            Toast.makeText(this, "Product not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize Firebase
        auth = FirebaseAuth.getInstance();
        databaseReference = FirebaseDatabase.getInstance().getReference("Products");

        if (auth.getCurrentUser() != null) {
            String userId = auth.getCurrentUser().getUid();
            cartReference = FirebaseDatabase.getInstance()
                    .getReference("Users")
                    .child(userId)
                    .child("Cart");
            wishlistReference = FirebaseDatabase.getInstance()
                    .getReference("Users")
                    .child(userId)
                    .child("Wishlist");
        }

        // Initialize views
        initViews();

        // Initialize related products
        initRelatedProducts();

        // Set click listeners
        fabBack.setOnClickListener(v -> onBackPressed());
        fabCart.setOnClickListener(v -> {
            if (auth.getCurrentUser() != null) {
                startActivity(new Intent(this, CartActivity.class));
            } else {
                Toast.makeText(this, "Please login to view cart", Toast.LENGTH_SHORT).show();
            }
        });

        fabWishlist.setOnClickListener(v -> toggleWishlist());

        btnAddToCart.setOnClickListener(v -> addToCart());
        btnBuyNow.setOnClickListener(v -> buyNow());

        // Load product details
        loadProductDetails();
    }

    private void initViews() {
        viewPager = findViewById(R.id.viewPager);
        tabLayout = findViewById(R.id.tabLayout);
        tvProductName = findViewById(R.id.tv_product_name);
        tvRating = findViewById(R.id.tv_rating);
        tvSize = findViewById(R.id.tv_size);
        tvPrice = findViewById(R.id.tv_price);
        tvOriginalPrice = findViewById(R.id.tv_original_price);
        tvDiscountBadge = findViewById(R.id.tv_discount_badge);
        tvDescription = findViewById(R.id.tv_description);
        tvBenefits = findViewById(R.id.tv_benefits);
        tvHowToUse = findViewById(R.id.tv_how_to_use);
        tvIngredients = findViewById(R.id.tv_ingredients);
        flexboxTags = findViewById(R.id.flexbox_tags);
        btnAddToCart = findViewById(R.id.btn_add_to_cart);
        btnBuyNow = findViewById(R.id.btn_buy_now);
        fabBack = findViewById(R.id.fab_back);
        fabCart = findViewById(R.id.fab_cart);
        fabWishlist = findViewById(R.id.fab_wishlist);
        recyclerRelated = findViewById(R.id.recycler_related);
        relatedProductsSection = findViewById(R.id.related_products_section);

        // Setup ViewPager for image slider
        imageSliderAdapter = new ImageSliderAdapter(new ArrayList<>());
        viewPager.setAdapter(imageSliderAdapter);
        viewPager.setOffscreenPageLimit(3);
    }

    private void initRelatedProducts() {
        relatedProductsList = new ArrayList<>();
        relatedProductsAdapter = new ProductAdapter(relatedProductsList, this);

        LinearLayoutManager layoutManager = new LinearLayoutManager(this,
                LinearLayoutManager.HORIZONTAL, false);
        recyclerRelated.setLayoutManager(layoutManager);
        recyclerRelated.setAdapter(relatedProductsAdapter);
    }

    private void loadProductDetails() {
        databaseReference.child(productId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    currentProduct = dataSnapshot.getValue(Product.class);
                    if (currentProduct != null) {
                        currentProduct.setId(dataSnapshot.getKey()); // Set the product ID
                        displayProductDetails(currentProduct);
                        loadGalleryImages();
                        loadRelatedProducts();
                        displayTags();

                        // Check if product is already in cart and wishlist
                        checkIfInCart();
                        checkWishlistStatus();
                    }
                } else {
                    Toast.makeText(ProductDetailsActivity.this, "Product not found", Toast.LENGTH_SHORT).show();
                    finish();
                }
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                Toast.makeText(ProductDetailsActivity.this, "Failed to load product details", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void checkIfInCart() {
        if (auth.getCurrentUser() == null || cartReference == null) return;

        cartReference.child(productId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // Product is in cart
                    btnAddToCart.setText("GO TO CART");
                    btnAddToCart.setIconResource(R.drawable.ic_shopping_cart);
                    btnAddToCart.setOnClickListener(v -> {
                        startActivity(new Intent(ProductDetailsActivity.this, CartActivity.class));
                    });
                } else {
                    // Product is not in cart
                    btnAddToCart.setText("ADD TO CART");
                    btnAddToCart.setIconResource(R.drawable.ic_shopping_cart_outline);
                    btnAddToCart.setOnClickListener(v -> addToCart());
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // Error checking cart, default to add to cart
                btnAddToCart.setText("ADD TO CART");
                btnAddToCart.setIconResource(R.drawable.ic_shopping_cart_outline);
                btnAddToCart.setOnClickListener(v -> addToCart());
            }
        });
    }

    private void checkWishlistStatus() {
        if (auth.getCurrentUser() == null || wishlistReference == null) return;

        wishlistReference.child(productId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                isInWishlist = snapshot.exists();
                updateWishlistButton();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // Handle error silently
            }
        });
    }

    private void updateWishlistButton() {
        if (isInWishlist) {
            fabWishlist.setImageResource(R.drawable.ic_favorite_filled);
            fabWishlist.setContentDescription("Remove from wishlist");
        } else {
            fabWishlist.setImageResource(R.drawable.ic_favorite_outline);
            fabWishlist.setContentDescription("Add to wishlist");
        }
    }

    private void toggleWishlist() {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Please login to manage wishlist", Toast.LENGTH_SHORT).show();
            return;
        }

        if (currentProduct == null) return;

        if (isInWishlist) {
            // Remove from wishlist
            wishlistReference.child(productId).removeValue().addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    isInWishlist = false;
                    updateWishlistButton();
                    Toast.makeText(this, "Removed from wishlist", Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            // Add to wishlist
            Wishlist wishlistItem = new Wishlist(
                    productId,
                    currentProduct.getName(),
                    currentProduct.getMainImage(),
                    currentProduct.getPrice(),
                    currentProduct.getDiscount()
            );
            wishlistReference.child(productId).setValue(wishlistItem).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    isInWishlist = true;
                    updateWishlistButton();
                    Toast.makeText(this, "Added to wishlist", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void displayProductDetails(Product product) {
        // Set text fields
        TextView tvShortDesc = findViewById(R.id.tv_short_desc);

        if (product.getShortDescription() == null || product.getShortDescription().trim().isEmpty()) {
            tvShortDesc.setText("No short description available");
        } else {
            tvShortDesc.setText(product.getShortDescription());
        }

        tvProductName.setText(product.getName());
        tvRating.setText(String.format("%.1f ⭐ (%d reviews)", product.getRating(), product.getReviewCount()));
        tvSize.setText("Size: " + product.getSize());

        // Handle description - check if it's null or empty
        if (product.getDescription() != null && !product.getDescription().isEmpty()) {
            tvDescription.setText(product.getDescription());
        } else {
            tvDescription.setText("No description available");
        }

        // Format benefits with bullet points
        if (product.getBenefits() != null && !product.getBenefits().isEmpty()) {
            String benefits = product.getBenefits().replace(",", "\n• ");
            tvBenefits.setText("• " + benefits);
        } else {
            tvBenefits.setText("No benefits information available");
        }

        if (product.getHowToUse() != null && !product.getHowToUse().isEmpty()) {
            tvHowToUse.setText(product.getHowToUse());
        } else {
            tvHowToUse.setText("No usage instructions available");
        }

        if (product.getIngredients() != null && !product.getIngredients().isEmpty()) {
            tvIngredients.setText(product.getIngredients());
        } else {
            tvIngredients.setText("No ingredients information available");
        }

        // Calculate and display prices
        DecimalFormat df = new DecimalFormat("#.##");
        double discountedPrice = product.getDiscountedPrice();
        tvPrice.setText("₹" + df.format(discountedPrice));

        if (product.getDiscount() > 0) {
            tvOriginalPrice.setText("₹" + df.format(product.getPrice()));
            tvOriginalPrice.setVisibility(View.VISIBLE);
            tvOriginalPrice.setPaintFlags(tvOriginalPrice.getPaintFlags() |
                    android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);

            tvDiscountBadge.setText(product.getDiscount() + "% OFF");
            tvDiscountBadge.setVisibility(View.VISIBLE);
        } else {
            tvOriginalPrice.setVisibility(View.GONE);
            tvDiscountBadge.setVisibility(View.GONE);
        }
    }

    private void loadGalleryImages() {
        List<String> imageUrls = new ArrayList<>();

        // Add main image first
        if (currentProduct.getMainImage() != null && !currentProduct.getMainImage().isEmpty()) {
            imageUrls.add(currentProduct.getMainImage());
        } else {
            // Add placeholder if no main image
            imageUrls.add("placeholder");
        }

        // Add gallery images
        if (currentProduct.getImages() != null && currentProduct.getImages().getGallery() != null) {
            for (Map.Entry<String, String> entry : currentProduct.getImages().getGallery().entrySet()) {
                if (entry.getValue() != null && !entry.getValue().isEmpty()) {
                    imageUrls.add(entry.getValue());
                }
            }
        }

        // Update image slider
        imageSliderAdapter.setImages(imageUrls);

        // Setup TabLayout with ViewPager2
        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            // Empty - we just need indicators
        }).attach();

        // Hide indicators if only one image
        if (imageUrls.size() <= 1) {
            tabLayout.setVisibility(View.GONE);
        }
    }

    private void displayTags() {
        flexboxTags.removeAllViews();

        if (currentProduct.getTags() != null && !currentProduct.getTags().isEmpty()) {
            for (Map.Entry<String, String> entry : currentProduct.getTags().entrySet()) {
                TextView tagView = new TextView(this);
                tagView.setText(entry.getValue());
                tagView.setPadding(12, 6, 12, 6);
                tagView.setTextSize(12);
                tagView.setTextColor(getResources().getColor(R.color.colorOnSecondaryContainer));
                tagView.setBackgroundResource(R.drawable.tag_chip);

                // Add margin between tags
                FlexboxLayout.LayoutParams params = new FlexboxLayout.LayoutParams(
                        FlexboxLayout.LayoutParams.WRAP_CONTENT,
                        FlexboxLayout.LayoutParams.WRAP_CONTENT
                );
                params.setMargins(0, 0, 8, 8);
                tagView.setLayoutParams(params);

                flexboxTags.addView(tagView);
            }
        }
    }

    private void loadRelatedProducts() {
        if (currentProduct.getRelatedProducts() != null &&
                !currentProduct.getRelatedProducts().isEmpty()) {

            databaseReference.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    relatedProductsList.clear();

                    for (String relatedProductId : currentProduct.getRelatedProducts().values()) {
                        DataSnapshot productSnapshot = snapshot.child(relatedProductId);
                        if (productSnapshot.exists()) {
                            Product relatedProduct = productSnapshot.getValue(Product.class);
                            if (relatedProduct != null) {
                                relatedProduct.setId(productSnapshot.getKey());
                                relatedProductsList.add(relatedProduct);
                            }
                        }
                    }

                    if (!relatedProductsList.isEmpty()) {
                        relatedProductsAdapter.notifyDataSetChanged();
                        relatedProductsSection.setVisibility(View.VISIBLE);
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    // Handle error silently
                }
            });
        }
    }

    private void addToCart() {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Please login to add items to cart", Toast.LENGTH_SHORT).show();
            return;
        }

        if (currentProduct == null) return;

        cartReference.child(productId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // Product already in cart, update quantity
                    Product existingProduct = snapshot.getValue(Product.class);
                    if (existingProduct != null) {
                        existingProduct.setQuantity(existingProduct.getQuantity() + 1);
                        cartReference.child(productId).setValue(existingProduct)
                                .addOnCompleteListener(task -> {
                                    if (task.isSuccessful()) {
                                        Toast.makeText(ProductDetailsActivity.this,
                                                "Added another " + currentProduct.getName() + " to cart",
                                                Toast.LENGTH_SHORT).show();
                                        checkIfInCart(); // Update button text
                                    }
                                });
                    }
                } else {
                    // Add new item to cart
                    currentProduct.setQuantity(1);
                    cartReference.child(productId).setValue(currentProduct)
                            .addOnCompleteListener(task -> {
                                if (task.isSuccessful()) {
                                    Toast.makeText(ProductDetailsActivity.this,
                                            currentProduct.getName() + " added to cart",
                                            Toast.LENGTH_SHORT).show();
                                    checkIfInCart(); // Update button text
                                }
                            });
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ProductDetailsActivity.this, "Failed to add to cart", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void buyNow() {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Please login to buy items", Toast.LENGTH_SHORT).show();
            return;
        }

        // Add to cart first, then navigate to cart
        addToCart();

        // Navigate to cart after a short delay
        new android.os.Handler().postDelayed(() -> {
            Intent intent = new Intent(this, CartActivity.class);
            intent.putExtra("buyNow", true); // Flag to indicate buy now flow
            startActivity(intent);
        }, 500);
    }

    @Override
    public void onProductClick(Product product) {
        // When related product is clicked, open its details
        Intent intent = new Intent(this, ProductDetailsActivity.class);
        intent.putExtra("productId", product.getId());
        startActivity(intent);
    }

    // Image Slider Adapter
    private class ImageSliderAdapter extends RecyclerView.Adapter<ImageSliderAdapter.ViewHolder> {

        private List<String> images;

        public ImageSliderAdapter(List<String> images) {
            this.images = images;
        }

        public void setImages(List<String> images) {
            this.images = images;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_image_slider, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            String imageUrl = images.get(position);

            if (imageUrl.equals("placeholder")) {
                // Use placeholder image
                holder.imageView.setImageResource(R.drawable.placeholder_image);
            } else {
                // Load image from URL
                Glide.with(ProductDetailsActivity.this)
                        .load(imageUrl)
                        .placeholder(R.drawable.placeholder_image)
                        .error(R.drawable.placeholder_image)
                        .centerCrop()
                        .into(holder.imageView);
            }
        }

        @Override
        public int getItemCount() {
            return images.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            ImageView imageView;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                imageView = itemView.findViewById(R.id.img_slider);
            }
        }
    }
}