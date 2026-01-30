package com.example.deempledot.CardItemsActivity;

import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.deempledot.ProductDetailsActivity.Product;
import com.example.deempledot.ProductDetailsActivity.ProductDetailsActivity;
import com.example.deempledot.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.DecimalFormat;
import java.util.List;

public class CartAdapter extends RecyclerView.Adapter<CartAdapter.ViewHolder> {

    private List<Product> cartItems;
    private Context context;
    private DecimalFormat df = new DecimalFormat("#,##0.00");
    private DatabaseReference cartRef;
    private OnCartUpdateListener listener;

    public interface OnCartUpdateListener {
        void onCartUpdated();
    }

    public CartAdapter(List<Product> cartItems, OnCartUpdateListener listener) {
        this.cartItems = cartItems;
        this.listener = listener;

        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
            String userId = auth.getCurrentUser().getUid();
            cartRef = FirebaseDatabase.getInstance().getReference("Users").child(userId).child("Cart");
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        View view = LayoutInflater.from(context).inflate(R.layout.item_cart_product, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Product product = cartItems.get(position);

        // Load product image
        if (product.getMainImage() != null && !product.getMainImage().isEmpty()) {
            Glide.with(context)
                    .load(product.getMainImage())
                    .placeholder(R.drawable.placeholder_image)
                    .error(R.drawable.placeholder_image)
                    .centerCrop()
                    .into(holder.imgProduct);
        } else {
            holder.imgProduct.setImageResource(R.drawable.placeholder_image);
        }

        // Set product details
        holder.tvProductTitle.setText(product.getName());

        // Show size if available
        if (product.getSize() != null && !product.getSize().isEmpty()) {
            holder.tvVariant.setText("Size: " + product.getSize());
            holder.tvVariant.setVisibility(View.VISIBLE);
        } else {
            holder.tvVariant.setVisibility(View.GONE);
        }

        // Set price
        holder.tvProductPrice.setText("₹" + df.format(product.getDiscountedPrice()));

        // Set quantity
        holder.tvQuantity.setText(String.valueOf(product.getQuantity()));

        // Calculate and set item total
        double itemTotal = product.getDiscountedPrice() * product.getQuantity();
        holder.tvItemTotal.setText("₹" + df.format(itemTotal));

        // Set click listeners
        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, ProductDetailsActivity.class);
            intent.putExtra("productId", product.getId());
            context.startActivity(intent);
        });

        // Remove button click listener - use product ID instead of position
        holder.btnRemove.setOnClickListener(v -> {
            removeFromCart(product.getId());
        });

        // Quantity increase button
        holder.btnIncrease.setOnClickListener(v -> {
            updateQuantity(product.getId(), true);
        });

        // Quantity decrease button
        holder.btnDecrease.setOnClickListener(v -> {
            updateQuantity(product.getId(), false);
        });
    }

    private void updateQuantity(String productId, boolean increase) {
        if (cartRef == null) return;

        cartRef.child(productId).get().addOnSuccessListener(dataSnapshot -> {
            if (dataSnapshot.exists()) {
                Product product = dataSnapshot.getValue(Product.class);
                if (product != null) {
                    if (increase) {
                        product.incrementQuantity();
                    } else {
                        if (product.getQuantity() > 1) {
                            product.decrementQuantity();
                        } else {
                            // Remove item if quantity becomes 0
                            removeFromCart(productId);
                            return;
                        }
                    }
                    cartRef.child(productId).setValue(product)
                            .addOnSuccessListener(aVoid -> {
                                // Refresh the entire list instead of updating single item
                                if (listener != null) listener.onCartUpdated();
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(context, "Failed to update quantity", Toast.LENGTH_SHORT).show();
                            });
                }
            }
        });
    }

    private void removeFromCart(String productId) {
        if (cartRef == null) return;

        cartRef.child(productId).removeValue()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(context, "Item removed from cart", Toast.LENGTH_SHORT).show();
                    if (listener != null) listener.onCartUpdated();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(context, "Failed to remove item", Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public int getItemCount() {
        return cartItems != null ? cartItems.size() : 0;
    }

    public void updateCartList(List<Product> newList) {
        if (cartItems != null) {
            cartItems.clear();
            cartItems.addAll(newList);
            notifyDataSetChanged();
        }
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgProduct;
        TextView tvProductTitle;
        TextView tvVariant;
        TextView tvProductPrice;
        ImageView btnRemove;
        ImageView btnIncrease;
        ImageView btnDecrease;
        TextView tvQuantity;
        TextView tvItemTotal;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            imgProduct = itemView.findViewById(R.id.img_product);
            tvProductTitle = itemView.findViewById(R.id.tv_product_title);
            tvVariant = itemView.findViewById(R.id.tv_variant);
            tvProductPrice = itemView.findViewById(R.id.tv_product_price);
            btnRemove = itemView.findViewById(R.id.btn_remove);
            btnIncrease = itemView.findViewById(R.id.btn_increase);
            btnDecrease = itemView.findViewById(R.id.btn_decrease);
            tvQuantity = itemView.findViewById(R.id.tv_quantity);
            tvItemTotal = itemView.findViewById(R.id.tv_item_total);
        }
    }
}