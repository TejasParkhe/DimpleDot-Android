package com.example.deempledot.AccountFragment;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences; // <-- Import SharedPreferences
import android.os.Bundle;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.example.deempledot.AboutUsActivity.AboutUsActivity;
import com.example.deempledot.AddressBookActivity.AddressBookActivity;
import com.example.deempledot.EditProfileActivity;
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

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link AccountFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class AccountFragment extends Fragment {

    private SwitchMaterial themeSwitch;
    // Constants for SharedPreferences
    private static final String PREFS_NAME = "AppPrefs";
    private static final String THEME_KEY = "current_theme";
    // System default mode for initial check (MODE_NIGHT_FOLLOW_SYSTEM = 0)
    private static final int MODE_DEFAULT = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;

    public AccountFragment() {
        // Required empty public constructor
    }

    public static AccountFragment newInstance() {
        return new AccountFragment();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_account, container, false);

        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        TextView txtName = view.findViewById(R.id.textViewUserName);
        TextView txtContactInfo = view.findViewById(R.id.textViewPhoneNumber);

        if (firebaseUser != null) {
            String uid = firebaseUser.getUid();

            DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("Users").child(uid);

            userRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot snapshot) {
                    String firstName = snapshot.child("firstName").getValue(String.class);
                    String lastName = snapshot.child("lastName").getValue(String.class);
                    String phone = snapshot.child("phone").getValue(String.class);

                    // FULL NAME
                    if (firstName != null && lastName != null) {
                        txtName.setText(firstName + " " + lastName);
                    } else if (firstName != null) {
                        txtName.setText(firstName);
                    } else {
                        txtName.setText("User Account");
                    }

                    // PHONE
                    if (phone != null) {
                        txtContactInfo.setText(phone);
                    } else {
                        txtContactInfo.setText("No phone available");
                    }
                }

                @Override
                public void onCancelled(DatabaseError error) {
                    txtName.setText("User Account");
                    txtContactInfo.setText("Not available");
                }
            });
        } else {
            txtName.setText("Guest User");
            txtContactInfo.setText("Please Log In");
        }



        // Initialize all click listeners
        setupClickListeners(view);

        // Initialize theme switch and set initial state from SharedPreferences
        themeSwitch = view.findViewById(R.id.themeSwitch);

        // ** FIX 1: Read the saved preference **
        // Get the saved mode (MODE_NIGHT_NO or MODE_NIGHT_YES)
        int savedMode = getSavedThemeMode();

        // Check if the saved mode is Dark (MODE_NIGHT_YES)
        themeSwitch.setChecked(savedMode == AppCompatDelegate.MODE_NIGHT_YES);

        // Set listener for the switch itself (for direct interaction with the switch thumb)
        themeSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            toggleAppTheme(isChecked);
        });

        // Set listener for the whole theme toggle row
        View btnThemeToggle = view.findViewById(R.id.btnThemeToggle);
        btnThemeToggle.setOnClickListener(v -> {
            // Toggle the switch's state when the row is clicked
            themeSwitch.setChecked(!themeSwitch.isChecked());
        });


        return view;
    }

    // Helper to read theme from SharedPreferences
    private int getSavedThemeMode() {
        SharedPreferences preferences = requireActivity().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        // Default to MODE_NIGHT_NO (Light) if not found.
        return preferences.getInt(THEME_KEY, AppCompatDelegate.MODE_NIGHT_NO);
    }

    // Helper to save theme to SharedPreferences
    private void saveThemeMode(int mode) {
        SharedPreferences preferences = requireActivity().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = preferences.edit();
        editor.putInt(THEME_KEY, mode);
        editor.apply();
    }


    private void setupClickListeners(View view) {
        // ... (Click listeners for other buttons remain the same)
        // Edit Profile Button
        Button btnEditProfile = view.findViewById(R.id.btnEditProfile);
        btnEditProfile.setOnClickListener(v -> navigateToActivity(EditProfileActivity.class));

        // Address Book Button (First) - Retain only one
        View btnAddressBook = view.findViewById(R.id.btnAddressBook);
        btnAddressBook.setOnClickListener(v -> navigateToActivity(AddressBookActivity.class));

        // Payment Methods Button
        View btnPaymentMethods = view.findViewById(R.id.btnPaymentMethods);
        btnPaymentMethods.setOnClickListener(v -> navigateToActivity(PaymentMethodsActivity.class));

        // My Orders Button
        View btnMyOrders = view.findViewById(R.id.btnMyOrders);
        btnMyOrders.setOnClickListener(v -> navigateToActivity(MyOrdersActivity.class));

        // Notification Preferences Button
        View btnNotificationPref = view.findViewById(R.id.btnNotificationPref);
        btnNotificationPref.setOnClickListener(v -> navigateToActivity(NotificationPrefActivity.class));

        // Share the App Button
        View btnShareApp = view.findViewById(R.id.btnShareApp);
        btnShareApp.setOnClickListener(v -> shareApp());

        // About Us Button
        View btnAboutUs = view.findViewById(R.id.btnAboutUs);
        btnAboutUs.setOnClickListener(v -> navigateToActivity(AboutUsActivity.class));

        // Log Out Button
        Button btnLogOut = view.findViewById(R.id.btnLogOut);
        btnLogOut.setOnClickListener(v -> logout());
    }

    private void navigateToActivity(Class<?> activityClass) {
        try {
            Intent intent = new Intent(getActivity(), activityClass);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(getContext(), "Activity not found: " + activityClass.getSimpleName(), Toast.LENGTH_SHORT).show();
        }
    }

    private void shareApp() {
        try {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Check out this app!");
            shareIntent.putExtra(Intent.EXTRA_TEXT, "Download this amazing app: [App Store Link Here]");
            startActivity(Intent.createChooser(shareIntent, "Share app via"));
        } catch (Exception e) {
            Toast.makeText(getContext(), "Error sharing app", Toast.LENGTH_SHORT).show();
        }
    }

    private void toggleAppTheme(boolean isDark) {
        int newMode = isDark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;

        // ** FIX 2: Save the preference before applying it **
        saveThemeMode(newMode);

        // Apply theme change
        AppCompatDelegate.setDefaultNightMode(newMode);

        String themeText = isDark ? "Dark Mode Activated" : "Light Mode Activated";
        Toast.makeText(getContext(), themeText, Toast.LENGTH_SHORT).show();
    }

    private void logout() {
        // Show confirmation dialog
        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Log Out")
                .setMessage("Are you sure you want to log out?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    FirebaseAuth.getInstance().signOut();

                    Toast.makeText(getContext(), "Logged out successfully", Toast.LENGTH_SHORT).show();

                    // Navigate to Login Activity and clear back stack
                    Intent intent = new Intent(getActivity(), LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                .show();
    }
}