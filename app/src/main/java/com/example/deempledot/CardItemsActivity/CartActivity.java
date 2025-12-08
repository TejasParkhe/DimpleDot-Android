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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.deempledot.ProductDetailsActivity.Product;
import com.example.deempledot.ProductDetailsActivity.ProductAdapter;

import com.example.deempledot.R;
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

    // Billing views
    private TextView tvSubtotal, tvDiscount, tvShipping, tvTax, tvTotal;
    private LinearLayout layoutEmptyCart;
    private Button btnCheckout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart);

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

        // Initialize views
        initViews();

        // Setup RecyclerView
        recyclerView = findViewById(R.id.recycler_cart);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        cartItems = new ArrayList<>();
        productAdapter = new ProductAdapter(cartItems, this, true, this);
        recyclerView.setAdapter(productAdapter);

        // Load cart items
        loadCartItems();

        // Setup checkout button
        btnCheckout.setOnClickListener(v -> {
            if (cartItems.isEmpty()) {
                Toast.makeText(this, "Your cart is empty", Toast.LENGTH_SHORT).show();
            } else {
                proceedToCheckout();
            }
        });
    }

    private void initViews() {
        recyclerView = findViewById(R.id.recycler_cart);
        tvSubtotal = findViewById(R.id.tv_subtotal);
        tvDiscount = findViewById(R.id.tv_discount);
        tvShipping = findViewById(R.id.tv_shipping);
        tvTax = findViewById(R.id.tv_tax);
        tvTotal = findViewById(R.id.tv_total);
        layoutEmptyCart = findViewById(R.id.layout_empty_cart);
        btnCheckout = findViewById(R.id.btn_checkout);

        // Back button
        findViewById(R.id.fab_back).setOnClickListener(v -> onBackPressed());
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

                // Show/hide empty cart message
                if (cartItems.isEmpty()) {
                    recyclerView.setVisibility(View.GONE);
                    layoutEmptyCart.setVisibility(View.VISIBLE);
                } else {
                    recyclerView.setVisibility(View.VISIBLE);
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
        DecimalFormat df = new DecimalFormat("#.##");

        // Calculate values
        double discount = subtotal * 0.1; // 10% discount
        double shipping = cartItems.isEmpty() ? 0 : 50.0; // ₹50 shipping
        double tax = subtotal * 0.18; // 18% tax
        double total = subtotal - discount + shipping + tax;

        // Update UI
        tvSubtotal.setText("₹" + df.format(subtotal));
        tvDiscount.setText("-₹" + df.format(discount));
        tvShipping.setText("₹" + df.format(shipping));
        tvTax.setText("₹" + df.format(tax));
        tvTotal.setText("₹" + df.format(total));
    }

    private void proceedToCheckout() {
        Intent intent = new Intent(this, PaymentActivity.class);

        // Calculate order summary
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
        // Handle product click if needed
    }

    @Override
    public void onCartUpdated() {
        // Recalculate billing when cart is updated
        loadCartItems();
    }
}