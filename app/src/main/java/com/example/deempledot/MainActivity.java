package com.example.deempledot;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.deempledot.AccountFragment.AccountFragment;
import com.example.deempledot.CardItemsActivity.AddToCartAnimation;
import com.example.deempledot.CardItemsActivity.CartActivity;
import com.example.deempledot.CategoryFragment.CategoryFragment;
import com.example.deempledot.HomeFragment.HomeFragment;
import com.example.deempledot.OrderTrackingFragment.OrderTrackingFragment;
import com.example.deempledot.ProductDetailsActivity.Product;
import com.example.deempledot.SigninandSignup.LoginActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private static final String PREFS_NAME = "AppPrefs";
    private static final String THEME_KEY = "current_theme";
    private static final String NAV_STATE_KEY = "nav_selected_id";
    private static final int LOCATION_REQUEST_CODE = 100;

    private BottomNavigationView bottomNavigationView;
    private int selectedId = R.id.nav_home;

    private View layoutCartBar;
    private TextView tvCartCountText;
    private DatabaseReference cartRef;
    private ValueEventListener cartListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // 1. Theme must be set BEFORE super.onCreate
        SharedPreferences preferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        int savedThemeMode = preferences.getInt(THEME_KEY, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        AppCompatDelegate.setDefaultNightMode(savedThemeMode);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        if (mAuth.getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        initializeViews();
        setupFloatingCart();
        checkLocationPermission();

        // 2. Restore navigation state after theme change
        if (savedInstanceState != null) {
            selectedId = savedInstanceState.getInt(NAV_STATE_KEY, R.id.nav_home);
        }

        setupBottomNavigation();

        // 3. Only load fragment if this is a fresh start (not a rotation/theme change)
        if (savedInstanceState == null) {
            loadFragment(new HomeFragment(), R.id.nav_home);
        } else {
            bottomNavigationView.setSelectedItemId(selectedId);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(NAV_STATE_KEY, selectedId); // Save tab index
    }

    private void initializeViews() {
        bottomNavigationView = findViewById(R.id.bottom_navigation);
        layoutCartBar = findViewById(R.id.layout_cart_bar);
        tvCartCountText = findViewById(R.id.tv_cart_count_text);
    }

    private void setupBottomNavigation() {
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (selectedId == itemId) return true; // Keep true to show it's selected

            animateIconBounce(itemId);

            Fragment fragment = null;
            if (itemId == R.id.nav_home) fragment = new HomeFragment();
            else if (itemId == R.id.nav_category) fragment = new CategoryFragment();
            else if (itemId == R.id.nav_orders) fragment = new OrderTrackingFragment();
            else if (itemId == R.id.nav_account) fragment = new AccountFragment();

            if (fragment != null) {
                selectedId = itemId;
                loadFragment(fragment, itemId);
                return true;
            }
            return false;
        });
    }

    private void loadFragment(Fragment fragment, int itemId) {
        getSupportFragmentManager().beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    private void setupFloatingCart() {
        layoutCartBar.setVisibility(View.GONE);
        layoutCartBar.setOnClickListener(v -> startActivity(new Intent(this, CartActivity.class)));

        String uid = mAuth.getCurrentUser().getUid();
        cartRef = FirebaseDatabase.getInstance().getReference("Users").child(uid).child("Cart");

        cartListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists() || snapshot.getChildrenCount() == 0) {
                    layoutCartBar.setVisibility(View.GONE);
                } else {
                    int totalItems = 0;
                    double totalPrice = 0;
                    for (DataSnapshot item : snapshot.getChildren()) {
                        Product p = item.getValue(Product.class);
                        if (p != null) {
                            totalItems += p.getQuantity();
                            totalPrice += (p.getDiscountedPrice() * p.getQuantity());
                        }
                    }
                    tvCartCountText.setText(String.format(Locale.getDefault(), "%d items | ₹%.0f", totalItems, totalPrice));
                    if (layoutCartBar.getVisibility() != View.VISIBLE) {
                        layoutCartBar.setVisibility(View.VISIBLE);
                        layoutCartBar.setAlpha(0f);
                        layoutCartBar.animate().alpha(1f).setDuration(300).start();
                    }
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        };
    }

    private void animateIconBounce(int itemId) {
        View view = bottomNavigationView.findViewById(itemId);
        if (view != null) {
            view.animate().scaleX(1.15f).scaleY(1.15f).setDuration(150)
                    .setInterpolator(new OvershootInterpolator())
                    .withEndAction(() -> view.animate().scaleX(1f).scaleY(1f).start()).start();
        }
    }

    @Override protected void onResume() { super.onResume(); if (cartRef != null) cartRef.addValueEventListener(cartListener); }
    @Override protected void onPause() { super.onPause(); if (cartRef != null) cartRef.removeEventListener(cartListener); }
    private void checkLocationPermission() { if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_REQUEST_CODE); }
}