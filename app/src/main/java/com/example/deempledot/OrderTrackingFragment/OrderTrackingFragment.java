package com.example.deempledot.OrderTrackingFragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.deempledot.R;

public class OrderTrackingFragment extends Fragment {

    private TextView tvOrderId, tvExpectedDate;

    public OrderTrackingFragment() {
        // Required empty public constructor
    }

    public static OrderTrackingFragment newInstance(String orderId) {
        OrderTrackingFragment fragment = new OrderTrackingFragment();
        Bundle args = new Bundle();
        args.putString("order_id", orderId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_order_tracking, container, false);

        tvOrderId = view.findViewById(R.id.tv_order_id);
        tvExpectedDate = view.findViewById(R.id.tv_expected_date);

        // Retrieve data passed via newInstance
        if (getArguments() != null) {
            String id = getArguments().getString("order_id");
            tvOrderId.setText("Order ID: #" + id);
        }

        return view;
    }

    // You can call this method to update the status dynamically from your Activity
    public void updateStatus(String status, String date) {
        if (tvExpectedDate != null) {
            tvExpectedDate.setText("Estimated Delivery: " + date);
        }
    }
}