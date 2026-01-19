package com.example.deempledot.CardItemsActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView; // Added import
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.deempledot.ProductDetailsActivity.Product;
import com.example.deempledot.ProductDetailsActivity.ProductAdapter;
import com.example.deempledot.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.io.Serializable;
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

    private NestedScrollView scrollViewContent;
    private View layoutBottomBar, layoutEmptyCart;
    private TextView tvSubtotal, tvDiscount, tvShipping, tvTax, tvTotalSummary, tvTotalBottom;
    private Button btnCheckout, btnContinueShopping;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Please login to view cart", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        userId = auth.getCurrentUser().getUid();
        cartRef = FirebaseDatabase.getInstance().getReference("Users").child(userId).child("Cart");

        initViews();

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        cartItems = new ArrayList<>();
        // Note: isCartView is true here, so "Add to Cart" buttons are usually hidden by Adapter logic
        productAdapter = new ProductAdapter(cartItems, this, true, this);
        recyclerView.setAdapter(productAdapter);

        loadCartItems();

        btnCheckout.setOnClickListener(v -> {
            if (cartItems.isEmpty()) {
                Toast.makeText(this, "Your cart is empty", Toast.LENGTH_SHORT).show();
            } else {
                proceedToCheckout();
            }
        });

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
        tvTotalSummary = findViewById(R.id.tv_total_summary);
        tvTotalBottom = findViewById(R.id.tv_total_bottom);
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
                        // Ensure product has total price calculation logic
                        subtotal += product.getTotalPrice();
                    }
                }
                productAdapter.notifyDataSetChanged();
                updateBillingSummary(subtotal);

                if (cartItems.isEmpty()) {
                    scrollViewContent.setVisibility(View.GONE);
                    layoutBottomBar.setVisibility(View.GONE);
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
        double discount = subtotal * 0.1;
        double shipping = cartItems.isEmpty() ? 0 : 50.0;
        double tax = subtotal * 0.18;
        double total = subtotal - discount + shipping + tax;

        tvSubtotal.setText("₹" + df.format(subtotal));
        tvDiscount.setText("-₹" + df.format(discount));
        tvShipping.setText("₹" + df.format(shipping));
        tvTax.setText("₹" + df.format(tax));
        tvTotalSummary.setText("₹" + df.format(total));
        tvTotalBottom.setText("₹" + df.format(total));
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
        intent.putExtra("cartItemsList", (Serializable) cartItems);

        startActivity(intent);
    }

    // --- INTERFACE IMPLEMENTATIONS ---

    @Override
    public void onProductClick(Product product) {
        // Optional: Navigate to ProductDetails if user clicks an item in cart
    }

    /**
     * FIXED: This method is required by the updated OnProductClickListener interface.
     * Since this is the Cart screen, we likely don't need the "Flying Image" animation
     * here (as the item is already in the cart). We can leave it empty.
     */
    @Override
    public void onAddToCartClick(Product product, ImageView sourceImage) {
        // No animation needed inside Cart Activity
    }

    @Override
    public void onCartUpdated() {
        // The ValueEventListener automatically handles UI updates,
        // but you can add specific logic here if needed.
    }
}