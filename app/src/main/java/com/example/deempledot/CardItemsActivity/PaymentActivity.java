package com.example.deempledot.CardItemsActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.deempledot.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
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

    private TextView tvTotalTop, tvTotalBottom, tvItemCount;
    private MaterialButton btnPlaceOrder;

    // Payment Option Views
    private View optionGpay, optionPhonePe, optionCard, optionCod;

    private double subtotal, discount, shipping, tax, total;
    private int itemCount;
    private String selectedPaymentMethod = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Get Data from Intent
        Intent intent = getIntent();
        subtotal = intent.getDoubleExtra("subtotal", 0);
        discount = intent.getDoubleExtra("discount", 0);
        shipping = intent.getDoubleExtra("shipping", 0);
        tax = intent.getDoubleExtra("tax", 0);
        total = intent.getDoubleExtra("total", 0);
        itemCount = intent.getIntExtra("itemCount", 0);

        initViews();
        setupPaymentOptions();
        updateUI();

        btnPlaceOrder.setOnClickListener(v -> {
            if (selectedPaymentMethod.isEmpty()) {
                Toast.makeText(this, "Please select a payment method", Toast.LENGTH_SHORT).show();
            } else {
                placeOrder();
            }
        });
    }

    private void initViews() {
        tvTotalTop = findViewById(R.id.tv_total_top);
        tvTotalBottom = findViewById(R.id.tv_total_bottom);
        tvItemCount = findViewById(R.id.tv_item_count);
        btnPlaceOrder = findViewById(R.id.btn_place_order);

        // Find Includes (These are the CardViews themselves)
        optionGpay = findViewById(R.id.option_gpay);
        optionPhonePe = findViewById(R.id.option_phonepe);
        optionCard = findViewById(R.id.option_card);
        optionCod = findViewById(R.id.option_cod);
    }

    private void setupPaymentOptions() {
        // Configure each card
        setupOption(optionGpay, "Google Pay", "UPI", R.drawable.ic_google_pay);
        setupOption(optionPhonePe, "PhonePe", "UPI", R.drawable.ic_payment);
        setupOption(optionCard, "Credit / Debit Card", "Visa, MasterCard, Rupay", R.drawable.ic_account);
        setupOption(optionCod, "Cash on Delivery", "Pay when you receive", R.drawable.ic_category);
    }

    private void setupOption(View view, String name, String desc, int iconRes) {
        TextView tvName = view.findViewById(R.id.tv_payment_name);
        TextView tvDesc = view.findViewById(R.id.tv_payment_desc);
        ImageView imgIcon = view.findViewById(R.id.img_payment_icon);

        tvName.setText(name);
        tvDesc.setText(desc);
        imgIcon.setImageResource(iconRes);

        view.setOnClickListener(v -> selectPaymentMethod(view, name));
    }

    private void selectPaymentMethod(View selectedView, String methodName) {
        selectedPaymentMethod = methodName;

        // Deselect all
        resetOption(optionGpay);
        resetOption(optionPhonePe);
        resetOption(optionCard);
        resetOption(optionCod);

        // Select clicked (FIX: Cast directly, do not use findViewById for the card)
        MaterialCardView card = (MaterialCardView) selectedView;
        RadioButton rb = selectedView.findViewById(R.id.radio_btn);

        // Use standard colors or define these in colors.xml
        card.setStrokeColor(getResources().getColor(android.R.color.holo_blue_dark)); // Highlight Color
        card.setStrokeWidth(6);
        // card.setCardBackgroundColor(...); // Optional: Change background
        rb.setChecked(true);
    }

    private void resetOption(View view) {
        // FIX: Cast directly, do not use findViewById for the card
        MaterialCardView card = (MaterialCardView) view;
        RadioButton rb = view.findViewById(R.id.radio_btn);

        card.setStrokeColor(getResources().getColor(android.R.color.darker_gray)); // Default Border
        card.setStrokeWidth(2);
        rb.setChecked(false);
    }

    private void updateUI() {
        DecimalFormat df = new DecimalFormat("#,##0.00");
        String formattedTotal = "₹" + df.format(total);

        tvTotalTop.setText(formattedTotal);
        tvTotalBottom.setText(formattedTotal);
        tvItemCount.setText(itemCount + " Items in Cart");
    }

    private void placeOrder() {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = auth.getCurrentUser().getUid();
        DatabaseReference ordersRef = FirebaseDatabase.getInstance().getReference("Users").child(userId).child("Orders");
        String orderId = ordersRef.push().getKey();

        Map<String, Object> order = new HashMap<>();
        order.put("orderId", orderId);
        order.put("userId", userId);
        order.put("orderDate", new SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault()).format(new Date()));
        order.put("total", total);
        order.put("paymentMethod", selectedPaymentMethod);
        order.put("status", "Processing");
        order.put("itemCount", itemCount);

        ordersRef.child(orderId).setValue(order).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                clearCart();
                Toast.makeText(this, "Order Placed Successfully!", Toast.LENGTH_SHORT).show();

                // Navigate to Success Screen
                Intent successIntent = new Intent(PaymentActivity.this, OrderSuccessActivity.class);
                successIntent.putExtra("orderId", orderId);
                startActivity(successIntent);
                finishAffinity(); // Clear back stack so they can't go back to payment
            } else {
                Toast.makeText(this, "Failed to place order.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void clearCart() {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
            FirebaseDatabase.getInstance().getReference("Users")
                    .child(auth.getCurrentUser().getUid()).child("Cart").removeValue();
        }
    }
}