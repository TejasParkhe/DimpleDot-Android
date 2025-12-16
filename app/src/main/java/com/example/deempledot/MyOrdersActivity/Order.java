package com.example.deempledot.MyOrdersActivity;

public class Order {
    private String orderId;
    private String orderDate;
    private double total;
    private String status;
    private int itemCount;
    private String paymentMethod;

    public Order() {
        // Default constructor required for Firebase
    }

    public Order(String orderId, String orderDate, double total, String status, int itemCount, String paymentMethod) {
        this.orderId = orderId;
        this.orderDate = orderDate;
        this.total = total;
        this.status = status;
        this.itemCount = itemCount;
        this.paymentMethod = paymentMethod;
    }

    public String getOrderId() { return orderId; }
    public String getOrderDate() { return orderDate; }
    public double getTotal() { return total; }
    public String getStatus() { return status; }
    public int getItemCount() { return itemCount; }
    public String getPaymentMethod() { return paymentMethod; }
}