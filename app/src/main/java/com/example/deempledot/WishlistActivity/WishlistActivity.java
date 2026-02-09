package com.example.deempledot.WishlistActivity;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.deempledot.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class WishlistActivity extends AppCompatActivity implements WishlistAdapter.OnWishlistActionListener {

    private RecyclerView recyclerView;
    private WishlistAdapter adapter;
    private List<Wishlist> wishlistList;
    private LinearLayout layoutEmpty;
    private ProgressBar progressBar;
    private DatabaseReference wishlistRef;
    private MaterialButton btnStartShopping;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wishlist);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.recyclerView);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        progressBar = findViewById(R.id.progressBar);
        btnStartShopping = findViewById(R.id.btnStartShopping);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        wishlistList = new ArrayList<>();
        adapter = new WishlistAdapter(this, wishlistList, this);
        recyclerView.setAdapter(adapter);

        setupSwipeToDelete();

        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
            wishlistRef = FirebaseDatabase.getInstance()
                    .getReference("Users")
                    .child(auth.getCurrentUser().getUid())
                    .child("Wishlist");
            loadWishlist();
        } else {
            Toast.makeText(this, "Please login to view wishlist", Toast.LENGTH_SHORT).show();
            finish();
        }

        btnStartShopping.setOnClickListener(v -> finish());
    }

    private void loadWishlist() {
        progressBar.setVisibility(View.VISIBLE);
        wishlistRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                wishlistList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Wishlist item = ds.getValue(Wishlist.class);
                    if (item != null) {
                        item.setProductId(ds.getKey());
                        wishlistList.add(item);
                    }
                }
                adapter.notifyDataSetChanged();
                progressBar.setVisibility(View.GONE);
                checkEmptyState();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(WishlistActivity.this, "Failed to load", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupSwipeToDelete() {
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                Wishlist deletedItem = wishlistList.get(position);

                adapter.removeItem(position);

                Snackbar.make(recyclerView, "Item removed", Snackbar.LENGTH_LONG)
                        .setAction("Undo", v -> wishlistRef.child(deletedItem.getProductId()).setValue(deletedItem))
                        .show();
            }
        }).attachToRecyclerView(recyclerView);
    }

    private void checkEmptyState() {
        if (wishlistList.isEmpty()) {
            layoutEmpty.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            layoutEmpty.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onItemRemoved() {
        checkEmptyState();
    }
}