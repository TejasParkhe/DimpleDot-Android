package com.example.deempledot.AccountFragment;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log; // Added for professional logging

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.example.deempledot.AboutUsActivity.AboutUsActivity;
import com.example.deempledot.AddressBookActivity.AddressBookActivity;
import com.example.deempledot.EditProfileActivity.EditProfileActivity;
import com.example.deempledot.MyOrdersActivity.MyOrdersActivity;
import com.example.deempledot.NotificationPrefActivity;
import com.example.deempledot.PaymentMethodesActivity.PaymentMethodsActivity;
import com.example.deempledot.R;
import com.example.deempledot.SigninandSignup.LoginActivity;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class AccountFragment extends Fragment {

    private static final String TAG = "AccountFragment"; // Professional log tag
    private static final String PREFS_NAME = "AppPrefs";
    private static final String THEME_KEY = "current_theme";

    // UI Elements
    private SwitchMaterial themeSwitch;
    private SwipeRefreshLayout swipeRefreshLayout;
    private ProgressBar progressBar;
    private TextView txtName, txtContactInfo;

    public AccountFragment() {
        // Required empty public constructor
    }

    public static AccountFragment newInstance() {
        return new AccountFragment();
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_account, container, false);

        // 1. Initialize UI
        initUI(view);

        // 2. Load Data
        loadUserData();

        // 3. Setup Listeners
        setupListeners(view);

        // 4. Setup Theme Logic
        setupThemeLogic(view);

        return view;
    }

    private void initUI(View view) {
        // Initialization of all views
        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayout);
        progressBar = view.findViewById(R.id.progressBarAccount);
        txtName = view.findViewById(R.id.textViewUserName);
        txtContactInfo = view.findViewById(R.id.textViewPhoneNumber);
        themeSwitch = view.findViewById(R.id.themeSwitch);
    }

    private void setupListeners(View view) {
        // Setup Pull-to-Refresh
        swipeRefreshLayout.setOnRefreshListener(this::loadUserData);

        // Setup Menu Options (using placeholders for ic_orders, ic_address, etc.)
        setupMenuOption(view.findViewById(R.id.btnMyOrders), "My Orders", R.drawable.ic_orders, MyOrdersActivity.class);
        setupMenuOption(view.findViewById(R.id.btnAddressBook), "Address Book", R.drawable.ic_address, AddressBookActivity.class);
        setupMenuOption(view.findViewById(R.id.btnPaymentMethods), "Payment Methods", R.drawable.ic_payment, PaymentMethodsActivity.class);
        setupMenuOption(view.findViewById(R.id.btnNotificationPref), "Notifications", R.drawable.ic_notifications, NotificationPrefActivity.class);
        setupMenuOption(view.findViewById(R.id.btnAboutUs), "About Us", R.drawable.ic_info, AboutUsActivity.class);

        // Custom Click Listeners
        setupMenuOption(view.findViewById(R.id.btnShareApp), "Share App", R.drawable.ic_share, null);
        view.findViewById(R.id.btnShareApp).setOnClickListener(v -> shareApp());

        view.findViewById(R.id.btnEditProfile).setOnClickListener(v -> navigateToActivity(EditProfileActivity.class));
        view.findViewById(R.id.btnLogOut).setOnClickListener(v -> logout());
    }

    private void loadUserData() {
        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();

        if (firebaseUser != null) {
            // Show loading indicator only if not refreshing
            if (!swipeRefreshLayout.isRefreshing()) {
                progressBar.setVisibility(View.VISIBLE);
            }
            Log.d(TAG, "Attempting to load user data for UID: " + firebaseUser.getUid());

            DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("Users").child(firebaseUser.getUid());
            userRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    stopLoading();

                    // --- FIX FOR DATA RETRIEVAL ERROR ---
                    // Safely retrieve first name and last name
                    String firstName = snapshot.child("firstName").getValue(String.class);
                    String lastName = snapshot.child("lastName").getValue(String.class);
                    // Safely retrieve phone, handling it as an Object first to account for potential long/string mismatch
                    Object phoneObj = snapshot.child("phone").getValue();
                    String phone = (phoneObj != null) ? String.valueOf(phoneObj) : null;

                    // Construct Full Name
                    String fullName = ((firstName != null ? firstName : "") + " " + (lastName != null ? lastName : "")).trim();

                    // Set UI Text
                    txtName.setText(fullName.isEmpty() ? "User Account" : fullName);
                    // Prioritize phone, fall back to email
                    txtContactInfo.setText(phone != null && !phone.isEmpty() ? phone : firebaseUser.getEmail());

                    Log.d(TAG, "User data loaded: " + fullName + " / " + txtContactInfo.getText());
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    stopLoading();
                    // Use requireContext() for safer Toast call
                    if (isAdded()) {
                        Log.e(TAG, "Failed to load profile: " + error.getMessage());
                        Toast.makeText(requireContext(), "Failed to load profile.", Toast.LENGTH_LONG).show();
                    }
                }
            });
        } else {
            stopLoading();
            txtName.setText("Guest User");
            txtContactInfo.setText("Sign in to access features");
            Log.d(TAG, "No Firebase user found. Showing guest view.");
        }
    }

    private void stopLoading() {
        // Ensure fragment is still attached before manipulating views
        if (isAdded()) {
            if (progressBar != null) progressBar.setVisibility(View.GONE);
            if (swipeRefreshLayout != null) swipeRefreshLayout.setRefreshing(false);
        }
    }

    /**
     * Helper to set up the title, icon, and default click listener for menu rows.
     */
    private void setupMenuOption(View rowView, String title, int iconResId, Class<?> targetActivity) {
        // Safety check on included view structure
        if (rowView == null) return;

        TextView titleView = rowView.findViewById(R.id.title);
        ImageView iconView = rowView.findViewById(R.id.icon);

        if (titleView != null) titleView.setText(title);
        if (iconView != null) iconView.setImageResource(iconResId);

        // Only set the click listener if a target activity is provided
        if (targetActivity != null) {
            rowView.setOnClickListener(v -> navigateToActivity(targetActivity));
        }
    }

    private void setupThemeLogic(View view) {
        int savedMode = getSavedThemeMode();
        themeSwitch.setChecked(savedMode == AppCompatDelegate.MODE_NIGHT_YES);

        // Listener on the Switch handles the theme change
        themeSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> toggleAppTheme(isChecked));

        // Listener on the entire row for better UX
        view.findViewById(R.id.btnThemeToggle).setOnClickListener(v -> themeSwitch.setChecked(!themeSwitch.isChecked()));
    }

    // --- SharedPreferences Logic (Using requireActivity() for context safety) ---

    private int getSavedThemeMode() {
        SharedPreferences preferences = requireActivity().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return preferences.getInt(THEME_KEY, AppCompatDelegate.MODE_NIGHT_NO);
    }

    private void saveThemeMode(int mode) {
        SharedPreferences preferences = requireActivity().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        preferences.edit().putInt(THEME_KEY, mode).apply();
    }

    private void toggleAppTheme(boolean isDark) {
        int newMode = isDark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;
        if (newMode != getSavedThemeMode()) {
            saveThemeMode(newMode);
            // Apply the theme immediately
            AppCompatDelegate.setDefaultNightMode(newMode);
        }
    }

    // --- Navigation & Actions (Using requireContext() for safety) ---

    private void navigateToActivity(Class<?> activityClass) {
        // Uses requireContext() for guaranteed non-null context
        startActivity(new Intent(requireContext(), activityClass));
    }

    private void shareApp() {
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Check out DeempleDot!");
        shareIntent.putExtra(Intent.EXTRA_TEXT, "Download the app now: [Your App Store Link Here]");
        startActivity(Intent.createChooser(shareIntent, "Share via"));
    }

    private void logout() {
        // Uses requireContext() for safer AlertDialog
        new AlertDialog.Builder(requireContext())
                .setTitle("Log Out")
                .setMessage("Are you sure you want to log out?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    FirebaseAuth.getInstance().signOut();
                    Log.i(TAG, "User logged out. Navigating to LoginActivity.");
                    // Use requireActivity() and Fragment's startActivity method
                    Intent intent = new Intent(requireActivity(), LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}