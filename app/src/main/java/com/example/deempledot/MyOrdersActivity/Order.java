package com.example.deempledot.MyOrdersActivity;

import java.util.List;

public class Order {
    private String orderId;
    private String orderDate;
    private double total;
    private String status;
    private int itemCount;
    private String paymentMethod;
    private List<OrderItem> items; // This will automatically map the "0", "1" JSON keys to a List
    private boolean isExpanded = false;

    public Order() { } // Required for Firebase

    public Order(String orderId, String orderDate, double total, String status, int itemCount, String paymentMethod, List<OrderItem> items) {
        this.orderId = orderId;
        this.orderDate = orderDate;
        this.total = total;
        this.status = status;
        this.itemCount = itemCount;
        this.paymentMethod = paymentMethod;
        this.items = items;
    }

    public String getOrderId() { return orderId; }
    public String getOrderDate() { return orderDate; }
    public double getTotal() { return total; }
    public String getStatus() { return status; }
    public int getItemCount() { return itemCount; }
    public String getPaymentMethod() { return paymentMethod; }
    public List<OrderItem> getItems() { return items; }

    public boolean isExpanded() { return isExpanded; }
    public void setExpanded(boolean expanded) { isExpanded = expanded; }

    // Matches the structure saved in PaymentActivity
    public static class OrderItem {
        private String productId;
        private String name;
        private String imageUrl;
        private double price;
        private int quantity;

        public OrderItem() {} // Required for Firebase

        public String getProductId() { return productId; }
        public String getName() { return name; }
        public String getImageUrl() { return imageUrl; }
        public double getPrice() { return price; }
        public int getQuantity() { return quantity; }
    }
}