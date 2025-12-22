package com.example.deempledot.CardItemsActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.example.deempledot.ProductDetailsActivity.Product;
import com.example.deempledot.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class PaymentActivity extends AppCompatActivity {

    private TextView tvTotalTop, tvTotalBottom, tvItemCount;
    private MaterialButton btnPlaceOrder;
    private View optionGpay, optionPhonePe, optionCard, optionCod;

    private double total;
    private int itemCount;
    private String selectedPaymentMethod = "";

    // Store the products passed from Cart
    private List<Product> cartProducts;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        Intent intent = getIntent();
        total = intent.getDoubleExtra("total", 0);
        itemCount = intent.getIntExtra("itemCount", 0);

        // NEW: Retrieve the list
        cartProducts = (List<Product>) intent.getSerializableExtra("cartItemsList");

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
        optionGpay = findViewById(R.id.option_gpay);
        optionPhonePe = findViewById(R.id.option_phonepe);
        optionCard = findViewById(R.id.option_card);
        optionCod = findViewById(R.id.option_cod);
    }

    private void setupPaymentOptions() {
        setupOption(optionGpay, "Google Pay", "UPI", R.drawable.ic_google_pay);
        setupOption(optionPhonePe, "PhonePe", "UPI", R.drawable.ic_phonepe);
        setupOption(optionCard, "Credit / Debit Card", "Visa, MasterCard", R.drawable.ic_debit_card);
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
        resetOption(optionGpay);
        resetOption(optionPhonePe);
        resetOption(optionCard);
        resetOption(optionCod);
        MaterialCardView card = (MaterialCardView) selectedView;
        RadioButton rb = selectedView.findViewById(R.id.radio_btn);
        card.setStrokeColor(getResources().getColor(android.R.color.holo_blue_dark));
        card.setStrokeWidth(6);
        rb.setChecked(true);
    }

    private void resetOption(View view) {
        MaterialCardView card = (MaterialCardView) view;
        RadioButton rb = view.findViewById(R.id.radio_btn);
        card.setStrokeColor(getResources().getColor(android.R.color.darker_gray));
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

        // 1. Prepare Main Order Data
        Map<String, Object> orderMap = new HashMap<>();
        orderMap.put("orderId", orderId);
        orderMap.put("userId", userId);
        orderMap.put("orderDate", new SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault()).format(new Date()));
        orderMap.put("total", total);
        orderMap.put("paymentMethod", selectedPaymentMethod);
        orderMap.put("status", "Processing");
        orderMap.put("itemCount", itemCount);

        // 2. Prepare Items List (This matches your requested JSON structure)
        // Firebase will save a List as indexed keys: "0": {..}, "1": {..}
        List<Map<String, Object>> itemsList = new ArrayList<>();

        if (cartProducts != null) {
            for (Product p : cartProducts) {
                Map<String, Object> item = new HashMap<>();
                item.put("productId", p.getProductId()); // Ensure your Product class has this getter
                item.put("name", p.getProductName());    // Ensure your Product class has this getter
                item.put("price", p.getProductPrice());  // Ensure your Product class has this getter
                item.put("quantity", p.getProductQuantity()); // Ensure your Product class has this getter
                item.put("imageUrl", p.getProductImageUrl()); // Ensure your Product class has this getter
                itemsList.add(item);
            }
        }
        orderMap.put("items", itemsList);

        // 3. Save to Firebase
        ordersRef.child(orderId).setValue(orderMap).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                clearCart();
                Toast.makeText(this, "Order Placed Successfully!", Toast.LENGTH_SHORT).show();
                Intent successIntent = new Intent(PaymentActivity.this, OrderSuccessActivity.class);
                successIntent.putExtra("orderId", orderId);
                successIntent.putExtra("total", total);
                startActivity(successIntent);
                finishAffinity();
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