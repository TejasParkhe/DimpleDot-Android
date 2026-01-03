package com.example.deempledot;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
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
import com.example.deempledot.CategoryFragment.CategoryFragment;
import com.example.deempledot.HomeFragment.HomeFragment;
import com.example.deempledot.OrderTrackingFragment.OrderTrackingFragment;
import com.example.deempledot.SigninandSignup.LoginActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;

public class MainActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private static final String PREFS_NAME = "AppPrefs";
    private static final String THEME_KEY = "current_theme";
    private static final int LOCATION_REQUEST_CODE = 100;

    private BottomNavigationView bottomNavigationView;
    private int selectedId = R.id.nav_home;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // 1. Theme Setup (Before super.onCreate)
        SharedPreferences preferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        int savedThemeMode = preferences.getInt(THEME_KEY, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        AppCompatDelegate.setDefaultNightMode(savedThemeMode);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // 2. Padding for System Bars (Crucial for Edge-to-Edge)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            // No margin on main view, we handle it inside the components
            v.setPadding(0, 0, 0, 0);

            // Push the internal padding of the BottomNav up so icons aren't covered by gesture bar
            bottomNavigationView.setPadding(0, 0, 0, systemBars.bottom);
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
        checkLocationPermission();

        // Initial Load (No animation for the first screen)
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, new HomeFragment())
                    .commit();
        }
    }

    private void initializeViews() {
        bottomNavigationView = findViewById(R.id.bottom_navigation);
    }

    private void setupBottomNavigation() {
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            // Prevent reloading the same tab
            if (selectedId == itemId) return false;

            // 1. Play the Icon Bounce Animation
            animateIconBounce(itemId);

            // 2. Decide Animation Direction (Optional polish: Left vs Right)
            // For now, we use a universal "fade/slide" style for simplicity and elegance.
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

        // USE THE CUSTOM ANIMATIONS WE CREATED
        transaction.setCustomAnimations(
                R.anim.fragment_enter,     // Enter
                R.anim.fragment_exit,      // Exit
                R.anim.fragment_pop_enter, // Pop Enter (Back)
                R.anim.fragment_pop_exit   // Pop Exit (Back)
        );

        transaction.replace(R.id.fragment_container, fragment);
        transaction.commit();
    }

    // --- THE BOUNCE ANIMATION CODE ---
    private void animateIconBounce(int itemId) {
        View view = bottomNavigationView.findViewById(itemId);
        if (view != null) {
            // Animate Scale X and Y
            view.animate()
                    .scaleX(1.3f)  // Grow to 130%
                    .scaleY(1.3f)
                    .setDuration(150)
                    .setInterpolator(new OvershootInterpolator()) // Makes it "bounce" past the target
                    .withEndAction(() -> {
                        // Shrink back to normal
                        view.animate()
                                .scaleX(1.0f)
                                .scaleY(1.0f)
                                .setDuration(150)
                                .setInterpolator(new OvershootInterpolator())
                                .start();
                    })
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
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        // Handle permission result if needed
    }
}