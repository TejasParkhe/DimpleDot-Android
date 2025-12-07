package com.example.deempledot.ProductDetailsActivity;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.example.deempledot.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.DecimalFormat;

public class ProductDetailsActivity extends AppCompatActivity {

    private DatabaseReference databaseReference;
    private String productId;

    // Views
    private ImageView imgProductMain;
    private TextView tvProductName, tvRating, tvSize, tvPrice, tvOriginalPrice, tvDiscountBadge;
    private TextView tvDescription, tvBenefits, tvHowToUse, tvIngredients;
    private MaterialButton btnAddToCart;
    private FloatingActionButton fabBack;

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
        databaseReference = FirebaseDatabase.getInstance().getReference("Products").child(productId);

        // Initialize views
        initViews();

        // Load product details
        loadProductDetails();

        // Set click listeners
        fabBack.setOnClickListener(v -> onBackPressed());
        btnAddToCart.setOnClickListener(v -> addToCart());
    }

    private void initViews() {
        imgProductMain = findViewById(R.id.img_product_main);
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
        btnAddToCart = findViewById(R.id.btn_add_to_cart);
        fabBack = findViewById(R.id.fab_back);
    }

    private void loadProductDetails() {
        databaseReference.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    Product product = dataSnapshot.getValue(Product.class);
                    if (product != null) {
                        displayProductDetails(product);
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
        // Load main image
        if (product.getMainImage() != null && !product.getMainImage().isEmpty()) {
            Glide.with(this)
                    .load(product.getMainImage())
                    .placeholder(R.drawable.placeholder_image)
                    .into(imgProductMain);
        }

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

    private void addToCart() {
        // Implement add to cart functionality
        Toast.makeText(this, "Added to cart", Toast.LENGTH_SHORT).show();
    }
}