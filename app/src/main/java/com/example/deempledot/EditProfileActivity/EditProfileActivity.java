package com.example.deempledot.EditProfileActivity;

import android.Manifest;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.example.deempledot.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class EditProfileActivity extends AppCompatActivity {

    // UI Components
    private TextInputEditText etFirstName, etLastName, etPhone, etEmail;
    private MaterialButton btnUpdateProfile;
    private MaterialToolbar toolbar;
    private ImageView imgProfile;
    private FloatingActionButton fabChangePhoto;

    // Firebase
    private DatabaseReference userDbRef;
    private StorageReference profileImageStorageRef;
    private String currentUserId;

    // Image Selection
    private Uri newImageUri = null; // Use a more descriptive name for the new image URI

    // Permission Launcher
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), this::handlePermissionResult);

    // Image Picker Launcher
    private final ActivityResultLauncher<Intent> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    newImageUri = result.getData().getData();
                    // Show the selected image immediately in the view
                    imgProfile.setImageURI(newImageUri);
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_edit_profile);

        // Adjust for system bars
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize Firebase Auth and check user
        FirebaseAuth mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        currentUserId = currentUser.getUid();

        // Initialize Firebase Database and Storage References
        userDbRef = FirebaseDatabase.getInstance().getReference("Users").child(currentUserId);
        profileImageStorageRef = FirebaseStorage.getInstance().getReference("ProfileImages");

        initViews();
        setupListeners();
        fetchUserData();
    }

    private void initViews() {
        etFirstName = findViewById(R.id.etFirstName);
        etLastName = findViewById(R.id.etLastName);
        etPhone = findViewById(R.id.etPhone);
        etEmail = findViewById(R.id.etEmail);
        btnUpdateProfile = findViewById(R.id.btnUpdateProfile);
        toolbar = findViewById(R.id.toolbarEditProfile);
        imgProfile = findViewById(R.id.imgProfile);
        fabChangePhoto = findViewById(R.id.fabChangePhoto);
    }

    private void setupListeners() {
        btnUpdateProfile.setOnClickListener(v -> validateAndSave());
        fabChangePhoto.setOnClickListener(v -> checkPermissionAndOpenGallery());
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void handlePermissionResult(boolean isGranted) {
        if (isGranted) {
            openGallery();
        } else {
            Toast.makeText(this, "Permission required to access photos", Toast.LENGTH_SHORT).show();
        }
    }

    private void checkPermissionAndOpenGallery() {
        String permission;
        // Determine which permission is needed based on Android version (TIRAMISU is API 33)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permission = Manifest.permission.READ_MEDIA_IMAGES;
        } else {
            permission = Manifest.permission.READ_EXTERNAL_STORAGE;
        }

        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            openGallery();
        } else {
            requestPermissionLauncher.launch(permission);
        }
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        pickImageLauncher.launch(Intent.createChooser(intent, "Select Profile Image"));
    }

    private void fetchUserData() {
        // Reads data only for the current user ID, respecting the Firebase rules.
        userDbRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                // Use R.drawable.ic_default_profile (assuming you created this drawable)
                int defaultImageRes = R.drawable.ic_person;

                if (snapshot.exists()) {
                    String firstName = snapshot.child("firstName").getValue(String.class);
                    String lastName = snapshot.child("lastName").getValue(String.class);
                    // Handle phone number as String or Long from the database
                    Object phoneObj = snapshot.child("phone").getValue();
                    String phone = phoneObj != null ? String.valueOf(phoneObj) : "";
                    String email = snapshot.child("email").getValue(String.class);
                    String profileImageUrl = snapshot.child("profileImage").getValue(String.class);

                    etFirstName.setText(firstName);
                    etLastName.setText(lastName);
                    etPhone.setText(phone); // Phone is set, but field is disabled in XML
                    etEmail.setText(email); // Email is set and is editable

                    // Load image using Glide
                    if (!TextUtils.isEmpty(profileImageUrl)) {
                        Glide.with(EditProfileActivity.this)
                                .load(profileImageUrl)
                                .placeholder(defaultImageRes)
                                .error(defaultImageRes) // Show default if loading fails
                                .into(imgProfile);
                    } else {
                        imgProfile.setImageResource(defaultImageRes);
                    }
                } else {
                    // If no profile exists, set the default image
                    imgProfile.setImageResource(defaultImageRes);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(EditProfileActivity.this, "Failed to load data: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void validateAndSave() {
        // Read new values
        String newFirstName = Objects.requireNonNull(etFirstName.getText()).toString().trim();
        String newLastName = Objects.requireNonNull(etLastName.getText()).toString().trim();
        String newEmail = Objects.requireNonNull(etEmail.getText()).toString().trim();

        // Validation (Email is now validated as it is editable)
        if (TextUtils.isEmpty(newFirstName)) {
            etFirstName.setError("First Name is required");
            return;
        }
        if (TextUtils.isEmpty(newLastName)) {
            etLastName.setError("Last Name is required");
            return;
        }
        if (TextUtils.isEmpty(newEmail) || !Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
            etEmail.setError("Enter a valid Email Address");
            return;
        }

        // Prepare text data update map
        Map<String, Object> updates = new HashMap<>();
        updates.put("firstName", newFirstName);
        updates.put("lastName", newLastName);
        updates.put("email", newEmail);
        // Phone number is not added to updates as it is intended to be unchangeable (disabled in XML)

        if (newImageUri != null) {
            uploadImageAndData(updates);
        } else {
            updateDatabase(updates);
        }
    }

    private void uploadImageAndData(Map<String, Object> updates) {
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Uploading Profile...");
        progressDialog.setCancelable(false);
        progressDialog.show();

        // Storage path: ProfileImages/userId.jpg
        StorageReference fileRef = profileImageStorageRef.child(currentUserId + ".jpg");

        fileRef.putFile(newImageUri)
                .addOnSuccessListener(taskSnapshot -> fileRef.getDownloadUrl().addOnSuccessListener(uri -> {
                    String downloadUrl = uri.toString();
                    updates.put("profileImage", downloadUrl);

                    progressDialog.dismiss();
                    updateDatabase(updates);
                }))
                .addOnFailureListener(e -> {
                    progressDialog.dismiss();
                    Toast.makeText(EditProfileActivity.this, "Image Upload Failed: " + e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void updateDatabase(Map<String, Object> updates) {
        // Update children only for the current user, respecting the Firebase rules.
        userDbRef.updateChildren(updates)
                .addOnSuccessListener(aVoid -> {
                    // Reset the newImageUri after successful save
                    newImageUri = null;
                    Toast.makeText(EditProfileActivity.this, "Profile Updated Successfully", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> Toast.makeText(EditProfileActivity.this, "Update Failed: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show());
    }
}