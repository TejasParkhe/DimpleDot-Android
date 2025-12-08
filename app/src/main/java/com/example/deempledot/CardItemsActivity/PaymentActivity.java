package com.example.deempledot.CardItemsActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.deempledot.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class PaymentActivity extends AppCompatActivity {

    private TextView tvSubtotal, tvDiscount, tvShipping, tvTax, tvTotal;
    private RadioGroup rgPaymentMethod;
    private Button btnPlaceOrder;

    private double subtotal, discount, shipping, tax, total;
    private int itemCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment);

        // Get order summary from intent
        Intent intent = getIntent();
        subtotal = intent.getDoubleExtra("subtotal", 0);
        discount = intent.getDoubleExtra("discount", 0);
        shipping = intent.getDoubleExtra("shipping", 0);
        tax = intent.getDoubleExtra("tax", 0);
        total = intent.getDoubleExtra("total", 0);
        itemCount = intent.getIntExtra("itemCount", 0);

        // Initialize views
        initViews();
        updateOrderSummary();

        // Setup place order button
        btnPlaceOrder.setOnClickListener(v -> {
            if (rgPaymentMethod.getCheckedRadioButtonId() == -1) {
                Toast.makeText(this, "Please select a payment method", Toast.LENGTH_SHORT).show();
                return;
            }

            placeOrder();
        });

        // Back button
        findViewById(R.id.fab_back).setOnClickListener(v -> onBackPressed());
    }

    private void initViews() {
        tvSubtotal = findViewById(R.id.tv_subtotal);
        tvDiscount = findViewById(R.id.tv_discount);
        tvShipping = findViewById(R.id.tv_shipping);
        tvTax = findViewById(R.id.tv_tax);
        tvTotal = findViewById(R.id.tv_total);
        rgPaymentMethod = findViewById(R.id.rg_payment_method);
        btnPlaceOrder = findViewById(R.id.btn_place_order);

        // Set item count
        TextView tvItemCount = findViewById(R.id.tv_item_count);
        tvItemCount.setText(itemCount + " items");
    }

    private void updateOrderSummary() {
        DecimalFormat df = new DecimalFormat("#.##");

        tvSubtotal.setText("₹" + df.format(subtotal));
        tvDiscount.setText("-₹" + df.format(discount));
        tvShipping.setText("₹" + df.format(shipping));
        tvTax.setText("₹" + df.format(tax));
        tvTotal.setText("₹" + df.format(total));
    }

    private void placeOrder() {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Please login to place order", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = auth.getCurrentUser().getUid();
        DatabaseReference ordersRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(userId)
                .child("Orders");

        String orderId = ordersRef.push().getKey();
        String paymentMethod = getPaymentMethod();

        // Create order data
        Map<String, Object> order = new HashMap<>();
        order.put("orderId", orderId);
        order.put("userId", userId);
        order.put("orderDate", new SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault()).format(new Date()));
        order.put("subtotal", subtotal);
        order.put("discount", discount);
        order.put("shipping", shipping);
        order.put("tax", tax);
        order.put("total", total);
        order.put("paymentMethod", paymentMethod);
        order.put("status", "Processing");
        order.put("itemCount", itemCount);

        // Save order
        ordersRef.child(orderId).setValue(order)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // Clear cart after successful order
                        clearCart();

                        // Show success message and navigate to order confirmation
                        Toast.makeText(this, "Order placed successfully!", Toast.LENGTH_SHORT).show();

                        Intent successIntent = new Intent(this, OrderSuccessActivity.class);
                        successIntent.putExtra("orderId", orderId);
                        successIntent.putExtra("total", total);
                        startActivity(successIntent);
                        finish();
                    } else {
                        Toast.makeText(this, "Failed to place order", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private String getPaymentMethod() {
        int selectedId = rgPaymentMethod.getCheckedRadioButtonId();
        RadioButton radioButton = findViewById(selectedId);
        return radioButton.getText().toString();
    }

    private void clearCart() {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) return;

        String userId = auth.getCurrentUser().getUid();
        DatabaseReference cartRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(userId)
                .child("Cart");

        cartRef.removeValue();
    }
}