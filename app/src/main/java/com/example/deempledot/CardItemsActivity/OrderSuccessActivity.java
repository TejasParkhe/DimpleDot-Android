package com.example.deempledot.CardItemsActivity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.deempledot.MainActivity.MainActivity;
import com.example.deempledot.OrderTrackingFragment.TrackOrderActivity; // Import Tracking Activity
import com.example.deempledot.R;
import com.google.android.material.button.MaterialButton;

import java.text.DecimalFormat;

public class OrderSuccessActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_success);

        // 1. Get Data from previous activity
        Intent intent = getIntent();
        String orderId = intent.getStringExtra("orderId");
        double total = intent.getDoubleExtra("total", 0);

        // 2. Initialize Views
        TextView tvOrderId = findViewById(R.id.tvOrderId);
        TextView tvTotal = findViewById(R.id.tvOrderTotal);
        MaterialButton btnTrack = findViewById(R.id.btnTrackOrder);
        MaterialButton btnHome = findViewById(R.id.btnHome);

        // 3. Set Data
        if (orderId != null) {
            tvOrderId.setText("#" + orderId.substring(0, Math.min(orderId.length(), 8)).toUpperCase());
        }
        tvTotal.setText("₹" + new DecimalFormat("#,##0.00").format(total));

        // 4. Track Order Button -> Goes to Live Map
        btnTrack.setOnClickListener(v -> {
            Intent trackIntent = new Intent(OrderSuccessActivity.this, TrackOrderActivity.class);
            trackIntent.putExtra("orderId", orderId); // Pass ID if tracking needs it
            startActivity(trackIntent);
            finish(); // Close success screen
        });

        // 5. Continue Shopping -> Goes Home
        btnHome.setOnClickListener(v -> {
            Intent homeIntent = new Intent(OrderSuccessActivity.this, MainActivity.class);
            homeIntent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(homeIntent);
            finish();
        });
    }
}