package com.example.deempledot;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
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

import com.example.deempledot.AccountFragment.AccountFragment;
import com.example.deempledot.CategoryFragment.CategoryFragment;
import com.example.deempledot.HomeFragment.HomeFragment;
import com.example.deempledot.OrderTrackingFragment.OrderTrackingFragment;
import com.example.deempledot.SigninandSignup.LoginActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class MainActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private static final String PREFS_NAME = "AppPrefs";
    private static final String THEME_KEY = "current_theme";
    private static final int LOCATION_REQUEST_CODE = 100;
    private BottomNavigationView bottomNavigationView;
    // REMOVED: private FloatingActionButton fab; // Removed since it caused the ClassCastException
    private int previousMenuItemId = R.id.nav_home;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();

        SharedPreferences preferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        // Default to MODE_NIGHT_NO (Light mode) if nothing is saved
        int savedThemeMode = preferences.getInt(THEME_KEY, AppCompatDelegate.MODE_NIGHT_NO);

        // 2. Apply the theme mode globally
        AppCompatDelegate.setDefaultNightMode(savedThemeMode);
        // MUST be called AFTER setDefaultNightMode



        FirebaseUser user = mAuth.getCurrentUser();

        if (user == null) {
            Intent i = new Intent(MainActivity.this, LoginActivity.class);
            startActivity(i);
            finish();
            return;
        }




        initializeViews();
        setupBottomNavigation();
        if (savedInstanceState == null) {
            loadHomeFragment();
        }

        checkLocationPermission();

    }
    private void initializeViews() {
        // ASSUMPTION: The ID is R.id.bottom_navigation, which is fixed in activity_main.xml below.
        bottomNavigationView = findViewById(R.id.bottom_navigation);
        // REMOVED: fab = findViewById(R.id.main); // This line caused the ClassCastException

        // Ensure proper Label Visibility Mode for the animations to work well
        bottomNavigationView.setLabelVisibilityMode(
                BottomNavigationView.LABEL_VISIBILITY_LABELED
        );
    }

    private void setupBottomNavigation() {
        // Set the initial selected item's ID
        previousMenuItemId = bottomNavigationView.getSelectedItemId();

        bottomNavigationView.setOnNavigationItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (previousMenuItemId != itemId) {
                animateIconColorChange(previousMenuItemId, itemId);
                previousMenuItemId = itemId;

                // Using if-else if block to avoid "constant expression required" error
                if (itemId == R.id.nav_home) {
                    loadHomeFragment();
                    animateFragmentTransition();
                    return true;
                } else if (itemId == R.id.nav_category) {
                    loadCategoryFragment();
                    animateFragmentTransition();
                    return true;
                } else if (itemId == R.id.nav_orders) {
                    loadOrdersFragment();
                    animateFragmentTransition();
                    return true;
                } else if (itemId == R.id.nav_account) {
                    loadAccountFragment();
                    animateFragmentTransition();
                    return true;
                }
            }
            return false;
        });

        // Add animation listener for menu item selection
        bottomNavigationView.setOnNavigationItemReselectedListener(item -> {
            // Handle reselect if needed (scroll to top, refresh, etc.)
            animateBounceEffect(item.getItemId());
        });
    }

    private void animateIconColorChange(int fromItemId, int toItemId) {
        View fromView = bottomNavigationView.findViewById(fromItemId);
        View toView = bottomNavigationView.findViewById(toItemId);

        if (fromView != null && toView != null) {
            // Animate scale for better visual feedback
            animateScale(fromView, 1.0f, 0.9f);
            animateScale(toView, 0.9f, 1.1f);

            // Return to normal scale
            toView.postDelayed(() -> animateScale(toView, 1.1f, 1.0f), 150);
        }
    }

    private void animateScale(View view, float fromScale, float toScale) {
        view.animate()
                .scaleX(toScale)
                .scaleY(toScale)
                .setDuration(200)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();
    }

    private void animateBounceEffect(int itemId) {
        View view = bottomNavigationView.findViewById(itemId);
        if (view != null) {
            view.animate()
                    .scaleX(1.2f)
                    .scaleY(1.2f)
                    .setDuration(100)
                    .withEndAction(() -> view.animate()
                            .scaleX(1.0f)
                            .scaleY(1.0f)
                            .setDuration(100)
                            .start())
                    .start();
        }
    }

    private void animateFragmentTransition() {
        View fragmentView = findViewById(R.id.fragment_container);
        if (fragmentView != null) {
            fragmentView.setAlpha(0f);
            fragmentView.animate()
                    .alpha(1f)
                    .setDuration(300)
                    .setInterpolator(new AccelerateDecelerateInterpolator())
                    .start();
        }
    }

    private void loadHomeFragment() {
        Fragment fragment = new HomeFragment();
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left)
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    private void loadCategoryFragment() {
        Fragment fragment = new CategoryFragment();
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left)
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    private void loadOrdersFragment() {
        Fragment fragment = new OrderTrackingFragment();
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left)
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    private void loadAccountFragment() {
        Fragment fragment = new AccountFragment();
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left)
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    private void checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_REQUEST_CODE
            );
        } else {
            // Permission Already Granted
            getUserLocation();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == LOCATION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permission Granted
                getUserLocation();
            } else {
                // Permission Denied
                Toast.makeText(this, "Location permission required!", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void getUserLocation() {
        Toast.makeText(this, "Location Enabled!", Toast.LENGTH_SHORT).show();
        // TODO: write your location code
    }
}