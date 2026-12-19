package com.example.nestmarket.buyer.profile;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.nestmarket.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.Map;

public class EditBuyerProfileActivity extends AppCompatActivity {

    private EditText etFullName;
    private EditText etEmail;
    private EditText etPhone;
    private EditText etLocation;

    private Button btnSaveChanges;
    private TextView btnBack;
    private TextView btnCancel;
    private TextView btnChangePhoto;
    private TextView txtProfileInitial;
    private ImageView imgProfilePhoto;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseStorage storage;

    private Uri selectedImageUri;
    private boolean isUploadingPhoto = false;

    private ActivityResultLauncher<String> photoPickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_buyer_profile);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();

        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        etLocation = findViewById(R.id.etLocation);

        btnSaveChanges = findViewById(R.id.btnSaveChanges);
        btnBack = findViewById(R.id.btnBack);
        btnCancel = findViewById(R.id.btnCancel);
        btnChangePhoto = findViewById(R.id.btnChangePhoto);

        txtProfileInitial = findViewById(R.id.txtProfileInitial);
        imgProfilePhoto = findViewById(R.id.imgProfilePhoto);

        // Email is managed by Firebase Authentication.
        etEmail.setEnabled(false);

        // Open the phone's image picker.
        photoPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        selectedImageUri = uri;

                        // Show the selected image immediately.
                        imgProfilePhoto.setImageURI(uri);
                        imgProfilePhoto.setVisibility(View.VISIBLE);
                        txtProfileInitial.setVisibility(View.GONE);

                        uploadProfilePhoto(uri);
                    }
                }
        );

        loadProfile();

        btnChangePhoto.setOnClickListener(v ->
                photoPickerLauncher.launch("image/*"));

        btnSaveChanges.setOnClickListener(v -> saveProfile());

        btnBack.setOnClickListener(v -> finish());
        btnCancel.setOnClickListener(v -> finish());
    }

    private void loadProfile() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this,
                    "Please log in first",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db.collection("users")
                .document(currentUser.getUid())
                .get()
                .addOnSuccessListener(document -> {

                    if (document.exists()) {

                        String fullName = document.getString("fullName");
                        String email = document.getString("email");
                        String phone = document.getString("phone");
                        String location = document.getString("location");
                        String photoUrl = document.getString("profileImageUrl");

                        etFullName.setText(fullName);
                        etEmail.setText(email);
                        etPhone.setText(phone);
                        etLocation.setText(location);

                        updateProfileInitial(fullName);

                        if (photoUrl != null && !photoUrl.isEmpty()) {
                            displayProfilePhoto(photoUrl);
                        }
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Could not load profile: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());
    }

    private void updateProfileInitial(String fullName) {

        if (fullName != null && !fullName.trim().isEmpty()) {
            txtProfileInitial.setText(
                    fullName.trim().substring(0, 1).toUpperCase()
            );
        }
    }

    private void displayProfilePhoto(String photoUrl) {

        Glide.with(this)
                .load(photoUrl)
                .centerCrop()
                .into(imgProfilePhoto);

        imgProfilePhoto.setVisibility(View.VISIBLE);
        txtProfileInitial.setVisibility(View.GONE);
    }

    private void uploadProfilePhoto(Uri imageUri) {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this,
                    "Please log in first",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        isUploadingPhoto = true;
        btnSaveChanges.setEnabled(false);
        btnChangePhoto.setEnabled(false);

        String userId = currentUser.getUid();

        StorageReference photoReference = storage.getReference()
                .child("profiles")
                .child(userId)
                .child("profile.jpg");

        photoReference.putFile(imageUri)
                .addOnSuccessListener(taskSnapshot ->
                        photoReference.getDownloadUrl()
                                .addOnSuccessListener(downloadUri -> {

                                    Map<String, Object> photoUpdate = new HashMap<>();
                                    photoUpdate.put(
                                            "profileImageUrl",
                                            downloadUri.toString()
                                    );

                                    db.collection("users")
                                            .document(userId)
                                            .update(photoUpdate)
                                            .addOnSuccessListener(unused -> {
                                                isUploadingPhoto = false;
                                                btnSaveChanges.setEnabled(true);
                                                btnChangePhoto.setEnabled(true);

                                                Toast.makeText(this,
                                                        "Profile picture updated!",
                                                        Toast.LENGTH_SHORT).show();
                                            })
                                            .addOnFailureListener(e ->
                                                    handlePhotoUploadError(e.getMessage()));
                                })
                                .addOnFailureListener(e ->
                                        handlePhotoUploadError(e.getMessage()))
                )
                .addOnFailureListener(e ->
                        handlePhotoUploadError(e.getMessage()));
    }

    private void handlePhotoUploadError(String message) {

        isUploadingPhoto = false;
        btnSaveChanges.setEnabled(true);
        btnChangePhoto.setEnabled(true);

        Toast.makeText(this,
                "Photo upload failed: " + message,
                Toast.LENGTH_LONG).show();
    }

    private void saveProfile() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this,
                    "Please log in first",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (isUploadingPhoto) {
            Toast.makeText(this,
                    "Please wait for the photo upload to finish",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String fullName = etFullName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String location = etLocation.getText().toString().trim();

        if (fullName.isEmpty()) {
            etFullName.setError("Full name is required");
            etFullName.requestFocus();
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("fullName", fullName);
        updates.put("phone", phone);
        updates.put("location", location);

        db.collection("users")
                .document(currentUser.getUid())
                .update(updates)
                .addOnSuccessListener(unused -> {

                    Toast.makeText(this,
                            "Profile updated successfully!",
                            Toast.LENGTH_SHORT).show();

                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Update failed: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());
    }
}
