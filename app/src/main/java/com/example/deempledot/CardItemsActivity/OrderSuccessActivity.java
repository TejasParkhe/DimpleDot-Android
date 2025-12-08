package com.example.deempledot.CardItemsActivity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.deempledot.R;

import java.text.DecimalFormat;

public class OrderSuccessActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_success);

        // Get order details
        Intent intent = getIntent();
        String orderId = intent.getStringExtra("orderId");
        double total = intent.getDoubleExtra("total", 0);

        // Display order details
        TextView tvOrderId = findViewById(R.id.tv_order_id);
        TextView tvTotal = findViewById(R.id.tv_order_total);

        tvOrderId.setText("Order #" + orderId.substring(0, 8));
        tvTotal.setText("₹" + new DecimalFormat("#.##").format(total));

        // Setup buttons
        Button btnViewOrders = findViewById(R.id.btn_view_orders);
        Button btnContinueShopping = findViewById(R.id.btn_continue_shopping);

        btnViewOrders.setOnClickListener(v -> {
            // Navigate to orders activity
            Intent ordersIntent = new Intent(this, OrderSuccessActivity.class);
            startActivity(ordersIntent);
            finish();
        });

        btnContinueShopping.setOnClickListener(v -> {
            // Navigate to home/product list
            Intent homeIntent = new Intent(this, com.example.deempledot.ProductListActivity.ProductListActivity.class);
            homeIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(homeIntent);
            finish();
        });
    }
}