package com.example.deempledot.CardItemsActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.NestedScrollView; // IMPORT ADDED
import androidx.recyclerview.widget.LinearLayoutManager; // IMPORT ADDED
import androidx.recyclerview.widget.RecyclerView;

import com.example.deempledot.ProductDetailsActivity.Product;
import com.example.deempledot.ProductDetailsActivity.ProductAdapter;
import com.example.deempledot.R;
import com.google.android.material.appbar.MaterialToolbar; // IMPORT ADDED
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

public class CartActivity extends AppCompatActivity implements
        ProductAdapter.OnProductClickListener,
        ProductAdapter.OnCartUpdateListener {

    private RecyclerView recyclerView;
    private ProductAdapter productAdapter;
    private List<Product> cartItems;
    private DatabaseReference cartRef;
    private String userId;

    // UI Views
    private NestedScrollView scrollViewContent; // Content wrapper
    private View layoutBottomBar;               // Bottom Checkout Bar
    private View layoutEmptyCart;               // Empty State Layout

    // Billing Text Views
    private TextView tvSubtotal, tvDiscount, tvShipping, tvTax;
    private TextView tvTotalSummary; // Total inside the billing card
    private TextView tvTotalBottom;  // Total inside the bottom bar

    private Button btnCheckout;
    private Button btnContinueShopping;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart);

        // Setup Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish()); // Handle Back Arrow

        // Initialize Firebase
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Please login to view cart", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        userId = auth.getCurrentUser().getUid();
        cartRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(userId)
                .child("Cart");

        initViews();

        // Setup RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        cartItems = new ArrayList<>();
        productAdapter = new ProductAdapter(cartItems, this, true, this);
        recyclerView.setAdapter(productAdapter);

        // Load cart items
        loadCartItems();

        // Check Out Button Logic
        btnCheckout.setOnClickListener(v -> {
            if (cartItems.isEmpty()) {
                Toast.makeText(this, "Your cart is empty", Toast.LENGTH_SHORT).show();
            } else {
                proceedToCheckout();
            }
        });

        // Continue Shopping Button Logic
        if (btnContinueShopping != null) {
            btnContinueShopping.setOnClickListener(v -> finish());
        }
    }

    private void initViews() {
        scrollViewContent = findViewById(R.id.scrollViewContent);
        layoutBottomBar = findViewById(R.id.layout_bottom_bar);
        layoutEmptyCart = findViewById(R.id.layout_empty_cart);

        recyclerView = findViewById(R.id.recycler_cart);

        tvSubtotal = findViewById(R.id.tv_subtotal);
        tvDiscount = findViewById(R.id.tv_discount);
        tvShipping = findViewById(R.id.tv_shipping);
        tvTax = findViewById(R.id.tv_tax);

        tvTotalSummary = findViewById(R.id.tv_total_summary); // In Card
        tvTotalBottom = findViewById(R.id.tv_total_bottom);   // In Bottom Bar

        btnCheckout = findViewById(R.id.btn_checkout);
        btnContinueShopping = findViewById(R.id.btn_continue_shopping);
    }

    private void loadCartItems() {
        cartRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                cartItems.clear();
                double subtotal = 0.0;

                for (DataSnapshot itemSnapshot : snapshot.getChildren()) {
                    Product product = itemSnapshot.getValue(Product.class);
                    if (product != null) {
                        cartItems.add(product);
                        subtotal += product.getTotalPrice();
                    }
                }

                productAdapter.notifyDataSetChanged();
                updateBillingSummary(subtotal);

                // Show/Hide Logic
                if (cartItems.isEmpty()) {
                    scrollViewContent.setVisibility(View.GONE);
                    layoutBottomBar.setVisibility(View.GONE); // Hide checkout bar
                    layoutEmptyCart.setVisibility(View.VISIBLE);
                } else {
                    scrollViewContent.setVisibility(View.VISIBLE);
                    layoutBottomBar.setVisibility(View.VISIBLE);
                    layoutEmptyCart.setVisibility(View.GONE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(CartActivity.this, "Failed to load cart", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateBillingSummary(double subtotal) {
        DecimalFormat df = new DecimalFormat("#,##0.00");

        double discount = subtotal * 0.1; // 10%
        double shipping = cartItems.isEmpty() ? 0 : 50.0;
        double tax = subtotal * 0.18; // 18%
        double total = subtotal - discount + shipping + tax;

        // Set Texts
        tvSubtotal.setText("₹" + df.format(subtotal));
        tvDiscount.setText("-₹" + df.format(discount));
        tvShipping.setText("₹" + df.format(shipping));
        tvTax.setText("₹" + df.format(tax));

        // Update both Total displays
        String totalFormatted = "₹" + df.format(total);
        tvTotalSummary.setText(totalFormatted);
        tvTotalBottom.setText(totalFormatted);
    }

    private void proceedToCheckout() {
        Intent intent = new Intent(this, PaymentActivity.class);

        double subtotal = 0.0;
        for (Product item : cartItems) {
            subtotal += item.getTotalPrice();
        }

        double discount = subtotal * 0.1;
        double shipping = 50.0;
        double tax = subtotal * 0.18;
        double total = subtotal - discount + shipping + tax;

        intent.putExtra("subtotal", subtotal);
        intent.putExtra("discount", discount);
        intent.putExtra("shipping", shipping);
        intent.putExtra("tax", tax);
        intent.putExtra("total", total);
        intent.putExtra("itemCount", cartItems.size());

        startActivity(intent);
    }

    @Override
    public void onProductClick(Product product) {
        // Optional: Open Product Details
    }

    @Override
    public void onCartUpdated() {
        // If triggered manually, reload (though listener usually handles it)
        // loadCartItems(); // Not needed if addValueEventListener is active
    }
}