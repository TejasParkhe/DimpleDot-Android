package com.example.deempledot.WishlistActivity;

import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.deempledot.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class WishlistActivity extends AppCompatActivity implements WishlistAdapter.OnWishlistUpdateListener {

    private RecyclerView recyclerView;
    private TextView tvEmpty;
    private WishlistAdapter wishlistAdapter;
    private List<Wishlist> wishlistItems;
    private DatabaseReference wishlistRef;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_wishlist);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize Firebase
        auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
            String userId = auth.getCurrentUser().getUid();
            wishlistRef = FirebaseDatabase.getInstance()
                    .getReference("Users")
                    .child(userId)
                    .child("Wishlist");
        }

        // Initialize views
        recyclerView = findViewById(R.id.recyclerView);
        tvEmpty = findViewById(R.id.tv_empty);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        wishlistItems = new ArrayList<>();
        wishlistAdapter = new WishlistAdapter(wishlistItems, this);
        recyclerView.setAdapter(wishlistAdapter);

        // Load wishlist items
        loadWishlistItems();
    }

    private void loadWishlistItems() {
        if (wishlistRef == null) {
            Toast.makeText(this, "Please login to view wishlist", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        wishlistRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                wishlistItems.clear();

                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Wishlist wishlistItem = dataSnapshot.getValue(Wishlist.class);
                    if (wishlistItem != null) {
                        wishlistItem.setId(dataSnapshot.getKey());
                        wishlistItems.add(wishlistItem);
                    }
                }

                wishlistAdapter.notifyDataSetChanged();

                // Show/hide empty state
                if (wishlistItems.isEmpty()) {
                    tvEmpty.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                } else {
                    tvEmpty.setVisibility(View.GONE);
                    recyclerView.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(WishlistActivity.this, "Failed to load wishlist", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onWishlistUpdated() {
        // Wishlist was updated, adapter will handle the refresh
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // Option 1: Create menu item programmatically
        menu.add(0, 1, 0, "Clear All")
                .setIcon(R.drawable.ic_delete)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);

        // Option 2: Use resource file (if you create menu_wishlist.xml)
        // getMenuInflater().inflate(R.menu.menu_wishlist, menu);

        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        // Option 1: Using programmatic ID
        if (item.getItemId() == 1) {
            clearAllWishlistItems();
            return true;
        }

        // Option 2: Using resource ID (if using menu_wishlist.xml)
        // if (item.getItemId() == R.id.action_clear_all) {
        //     clearAllWishlistItems();
        //     return true;
        // }

        return super.onOptionsItemSelected(item);
    }

    private void clearAllWishlistItems() {
        if (wishlistRef == null) return;

        wishlistRef.removeValue().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(this, "Wishlist cleared", Toast.LENGTH_SHORT).show();
            }
        });
    }
}