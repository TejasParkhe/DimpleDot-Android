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
import com.example.deempledot.R;

import com.google.android.flexbox.FlexboxLayout;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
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
    private String productId;
    private Product currentProduct;

    // Views
    private ViewPager2 viewPager;
    private TabLayout tabLayout;
    private ImageSliderAdapter imageSliderAdapter;
    private TextView tvProductName, tvRating, tvSize, tvPrice, tvOriginalPrice, tvDiscountBadge;
    private TextView tvDescription, tvBenefits, tvHowToUse, tvIngredients;
    private FlexboxLayout flexboxTags;
    private MaterialButton btnAddToCart;
    private FloatingActionButton fabBack;
    private RecyclerView recyclerRelated;
    private View relatedProductsSection;
    private ProductAdapter relatedProductsAdapter;
    private List<Product> relatedProductsList;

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
        databaseReference = FirebaseDatabase.getInstance().getReference("Products");

        // Initialize views
        initViews();

        // Initialize related products
        initRelatedProducts();

        // Set click listeners
        fabBack.setOnClickListener(v -> onBackPressed());
        btnAddToCart.setOnClickListener(v -> addToCart());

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
        fabBack = findViewById(R.id.fab_back);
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
                        displayProductDetails(currentProduct);
                        loadGalleryImages();
                        loadRelatedProducts();
                        displayTags();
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

    private void displayProductDetails(Product product) {
        // Set text fields
        tvProductName.setText(product.getName());
        tvRating.setText(String.format("%.1f ⭐ (%d reviews)", product.getRating(), product.getReviewCount()));
        tvSize.setText("Size: " + product.getSize());
        tvDescription.setText(product.getDescription());

        // Format benefits with bullet points
        if (product.getBenefits() != null) {
            String benefits = product.getBenefits().replace(",", "\n• ");
            tvBenefits.setText("• " + benefits);
        }

        tvHowToUse.setText(product.getHowToUse());
        tvIngredients.setText(product.getIngredients());

        // Calculate and display prices
        DecimalFormat df = new DecimalFormat("#.##");
        double discountedPrice = product.getDiscountedPrice();
        tvPrice.setText("$" + df.format(discountedPrice));

        if (product.getDiscount() > 0) {
            tvOriginalPrice.setText("$" + df.format(product.getPrice()));
            tvOriginalPrice.setVisibility(View.VISIBLE);
            tvOriginalPrice.setPaintFlags(tvOriginalPrice.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);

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
        // Implement add to cart functionality
        Toast.makeText(this, "Added " + currentProduct.getName() + " to cart", Toast.LENGTH_SHORT).show();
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

            Glide.with(ProductDetailsActivity.this)
                    .load(imageUrl)
                    .placeholder(R.drawable.placeholder_image)
                    .error(R.drawable.placeholder_image)
                    .centerCrop()
                    .into(holder.imageView);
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