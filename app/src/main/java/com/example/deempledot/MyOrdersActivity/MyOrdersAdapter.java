package com.example.deempledot.MyOrdersActivity;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.deempledot.R;
import com.google.android.material.button.MaterialButton;

import java.text.DecimalFormat;
import java.util.List;

public class MyOrdersAdapter extends RecyclerView.Adapter<MyOrdersAdapter.OrderViewHolder> {

    private Context context;
    private List<Order> orderList;

    public MyOrdersAdapter(Context context, List<Order> orderList) {
        this.context = context;
        this.orderList = orderList;
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_order_card, parent, false);
        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        Order order = orderList.get(position);
        DecimalFormat df = new DecimalFormat("#,##0");

        holder.tvOrderId.setText("Order #" + order.getOrderId().substring(0, 8).toUpperCase()); // Shorten ID
        holder.tvDate.setText(order.getOrderDate());
        holder.tvItems.setText(order.getItemCount() + " Items");
        holder.tvPayment.setText("Paid via " + order.getPaymentMethod());
        holder.tvTotal.setText("₹" + df.format(order.getTotal()));
        holder.tvStatus.setText(order.getStatus());

        // Status Styling
        String status = order.getStatus().toLowerCase();
        if (status.contains("delivered")) {
            holder.tvStatus.setTextColor(Color.parseColor("#4CAF50")); // Green
                holder.tvStatus.setBackgroundResource(R.drawable.bg_status_chip_green);
        } else if (status.contains("cancel")) {
            holder.tvStatus.setTextColor(Color.parseColor("#F44336")); // Red
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_chip_red);
        } else {
            holder.tvStatus.setTextColor(Color.parseColor("#FF9800")); // Orange
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_chip_orange);
        }

        holder.btnTrack.setOnClickListener(v ->
                Toast.makeText(context, "Tracking functionality coming soon!", Toast.LENGTH_SHORT).show()
        );
    }

    @Override
    public int getItemCount() {
        return orderList.size();
    }

    public static class OrderViewHolder extends RecyclerView.ViewHolder {
        TextView tvOrderId, tvDate, tvStatus, tvItems, tvPayment, tvTotal;
        MaterialButton btnTrack;

        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvOrderId = itemView.findViewById(R.id.tvOrderId);
            tvDate = itemView.findViewById(R.id.tvOrderDate);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvItems = itemView.findViewById(R.id.tvItemCount);
            tvPayment = itemView.findViewById(R.id.tvPaymentMethod);
            tvTotal = itemView.findViewById(R.id.tvOrderTotal);
            btnTrack = itemView.findViewById(R.id.btnTrackOrder);
        }
    }
}