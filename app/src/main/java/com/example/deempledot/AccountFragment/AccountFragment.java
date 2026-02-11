package com.example.deempledot.AccountFragment;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.TranslateAnimation;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.deempledot.AboutUsActivity.AboutUsActivity;
import com.example.deempledot.AddressBookActivity.AddressBookActivity;
import com.example.deempledot.EditProfileActivity.EditProfileActivity;
import com.example.deempledot.MyOrdersActivity.MyOrdersActivity;
import com.example.deempledot.NotificationPrefActivity.NotificationPrefActivity;
import com.example.deempledot.PaymentMethodesActivity.PaymentMethodsActivity;
import com.example.deempledot.R;
import com.example.deempledot.SigninandSignup.LoginActivity;
import com.example.deempledot.SupportActivity.SupportActivity;
import com.example.deempledot.WishlistActivity.WishlistActivity;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class AccountFragment extends Fragment {

    private static final String PREFS_NAME = "AppPrefs";
    private static final String THEME_KEY = "current_theme";

    // UI Elements
    private SwitchMaterial themeSwitch;
    private SwipeRefreshLayout swipeRefreshLayout;
    private ProgressBar progressBar;
    private TextView txtName, txtContactInfo;
    private MaterialCardView cardProfile;

    public AccountFragment() {}

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_account, container, false);

        initUI(view);

        // Start Entry Animation
        animateProfileCard();

        loadUserData();
        setupListeners(view);
        setupThemeLogic(view);

        return view;
    }

    private void initUI(View view) {
        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayout);
        progressBar = view.findViewById(R.id.progressBarAccount);
        txtName = view.findViewById(R.id.textViewUserName);
        txtContactInfo = view.findViewById(R.id.textViewPhoneNumber);
        themeSwitch = view.findViewById(R.id.themeSwitch);
        cardProfile = view.findViewById(R.id.cardProfile);

        // Color for Swipe Refresh
        swipeRefreshLayout.setColorSchemeResources(R.color.brand_primary);
    }

    // Smooth Entry Animation for the Profile Card
    private void animateProfileCard() {
        if(cardProfile != null) {
            Animation slideUp = new TranslateAnimation(0, 0, 100, 0);
            slideUp.setDuration(400);

            Animation fadeIn = new AlphaAnimation(0, 1);
            fadeIn.setDuration(400);

            cardProfile.startAnimation(slideUp);
        }
    }

    private void setupListeners(View view) {
        swipeRefreshLayout.setOnRefreshListener(this::loadUserData);

        // Core Features
        setupMenuOption(view.findViewById(R.id.btnMyOrders), "My Orders", R.drawable.ic_orders, MyOrdersActivity.class);
        setupMenuOption(view.findViewById(R.id.btnWishlist), "My Wishlist", R.drawable.ic_favorite_outline, WishlistActivity.class);
        setupMenuOption(view.findViewById(R.id.btnAddressBook), "Address Book", R.drawable.ic_address, AddressBookActivity.class);
        setupMenuOption(view.findViewById(R.id.btnPaymentMethods), "Payment Methods", R.drawable.ic_payment, PaymentMethodsActivity.class);

        // Settings
        setupMenuOption(view.findViewById(R.id.btnNotificationPref), "Notifications", R.drawable.ic_notifications, NotificationPrefActivity.class);

        // Support Section
        // NEW: Help & Support Logic
        setupMenuOption(view.findViewById(R.id.btnHelpSupport), "Help & Support", R.drawable.ic_support, SupportActivity.class);

        setupMenuOption(view.findViewById(R.id.btnAboutUs), "About Us", R.drawable.ic_info, AboutUsActivity.class);

        // Custom Actions
        setupMenuOption(view.findViewById(R.id.btnShareApp), "Share App", R.drawable.ic_share, null);
        view.findViewById(R.id.btnShareApp).setOnClickListener(v -> shareApp());

        view.findViewById(R.id.btnEditProfile).setOnClickListener(v -> navigateToActivity(EditProfileActivity.class));
        view.findViewById(R.id.btnLogOut).setOnClickListener(v -> logout());
    }

    private void loadUserData() {
        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();

        if (firebaseUser != null) {
            if (!swipeRefreshLayout.isRefreshing()) {
                progressBar.setVisibility(View.VISIBLE);
            }

            DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("Users").child(firebaseUser.getUid());
            userRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    stopLoading();

                    String firstName = snapshot.child("firstName").getValue(String.class);
                    String lastName = snapshot.child("lastName").getValue(String.class);
                    Object phoneObj = snapshot.child("phone").getValue();
                    String phone = (phoneObj != null) ? String.valueOf(phoneObj) : null;

                    String fullName = ((firstName != null ? firstName : "") + " " + (lastName != null ? lastName : "")).trim();

                    txtName.setText(fullName.isEmpty() ? "Welcome, User" : fullName);
                    txtContactInfo.setText(phone != null && !phone.isEmpty() ? phone : firebaseUser.getEmail());
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    stopLoading();
                    if (isAdded()) {
                        Toast.makeText(requireContext(), "Could not refresh profile.", Toast.LENGTH_SHORT).show();
                    }
                }
            });
        } else {
            stopLoading();
            txtName.setText("Guest User");
            txtContactInfo.setText("Please sign in");
        }
    }

    private void stopLoading() {
        if (isAdded()) {
            if (progressBar != null) progressBar.setVisibility(View.GONE);
            if (swipeRefreshLayout != null) swipeRefreshLayout.setRefreshing(false);
        }
    }

    private void setupMenuOption(View rowView, String title, int iconResId, Class<?> targetActivity) {
        if (rowView == null) return;

        TextView titleView = rowView.findViewById(R.id.title);
        ImageView iconView = rowView.findViewById(R.id.icon);

        if (titleView != null) titleView.setText(title);
        // Ensure icon exists, otherwise it might crash if resource is missing
        try {
            if (iconView != null) iconView.setImageResource(iconResId);
        } catch (Exception e) {
            if (iconView != null) iconView.setImageResource(R.drawable.ic_info); // Fallback
        }

        if (targetActivity != null) {
            rowView.setOnClickListener(v -> navigateToActivity(targetActivity));
        }
    }

    private void setupThemeLogic(View view) {
        int savedMode = getSavedThemeMode();
        themeSwitch.setChecked(savedMode == AppCompatDelegate.MODE_NIGHT_YES);

        themeSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> toggleAppTheme(isChecked));
        view.findViewById(R.id.btnThemeToggle).setOnClickListener(v -> themeSwitch.setChecked(!themeSwitch.isChecked()));
    }

    private int getSavedThemeMode() {
        SharedPreferences preferences = requireActivity().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return preferences.getInt(THEME_KEY, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    private void saveThemeMode(int mode) {
        SharedPreferences preferences = requireActivity().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        preferences.edit().putInt(THEME_KEY, mode).apply();
    }

    private void toggleAppTheme(boolean isDark) {
        int newMode = isDark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;
        if (newMode != getSavedThemeMode()) {
            saveThemeMode(newMode);
            AppCompatDelegate.setDefaultNightMode(newMode);
        }
    }

    private void navigateToActivity(Class<?> activityClass) {
        startActivity(new Intent(requireContext(), activityClass));
    }

    private void shareApp() {
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Check out DeempleDot!");
        shareIntent.putExtra(Intent.EXTRA_TEXT, "Shop premium cosmetics on DeempleDot: https://play.google.com/store/apps/details?id=" + requireContext().getPackageName());
        startActivity(Intent.createChooser(shareIntent, "Share via"));
    }

    private void logout() {
        // Use Material Design Dialog
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Log Out")
                .setMessage("Are you sure you want to log out of DeempleDot?")
                .setPositiveButton("Log Out", (dialog, which) -> {
                    FirebaseAuth.getInstance().signOut();
                    Intent intent = new Intent(requireActivity(), LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}