package com.example.deempledot;

import android.Manifest;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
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
    private DatabaseReference mDatabase;
    private StorageReference mStorageRef;
    private String currentUserId;

    // Image Selection
    private Uri imageUri;

    // Permission Launcher
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    openGallery();
                } else {
                    Toast.makeText(this, "Permission required to access photos", Toast.LENGTH_SHORT).show();
                }
            });

    // Image Picker Launcher
    private final ActivityResultLauncher<Intent> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    imageUri = result.getData().getData();
                    // Show the selected image immediately in the view
                    imgProfile.setImageURI(imageUri);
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

        // Initialize Firebase
        FirebaseAuth mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference("Users");
        mStorageRef = FirebaseStorage.getInstance().getReference("ProfileImages");

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            currentUserId = currentUser.getUid();
        } else {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        fetchUserData();

        // Listeners
        btnUpdateProfile.setOnClickListener(v -> validateAndSave());
        fabChangePhoto.setOnClickListener(v -> checkPermissionAndOpenGallery());
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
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

    private void checkPermissionAndOpenGallery() {
        // Determine which permission is needed based on Android version
        String permission;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permission = Manifest.permission.READ_MEDIA_IMAGES;
        } else {
            permission = Manifest.permission.READ_EXTERNAL_STORAGE;
        }

        // Check if permission is granted
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            openGallery();
        } else {
            // Request permission
            requestPermissionLauncher.launch(permission);
        }
    }

    private void openGallery() {
        Intent intent = new Intent();
        intent.setType("image/*");
        intent.setAction(Intent.ACTION_GET_CONTENT);
        pickImageLauncher.launch(Intent.createChooser(intent, "Select Profile Image"));
    }

    private void fetchUserData() {
        mDatabase.child(currentUserId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String firstName = snapshot.child("firstName").getValue(String.class);
                    String lastName = snapshot.child("lastName").getValue(String.class);
                    Object phoneObj = snapshot.child("phone").getValue();
                    String phone = String.valueOf(phoneObj);
                    String email = snapshot.child("email").getValue(String.class);
                    String profileImageUrl = snapshot.child("profileImage").getValue(String.class);

                    etFirstName.setText(firstName);
                    etLastName.setText(lastName);
                    if (phoneObj != null) etPhone.setText(phone);
                    etEmail.setText(email);

                    // Load image using Glide if URL exists
                    if (profileImageUrl != null && !profileImageUrl.isEmpty()) {
                        Glide.with(EditProfileActivity.this)
                                .load(profileImageUrl)
                                .placeholder(android.R.drawable.sym_def_app_icon)
                                .into(imgProfile);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(EditProfileActivity.this, "Failed to load data", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void validateAndSave() {
        String newFirstName = Objects.requireNonNull(etFirstName.getText()).toString().trim();
        String newLastName = Objects.requireNonNull(etLastName.getText()).toString().trim();
        String newPhone = Objects.requireNonNull(etPhone.getText()).toString().trim();

        if (TextUtils.isEmpty(newFirstName)) {
            etFirstName.setError("Required");
            return;
        }
        if (TextUtils.isEmpty(newLastName)) {
            etLastName.setError("Required");
            return;
        }
        if (TextUtils.isEmpty(newPhone)) {
            etPhone.setError("Required");
            return;
        }

        // Prepare text data
        Map<String, Object> updates = new HashMap<>();
        updates.put("firstName", newFirstName);
        updates.put("lastName", newLastName);
        updates.put("phone", newPhone);

        // Check if a new image was selected
        if (imageUri != null) {
            uploadImageAndData(updates);
        } else {
            updateDatabase(updates);
        }
    }

    private void uploadImageAndData(Map<String, Object> updates) {
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Uploading Profile...");
        progressDialog.show();

        // Create a reference for the image: ProfileImages/userId.jpg
        StorageReference fileRef = mStorageRef.child(currentUserId + ".jpg");

        fileRef.putFile(imageUri)
                .addOnSuccessListener(taskSnapshot -> fileRef.getDownloadUrl().addOnSuccessListener(uri -> {
                    String downloadUrl = uri.toString();
                    updates.put("profileImage", downloadUrl);

                    progressDialog.dismiss();
                    updateDatabase(updates);
                }))
                .addOnFailureListener(e -> {
                    progressDialog.dismiss();
                    // Handle specific errors
                    if (e.getMessage() != null && e.getMessage().contains("User does not have permission")) {
                        Toast.makeText(EditProfileActivity.this, "Upload Failed: Permission denied. Check Firebase Console Rules.", Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(EditProfileActivity.this, "Image Upload Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void updateDatabase(Map<String, Object> updates) {
        mDatabase.child(currentUserId).updateChildren(updates)
                .addOnSuccessListener(aVoid -> Toast.makeText(EditProfileActivity.this, "Profile Updated Successfully", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(EditProfileActivity.this, "Update Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}