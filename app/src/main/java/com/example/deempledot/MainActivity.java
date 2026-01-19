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
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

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
    private static final int LOCATION_REQUEST_CODE = 100;

    private BottomNavigationView bottomNavigationView;
    private int selectedId = R.id.nav_home;

    // --- Floating Cart Variables ---
    private View layoutCartBar;
    private TextView tvCartCountText;
    private DatabaseReference cartRef;
    private ValueEventListener cartListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Theme Setup
        SharedPreferences preferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        int savedThemeMode = preferences.getInt(THEME_KEY, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        AppCompatDelegate.setDefaultNightMode(savedThemeMode);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Edge-to-Edge padding
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, 0, 0, 0);
            return insets;
        });

        mAuth = FirebaseAuth.getInstance();
        if (mAuth.getCurrentUser() == null) {
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
            return;
        }

        initializeViews();
        setupBottomNavigation();
        setupFloatingCart(); // NEW: Setup Cart Bar
        checkLocationPermission();

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, new HomeFragment())
                    .commit();
        }
    }

    private void initializeViews() {
        bottomNavigationView = findViewById(R.id.bottom_navigation);

        // Init Cart Views
        layoutCartBar = findViewById(R.id.layout_cart_bar);
        tvCartCountText = findViewById(R.id.tv_cart_count_text);
    }

    // --- NEW: FLOATING CART LOGIC ---
    private void setupFloatingCart() {
        // Initially hide
        layoutCartBar.setVisibility(View.GONE);

        // Click listener to open Cart
        layoutCartBar.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, CartActivity.class));
        });

        // Setup Firebase Listener
        String uid = mAuth.getCurrentUser().getUid();
        cartRef = FirebaseDatabase.getInstance().getReference("Users").child(uid).child("Cart");

        cartListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists() || snapshot.getChildrenCount() == 0) {
                    // Hide if empty
                    if (layoutCartBar.getVisibility() == View.VISIBLE) {
                        layoutCartBar.animate().alpha(0f).scaleY(0f).setDuration(300)
                                .withEndAction(() -> layoutCartBar.setVisibility(View.GONE)).start();
                    }
                } else {
                    // Calculate Total
                    int totalItems = 0;
                    double totalPrice = 0;

                    for (DataSnapshot item : snapshot.getChildren()) {
                        Product p = item.getValue(Product.class);
                        if (p != null) {
                            totalItems += p.getQuantity();
                            totalPrice += (p.getDiscountedPrice() * p.getQuantity());
                        }
                    }

                    // Update Text
                    String priceFormatted = String.format(Locale.getDefault(), "₹%.0f", totalPrice);
                    String text = totalItems + (totalItems == 1 ? " item | " : " items | ") + priceFormatted;
                    tvCartCountText.setText(text);

                    // Show if hidden
                    if (layoutCartBar.getVisibility() != View.VISIBLE) {
                        layoutCartBar.setVisibility(View.VISIBLE);
                        layoutCartBar.setAlpha(0f);
                        layoutCartBar.setScaleY(0.8f);
                        layoutCartBar.animate().alpha(1f).scaleY(1f).setDuration(300).start();
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
    }

    // --- PUBLIC HELPER FOR FRAGMENTS ---
    // This allows HomeFragment to ask MainActivity to run the animation
    public void runAddToCartAnimation(View sourceView) {
        if (layoutCartBar.getVisibility() != View.VISIBLE) {
            // If bar is hidden, make it visible temporarily or just target the bottom nav
            layoutCartBar.setVisibility(View.VISIBLE);
            layoutCartBar.setAlpha(0f);
            layoutCartBar.animate().alpha(1f).setDuration(200).start();
        }

        // Use your existing AddToCartAnimation class
        AddToCartAnimation.animate(this, sourceView, layoutCartBar);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (cartRef != null && cartListener != null) {
            cartRef.addValueEventListener(cartListener);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (cartRef != null && cartListener != null) {
            cartRef.removeEventListener(cartListener);
        }
    }

    private void setupBottomNavigation() {
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (selectedId == itemId) return false;

            animateIconBounce(itemId);

            Fragment selectedFragment = null;
            if (itemId == R.id.nav_home) {
                selectedFragment = new HomeFragment();
            } else if (itemId == R.id.nav_category) {
                selectedFragment = new CategoryFragment();
            } else if (itemId == R.id.nav_orders) {
                selectedFragment = new OrderTrackingFragment();
            } else if (itemId == R.id.nav_account) {
                selectedFragment = new AccountFragment();
            }

            if (selectedFragment != null) {
                loadFragment(selectedFragment);
                selectedId = itemId;
                return true;
            }
            return false;
        });
    }

    private void loadFragment(Fragment fragment) {
        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
        transaction.setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out);
        transaction.replace(R.id.fragment_container, fragment);
        transaction.commit();
    }

    private void animateIconBounce(int itemId) {
        View view = bottomNavigationView.findViewById(itemId);
        if (view != null) {
            view.animate()
                    .scaleX(1.2f)
                    .scaleY(1.2f)
                    .setDuration(100)
                    .setInterpolator(new OvershootInterpolator())
                    .withEndAction(() -> view.animate().scaleX(1f).scaleY(1f).setDuration(100).start())
                    .start();
        }
    }

    private void checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_REQUEST_CODE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    }
}