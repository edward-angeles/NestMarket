package com.example.nestmarket.buyer.profile;

import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nestmarket.R;
import com.example.nestmarket.data.models.UserProfile;
import com.example.nestmarket.data.repositories.UserRepository;
import com.example.nestmarket.utils.PhoneNumbers;
import com.example.nestmarket.utils.ProfileAvatars;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.HashMap;
import java.util.Map;

public class EditBuyerProfileActivity extends AppCompatActivity {

    private final UserRepository users = new UserRepository();

    private EditText etFullName;
    private EditText etEmail;
    private EditText etPhone;
    private EditText etLocation;
    private TextView txtProfileInitial;
    private ImageView imgProfilePhoto;

    private Button btnSaveChanges;
    private TextView btnBack;
    private TextView btnCancel;

    private FirebaseAuth mAuth;
    private Uri pendingPhotoUri;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri == null) {
                    return;
                }
                pendingPhotoUri = uri;
                ProfileAvatars.showLocalPhoto(txtProfileInitial, imgProfilePhoto, uri);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_buyer_profile);

        mAuth = FirebaseAuth.getInstance();

        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etEmail.setEnabled(false);
        etPhone = findViewById(R.id.etPhone);
        etLocation = findViewById(R.id.etLocation);
        txtProfileInitial = findViewById(R.id.txtProfileInitial);
        imgProfilePhoto = findViewById(R.id.imgProfilePhoto);

        btnSaveChanges = findViewById(R.id.btnSaveChanges);
        btnBack = findViewById(R.id.btnBack);
        btnCancel = findViewById(R.id.btnCancel);

        loadProfile();
        btnSaveChanges.setOnClickListener(v -> saveProfile());
        btnBack.setOnClickListener(v -> finish());
        btnCancel.setOnClickListener(v -> finish());
        findViewById(R.id.btnChangePhoto).setOnClickListener(v -> pickPhoto.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
    }

    private void loadProfile() {
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this, "Please log in first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        users.load(currentUser.getUid(), new UserRepository.ProfileCallback() {
            @Override
            public void onResult(UserProfile profile) {
                if (isFinishing()) {
                    return;
                }
                etFullName.setText(profile.fullName);
                etEmail.setText(profile.email.isEmpty() && currentUser.getEmail() != null
                        ? currentUser.getEmail()
                        : profile.email);
                etPhone.setText(profile.phone);
                etLocation.setText(profile.location);
                ProfileAvatars.bind(
                        txtProfileInitial,
                        imgProfilePhoto,
                        profile.fullName,
                        profile.photoUrl
                );
            }

            @Override
            public void onError(Exception error) {
                Toast.makeText(EditBuyerProfileActivity.this,
                        "Could not load profile",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveProfile() {
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this, "Please log in first", Toast.LENGTH_SHORT).show();
            return;
        }

        String fullName = etFullName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String location = etLocation.getText().toString().trim();

        if (fullName.isEmpty()) {
            Toast.makeText(this, "Name is required", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!phone.isEmpty() && !PhoneNumbers.isValid(phone)) {
            etPhone.setError("Please enter a valid phone number");
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("fullName", fullName);
        updates.put("phone", phone);
        updates.put("location", location);

        String userId = currentUser.getUid();
        btnSaveChanges.setEnabled(false);

        users.update(userId, updates, new UserRepository.WriteCallback() {
            @Override
            public void onSuccess() {
                if (pendingPhotoUri == null) {
                    finishSaved();
                    return;
                }
                users.uploadPhoto(userId, pendingPhotoUri, new UserRepository.PhotoCallback() {
                    @Override
                    public void onSuccess(String photoUrl) {
                        finishSaved();
                    }

                    @Override
                    public void onError(Exception error) {
                        btnSaveChanges.setEnabled(true);
                        Toast.makeText(EditBuyerProfileActivity.this,
                                "Profile saved, but photo upload failed: " + error.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
            }

            @Override
            public void onError(Exception error) {
                btnSaveChanges.setEnabled(true);
                Toast.makeText(EditBuyerProfileActivity.this,
                        "Update failed: " + error.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void finishSaved() {
        Toast.makeText(this, "Profile updated successfully!", Toast.LENGTH_SHORT).show();
        finish();
    }
}
