package com.example.deempledot.MyOrdersActivity;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.deempledot.R;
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
        DecimalFormat df = new DecimalFormat("#,##0.00");

        String orderIdDisplay = order.getOrderId();
        if(orderIdDisplay.length() > 8) orderIdDisplay = orderIdDisplay.substring(0, 8);

        holder.tvOrderId.setText("Order #" + orderIdDisplay.toUpperCase());
        holder.tvDate.setText(order.getOrderDate());
        holder.tvTotal.setText("₹" + df.format(order.getTotal()));

        // Count logic: Check list size first, fallback to itemCount field
        int count = 0;
        if (order.getItems() != null) {
            count = order.getItems().size();
        } else {
            count = order.getItemCount();
        }
        holder.tvItems.setText(count + (count == 1 ? " Item" : " Items"));

        // Status Styling
        String status = order.getStatus() != null ? order.getStatus() : "Processing";
        holder.tvStatus.setText(status);

        if (status.equalsIgnoreCase("Delivered")) {
            holder.tvStatus.setTextColor(Color.parseColor("#2E7D32"));
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_chip_green);
        } else if (status.equalsIgnoreCase("Processing")) {
            holder.tvStatus.setTextColor(Color.parseColor("#E65100"));
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_chip_orange);
        } else {
            holder.tvStatus.setTextColor(Color.parseColor("#C62828"));
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_chip_red);
        }

        // Expand/Collapse Logic
        boolean isExpanded = order.isExpanded();
        holder.rvItems.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
        holder.btnExpand.setRotation(isExpanded ? 180f : 0f);

        if (isExpanded && order.getItems() != null) {
            OrderProductsAdapter itemsAdapter = new OrderProductsAdapter(context, order.getItems());
            holder.rvItems.setLayoutManager(new LinearLayoutManager(context));
            holder.rvItems.setAdapter(itemsAdapter);
        }

        holder.itemView.setOnClickListener(v -> {
            order.setExpanded(!order.isExpanded());
            notifyItemChanged(position);
        });
    }

    @Override
    public int getItemCount() {
        return orderList.size();
    }

    static class OrderViewHolder extends RecyclerView.ViewHolder {
        TextView tvOrderId, tvDate, tvStatus, tvItems, tvTotal;
        ImageView btnExpand;
        RecyclerView rvItems;

        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvOrderId = itemView.findViewById(R.id.tvOrderId);
            tvDate = itemView.findViewById(R.id.tvOrderDate);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvItems = itemView.findViewById(R.id.tvItemCount);
            tvTotal = itemView.findViewById(R.id.tvOrderTotal);
            btnExpand = itemView.findViewById(R.id.btnExpand);
            rvItems = itemView.findViewById(R.id.rvOrderItems);
        }
    }
}